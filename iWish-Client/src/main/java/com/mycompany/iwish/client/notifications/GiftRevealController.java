package com.mycompany.iwish.client.notifications;

import com.mycompany.iwish.client.App;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

/**
 * Gift reveal screen. Reusable from any screen:
 *
 *     GiftRevealController.open(wishId, "friends/Friends");
 *
 * The second argument is the screen to return to when the user closes it.
 */
public class GiftRevealController {

    private static final String DEFAULT_RETURN_ROUTE = "/com/mycompany/iwish/client/notifications/Notifications.fxml";

    // Set by open() before the screen loads (replaces a separate NavigationContext class)
    private static int pendingWishId;
    private static String pendingReturnRoute;

    @FXML private StackPane imagePanel;
    @FXML private ImageView giftImage;
    @FXML private Label giftTitleLabel;
    @FXML private Label avatarOneLabel;
    @FXML private Label avatarTwoLabel;
    @FXML private Label fromLabel;
    @FXML private Label noteTitleLabel;
    @FXML private Label noteTextLabel;
    @FXML private Label currentTimeLabel;
    @FXML private Label durationLabel;
    @FXML private Region progressFill;

    private int wishId;

    /** Opens the gift reveal for the given wish and remembers where to come back to. */
    public static void open(int wishId, String returnRoute) {
        pendingWishId = wishId;
        pendingReturnRoute = returnRoute;
        try {
            App.setRootResource("/com/mycompany/iwish/client/notifications/GiftReveal.fxml");
        } catch (Exception e) {
            System.out.println("Gift reveal screen could not be opened: " + e.getMessage());
        }
    }

    @FXML
    private void initialize() {
        // Round the corners of the picture panel
        Rectangle clip = new Rectangle();
        clip.setArcWidth(48);
        clip.setArcHeight(48);
        clip.widthProperty().bind(imagePanel.widthProperty());
        clip.heightProperty().bind(imagePanel.heightProperty());
        imagePanel.setClip(clip);

        wishId = pendingWishId;

        loadDummyData();
    }

    private void loadDummyData() {
        // TODO (next week): ask the server for this wish's gift details using wishId.
        // The video and the note are sent from another screen; this screen only shows them.
        giftTitleLabel.setText("Instax Mini 12 Camera");
        avatarOneLabel.setText("SC");
        avatarTwoLabel.setText("AW");
        fromLabel.setText("With love from Sophie & Ava");
        noteTitleLabel.setText("A note from Sophie & Ava");
        noteTextLabel.setText("For all the moments you're going to capture. We love you!");
        currentTimeLabel.setText("0:00");
        durationLabel.setText("0:32");
        // TODO: giftImage.setImage(new Image(...)) once the gift picture comes from the server
    }

    @FXML
    private void onPlay() {
        // TODO: play the message video here (needs the javafx.media module). Placeholder for now.
        System.out.println("Play message for wish " + wishId);
    }

    @FXML
    private void onClose() {
        goBack();
    }

    @FXML
    private void onBack() {
        goBack();
    }

    private void goBack() {
        String target = (pendingReturnRoute != null) ? pendingReturnRoute : DEFAULT_RETURN_ROUTE;
        try {
            App.setRootResource(target);
        } catch (Exception e) {
            System.out.println("Screen not ready yet: " + target);
        }
    }
}
