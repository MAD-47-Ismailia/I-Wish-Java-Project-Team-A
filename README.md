# I-Wish

**A desktop wishlist and gift-coordination app for friends.** Create a wishlist, discover what friends would like, and coordinate shared or surprise gifts.

**Project team:** Team A

![Java](https://img.shields.io/badge/Java-source%20level%2011-blue)
![JavaFX](https://img.shields.io/badge/JavaFX-21.0.9-2f6f9f)
![Maven](https://img.shields.io/badge/build-Maven-C71A36)
![MySQL](https://img.shields.io/badge/database-MySQL-4479A1)

| Project | Documentation |
| --- | --- |
| Server | [Server README](iwish/README.md) |
| Desktop client | [Client README](iWish-Client/README.md) |

## About

I-Wish is a Java desktop application built around sharing gift ideas. A user can manage personal wishes, browse a catalog, and view friends' wishlists. The server stores account and wishlist data in MySQL, while the JavaFX client communicates with it through a persistent TCP connection. Contributions, gift delivery, notifications, and chat features support coordinating gifts.

The repository has separate Maven projects for the server and client rather than a root Maven aggregator. The server project also contains a JavaFX administration window.

## Features

The following describes implemented paths visible in the current client/server code. Some prototype areas are called out separately rather than presented as complete.

| Area | Current implementation |
| --- | --- |
| Accounts | Client login and registration; server-side password hashing with BCrypt; profile and password update handlers. |
| Wishlists | View, search, add, edit, and delete personal wishes; view friends' wishes; open a specific friend's wish using its wish ID. |
| Catalog | Browse, search, and add catalog items to a wishlist. The server administration UI provides catalog item management. |
| Contributions | Add, update, and remove contributions; retrieve per-wish totals, contribution lists, and each user's overall contribution total. Contribution creation uses a database transaction and a per-wish row lock to protect the funding limit when clients contribute concurrently. |
| Gift delivery | Record gift delivery and an optional message/video reference; gift reveal data is available through server handlers. |
| Chat | Friend conversations and wish-associated Secret Gifts conversations, with message retrieval and sending. |
| Notifications | Retrieve notifications, unread count, mark notifications read, and clear notifications. |
| Friends | Server request, acceptance, decline, removal, and listing actions exist. The client also has Friends and Add Friend screens. |
| Server administration | JavaFX window to start/stop the TCP listener, manage catalog items, inspect connected clients, and view server logs. |

**Prototype note:** the client Dashboard and Friends controllers contain mock-data fallbacks. `AddFriendDialogController` still has a TODO in its submit action, so the Add Friend dialog should not be considered a finished end-to-end workflow.

## Architecture

```mermaid
flowchart LR
    U[User] --> C[JavaFX client<br/>FXML and controllers]
    C -->|TCP frames: JSON metadata and optional file bytes| H[Server ClientHandler]
    H --> R[RequestRouter]
    R --> S[Handlers and services]
    S --> D[DAO layer]
    D --> DB[(MySQL iwish_db)]
    H --> FS[Server file storage]
    C -->|TCP file upload or download frames| H
```

Each client socket has a `RequestHandler` that serializes JSON with Gson and exchanges binary-safe frames. A server `ClientHandler` reads frames and delegates JSON requests to a per-connection `RequestRouter`; logged-in user identity is kept in that router's session state. Service/handler classes apply application rules, DAOs issue JDBC operations, and uploaded media is stored under a server-managed directory.

See the [server protocol and schema documentation](iwish/README.md#tcp-communication-protocol) and the [client architecture](iWish-Client/README.md#client-architecture) for details.

## Technologies

| Server (`iwish`) | Client (`iWish-Client`) |
| --- | --- |
| Java source/target 11; JavaFX Controls and FXML 21.0.9 | Java source/target 11; JavaFX Controls, FXML, and Media 21.0.9 |
| Maven; MySQL Connector/J 26.10.0; JDBC | Maven; Gson 2.9.0 |
| Gson 2.9.0; jbcrypt 0.4 | JavaFX FXML, CSS, and controllers |
| MySQL database | Persistent TCP socket, shared request handler, client cache and media/file transfer utilities |

JavaFX 21 is used by both projects; use a JDK compatible with JavaFX 21 (JDK 17 or newer). Maven compiles the sources for Java release 11.

## Repository layout

```text
.
├── README.md
├── iwish/
│   ├── pom.xml
│   ├── database/iwish_db.sql
│   └── src/main/
│       ├── java/com/mycompany/iwish/       # Server UI, TCP, storage and database code
│       └── resources/                      # ServerView.fxml and server.css
└── iWish-Client/
    ├── pom.xml
    └── src/main/
        ├── java/com/mycompany/iwish/client/ # Client entry point, APIs, models and utilities
        ├── java/dashboard/                  # Dashboard, Friends and sidebar screens
        └── resources/                       # FXML, CSS, icons and images
```

## Setup and run

### Prerequisites

- JDK 17 or newer for JavaFX 21. The Maven compiler targets Java release 11.
- Apache Maven installed and available as `mvn`.
- A running MySQL server and a MySQL account allowed to create the project database.

### 1. Create the database

From the repository root, run the included schema script:

```bash
mysql -u YOUR_MYSQL_USER -p < iwish/database/iwish_db.sql
```

In PowerShell, run `Get-Content -Raw .\iwish\database\iwish_db.sql | mysql -u YOUR_MYSQL_USER -p` instead. The script creates and selects `iwish_db`, then creates the tables. The server's JDBC settings are currently held in [`DatabaseConnection.java`](iwish/src/main/java/com/mycompany/iwish/database/DatabaseConnection.java). The checked-in JDBC URL points to `localhost:3306/iwish_db`; set the URL, username, and password for your local MySQL instance before starting the server. Do not commit real credentials.

### 2. Configure server media storage (optional)

Uploads are stored outside Java resources. By default, the server uses an `uploads/` folder under its working directory. Storage can instead be set with the JVM property `iwish.uploads.dir`, the `IWISH_UPLOADS_DIR` environment variable, or an optional `server-storage.properties` file containing an `uploads.dir` entry. Keep the storage directory writable by the server process.

### 3. Start the server

In terminal 1:

```bash
cd iwish
mvn clean javafx:run
```

This opens the server administration window. Once MySQL is reachable and the database status is healthy, use the port field (default `5005`) and click **Start**. The listener only starts after the database connection check succeeds. Keep this process running while using the client.

### 4. Configure and start the client

The client connection defaults are in [`ServerConfig.java`](iWish-Client/src/main/java/com/mycompany/iwish/client/utils/ServerConfig.java): host `127.0.0.1`, port `5005`. For a server on another machine, set `SERVER_HOST` to that machine's reachable address and make `SERVER_PORT` match the port selected in the server window.

In terminal 2:

```bash
cd iWish-Client
mvn clean javafx:run
```

Start the server before the client: the client opens its socket during application startup. For separate machines, check network reachability and firewall rules for the selected TCP port.

## Screenshots

The following captures show the main user-facing workflows and the server administration window. Open the [client screenshot gallery](iWish-Client/README.md#ui-screenshots) for the full set.

| Login and registration | Dashboard |
| --- | --- |
| ![Login screen](docs/screenshots/login.webp) | ![Dashboard](docs/screenshots/dashboard.webp) |

| My wishlist | Friends' wishlists |
| --- | --- |
| ![My wishlist](docs/screenshots/my-wishlist.webp) | ![Friends' wishlists](docs/screenshots/friends-wishlists.webp) |

| Contributions | Server administration |
| --- | --- |
| ![Contribution dialog](docs/screenshots/contribution.webp) | ![Server dashboard](docs/screenshots/server-dashboard.webp) |

## Contributors

This project was developed collaboratively by:

| Contributor | GitHub |
| --- | --- |
| Ghada Abdelrahman | [@Ghada-Abdelrahman](https://github.com/Ghada-Abdelrahman) |
| Bassel Alaa | [@Bthloo](https://github.com/Bthloo) |
| Mohamed Gehad | [@MGehad](https://github.com/MGehad) |
| Zainab Abdelrazik | [@zinab112](https://github.com/zinab112) |

## License

No `LICENSE` file is currently provided in the repository.
