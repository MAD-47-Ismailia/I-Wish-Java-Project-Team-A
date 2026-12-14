package com.mycompany.iwish.client.wishlist;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;

/** Small, restrained transitions used only by the Wishlist screens. */
final class WishlistAnimations {

    private static final Duration ENTRANCE_DURATION = Duration.millis(220);
    private static final double HOVER_SCALE = 1.012;

    private WishlistAnimations() {
    }

    static void reveal(Node node, int index) {
        if (node == null) {
            return;
        }

        int delay = Math.min(Math.max(index, 0) * 35, 210);
        node.setOpacity(0);
        node.setTranslateY(8);

        FadeTransition fade = new FadeTransition(ENTRANCE_DURATION, node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setDelay(Duration.millis(delay));

        TranslateTransition slide = new TranslateTransition(ENTRANCE_DURATION, node);
        slide.setFromY(8);
        slide.setToY(0);
        slide.setDelay(Duration.millis(delay));

        new ParallelTransition(fade, slide).play();
    }

    static void addSubtleHover(Node node) {
        if (node == null) {
            return;
        }
        ScaleTransition enter = new ScaleTransition(Duration.millis(120), node);
        enter.setToX(HOVER_SCALE);
        enter.setToY(HOVER_SCALE);

        ScaleTransition exit = new ScaleTransition(Duration.millis(120), node);
        exit.setToX(1);
        exit.setToY(1);

        node.addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            exit.stop();
            enter.playFromStart();
        });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            enter.stop();
            exit.playFromStart();
        });
    }

    static void revealDialog(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setScaleX(0.985);
        node.setScaleY(0.985);

        FadeTransition fade = new FadeTransition(Duration.millis(180), node);
        fade.setFromValue(0);
        fade.setToValue(1);

        ScaleTransition scale = new ScaleTransition(Duration.millis(180), node);
        scale.setFromX(0.985);
        scale.setFromY(0.985);
        scale.setToX(1);
        scale.setToY(1);

        new ParallelTransition(fade, scale).play();
    }
}
