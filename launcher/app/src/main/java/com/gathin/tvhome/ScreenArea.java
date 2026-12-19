package com.gathin.tvhome;

import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.View;

/**
 * Launcher-only screen framing. This scales the Home window's content without changing Android's
 * display mode, other apps, video playback or vendor picture settings.
 */
final class ScreenArea {
    static final String SIZE_KEY = "screen_area_size_percent";
    static final String OFFSET_X_KEY = "screen_area_offset_x_percent";
    static final String OFFSET_Y_KEY = "screen_area_offset_y_percent";
    private static final String PENDING_KEY = "screen_area_pending_confirmation";
    private static final String PREVIOUS_SIZE_KEY = "screen_area_previous_size_percent";
    private static final String PREVIOUS_OFFSET_KEY = "screen_area_previous_offset_x_percent";
    private static final String PREVIOUS_OFFSET_Y_KEY = "screen_area_previous_offset_y_percent";
    private static final String PENDING_AT_KEY = "screen_area_pending_at_elapsed_ms";

    static final int MIN_SIZE_PERCENT = 49;
    static final int MAX_SIZE_PERCENT = 100;
    static final int DEFAULT_SIZE_PERCENT = 100;
    static final int MIN_OFFSET_PERCENT = -100;
    static final int MAX_OFFSET_PERCENT = 100;
    static final int DEFAULT_OFFSET_PERCENT = 0;
    static final int MIN_VERTICAL_OFFSET_PERCENT = -100;
    static final int MAX_VERTICAL_OFFSET_PERCENT = 100;
    static final int DEFAULT_VERTICAL_OFFSET_PERCENT = 0;
    static final long CONFIRM_TIMEOUT_MS = 20_000L;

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

    static int verticalOffsetPercent(SharedPreferences preferences) {
        return clampVerticalOffsetPercent(preferences.getInt(OFFSET_Y_KEY, DEFAULT_VERTICAL_OFFSET_PERCENT));
    }

    static int clampVerticalOffsetPercent(int percent) {
        return Math.max(MIN_VERTICAL_OFFSET_PERCENT, Math.min(MAX_VERTICAL_OFFSET_PERCENT, percent));
    }

    static float verticalOffsetPx(int heightPx, int sizePercent, int offsetPercent) {
        float scale = scaleForPercent(sizePercent);
        float freeMargin = Math.max(0, heightPx) * (1f - scale) / 2f;
        return freeMargin * clampVerticalOffsetPercent(offsetPercent) / 100f;
    }

    /** Approximate diagonal of the launcher frame on a 55-inch 16:9 panel. */
    static float diagonalInches(int percent) {
        return 55f * clampSizePercent(percent) / 100f;
    }

    /** Converts a requested diagonal to the nearest supported whole-percent scale. */
    static int percentForInches(int inches) {
        return clampSizePercent(Math.round(inches * 100f / 55f));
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

    static void stage(SharedPreferences preferences, int sizePercent, int offsetPercent) {
        stage(preferences, sizePercent, offsetPercent, verticalOffsetPercent(preferences));
    }

    static void stage(SharedPreferences preferences, int sizePercent, int offsetPercent, int verticalOffsetPercent) {
        int previousSize = sizePercent(preferences);
        int previousOffset = offsetPercent(preferences);
        int previousVerticalOffset = verticalOffsetPercent(preferences);
        preferences.edit()
                .putInt(PREVIOUS_SIZE_KEY, previousSize)
                .putInt(PREVIOUS_OFFSET_KEY, previousOffset)
                .putInt(SIZE_KEY, clampSizePercent(sizePercent))
                .putInt(OFFSET_X_KEY, clampOffsetPercent(offsetPercent))
                .putInt(PREVIOUS_OFFSET_Y_KEY, previousVerticalOffset)
                .putInt(OFFSET_Y_KEY, clampVerticalOffsetPercent(verticalOffsetPercent))
                .putLong(PENDING_AT_KEY, SystemClock.elapsedRealtime())
                .putBoolean(PENDING_KEY, true)
                .apply();
    }

    static boolean isPending(SharedPreferences preferences) {
        return preferences.getBoolean(PENDING_KEY, false);
    }

    static long remainingConfirmationMs(SharedPreferences preferences) {
        return remainingConfirmationMs(
                preferences.getLong(PENDING_AT_KEY, 0L), SystemClock.elapsedRealtime());
    }

    static long remainingConfirmationMs(long pendingAtMs, long nowMs) {
        long elapsed = nowMs - pendingAtMs;
        if (elapsed < 0L || elapsed >= CONFIRM_TIMEOUT_MS) return 0L;
        return CONFIRM_TIMEOUT_MS - elapsed;
    }

    static void confirm(SharedPreferences preferences) {
        preferences.edit()
                .remove(PENDING_KEY)
                .remove(PREVIOUS_SIZE_KEY)
                .remove(PREVIOUS_OFFSET_KEY)
                .remove(PREVIOUS_OFFSET_Y_KEY)
                .remove(PENDING_AT_KEY)
                .apply();
    }

    static void revert(SharedPreferences preferences) {
        if (!isPending(preferences)) return;
        int previousSize = clampSizePercent(preferences.getInt(PREVIOUS_SIZE_KEY, DEFAULT_SIZE_PERCENT));
        int previousOffset = clampOffsetPercent(preferences.getInt(PREVIOUS_OFFSET_KEY, DEFAULT_OFFSET_PERCENT));
        int previousVerticalOffset = clampVerticalOffsetPercent(preferences.getInt(PREVIOUS_OFFSET_Y_KEY, DEFAULT_VERTICAL_OFFSET_PERCENT));
        preferences.edit()
                .putInt(SIZE_KEY, previousSize)
                .putInt(OFFSET_X_KEY, previousOffset)
                .putInt(OFFSET_Y_KEY, previousVerticalOffset)
                .remove(PENDING_KEY)
                .remove(PREVIOUS_SIZE_KEY)
                .remove(PREVIOUS_OFFSET_KEY)
                .remove(PREVIOUS_OFFSET_Y_KEY)
                .remove(PENDING_AT_KEY)
                .apply();
    }

    static void recoverIfExpired(SharedPreferences preferences) {
        if (isPending(preferences) && remainingConfirmationMs(preferences) == 0L) {
            revert(preferences);
        }
    }

    static void apply(View homeRoot, SharedPreferences preferences) {
        if (homeRoot == null || preferences == null) return;
        final int size = sizePercent(preferences);
        final int offset = offsetPercent(preferences);
        final int verticalOffset = verticalOffsetPercent(preferences);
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
            homeRoot.setTranslationY(verticalOffsetPx(height, size, verticalOffset));
        });
    }
}
