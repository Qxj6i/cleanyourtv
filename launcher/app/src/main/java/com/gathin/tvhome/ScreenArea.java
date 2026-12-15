package com.gathin.tvhome;

import android.content.SharedPreferences;
import android.view.View;

/**
 * Launcher-only screen framing. This scales the Home window's content without changing Android's
 * display mode, other apps, video playback or vendor picture settings.
 */
final class ScreenArea {
    static final String SIZE_KEY = "screen_area_size_percent";
    static final String OFFSET_X_KEY = "screen_area_offset_x_percent";

    static final int MIN_SIZE_PERCENT = 50;
    static final int MAX_SIZE_PERCENT = 100;
    static final int DEFAULT_SIZE_PERCENT = 100;
    static final int MIN_OFFSET_PERCENT = -100;
    static final int MAX_OFFSET_PERCENT = 100;
    static final int DEFAULT_OFFSET_PERCENT = 0;

    private ScreenArea() {
    }

    static int sizePercent(SharedPreferences preferences) {
        return clampSizePercent(preferences.getInt(SIZE_KEY, DEFAULT_SIZE_PERCENT));
    }

    static int offsetPercent(SharedPreferences preferences) {
        return clampOffsetPercent(preferences.getInt(OFFSET_X_KEY, DEFAULT_OFFSET_PERCENT));
    }

    static int clampSizePercent(int percent) {
        return Math.max(MIN_SIZE_PERCENT, Math.min(MAX_SIZE_PERCENT, percent));
    }

    static int clampOffsetPercent(int percent) {
        return Math.max(MIN_OFFSET_PERCENT, Math.min(MAX_OFFSET_PERCENT, percent));
    }

    static float scaleForPercent(int percent) {
        return clampSizePercent(percent) / 100f;
    }

    /**
     * Offset is a percentage of the free horizontal margin created by scaling. At either extreme,
     * one edge of the scaled Home frame reaches the panel edge without moving content off-screen.
     */
    static float horizontalOffsetPx(int widthPx, int sizePercent, int offsetPercent) {
        float scale = scaleForPercent(sizePercent);
        float freeMargin = Math.max(0, widthPx) * (1f - scale) / 2f;
        return freeMargin * clampOffsetPercent(offsetPercent) / 100f;
    }

    static void apply(View homeRoot, SharedPreferences preferences) {
        if (homeRoot == null || preferences == null) return;
        final int size = sizePercent(preferences);
        final int offset = offsetPercent(preferences);
        homeRoot.post(() -> {
            int width = homeRoot.getWidth();
            int height = homeRoot.getHeight();
            if (width <= 0 || height <= 0) return;
            float scale = scaleForPercent(size);
            homeRoot.setPivotX(width / 2f);
            homeRoot.setPivotY(height / 2f);
            homeRoot.setScaleX(scale);
            homeRoot.setScaleY(scale);
            homeRoot.setTranslationX(horizontalOffsetPx(width, size, offset));
            homeRoot.setTranslationY(0f);
        });
    }
}
