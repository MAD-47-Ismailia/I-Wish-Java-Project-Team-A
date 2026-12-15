package com.mycompany.iwish.client.wishlist;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;

/** Creates Wishlist dialogs using the same full-scene overlay as Settings. */
final class WishlistDialogSupport {

    private static final double EDGE_GUTTER = 32.0;
    private static final Map<Scene, ModalHost> HOSTS = new WeakHashMap<>();

    private WishlistDialogSupport() {
    }

    static ModalDialog createModal(Parent content, Window owner) {
        Scene scene = owner.getScene();
        if (scene == null) {
            throw new IllegalArgumentException("The modal owner must be attached to a Scene.");
        }

        ModalHost host = HOSTS.get(scene);
        if (host == null) {
            host = new ModalHost(scene);
            HOSTS.put(scene, host);
        }

        if (content instanceof Region) {
            Region dialog = (Region) content;
            dialog.setMaxWidth(Math.min(dialog.prefWidth(-1), Math.max(320.0, scene.getWidth() - EDGE_GUTTER * 2)));
            dialog.setMaxHeight(Math.min(dialog.prefHeight(-1), Math.max(280.0, scene.getHeight() - EDGE_GUTTER * 2)));
        }
        return new ModalDialog(host, content);
    }

    static void closeFor(javafx.scene.Node source) {
        if (source == null || source.getScene() == null) {
            return;
        }
        ModalHost host = HOSTS.get(source.getScene());
        if (host != null) {
            host.closeTop();
        }
    }

    static final class ModalDialog {
        private final ModalHost host;
        private final Parent content;
        private final Object nestedLoopKey = new Object();
        private boolean showing;

        private ModalDialog(ModalHost host, Parent content) {
            this.host = host;
            this.content = content;
        }

        void showAndWait() {
            host.show(this);
            showing = true;
            Platform.enterNestedEventLoop(nestedLoopKey);
            showing = false;
        }

        void close() {
            host.close(this);
        }
    }

    private static final class ModalHost {
        private final Scene scene;
        private final StackPane overlay = new StackPane();
        private final Deque<ModalDialog> dialogs = new ArrayDeque<>();
        private final Parent originalRoot;
        private final StackPane sceneRoot;
        private final boolean wrappedRoot;

        private ModalHost(Scene scene) {
            this.scene = scene;
            originalRoot = scene.getRoot();
            if (originalRoot instanceof StackPane) {
                sceneRoot = (StackPane) originalRoot;
                wrappedRoot = false;
            } else {
                sceneRoot = new StackPane(originalRoot);
                scene.setRoot(sceneRoot);
                wrappedRoot = true;
            }
            overlay.setAlignment(Pos.CENTER);
            overlay.setPickOnBounds(true);
            overlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            overlay.getStyleClass().add("iwish-modal-backdrop");
        }

        private void show(ModalDialog dialog) {
            ModalDialog previous = dialogs.peekLast();
            if (previous != null) {
                overlay.getChildren().remove(previous.content);
            } else {
                sceneRoot.getChildren().add(overlay);
            }
            dialogs.addLast(dialog);
            overlay.getChildren().setAll(dialog.content);
            WishlistAnimations.revealDialog(dialog.content);
        }

        private void closeTop() {
            ModalDialog dialog = dialogs.peekLast();
            if (dialog != null) {
                close(dialog);
            }
        }

        private void close(ModalDialog dialog) {
            if (dialogs.peekLast() != dialog) {
                return;
            }
            dialogs.removeLast();
            overlay.getChildren().clear();
            ModalDialog previous = dialogs.peekLast();
            try {
                if (previous == null) {
                    sceneRoot.getChildren().remove(overlay);
                    if (wrappedRoot && scene.getRoot() == sceneRoot) {
                        // A Scene root cannot be restored while it is still a child of the wrapper.
                        sceneRoot.getChildren().remove(originalRoot);
                        scene.setRoot(originalRoot);
                    }
                } else {
                    overlay.getChildren().add(previous.content);
                }
            } finally {
                if (previous == null) {
                    HOSTS.remove(scene);
                }
                if (dialog.showing) {
                    Platform.exitNestedEventLoop(dialog.nestedLoopKey, null);
                }
            }
        }
    }
}
