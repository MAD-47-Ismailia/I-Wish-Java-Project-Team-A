/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.auth;

/**
 *
 * @author ghadaabdelrahman
 */

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.binding.DoubleBinding;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

public class AuthController {

    private static final Interpolator SMOOTH_EASE = Interpolator.SPLINE(0.22, 1.0, 0.36, 1.0);
    private static final Duration SLIDE_DURATION = Duration.millis(560);

    @FXML private StackPane stageContainer;
    @FXML private GridPane cardsGrid;
    @FXML private VBox brandPanel;

    @FXML private VBox loginCard;
    @FXML private LoginController loginCardController;

    @FXML private VBox signUpCard;
    @FXML private SignUpController signUpCardController;

    @FXML private Circle outlineCircle;
    @FXML private Circle giftCircle;
    @FXML private SVGPath giftIcon;
    @FXML private Label heartLabel;

    private boolean showingSignUp = false;
    private boolean isAnimating = false;

    @FXML
    private void initialize() {
        // Bind the Brand Panel width to exactly one half-column of the GridPane.
        DoubleBinding columnWidth = stageContainer.widthProperty()
                .subtract(cardsGrid.getHgap())
                .divide(2.0);
        brandPanel.prefWidthProperty().bind(columnWidth);
        brandPanel.maxWidthProperty().bind(columnWidth);
        brandPanel.minWidthProperty().bind(columnWidth);

        // Subtle elevation shadow so the sliding panel feels layered above the cards.
        brandPanel.setEffect(new DropShadow(24, 0, 8, Color.rgb(65, 45, 70, 0.08)));

        // Keep the Brand Panel snapped to the right column when resizing while on Sign Up.
        stageContainer.widthProperty().addListener((obs, oldW, newW) -> {
            if (!isAnimating && showingSignUp) {
                brandPanel.setTranslateX(getRightColumnX());
            }
        });

        loginCardController.setOnGoToSignUp(() -> switchTo(true, true));
        signUpCardController.setOnGoToLogin(() -> switchTo(false, true));

        // Initial state: Sign In active on the right, Brand Panel on the left.
        applyInstantState(false);
    }

    public void showLogin(boolean animate) {
        switchTo(false, animate);
    }

    public void showSignUp(boolean animate) {
        switchTo(true, animate);
    }

    private void switchTo(boolean toSignUp, boolean animate) {
        if (showingSignUp == toSignUp || isAnimating) {
            return;
        }
        if (!animate || stageContainer.getWidth() <= 0) {
            applyInstantState(toSignUp);
            return;
        }

        isAnimating = true;
        showingSignUp = toSignUp;

        VBox outgoingCard = toSignUp ? loginCard : signUpCard;
        VBox incomingCard = toSignUp ? signUpCard : loginCard;

        // Prevent Tab/Enter or double-clicks on the outgoing card while sliding.
        outgoingCard.setDisable(true);
        outgoingCard.setMouseTransparent(true);
        loginCardController.setDefaultButtonActive(!toSignUp);
        signUpCardController.setDefaultButtonActive(toSignUp);

        incomingCard.setVisible(true);
        incomingCard.setDisable(false);
        incomingCard.setMouseTransparent(false);
        incomingCard.setOpacity(0.0);

        // Direction offsets: cards nudge slightly behind/from the sliding Brand Panel.
        double outgoingShift = toSignUp ? -24.0 : 24.0;
        double incomingStart = toSignUp ? -28.0 : 28.0;
        incomingCard.setTranslateX(incomingStart);

        // 1. Slide the Brand Panel across to the opposite side.
        TranslateTransition slidePanel = new TranslateTransition(SLIDE_DURATION, brandPanel);
        slidePanel.setToX(toSignUp ? getRightColumnX() : 0.0);
        slidePanel.setInterpolator(SMOOTH_EASE);

        // 2. Fade out the old card quickly as the Brand Panel moves toward it.
        FadeTransition fadeOut = new FadeTransition(Duration.millis(210), outgoingCard);
        fadeOut.setToValue(0.0);
        fadeOut.setInterpolator(Interpolator.EASE_IN);

        TranslateTransition shiftOut = new TranslateTransition(Duration.millis(210), outgoingCard);
        shiftOut.setToX(outgoingShift);
        shiftOut.setInterpolator(Interpolator.EASE_IN);

        // 3. Reveal the new card slightly after the Brand Panel clears its side.
        FadeTransition fadeIn = new FadeTransition(Duration.millis(330), incomingCard);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        fadeIn.setDelay(Duration.millis(190));
        fadeIn.setInterpolator(SMOOTH_EASE);

        TranslateTransition shiftIn = new TranslateTransition(Duration.millis(360), incomingCard);
        shiftIn.setFromX(incomingStart);
        shiftIn.setToX(0.0);
        shiftIn.setDelay(Duration.millis(180));
        shiftIn.setInterpolator(SMOOTH_EASE);

        ParallelTransition fullAnimation = new ParallelTransition(
                slidePanel,
                fadeOut, shiftOut,
                fadeIn, shiftIn,
                buildIllustrationParallax(toSignUp)
        );

        fullAnimation.setOnFinished(e -> {
            outgoingCard.setVisible(false);
            outgoingCard.setTranslateX(0.0);
            if (toSignUp) {
                loginCardController.clearError();
            } else {
                signUpCardController.clearError();
            }
            isAnimating = false;
        });

        fullAnimation.play();
    }

    /** Subtle parallax + bounce on the gift illustration while the Brand Panel glides. */
    private ParallelTransition buildIllustrationParallax(boolean toSignUp) {
        double dir = toSignUp ? 1.0 : -1.0;

        SequentialTransition giftBounce = bounceNode(giftCircle, 10 * dir, 0);
        SequentialTransition iconBounce = bounceNode(giftIcon, 14 * dir, 0);
        SequentialTransition ringParallax = bounceNode(outlineCircle, -12 * dir, 0);

        SequentialTransition heartHop = bounceNode(heartLabel, 16 * dir, -9);
        RotateTransition heartTilt = new RotateTransition(Duration.millis(260), heartLabel);
        heartTilt.setByAngle(16 * dir);
        heartTilt.setAutoReverse(true);
        heartTilt.setCycleCount(2);

        ScaleTransition giftPulse = new ScaleTransition(Duration.millis(260), giftCircle);
        giftPulse.setToX(1.05);
        giftPulse.setToY(1.05);
        giftPulse.setAutoReverse(true);
        giftPulse.setCycleCount(2);

        return new ParallelTransition(giftBounce, iconBounce, ringParallax, heartHop, heartTilt, giftPulse);
    }

    private SequentialTransition bounceNode(Node node, double peakX, double peakY) {
        TranslateTransition out = new TranslateTransition(Duration.millis(260), node);
        out.setToX(peakX);
        out.setToY(peakY);
        out.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition back = new TranslateTransition(Duration.millis(300), node);
        back.setToX(0.0);
        back.setToY(0.0);
        back.setInterpolator(SMOOTH_EASE);

        return new SequentialTransition(out, back);
    }

    private void applyInstantState(boolean toSignUp) {
        showingSignUp = toSignUp;

        loginCard.setVisible(!toSignUp);
        loginCard.setDisable(toSignUp);
        loginCard.setMouseTransparent(toSignUp);
        loginCard.setOpacity(toSignUp ? 0.0 : 1.0);
        loginCard.setTranslateX(0.0);

        signUpCard.setVisible(toSignUp);
        signUpCard.setDisable(!toSignUp);
        signUpCard.setMouseTransparent(!toSignUp);
        signUpCard.setOpacity(toSignUp ? 1.0 : 0.0);
        signUpCard.setTranslateX(0.0);

        loginCardController.setDefaultButtonActive(!toSignUp);
        signUpCardController.setDefaultButtonActive(toSignUp);

        brandPanel.setTranslateX(toSignUp ? getRightColumnX() : 0.0);
    }

    private double getRightColumnX() {
        double w = stageContainer.getWidth();
        if (w <= 0) {
            return 0.0;
        }
        return (w + cardsGrid.getHgap()) / 2.0;
    }
}