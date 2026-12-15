# I-Wish

**A collaborative desktop wishlist and gift-coordination application for friends.**  
Create personal wishlists, explore a shared item catalog, connect with friends, pool contributions toward gifts, and coordinate surprise deliveries with built-in chat and notifications.

**Project Team:** Team A

![Java](https://img.shields.io/badge/Java-source%20level%2011-blue)
![JavaFX](https://img.shields.io/badge/JavaFX-21.0.9-2f6f9f)
![Maven](https://img.shields.io/badge/build-Maven-C71A36)
![MySQL](https://img.shields.io/badge/database-MySQL-4479A1)

| Module | Detailed Technical Docs |
| --- | --- |
| Server (`iwish`) | [Server README](iwish/README.md) |
| Desktop Client (`iWish-Client`) | [Client README](iWish-Client/README.md) |

---

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [System Architecture](#system-architecture)
- [Database Design](#database-design)
- [TCP Communication Protocol](#tcp-communication-protocol)
- [Tech Stack](#tech-stack)
- [Repository Structure](#repository-structure)
- [Setup and Run](#setup-and-run)
- [Screenshots](#screenshots)
- [Contributors](#contributors)

---

## Overview

**I-Wish** is a client-server JavaFX desktop application designed to make gift giving social, organized, and collaborative. Instead of guessing what friends want or risking duplicate gifts, users maintain wishlists while their friends can view those wishes, discuss gift plans privately, contribute toward item costs together, and deliver surprise gifts with personalized messages and videos.

The repository is structured into two independent Maven projects:
- **`iwish` (Server):** Runs a multi-threaded TCP server, handles business logic and session-based authorization, manages MySQL persistence via JDBC, stores uploaded media, and provides a JavaFX Server Administration interface.
- **`iWish-Client` (Desktop Client):** Provides the user-facing JavaFX application across authentication, home, friends, wishlists, catalog, contributions, gift delivery, chat, notifications, and profile settings.

---

## Features

### Account Management & Settings
- **Authentication:** User registration, login, and logout (`REGISTER`, `LOGIN`, `LOGOUT`) backed by server-side password hashing with BCrypt (`jbcrypt`) and per-connection session tracking.
- **Profile & Security Settings:** Users can update personal details (full name, birthdate, bio), upload and view profile pictures, and change their password securely (`UPDATE_PROFILE`, `CHANGE_PASSWORD`).
- **Application Info:** Dedicated *About i-Wish* view within the client.

### Home & Navigation
- **Central Home Screen:** Aggregates user activity and quick insights upon login (`GET_DASHBOARD`).
- **Unified Sidebar Navigation:** Persistent sidebar (`SidebarController` & `Navigator`) for smooth switching between Home, Friends, My Wishlist, Catalog, Messages, Secret Gifts, Notifications, and Settings.

### Friends & Social Discovery
- **Friend Management:** Send friend requests, accept or decline incoming requests, view friend lists and friend pages, and remove connections (`SEND_FRIEND_REQUEST`, `ACCEPT_FRIEND_REQUEST`, `DECLINE_FRIEND_REQUEST`, `REMOVE_FRIEND`, `GET_FRIENDS_PAGE`, `GET_FRIENDS`).
- **Friend Wishlist Exploration:** Browse friends' wishlists and open specific wishes directly via wish ID/reference (`GET_FRIEND_WISHLIST`, `GET_FRIEND_WISH_REFERENCE`).

### Wishlists & Item Catalog
- **Personal Wishlist Management:** Create custom wishes, search within personal wishes, update wish details, and delete eligible wishes (`GET_MY_WISHLIST`, `SEARCH_MY_WISHLIST`, `ADD_WISH`, `UPDATE_WISH`, `DELETE_WISH`).
- **Shared Item Catalog:** Browse and search curated catalog items and add them directly to a personal wishlist (`GET_CATALOG_ITEMS`, `GET_CATALOG_ITEM`, `SEARCH_CATALOG_ITEMS`, `ADD_CATALOG_WISH`).

### Group Contributions
- **Collaborative Gift Funding:** Friends can contribute partial or full amounts toward a friend's wish, as well as update or remove their contributions (`ADD_CONTRIBUTION`, `UPDATE_CONTRIBUTION`, `DELETE_CONTRIBUTION`).
- **Funding Progress & History:** Track per-wish contribution breakdowns, per-wish funding totals, and each user's personal contribution history and overall total (`GET_CONTRIBUTIONS_BY_WISH`, `GET_TOTAL_CONTRIBUTIONS`, `GET_MY_CONTRIBUTIONS`, `GET_ALL_CONTRIBUTIONS`).
- **Concurrency Safety:** Contribution creation executes inside a MySQL transaction with row-level locking (`SELECT ... FOR UPDATE`) to ensure concurrent contributions never exceed a wish's target price.

### Notifications & Gift Reveal
- **Event-Driven Notifications:** Automatically notifies users on **friend requests**, notifies **all contributors** when a wish reaches full funding, and notifies the recipient when a gift is delivered via **Gift This**.
- **Notification Feed & Controls:** Tracks unread notification counts and lets users view notifications, mark single or all notifications as read, and clear the feed (`GET_NOTIFICATIONS`, `GET_UNREAD_COUNT`, `MARK_NOTIFICATION_READ`, `MARK_ALL_NOTIFICATIONS_READ`, `CLEAR_NOTIFICATIONS`).
- **Gift Delivery & Reveal Experience:** Once a wish is funded, contributors can send the gift with an optional personal message and uploaded celebration video (`GIFT_THIS`), which the recipient opens through the notification-linked reveal view (`GET_GIFT_REVEAL`) featuring message display and video playback.

### Real-Time Chat & Secret Gifts
- **Direct Friend Conversations:** Supports 1-on-1 messaging with friends, including conversation lists, message history retrieval, and real-time message delivery (`GET_CONVERSATIONS`, `GET_MESSAGES`, `SEND_MESSAGE`).
- **Secret Gift Group Chats:** Automatically provisions wish-specific Secret Gift conversations and gift context (`ENSURE_SECRET_GIFT_CONVERSATION`, `GET_GIFT_INFO`) so contributors can coordinate gifts privately without spoiling the surprise.

### Server Administration & Media Storage
- **Server Control Window:** JavaFX administration GUI (`App`, `ServerController`) to check database health, select the listening port (default `5005`), start/stop the TCP listener, inspect live connected clients, and monitor server logs.
- **Catalog Administration:** Manage shared catalog items directly from the server interface.
- **Managed Media Storage:** Binary-safe upload, download, and authorization for user avatars, item images, and gift reveal videos outside Java source resources (`FileStorageService`, `FileAuthorizationDAO`).

---

## System Architecture

```mermaid
flowchart LR
    U[User] --> UI[JavaFX Client<br/>FXML & Controllers]
    UI --> API[Client APIs & Services]
    API --> SM[SocketManager & RequestHandler]
    SM -->|Framed TCP: JSON + Optional File Bytes| CH[Server ClientHandler]
    CH --> RR[RequestRouter<br/>Session & Action Dispatch]
    RR --> H[Feature Handlers & Business Rules]
    H --> DAO[JDBC DAO Layer]
    DAO --> DB[(MySQL: iwish_db)]
    CH <-->|Binary File Frames| FS[FileStorageService & Authorization]
    FS --> DB
```

### Request & Media Flow
1. **Client Layer:** `App` initializes the UI and establishes a persistent TCP socket via `SocketManager`. Controllers delegate actions to dedicated feature API/service classes, which serialize requests with Gson and send them asynchronously through `RequestHandler`.
2. **Server Dispatch:** `Server` accepts incoming socket connections and assigns a dedicated `ClientHandler` thread and per-connection `RequestRouter` instance. Authenticated user identity is maintained server-side on the router session.
3. **Business & Persistence Layer:** Handlers/services validate authorization and domain rules before invoking JDBC DAOs backed by `DatabaseConnection` and MySQL.
4. **Media Transfer:** Images and videos are streamed via binary protocol frames, validated, authorized against database records, and persisted in a configurable server storage directory.

---

## Database Design

The schema is defined in [`iwish/database/iwish_db.sql`](iwish/database/iwish_db.sql) and consists of **10 relational tables** inside `iwish_db`:

| Table | Role in the System |
| --- | --- |
| `Users` | Account credentials (`full_name`, unique `email`, `password_hash`), birthdate, bio, and profile picture path. |
| `Items` | Product definitions (`name`, `description`, nonnegative `price`, `image_path`, `product_url`) supporting both shared catalog items and custom user items. |
| `Wishes` | Links users to desired items along with wish status (default `OPEN`). |
| `Friendships` | Composite-key `(requester_id, receiver_id)` relationship tracking `PENDING`/accepted states with self-link prevention. |
| `Contributions` | Positive-amount funding records linking contributors to wishes (`ON DELETE CASCADE`). |
| `Gift_Deliveries` | Unique delivery record per wish storing the deliverer, message, and optional video path. |
| `Notifications` | User notifications optionally tied to wishes, tracking type, message, read state, and timestamp. |
| `Conversations` | Supports direct friend chats and unique wish-linked Secret Gift conversations. |
| `Conversation_Participants` | Composite-key membership mapping users to conversations. |
| `Messages` | Persists conversation messages with sender reference, content, and timestamp. |

> For the full Entity-Relationship (ER) diagram and constraint details, see [Server Database Schema](iwish/README.md#database-schema).

---

## TCP Communication Protocol

Client-server communication uses a custom, length-prefixed binary-safe protocol (`TcpProtocol`) over persistent TCP sockets rather than newline-delimited JSON.

- **17-Byte Frame Header:**
  - `Magic` (4 bytes): `0x49575348` (`IWSH`)
  - `Message Type` (1 byte): `1` Client JSON Request, `2` Server JSON Response/Event, `3` File Upload, `4` File Download Request, `5` File-Transfer Response
  - `Metadata Length` (4 bytes): UTF-8 JSON byte length (up to 2 MiB)
  - `Payload Length` (8 bytes): Binary payload length (up to 512 MiB; `0` for pure JSON messages)
- **Envelope Format:** Requests use `{"action": "...", "data": {...}}`, and server responses return `{"success": true/false, "message": "...", "data": ...}`. Protected actions require an active authenticated session on the connection.

> For the full action reference across all modules, see [Server TCP Protocol](iwish/README.md#tcp-communication-protocol).

---

## Tech Stack

| Layer | Server (`iwish`) | Desktop Client (`iWish-Client`) |
| --- | --- | --- |
| **Language & Runtime** | Java (source/target 11; JDK 17+ for JavaFX 21) | Java (source/target 11; JDK 17+ for JavaFX 21) |
| **UI Framework** | JavaFX Controls & FXML `21.0.9` | JavaFX Controls, FXML & Media `21.0.9`, CSS |
| **Build Tool** | Apache Maven | Apache Maven |
| **Database & Persistence** | MySQL, MySQL Connector/J `26.10.0`, JDBC | Client-side media/cache (`ClientCacheManager`) |
| **Networking & Serialization** | TCP Sockets, custom `TcpProtocol`, Gson `2.9.0` | Persistent TCP Socket (`SocketManager`), Gson `2.9.0` |
| **Security** | `jbcrypt 0.4` (password hashing), session-scoped auth | `Session` state & authenticated socket framing |

---

## Repository Structure

```text
.
├── README.md
├── docs/
│   └── screenshots/                    # Shared UI and server screenshots
├── iwish/                              # Server & Admin GUI (Maven project)
│   ├── pom.xml
│   ├── database/
│   │   └── iwish_db.sql                # MySQL schema (10 tables)
│   └── src/main/
│       ├── java/com/mycompany/iwish/
│       │   ├── App.java, ServerController.java
│       │   ├── server/                 # TCP listener, framing, ClientHandler, RequestRouter
│       │   ├── database/               # DatabaseConnection, handlers/services, JDBC DAOs
│       │   ├── storage/                # FileStorageService & FileAuthorizationDAO
│       │   └── utils/                  # JSON response utilities
│       └── resources/                  # ServerView.fxml & server.css
└── iWish-Client/                       # JavaFX Desktop Client (Maven project)
    ├── pom.xml
    └── src/main/
        ├── java/
        │   ├── com/mycompany/iwish/client/
        │   │   ├── App.java
        │   │   ├── auth/               # Login & registration controllers
        │   │   ├── chat/               # Friend messages & Secret Gifts chat
        │   │   ├── notifications/      # Notifications & gift reveal playback
        │   │   ├── settings/           # Profile, security & About screens
        │   │   ├── utils/              # SocketManager, RequestHandler, Session, media/file utils
        │   │   └── wishlist/           # Wishlist, catalog, contribution & gift APIs/models
        │   └── dashboard/              # Home, Friends, Sidebar & Navigator
        └── resources/                  # FXML layouts, CSS stylesheets & bundled images
```

---

## Setup and Run

### Prerequisites
- **JDK 17 or newer** (required by JavaFX 21; Maven compiles with Java 11 source/target).
- **Apache Maven** (`mvn` available in PATH).
- **MySQL Server** running locally (or reachable over the network) with privileges to create `iwish_db`.

### 1. Initialize the MySQL Database
Run the schema script from the repository root:

```bash
# macOS / Linux
mysql -u YOUR_MYSQL_USER -p < iwish/database/iwish_db.sql
```

```powershell
# Windows PowerShell
Get-Content -Raw .\iwish\database\iwish_db.sql | mysql -u YOUR_MYSQL_USER -p
```

Then configure your local MySQL URL (defaults to `localhost:3306/iwish_db`), username, and password in [`DatabaseConnection.java`](iwish/src/main/java/com/mycompany/iwish/database/DatabaseConnection.java) before launching the server. *(Do not commit real credentials.)*

### 2. Configure Server Media Storage *(Optional)*
Uploaded avatars, item images, and gift videos are stored outside Java resources in an `uploads/` directory under the server's working directory by default. You can override this path using any of the following:
- JVM property: `-Diwish.uploads.dir=/path/to/uploads`
- Environment variable: `IWISH_UPLOADS_DIR=/path/to/uploads`
- Properties file: `server-storage.properties` with an `uploads.dir` entry

### 3. Start the Server
In **Terminal 1**:

```bash
cd iwish
mvn clean javafx:run
```

1. The **I-Wish Server Administration** window opens and checks the MySQL connection automatically.
2. Once the database status is healthy, confirm the port (default `5005`) and click **Start**.
3. Keep the server running while using the desktop client.

### 4. Configure and Start the Client
By default, [`ServerConfig.java`](iWish-Client/src/main/java/com/mycompany/iwish/client/utils/ServerConfig.java) connects to `127.0.0.1` on port `5005`. If running the server on another machine or port, update `SERVER_HOST` and `SERVER_PORT` to match.

In **Terminal 2**:

```bash
cd iWish-Client
mvn clean javafx:run
```

> Always start the server listener **before** launching the client, as the client opens its TCP socket during startup.

### Quick Troubleshooting
- **Client fails to connect on launch:** Ensure the server GUI is running, **Start** has been clicked, and `SERVER_HOST` / `SERVER_PORT` match.
- **Database connection error:** Verify MySQL is running, `iwish_db.sql` has been imported, and credentials in `DatabaseConnection.java` are valid.
- **Missing uploaded images/videos:** Confirm the server's `uploads/` directory is writable and accessible.

---

## Screenshots

### Authentication & Home
| Login | Registration | Home |
| --- | --- | --- |
| ![Login](docs/screenshots/Login.png) | ![Registration](docs/screenshots/Registration.png) | ![Home](docs/screenshots/Dashboard.png) |

### Social, Wishlists & Contributions
| Friends | My Wishlist |
| --- | --- |
| ![Friends](docs/screenshots/Friends.png) | ![My Wishlist](docs/screenshots/Wishlist.png) |

| Friends' Wishlists | Contributions |
| --- | --- |
| ![Friends' Wishlists](docs/screenshots/Friends%20Wishlist.png) | ![Contribution dialog](docs/screenshots/Contributions.png) |

### Notifications & Gift Reveal
| Notifications | Gift Reveal |
| --- | --- |
| ![Notifications](docs/screenshots/Notifications.png) | ![Gift reveal](docs/screenshots/Gift.png) |

### Real-Time Chat & Secret Gifts
| Messages | Secret Gifts |
| --- | --- |
| ![Messages](docs/screenshots/Messages.png) | ![Secret Gifts](docs/screenshots/Secret%20Gifts.png) |

### Settings & Server Administration
| About i-Wish | Server Administration |
| --- | --- |
| ![About i-Wish](docs/screenshots/About.png) | ![Server administration](docs/screenshots/Server.png) |

---

## Contributors

| Contributor | GitHub |
| --- | --- |
| Ghada Abdelrahman | [@Ghada-Abdelrahman](https://github.com/Ghada-Abdelrahman) |
| Bassel Alaa | [@Bthloo](https://github.com/Bthloo) |
| Mohamed Gehad | [@MGehad](https://github.com/MGehad) |
| Zainab Abdelrazik | [@zinab112](https://github.com/zinab112) |
