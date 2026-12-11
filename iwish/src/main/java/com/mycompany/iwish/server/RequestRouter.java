package com.mycompany.iwish.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mycompany.iwish.database.Friendship.FriendHandler;
import com.mycompany.iwish.database.auth.AuthHandler;
import com.mycompany.iwish.database.catalog.CatalogHandler;
import com.mycompany.iwish.database.catalog.CatalogHandlerImpl;
import com.mycompany.iwish.database.contributions.ContributionHandler;
import com.mycompany.iwish.database.contributions.ContributionHandlerImpl;
import com.mycompany.iwish.database.notifications.GiftRevealHandler;
import com.mycompany.iwish.database.notifications.NotificationHandler;
import com.mycompany.iwish.database.wishlist.WishlistHandler;
import com.mycompany.iwish.database.wishlist.WishlistHandlerImpl;
import com.mycompany.iwish.storage.FileCategory;
import com.mycompany.iwish.storage.FileStorageService;
import com.mycompany.iwish.utils.JsonResponseHandler;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One RequestRouter instance belongs to one client connection.
 * sessionUserId holds the logged-in user for that connection.
 */
public class RequestRouter {

    // Auth
    private final AuthHandler authHandler;

    // Notifications
    private final NotificationHandler notificationHandler = new NotificationHandler();

    // Friends
    private final FriendHandler friendHandler = new FriendHandler();

    // Contributions
    private final ContributionHandler contributionHandler = new ContributionHandlerImpl();

    // Wishlist
    private final WishlistHandler wishlistHandler;

    // Gift This and Gift Reveal
    private final GiftRevealHandler giftRevealHandler;

    // File storage
    private final FileStorageService storageService;
  
    private final CatalogHandler catalogHandler = new CatalogHandlerImpl();

    // The logged-in user for this connection. Null until LOGIN/REGISTER succeeds.
    private Integer sessionUserId = null;

    public RequestRouter() {
        this(FileStorageService.getInstance());
    }

    public RequestRouter(FileStorageService storageService) {
        this(
                new AuthHandler(new com.mycompany.iwish.database.auth.UserDAO()),
                new WishlistHandlerImpl(
                        new com.mycompany.iwish.database.wishlist.WishlistDAO(),
                        new com.mycompany.iwish.database.Friendship.FriendshipDAO(),
                        storageService
                ),
                new GiftRevealHandler(
                        new com.mycompany.iwish.database.notifications.GiftRevealDAO(),
                        new com.mycompany.iwish.database.notifications.NotificationService(),
                        storageService
                ),
                storageService
        );
    }

    public RequestRouter(
            AuthHandler authHandler,
            WishlistHandler wishlistHandler,
            GiftRevealHandler giftRevealHandler
    ) {
        this(
                authHandler,
                wishlistHandler,
                giftRevealHandler,
                FileStorageService.getInstance()
        );
    }

    public RequestRouter(
            AuthHandler authHandler,
            WishlistHandler wishlistHandler,
            GiftRevealHandler giftRevealHandler,
            FileStorageService storageService
    ) {
        this.authHandler = authHandler;
        this.wishlistHandler = wishlistHandler;
        this.giftRevealHandler = giftRevealHandler;
        this.storageService = storageService;
    }

    public Integer getSessionUserId() {
        return sessionUserId;
    }

    // Takes one JSON request line and returns one JSON response line
    public String route(String line) {
        try {
            Request request = Request.parse(line);
            return dispatch(request);
        } catch (JsonParseException e) {
            return JsonResponseHandler.error("Invalid request format.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return JsonResponseHandler.error(e.getMessage());
        } catch (SQLException e) {
            return JsonResponseHandler.error("Something went wrong. Please try again.");
        } catch (RuntimeException e) {
            return JsonResponseHandler.error("Something went wrong. Please try again.");
        }
    }

    private String dispatch(Request request) throws SQLException {
        switch (request.getAction()) {

            // Auth
            case "REGISTER":
                return register(request);

            case "LOGIN":
                return login(request);

            case "LOGOUT":
                sessionUserId = null;
                return JsonResponseHandler.success("Logged out.", null);

            case "CHANGE_PASSWORD":
                return authHandler.changePassword(
                        requireLogin(),
                        request.getString("currentPassword"),
                        request.getString("newPassword")
                );

            case "UPDATE_PROFILE": {
                int userId = requireLogin();

                String profilePicture = request.getOptionalString("profilePicture");

                if (profilePicture != null) {
                    boolean validPicture = storageService.existsInCategory(
                            profilePicture,
                            FileCategory.PROFILE_PICTURE
                    );

                    if (!validPicture) {
                        return JsonResponseHandler.error("Invalid profile picture.");
                    }
                }

                return authHandler.updateProfile(
                        userId,
                        request.getString("fullName"),
                        request.getOptionalString("bio"),
                        profilePicture
                );
            }

            // Notifications
            case "GET_NOTIFICATIONS":
                return notificationHandler.getNotifications(requireLogin());

            case "GET_UNREAD_COUNT":
                return notificationHandler.getUnreadCount(requireLogin());

            case "MARK_NOTIFICATION_READ":
                return notificationHandler.markAsRead(
                        requireLogin(),
                        request.getInt("notificationId")
                );

            case "MARK_ALL_NOTIFICATIONS_READ":
                return notificationHandler.markAllAsRead(requireLogin());

            case "CLEAR_NOTIFICATIONS":
                return notificationHandler.clearNotifications(requireLogin());

            // Friends
            case "SEND_FRIEND_REQUEST":
                return friendHandler.sendRequest(
                        requireLogin(),
                        request.getString("email")
                );

            // ---------- Wishlist ----------
            case "GET_MY_WISHLIST":
                return wishlistHandler.getMyWishlist(requireLogin());

            case "GET_CATALOG_ITEMS":
                requireLogin();
                return catalogHandler.getAllCatalogItems();

            case "GET_CATALOG_ITEM":
                requireLogin();
                return catalogHandler.getCatalogItemById(request.getInt("itemId"));

            case "SEARCH_CATALOG_ITEMS":
                requireLogin();
                return catalogHandler.searchCatalog(request.getString("keyword"));

            case "ADD_CATALOG_WISH":
                return wishlistHandler.addCatalogWish(requireLogin(), request.getInt("itemId"));

            case "GET_FRIENDS":
                return friendHandler.getFriendsPage(requireLogin());

            case "GET_FRIEND_WISHLIST":
                return wishlistHandler.getFriendWishlist(
                        requireLogin(), request.getInt("friendId"));

            case "SEARCH_MY_WISHLIST":
                return wishlistHandler.searchMyWishlist(
                        requireLogin(), request.getString("keyword"));

            case "ADD_WISH":
                return wishlistHandler.addWish(requireLogin(),
                        request.getString("name"), request.getOptionalString("description"),
                        request.getDouble("price"), request.getOptionalString("imagePath"),
                        request.getOptionalString("productUrl"));

            case "UPDATE_WISH":
                return wishlistHandler.updateWish(requireLogin(), request.getInt("wishId"),
                        request.getString("name"), request.getOptionalString("description"),
                        request.getDouble("price"), request.getOptionalString("imagePath"),
                        request.getOptionalString("productUrl"));

            case "DELETE_WISH":
                return wishlistHandler.deleteWish(requireLogin(), request.getInt("wishId"));

            // ---------- Contributions ----------
            case "ADD_CONTRIBUTION":
                return addContribution(request);

            case "UPDATE_CONTRIBUTION":
                return updateContribution(request);

            case "DELETE_CONTRIBUTION":
                return deleteContribution(request);

            case "GET_CONTRIBUTIONS_BY_WISH":
                return getContributionsByWish(request);

            case "GET_TOTAL_CONTRIBUTIONS":
                return JsonResponseHandler.success("Contribution total loaded.",
                        contributionHandler.getTotalContributions(requireLogin(), request.getInt("wishId")));

            case "GET_MY_CONTRIBUTIONS":
                return JsonResponseHandler.success(
                        "Contributions loaded.",
                        contributionHandler.getMyContributions(requireLogin())
                );

            // Wishlist
            case "GET_MY_WISHLIST":
                return JsonResponseHandler.success(
                        "Wishlist loaded.",
                        wishlistHandler.getMyWishlist(requireLogin())
                );

            case "GET_FRIEND_WISHLIST":
                return JsonResponseHandler.success(
                        "Friend wishlist loaded.",
                        wishlistHandler.getFriendWishlist(
                                requireLogin(),
                                request.getInt("userId")
                        )
                );

            case "ADD_WISH":
                return wishlistHandler.addWish(
                        requireLogin(),
                        request
                );

            case "UPDATE_WISH":
                return wishlistHandler.updateWish(
                        requireLogin(),
                        request
                );

            case "DELETE_WISH":
                return wishlistHandler.deleteWish(
                        requireLogin(),
                        request.getInt("wishId")
                );

            // Gifts
            case "GIFT_THIS":
                return giftRevealHandler.giftThis(
                        requireLogin(),
                        request.getInt("wishId"),
                        request.getString("message"),
                        request.getString("videoPath")
                );

            case "GET_GIFT_REVEAL":
                return giftRevealHandler.getGiftReveal(
                        requireLogin(),
                        request.getInt("wishId")
                );

            default:
                return JsonResponseHandler.error(
                        "Unknown action: " + request.getAction()
                );
        }
    }

    // ---------- Auth helpers ----------
    private String register(Request request) {
        String fullName = request.getString("fullName");
        String email = request.getString("email");
        String password = request.getString("password");

        LocalDate birthdate = null;
        String birthdateStr = request.getOptionalString("birthdate");

        if (birthdateStr != null) {
            try {
                birthdate = LocalDate.parse(birthdateStr);
            } catch (DateTimeParseException e) {
                return JsonResponseHandler.error(
                        "Birthdate must be in yyyy-MM-dd format."
                );
            }
        }

        String response = authHandler.register(
                fullName,
                email,
                password,
                birthdate
        );

        rememberSessionIfSuccess(response);
        return response;
    }

    private String login(Request request) {
        String email = request.getString("email");
        String password = request.getString("password");

        String response = authHandler.login(email, password);
        rememberSessionIfSuccess(response);

        return response;
    }

    // Stores the authenticated user ID only after successful login/register
    private void rememberSessionIfSuccess(String authResponseJson) {
        try {
            JsonObject root = JsonParser.parseString(authResponseJson).getAsJsonObject();

            if (!root.get("success").getAsBoolean()) {
                return;
            }

            JsonObject data = root.getAsJsonObject("data");
            sessionUserId = data.get("userId").getAsInt();

        } catch (RuntimeException e) {
            System.out.println(
                    "Could not read userId from auth response: " + e.getMessage()
            );
        }
    }

    // Every action except REGISTER/LOGIN must be logged in
    private int requireLogin() {
        if (sessionUserId == null) {
            throw new IllegalArgumentException("Please log in first.");
        }

        return sessionUserId;
    }

    // ---------- Contribution helpers ----------
    private String addContribution(Request request) throws SQLException {
        int contributionId = contributionHandler.addContribution(
                requireLogin(),
                request.getInt("wishId"),
                new BigDecimal(request.getString("amount"))
        );

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("contributionId", contributionId);

        return JsonResponseHandler.success("Contribution added.", data);
    }

    private String updateContribution(Request request) throws SQLException {
        boolean updated = contributionHandler.updateContribution(
                requireLogin(),
                request.getInt("contributionId"),
                new BigDecimal(request.getString("amount"))
        );

        return updated
                ? JsonResponseHandler.success("Contribution updated.", null)
                : JsonResponseHandler.error("Contribution not found.");
    }

    private String deleteContribution(Request request) throws SQLException {
        boolean deleted = contributionHandler.deleteContribution(
                requireLogin(),
                request.getInt("contributionId")
        );

        return deleted
                ? JsonResponseHandler.success("Contribution deleted.", null)
                : JsonResponseHandler.error("Contribution not found.");
    }

    private String getContributionsByWish(Request request) throws SQLException {
        return JsonResponseHandler.success(
                "Contributions loaded.",
                contributionHandler.getContributionsByWish(
                        requireLogin(),
                        request.getInt("wishId")
                )
        );
    }
}