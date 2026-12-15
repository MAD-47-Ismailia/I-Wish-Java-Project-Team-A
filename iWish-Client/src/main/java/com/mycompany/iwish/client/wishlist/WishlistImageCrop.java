package com.mycompany.iwish.client.wishlist;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Applies a centered cover crop to wishlist card images. */
final class WishlistImageCrop {

    private WishlistImageCrop() {
    }

    static void apply(ImageView view, Image image, double targetWidth, double targetHeight) {
        view.setPreserveRatio(true);

        if (image == null || image.isError() || image.getWidth() <= 0 || image.getHeight() <= 0
                || targetWidth <= 0 || targetHeight <= 0) {
            view.setViewport(null);
            return;
        }

        double targetAspect = targetWidth / targetHeight;
        double imageAspect = image.getWidth() / image.getHeight();
        double cropWidth = image.getWidth();
        double cropHeight = image.getHeight();
        double x = 0;
        double y = 0;

        if (imageAspect > targetAspect) {
            cropWidth = image.getHeight() * targetAspect;
            x = (image.getWidth() - cropWidth) / 2.0;
        } else if (imageAspect < targetAspect) {
            cropHeight = image.getWidth() / targetAspect;
            y = (image.getHeight() - cropHeight) / 2.0;
        }
        view.setViewport(new Rectangle2D(x, y, cropWidth, cropHeight));
    }
}
