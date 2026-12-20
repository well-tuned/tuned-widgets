package com.tarek.tunedwidgets;

/** Align the sampled wallpaper crop to the digit ImageView's fitCenter content. */
final class ClockGlassBounds {
    private ClockGlassBounds() {}

    static int[] fitCenter(int[] bounds, int imageWidth, int imageHeight) {
        if (bounds == null || bounds.length != 4 || imageWidth <= 0 || imageHeight <= 0) return null;
        int width = bounds[2] - bounds[0], height = bounds[3] - bounds[1];
        if (width <= 0 || height <= 0) return null;
        float scale = Math.min(width / (float) imageWidth, height / (float) imageHeight);
        int w = Math.max(1, Math.min(width, Math.round(imageWidth * scale)));
        int h = Math.max(1, Math.min(height, Math.round(imageHeight * scale)));
        int x = bounds[0] + (width - w) / 2, y = bounds[1] + (height - h) / 2;
        return new int[]{x, y, x + w, y + h};
    }
}
