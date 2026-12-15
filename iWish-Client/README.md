# I-Wish Desktop Client

`iWish-Client` is the JavaFX desktop application for **I-Wish**. It provides all user-facing screens—authentication, home, friends, wishlists, catalog, contributions, notifications, gift delivery and reveal, chat, and settings—and communicates with the [I-Wish Server](../iwish/README.md) over a persistent TCP socket. For the complete system overview, setup guide, and screenshot gallery, see the [repository README](../README.md).

## Table of Contents

- [Screens and Features](#screens-and-features)
- [Client Architecture](#client-architecture)
- [Project Structure](#project-structure)
- [Configuration and Execution](#configuration-and-execution)
- [UI Design](#ui-design)
- [Troubleshooting](#troubleshooting)
- [Related Documentation](#related-documentation)

---

## Screens and Features

| Screen / Module | Functionality |
| --- | --- |
| **Login & Registration** | Authenticates users and creates new accounts via server requests. |
| **Home** | Displays the main landing view (`HomeController`) with activity overview and quick navigation. |
| **Friends** | Manages the friend list, friend requests (send, accept, decline, remove), friend wishlists, and direct wish navigation (`FriendsController`). |
| **My Wishlist** | Views and searches personal wishes, adds custom wishes or catalog items, edits/deletes eligible wishes, and accesses delivered gifts. |
| **Catalog** | Browses and searches curated catalog items and adds selected items to a wishlist. |
| **Contributions** | Contributes toward friends' wishes, views per-wish and personal contribution breakdowns, and tracks funding totals. |
| **Notifications & Gift Reveal** | Displays notifications (friend requests, fully funded wish alerts, and gift deliveries) with unread indicators and read/clear controls, and opens received gift reveals with message display and video playback. |
| **Gift Delivery** | Delivers funded gifts with an optional personal message and uploaded celebration video. |
| **Messages** | Direct 1-on-1 conversations with friends, supporting message history and real-time sending. |
| **Secret Gifts** | Dedicated wish-linked group conversations and gift details for eligible contributors. |
| **Settings & About** | Updates user profile details, profile picture, and account password, alongside the *About i-Wish* screen. |

---

## Client Architecture

```mermaid
flowchart LR
    U[User] --> F[FXML Screen]
    F --> C[JavaFX Controller]
    C --> API[Feature API / Screen Service]
    API --> SM[SocketManager]
    SM --> RH[Shared RequestHandler]
    RH -->|Gson JSON Frame| S[Server ClientHandler]
    RH -->|Binary File Frame| S
    S --> R[RequestRouter & Handlers]
    RH --> M[Models & UI Update]
```

- **Startup & Navigation:** `App` opens the login FXML view and establishes the socket connection via `SocketManager`. Authenticated navigation across views is coordinated by `dashboard.Navigator` and `dashboard.SidebarController`.
- **Networking & Framing:** `RequestHandler` wraps Gson JSON requests using the binary-safe `TcpProtocol` header, listens for server responses and pushed events on a background reader thread, and handles binary media uploads/downloads without blocking the JavaFX Application Thread.
- **Session & Media Utilities:** `Session` tracks the active user identity on the client, while `MediaLoader`, `FileTransferService`, and `ClientCacheManager` handle classpath assets, server media transfers, and local caching.

---

## Project Structure

```text
iWish-Client/
├── pom.xml
└── src/main/
    ├── java/
    │   ├── com/mycompany/iwish/client/
    │   │   ├── App.java                # JavaFX entry point & socket initialization
    │   │   ├── auth/                   # Login & registration controllers
    │   │   ├── chat/                   # Friend messages & Secret Gifts chat UI
    │   │   ├── notifications/          # Notifications & gift reveal playback
    │   │   ├── settings/               # Profile, security & About controllers
    │   │   ├── utils/                  # SocketManager, RequestHandler, Session, media/file utilities
    │   │   └── wishlist/               # Wishlist, catalog, contribution & gift APIs/models
    │   └── dashboard/                  # Home, Friends, Sidebar & Navigator
    └── resources/
        ├── dashboard/                  # Home, Friends & Sidebar FXML layouts
        ├── com/mycompany/iwish/client/ # Feature FXML layouts
        ├── css/                        # Application stylesheets
        └── imgs/                       # Bundled image assets
```

---

## Configuration and Execution

### Configure Server Address and Port
Update [`ServerConfig.java`](src/main/java/com/mycompany/iwish/client/utils/ServerConfig.java) if connecting to a non-default server:
- `SERVER_HOST`: Defaults to `127.0.0.1` (change to the server machine's LAN IP or hostname for multi-machine setups).
- `SERVER_PORT`: Defaults to `5005` (must match the port started in the server window).

### Build and Run
Ensure the **I-Wish Server** and **MySQL** are already running (see [Setup and Run](../README.md#setup-and-run)), then run from `iWish-Client/`:

```bash
mvn clean package
mvn javafx:run
```

---

## UI Design

The client uses FXML layouts paired with shared CSS stylesheets (`resources/css/`) featuring a cohesive soft pastel palette, rounded cards and buttons, responsive wishlist/friend containers, and consistent media sizing through `MediaLoader`.

---

## Troubleshooting

- **Connection timeout or refused at startup:** Confirm the server GUI is running, **Start** has been clicked, and `SERVER_HOST` / `SERVER_PORT` match the server listener.
- **Requests fail with database errors:** Verify MySQL is running and the server database connection is healthy.
- **Uploaded images or videos do not appear:** Confirm the server media storage directory is writable and accessible.
- **Java version mismatch:** Ensure `JAVA_HOME` points to JDK 17 or newer (required by JavaFX 21).

---

## Related Documentation

- [Repository Overview & Full Setup](../README.md)
- [Server Architecture, Schema & TCP Protocol](../iwish/README.md)
