# I-Wish Server

The `iwish` Maven project contains the server-side JavaFX administration application, TCP listener and request handlers, JDBC DAOs, MySQL schema, and server-managed media storage. For the complete product overview and the paired client setup, see the [repository README](../README.md) and [Client README](../iWish-Client/README.md).

## Responsibilities and features

- Starts and stops the TCP server from the JavaFX administration screen.
- Maintains one `ClientHandler` thread per socket connection and tracks authenticated sessions per connection.
- Routes account, profile, notification, friend, dashboard, wishlist, catalog, contribution, gift, and chat requests.
- Applies authorization and business rules through handlers/services before data reaches the DAO layer.
- Reads and writes MySQL data through JDBC DAOs.
- Handles server-managed image and video file transfers, validation, and authorization.
- Provides catalog item administration and a connected-client table in the server UI.

The client and server have separate Maven builds. `ServerMain` constructs a `Server` but does not invoke `start`; the supported interactive startup path is the JavaFX `App` and its **Start** button.

## Architecture and request flow

```mermaid
flowchart LR
    C[JavaFX Client] -->|TCP frame| CH[ClientHandler]
    CH -->|JSON request metadata| RR[RequestRouter]
    RR --> A[Auth, wishlist, friend, gift, chat handlers]
    A --> DAO[DAO classes]
    DAO -->|JDBC| DB[(MySQL)]
    CH -->|upload/download frame| FS[FileStorageService]
    FS --> FA[FileAuthorizationDAO]
    FA --> DB
    CH -->|JSON response or file response| C
```

`Server.start()` accepts sockets and constructs a `ClientHandler` for each accepted connection. The handler reads framed messages and dispatches JSON metadata through a `RequestRouter` instance associated with that connection. The router parses the request and invokes the corresponding handler/service. DAOs use `DatabaseConnection` and JDBC. Invalid request shape, missing login, rejected actions, and SQL failures are converted to JSON error responses where handled by the router.

The active JavaFX server entry point is `com.mycompany.iwish.App`; `ServerController` probes the database before starting the listener and shows status, logs, connected clients, and catalog tools.

## Database schema

The checked-in schema is [`database/iwish_db.sql`](database/iwish_db.sql). It creates database `iwish_db` and ten tables. The schema script is the authority for column types, nullability, keys, checks, and cascades.

| Table | Purpose and key columns |
| --- | --- |
| `Users` | `user_id` primary key; required `full_name`, unique required `email`, `password_hash`; optional birthdate, bio, and profile picture. |
| `Items` | `item_id` primary key; optional `created_by` references `Users`; required name and nonnegative price; optional description, image path, and product URL. A null creator denotes a catalog item in the schema comments. |
| `Wishes` | `wish_id` primary key; required `user_id` and `item_id` foreign keys; status defaults to `OPEN`. |
| `Friendships` | Composite primary key `(requester_id, receiver_id)`; both reference `Users`; status defaults to `PENDING`; disallows self-links. |
| `Contributions` | `contribution_id` primary key; required contributor and wish foreign keys; amount must be greater than zero. Wish deletion cascades. |
| `Gift_Deliveries` | `delivery_id` primary key; required `delivered_by`; `wish_id` is required and unique, so a wish has at most one delivery row. Wish deletion cascades. Message and video path are optional. |
| `Notifications` | `notification_id` primary key; required user, type, message; optional wish; read flag defaults false and creation time defaults to current time. Wish deletion cascades. |
| `Conversations` | `conversation_id` primary key; optional unique `wish_id`; required conversation type; optional title. Wish deletion cascades. |
| `Conversation_Participants` | Composite primary key `(conversation_id, user_id)` and foreign keys to conversations and users. Conversation deletion cascades. |
| `Messages` | `message_id` primary key; required conversation and sender foreign keys, content, and sent time (default current time). Conversation deletion cascades. |

```mermaid
erDiagram
    USERS o|--o{ ITEMS : creates
    USERS ||--o{ WISHES : owns
    ITEMS ||--o{ WISHES : listed_as
    USERS ||--o{ FRIENDSHIPS : requests
    USERS ||--o{ FRIENDSHIPS : receives
    USERS ||--o{ CONTRIBUTIONS : makes
    WISHES ||--o{ CONTRIBUTIONS : funded_by
    USERS ||--o{ GIFT_DELIVERIES : delivers
    WISHES ||--o| GIFT_DELIVERIES : receives
    USERS ||--o{ NOTIFICATIONS : receives
    WISHES o|--o{ NOTIFICATIONS : concerns
    WISHES o|--o| CONVERSATIONS : may_have
    CONVERSATIONS ||--o{ CONVERSATION_PARTICIPANTS : includes
    USERS ||--o{ CONVERSATION_PARTICIPANTS : joins
    CONVERSATIONS ||--o{ MESSAGES : contains
    USERS ||--o{ MESSAGES : sends

    USERS {
        int user_id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        date birthdate
        text bio
        varchar profile_picture
    }
    ITEMS {
        int item_id PK
        int created_by FK
        varchar name
        text description
        decimal price
        varchar image_path
        varchar product_url
    }
    WISHES {
        int wish_id PK
        int user_id FK
        int item_id FK
        varchar status
    }
    FRIENDSHIPS {
        int requester_id PK
        int receiver_id PK
        varchar status
        datetime created_at
    }
    CONTRIBUTIONS {
        int contribution_id PK
        int contributor_id
        int wish_id
        decimal amount
    }
    GIFT_DELIVERIES {
        int delivery_id PK
        int delivered_by
        int wish_id UK
        text message
        varchar video_path
    }
    NOTIFICATIONS {
        int notification_id PK
        int user_id
        int wish_id
        varchar type
        text message
        boolean is_read
        datetime created_at
    }
    CONVERSATIONS {
        int conversation_id PK
        int wish_id UK
        varchar type
        varchar title
    }
    CONVERSATION_PARTICIPANTS {
        int conversation_id PK
        int user_id PK
    }
    MESSAGES {
        int message_id PK
        int conversation_id
        int sender_id
        text content
        datetime sent_at
    }
```

Important constraints include unique user email, unique delivery per wish, unique wish-linked conversation, composite friendship and participant keys, nonnegative item price, positive contribution amount, and a no-self-friendship check. The schema uses `ON DELETE CASCADE` for contributions, gift deliveries, notifications, conversations, conversation participants, and messages along the relationships shown in the SQL file.

## Contribution consistency and concurrent requests

Adding a contribution is handled as one JDBC transaction in `ContributionDAO.addContribution()`:

1. Disable auto-commit and begin a transaction.
2. Select the target wish (and its item price) with `SELECT ... FOR UPDATE`. The wish row acts as a per-wish lock, so concurrent contribution attempts for that same wish wait for the current transaction to finish. Contributions to different wishes can still proceed independently.
3. Recalculate the amount already contributed with `SUM(amount)` while holding the lock.
4. Validate that the wish is not already fully funded and that the new contribution will not push the total above the item price.
5. Insert the contribution and commit. If a database or validation error occurs, roll back the transaction.

This protects the funding-limit check against the race where two clients both read the same old total and both believe their contribution fits. The lock is enforced by the database, not by a Java `synchronized` block, so it coordinates separate client connections and server request threads. This relies on a transactional MySQL table engine such as InnoDB.

The contribution API also exposes `GET_ALL_CONTRIBUTIONS`, which returns the sum of all contributions made by the authenticated user across all wishes. The router checks that the requested `userId` matches the logged-in session before returning the total. `GET_TOTAL_CONTRIBUTIONS` remains the per-wish total operation.

## TCP communication protocol

The protocol is implemented in both projects' `TcpProtocol` classes. It is length-prefixed and binary-safe; JSON requests are **not** separated by newlines.

Each frame begins with a 17-byte header:

| Header field | Size | Meaning |
| --- | ---: | --- |
| Magic | 4 bytes | `0x49575348` (`IWSH`) |
| Message type | 1 byte | Frame kind |
| Metadata length | 4 bytes | UTF-8 metadata JSON byte count |
| Payload length | 8 bytes | Binary payload byte count |

The header is followed by metadata bytes, then payload bytes. JSON calls use zero payload length. The protocol defines a 2 MiB metadata limit and a 512 MiB payload limit.

| Type | Direction and use |
| ---: | --- |
| 1 | Client JSON request |
| 2 | Server JSON response or pushed event |
| 3 | Client file upload |
| 4 | Client file download request |
| 5 | File-transfer response (metadata and, when applicable, file bytes) |

A JSON request contains an action and data object:

```json
{"action":"GET_MY_WISHLIST","data":{}}
```

The server responds with a JSON envelope:

```json
{"success":true,"message":"Wishlist loaded.","data":[]}
```

Failure envelopes contain `success: false`, a message, and null data. Actions that need an authenticated user are rejected until `REGISTER` or `LOGIN` succeeds on that socket; the authenticated user ID is stored by the server-side router rather than accepted from arbitrary request data.

### Request actions

Names below are the action strings handled by `RequestRouter`:

| Area | Actions |
| --- | --- |
| Authentication/profile | `REGISTER`, `LOGIN`, `LOGOUT`, `CHANGE_PASSWORD`, `UPDATE_PROFILE` |
| Notifications | `GET_NOTIFICATIONS`, `GET_UNREAD_COUNT`, `MARK_NOTIFICATION_READ`, `MARK_ALL_NOTIFICATIONS_READ`, `CLEAR_NOTIFICATIONS` |
| Friends/dashboard | `SEND_FRIEND_REQUEST`, `GET_DASHBOARD`, `GET_FRIENDS_PAGE`, `ACCEPT_FRIEND_REQUEST`, `DECLINE_FRIEND_REQUEST`, `REMOVE_FRIEND`, `GET_FRIENDS` |
| Wishlist/catalog | `GET_MY_WISHLIST`, `GET_CATALOG_ITEMS`, `GET_CATALOG_ITEM`, `SEARCH_CATALOG_ITEMS`, `ADD_CATALOG_WISH`, `GET_FRIEND_WISHLIST`, `GET_FRIEND_WISH_REFERENCE`, `SEARCH_MY_WISHLIST`, `ADD_WISH`, `UPDATE_WISH`, `DELETE_WISH` |
| Contributions | `ADD_CONTRIBUTION`, `UPDATE_CONTRIBUTION`, `DELETE_CONTRIBUTION`, `GET_CONTRIBUTIONS_BY_WISH`, `GET_MY_CONTRIBUTIONS`, `GET_ALL_CONTRIBUTIONS`, `GET_TOTAL_CONTRIBUTIONS` |
| Gifts | `GIFT_THIS`, `GET_GIFT_REVEAL` |
| Chat | `GET_CONVERSATIONS`, `ENSURE_SECRET_GIFT_CONVERSATION`, `GET_MESSAGES`, `GET_GIFT_INFO`, `SEND_MESSAGE` |

## Project structure

```text
iwish/
├── pom.xml
├── database/iwish_db.sql
└── src/main/
    ├── java/com/mycompany/iwish/
    │   ├── App.java, ServerController.java
    │   ├── server/       # TCP server, framing, client handler, request router
    │   ├── database/     # Connection, handlers/services and DAO packages
    │   ├── storage/      # Upload/download validation, paths and authorization
    │   └── utils/        # JSON response envelope
    └── resources/        # ServerView.fxml and server.css
```

`RequestRouter` dispatches actions. Feature handlers such as `WishlistHandlerImpl`, `ContributionHandlerImpl`, and `GiftDeliveryHandlerImpl` enforce domain rules; their DAOs perform database operations. `FileStorageService` manages media outside the application resources.

## Setup and run

### Requirements

- JDK 17 or newer for JavaFX 21 (compiler source/target is Java 11).
- Apache Maven.
- MySQL and a local database account with permission to create `iwish_db` and its tables.

### Initialize MySQL

From the repository root:

```bash
mysql -u YOUR_MYSQL_USER -p < iwish/database/iwish_db.sql
```

In PowerShell, run `Get-Content -Raw .\iwish\database\iwish_db.sql | mysql -u YOUR_MYSQL_USER -p` instead.

Configure [`DatabaseConnection.java`](src/main/java/com/mycompany/iwish/database/DatabaseConnection.java) for your MySQL JDBC URL, username, and password. The checked-in JDBC URL points to `localhost:3306/iwish_db`; the source has hard-coded connection fields, so replace them with local values and do not commit secrets. The SQL script creates the database and schema; there is no separate migration runner in this project.

### Build and start

From the `iwish` directory:

```bash
mvn clean package
mvn javafx:run
```

The second command opens the server administration window. It probes MySQL first; when the database is reachable, select the desired port (default `5005`) and press **Start**. The TCP listener will then accept client connections. Stop it from the same window with **Stop**.

For a basic database check, the project also has `com.mycompany.iwish.database.DatabaseConnection` as a `main` method, although the JavaFX administration window is the normal server workflow.

### Storage and network configuration

The default upload location is `uploads/` under the server process's working directory. The server accepts a JVM system property `iwish.uploads.dir`, an environment variable `IWISH_UPLOADS_DIR`, or a `server-storage.properties` file with an `uploads.dir` property. The chosen path must be writable by the process.

The server's JavaFX administration window defaults to port `5005` (`Server.PORT`) and lets the operator change it before starting. The client must be configured with the same port and a reachable host in its [`ServerConfig.java`](../iWish-Client/src/main/java/com/mycompany/iwish/client/utils/ServerConfig.java).

### Troubleshooting

- **Database status fails:** ensure MySQL is running, `iwish_db` was created from the checked-in SQL, and the JDBC URL/account in `DatabaseConnection.java` are correct.
- **Port is already in use:** choose another available port in the server window and update the client's `SERVER_PORT` to match.
- **Client cannot connect:** start the listener with **Start** after the database check; verify the host, port, firewall, and network route.
- **Uploads fail:** check that the configured upload directory can be created and written by the server process.

## Screenshots

The server administration interface is shown below. The full screenshot collection is stored in [`../docs/screenshots/`](../docs/screenshots/).

![I-Wish Server administration dashboard](../docs/screenshots/server-dashboard.webp)

The capture shows the server status, database connection status, connected-client count, port controls, and catalog administration area.

## Related documentation

- [Repository overview and full setup](../README.md)
- [Client screens and setup](../iWish-Client/README.md)
- [Schema source](database/iwish_db.sql)
