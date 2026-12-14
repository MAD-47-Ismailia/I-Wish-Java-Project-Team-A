# I-Wish Server

The `iwish` Maven project implements the backend for **I-Wish**, including the multi-threaded TCP server, request router and feature handlers, JDBC DAOs, MySQL database schema, managed media storage, and a JavaFX Server Administration interface. For the complete product overview and end-to-end setup, see the [repository README](../README.md) and [Client README](../iWish-Client/README.md).

## Table of Contents

- [Responsibilities and Features](#responsibilities-and-features)
- [Architecture and Request Flow](#architecture-and-request-flow)
- [Database Schema](#database-schema)
- [TCP Communication Protocol](#tcp-communication-protocol)
- [Project Structure](#project-structure)
- [Server Configuration and Startup](#server-configuration-and-startup)
- [Troubleshooting](#troubleshooting)
- [Related Documentation](#related-documentation)

---

## Responsibilities and Features

- **Server Lifecycle Control:** Starts and stops the TCP listener from the JavaFX administration window (`App` / `ServerController`) after verifying database connectivity.
- **Per-Connection Session Management:** Assigns one `ClientHandler` thread and `RequestRouter` per socket connection, maintaining authenticated user session state on the server.
- **Full-Domain Request Routing:** Handles requests across authentication, profile/settings, home, friends, wishlists, catalog, contributions, notifications, gift delivery/reveal, and chat.
- **Authorization & Transactional Integrity:** Enforces ownership/friendship checks in handlers and uses JDBC transactions (including row-level locking via `SELECT ... FOR UPDATE` for concurrent operations such as contributions) before persisting to MySQL.
- **Managed Media Storage:** Validates, authorizes, and stores uploaded profile pictures, item images, and gift videos outside Java classpath resources (`FileStorageService` & `FileAuthorizationDAO`).
- **Administration Tools:** Displays live server status, database health, connected clients, server logs, and catalog item management in the server GUI.

> Note: `ServerMain` instantiates `Server` without calling `start()`; the standard interactive entry point is the JavaFX `App` and its **Start** button.

---

## Architecture and Request Flow

```mermaid
flowchart LR
    C[JavaFX Client] -->|TCP Frame| CH[ClientHandler]
    CH -->|JSON Request Metadata| RR[RequestRouter]
    RR --> H[Feature Handlers & Services]
    H --> DAO[JDBC DAOs]
    DAO -->|JDBC| DB[(MySQL: iwish_db)]
    CH <-->|Upload / Download Frame| FS[FileStorageService]
    FS --> FA[FileAuthorizationDAO]
    FA --> DB
    CH -->|JSON or File Response| C
```

`Server.start()` accepts incoming client sockets and creates a `ClientHandler` for each connection. Each handler reads length-prefixed binary frames and dispatches JSON metadata to its connection-scoped `RequestRouter`, which enforces session authentication and invokes the appropriate feature handler/service and JDBC DAO. Invalid requests, unauthorized calls, and SQL failures are mapped to structured JSON error envelopes.

---

## Database Schema

The schema script [`database/iwish_db.sql`](database/iwish_db.sql) creates `iwish_db` with **10 relational tables**:

| Table | Purpose and Key Columns |
| --- | --- |
| `Users` | `user_id` (PK); required `full_name`, unique `email`, `password_hash`; optional `birthdate`, `bio`, `profile_picture`. |
| `Items` | `item_id` (PK); optional `created_by` (FK to `Users`, `NULL` for catalog items); required `name` and nonnegative `price`; optional `description`, `image_path`, `product_url`. |
| `Wishes` | `wish_id` (PK); required `user_id` and `item_id` foreign keys; `status` defaults to `OPEN`. |
| `Friendships` | Composite PK `(requester_id, receiver_id)` referencing `Users`; `status` defaults to `PENDING`; check constraint disallows self-friendships. |
| `Contributions` | `contribution_id` (PK); required `contributor_id` and `wish_id` FKs; `amount > 0`. Cascades on wish deletion. |
| `Gift_Deliveries` | `delivery_id` (PK); required `delivered_by` and unique `wish_id` (at most one delivery per wish); optional `message` and `video_path`. Cascades on wish deletion. |
| `Notifications` | `notification_id` (PK); required `user_id`, `type`, `message`; optional `wish_id`; `is_read` defaults `false`, `created_at` defaults to current timestamp. Cascades on wish deletion. |
| `Conversations` | `conversation_id` (PK); optional unique `wish_id`; required `type`; optional `title`. Cascades on wish deletion. |
| `Conversation_Participants` | Composite PK `(conversation_id, user_id)` referencing `Conversations` and `Users`. Cascades on conversation deletion. |
| `Messages` | `message_id` (PK); required `conversation_id`, `sender_id`, `content`, and `sent_at`. Cascades on conversation deletion. |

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

---

## TCP Communication Protocol

Implemented symmetrically in both projects' `TcpProtocol` classes, the wire protocol uses length-prefixed, binary-safe frames (JSON messages are **not** newline-delimited).

### Frame Structure (17-Byte Header)

| Field | Size | Description |
| --- | ---: | --- |
| Magic | 4 bytes | `0x49575348` (`IWSH`) |
| Message Type | 1 byte | Frame kind (`1`–`5`) |
| Metadata Length | 4 bytes | UTF-8 JSON metadata byte length (max 2 MiB) |
| Payload Length | 8 bytes | Binary payload byte length (max 512 MiB; `0` for JSON-only calls) |

| Type | Direction & Purpose |
| ---: | --- |
| `1` | Client JSON request |
| `2` | Server JSON response or pushed event |
| `3` | Client binary file upload |
| `4` | Client file download request |
| `5` | File-transfer response (metadata + optional file bytes) |

### JSON Message Envelopes

Request:
```json
{"action":"GET_MY_WISHLIST","data":{}}
```

Success / Failure Response:
```json
{"success":true,"message":"Wishlist loaded.","data":[]}
```

All protected actions require `REGISTER` or `LOGIN` to succeed on that socket first; the server resolves the caller's identity strictly from the router's authenticated session state.

### Supported Actions (`RequestRouter`)

| Module | Actions |
| --- | --- |
| **Authentication & Profile** | `REGISTER`, `LOGIN`, `LOGOUT`, `CHANGE_PASSWORD`, `UPDATE_PROFILE` |
| **Friends & Home** | `SEND_FRIEND_REQUEST`, `GET_DASHBOARD`, `GET_FRIENDS_PAGE`, `ACCEPT_FRIEND_REQUEST`, `DECLINE_FRIEND_REQUEST`, `REMOVE_FRIEND`, `GET_FRIENDS` |
| **Wishlists & Catalog** | `GET_MY_WISHLIST`, `GET_CATALOG_ITEMS`, `GET_CATALOG_ITEM`, `SEARCH_CATALOG_ITEMS`, `ADD_CATALOG_WISH`, `GET_FRIEND_WISHLIST`, `GET_FRIEND_WISH_REFERENCE`, `SEARCH_MY_WISHLIST`, `ADD_WISH`, `UPDATE_WISH`, `DELETE_WISH` |
| **Contributions** | `ADD_CONTRIBUTION`, `UPDATE_CONTRIBUTION`, `DELETE_CONTRIBUTION`, `GET_CONTRIBUTIONS_BY_WISH`, `GET_MY_CONTRIBUTIONS`, `GET_ALL_CONTRIBUTIONS`, `GET_TOTAL_CONTRIBUTIONS` |
| **Notifications & Gift Delivery** | `GET_NOTIFICATIONS`, `GET_UNREAD_COUNT`, `MARK_NOTIFICATION_READ`, `MARK_ALL_NOTIFICATIONS_READ`, `CLEAR_NOTIFICATIONS`, `GIFT_THIS`, `GET_GIFT_REVEAL` |
| **Chat & Secret Gifts** | `GET_CONVERSATIONS`, `ENSURE_SECRET_GIFT_CONVERSATION`, `GET_MESSAGES`, `GET_GIFT_INFO`, `SEND_MESSAGE` |

---

## Project Structure

```text
iwish/
├── pom.xml
├── database/
│   └── iwish_db.sql                    # MySQL schema (10 tables)
└── src/main/
    ├── java/com/mycompany/iwish/
    │   ├── App.java, ServerController.java
    │   ├── server/                     # TCP server, framing, ClientHandler & RequestRouter
    │   ├── database/                   # DatabaseConnection, feature handlers/services & JDBC DAOs
    │   ├── storage/                    # FileStorageService & FileAuthorizationDAO
    │   └── utils/                      # JSON response utilities
    └── resources/                      # ServerView.fxml & server.css
```

---

## Server Configuration and Startup

For full prerequisites and database initialization commands, follow [Setup and Run](../README.md#setup-and-run).

- **Database Connection:** Configure your local MySQL URL (`localhost:3306/iwish_db`), username, and password in [`DatabaseConnection.java`](src/main/java/com/mycompany/iwish/database/DatabaseConnection.java). *(Do not commit credentials.)*
- **Media Storage Path:** Defaults to `uploads/` under the working directory; configurable via `-Diwish.uploads.dir`, the `IWISH_UPLOADS_DIR` environment variable, or `server-storage.properties` (`uploads.dir=...`).
- **Port Configuration:** Defaults to `5005` (`Server.PORT`) and can be adjusted in the server GUI before clicking **Start** (keep client [`ServerConfig.java`](../iWish-Client/src/main/java/com/mycompany/iwish/client/utils/ServerConfig.java) aligned).

### Build and Run
From `iwish/`:

```bash
mvn clean package
mvn javafx:run
```

---

## Troubleshooting

- **Database check fails:** Verify MySQL is running, `iwish_db.sql` has been executed, and credentials in `DatabaseConnection.java` are valid.
- **Port already in use:** Enter a free port in the server window and update `SERVER_PORT` in the client's `ServerConfig.java`.
- **Clients cannot connect:** Click **Start** after the database check turns healthy and verify firewall/network reachability.
- **Media upload/download errors:** Confirm the configured `uploads/` directory is writable by the server process.

---

## Related Documentation

- [Repository Overview, Full Setup & Screenshots](../README.md)
- [Client Screens, Architecture & Configuration](../iWish-Client/README.md)
- [MySQL Schema Source](database/iwish_db.sql)
