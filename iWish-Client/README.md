# I-Wish Desktop Client

`iWish-Client` is the JavaFX desktop application for I-Wish. It presents the account, dashboard, friends, wishlist, catalog, chat, notification, and settings screens, and communicates with the [I-Wish Server](../iwish/README.md) over a persistent TCP socket. For the complete system overview, see the [repository README](../README.md).

## Screens and features

| Screen / area | Current client behavior |
| --- | --- |
| Login and registration | JavaFX forms send authentication requests to the server. |
| Dashboard | Dashboard screen with server-backed request paths and mock-data fallbacks in `HomeController`. |
| Friends | Friend list, friend wishlists, specific-wish navigation, and friend page actions. `FriendsController` has mock-data fallback; the Add Friend dialog submit handler still contains a TODO. |
| My Wishlist | View/search wishes; add custom wishes or catalog items; edit/delete eligible wishes; view delivered gift videos. |
| Catalog | Browse, search, and select a catalog item to add to the wishlist. |
| Contributions | Add contributions to friends' wishes; view contributions by wish, the signed-in user's contributions, per-wish totals, and the user's overall contributed amount. |
| Gift delivery | Deliver funded gifts with a message and uploaded video; view gift reveal data and playback. |
| Messages | Friend conversations with message retrieval and sending. |
| Secret Gifts | Wish-specific conversations and gift information for eligible participants. |
| Notifications | View notifications and update read/clear state through server requests. |
| Settings | Profile, profile picture, and password-management screens. |

The client includes UI paths for these areas, but not every fallback is server data: the dashboard and Friends screens can show mock data if loading fails. The Add Friend dialog's submit action is still unfinished. See the server README for implemented server request actions and authorization behavior.

## Client architecture

```mermaid
flowchart LR
    U[User] --> F[FXML screen]
    F --> C[JavaFX controller]
    C --> API[Feature API or screen service]
    API --> SM[SocketManager]
    SM --> RH[Shared RequestHandler]
    RH -->|Gson JSON in TCP frame| S[Server ClientHandler]
    RH -->|Binary file frames| S
    S --> R[RequestRouter and handlers]
    RH --> M[Models and UI update]
```

`App` opens the login FXML and establishes the socket during application startup. FXML files bind UI elements to controllers. Controllers coordinate form state, navigation, and rendering. Feature API classes such as `WishlistApi`, `ContributionApi`, and `GiftApi` build action/data requests and map JSON response data into models. Contribution API calls run asynchronously so network operations do not need to block JavaFX event handlers. `SocketManager` owns the shared connection; `RequestHandler` frames Gson JSON requests, reads responses/events on a reader thread, and supports file upload/download. `Session` stores the current client identity. `MediaLoader`, `FileTransferService`, and `ClientCacheManager` handle classpath images and server media transfers/cache.

The wire protocol uses a binary header followed by UTF-8 JSON metadata and an optional binary payload, as documented in [Server communication protocol](../iwish/README.md#tcp-communication-protocol). The client defaults to host `127.0.0.1` and port `5005`. `ContributionApi.getAllContributions(userId)` requests the signed-in user's total contributed amount across all wishes; the server verifies that the requested ID matches the authenticated session.

## UI screenshots

Screenshots are stored centrally in [`docs/screenshots/`](../docs/screenshots/) at the repository root so the main, client, and server documentation can reuse the same captures.

### Authentication and dashboard

| Login | Registration | Dashboard |
| --- | --- | --- |
| ![Login](../docs/screenshots/login.webp) | ![Registration](../docs/screenshots/registration.webp) | ![Dashboard](../docs/screenshots/dashboard.webp) |

### Wishlists and friends

| My wishlist | Friends' wishlists | Friends |
| --- | --- | --- |
| ![My wishlist](../docs/screenshots/my-wishlist.webp) | ![Friends' wishlists](../docs/screenshots/friends-wishlists.webp) | ![Friends](../docs/screenshots/friends.webp) |

### Contributions and conversations

| Add contribution | Messages | Secret Gifts |
| --- | --- | --- |
| ![Contribution dialog](../docs/screenshots/contribution.webp) | ![Messages](../docs/screenshots/messages.webp) | ![Secret Gifts](../docs/screenshots/secret-gifts.webp) |

### Notifications, gift reveal, and settings

| Notifications | Gift reveal | About i-Wish |
| --- | --- | --- |
| ![Notifications](../docs/screenshots/notifications.webp) | ![Gift reveal](../docs/screenshots/gift-reveal.webp) | ![About i-Wish](../docs/screenshots/about-i-wish.webp) |

The screenshots are illustrative UI captures; displayed names, products, and notification counts are sample application data.

## Project structure

```text
iWish-Client/
├── pom.xml
└── src/main/
    ├── java/
    │   ├── com/mycompany/iwish/client/
    │   │   ├── App.java
    │   │   ├── auth/             # Login and registration controllers
    │   │   ├── chat/             # Conversations, messages and gift chat UI
    │   │   ├── notifications/   # Notifications and gift reveal
    │   │   ├── settings/        # Profile and security settings
    │   │   ├── utils/           # Socket, framing, session, media and file utilities
    │   │   └── wishlist/        # Wishlist APIs, controllers and models
    │   └── dashboard/            # Main dashboard, Friends, sidebar and navigation
    └── resources/
        ├── dashboard/            # Dashboard and sidebar FXML
        ├── com/mycompany/iwish/client/ # Feature FXML layouts
        ├── css/                  # Application stylesheets
        └── imgs/                 # Bundled image resources
```

Important entry points include `App`, `dashboard.Navigator`, `dashboard.SidebarController`, `utils.SocketManager`, and `utils.RequestHandler`. The wishlist FXML/controllers and APIs are in `com.mycompany.iwish.client.wishlist`.

## Setup and execution

### Requirements

- JDK 17 or newer for JavaFX 21. The Maven compiler source/target is Java release 11.
- Apache Maven.
- A running I-Wish server and its configured MySQL database. Follow the [Server setup guide](../iwish/README.md#setup-and-run).

### Configure server address and port

Edit [`ServerConfig.java`](src/main/java/com/mycompany/iwish/client/utils/ServerConfig.java):

- `SERVER_HOST` is the server machine's reachable IP address or hostname. It currently defaults to loopback (`127.0.0.1`), which is for a client on the same computer.
- `SERVER_PORT` must match the port started in the server administration window; it currently defaults to `5005`.

The client opens the socket during `App.start()`, so the server must be running and listening before the client launches. The host/port values are source constants; there is no external client properties file in the project. For a client on another computer, replace `127.0.0.1` with the server computer's reachable LAN IP address or hostname.

### Build and run

From the `iWish-Client` directory:

```bash
mvn clean package
mvn javafx:run
```

Maven resolves JavaFX Controls, FXML, Media, and Gson from `pom.xml`. To run the complete system on one machine, start the server from `iwish` first, press **Start** in its administration window, then start this client from a second terminal.

## Troubleshooting

- **Connection timeout/refused at startup:** confirm the server GUI reports running, the client/server ports match, and the client host resolves to the machine running the listener.
- **Server database error:** client requests depend on the server's MySQL connection. Check the server JDBC configuration and database initialization instructions.
- **Media is missing:** server-relative images/videos are transferred by the shared file service and may require the server storage directory and database authorization records to be available.
- **Build uses an unexpected Java version:** verify `java -version` and `mvn -version`; JavaFX 21 requires a JDK compatible with that release.

## UI design

The client uses JavaFX layouts defined in FXML, with shared CSS for a soft pastel palette, rounded cards and buttons, and responsive wishlist/card containers. Image and video rendering reuse the existing media utilities to fit the card and playback areas.

## Related documentation

- [Repository overview](../README.md)
- [Server architecture, schema, protocol, and setup](../iwish/README.md)
