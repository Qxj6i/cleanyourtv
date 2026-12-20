package com.gathin.tvhome;

import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.View;

/** Window-wide launcher framing. Never changes the TV's Android display mode or other apps. */
final class ScreenArea {
    static final String SIZE_KEY = "screen_area_size_percent"; // legacy compatibility
    static final String SIZE_INCHES_KEY = "screen_area_size_inches";
    static final String OFFSET_X_KEY = "screen_area_offset_x_percent";
    static final String OFFSET_Y_KEY = "screen_area_offset_y_percent";
    static final String TILT_KEY = "screen_area_tilt_degrees";
    private static final String PENDING_KEY = "screen_area_pending_confirmation";
    private static final String PREVIOUS_SIZE_KEY = "screen_area_previous_size_percent";
    private static final String PREVIOUS_SIZE_INCHES_KEY = "screen_area_previous_size_inches";
    private static final String PREVIOUS_OFFSET_KEY = "screen_area_previous_offset_x_percent";
    private static final String PREVIOUS_OFFSET_Y_KEY = "screen_area_previous_offset_y_percent";
    private static final String PREVIOUS_TILT_KEY = "screen_area_previous_tilt_degrees";
    private static final String PENDING_AT_KEY = "screen_area_pending_at_elapsed_ms";

    static final int MIN_SIZE_PERCENT = 49;
    static final int MAX_SIZE_PERCENT = 100;
    static final int DEFAULT_SIZE_PERCENT = 100;
    static final float PANEL_DIAGONAL_INCHES = 55f;
    static final float MIN_SIZE_INCHES = 27f;
    static final float MAX_SIZE_INCHES = 55f;
    static final float DEFAULT_SIZE_INCHES = 55f;
    static final int MIN_OFFSET_PERCENT = -100;
    static final int MAX_OFFSET_PERCENT = 100;
    static final int DEFAULT_OFFSET_PERCENT = 0;
    static final int MIN_VERTICAL_OFFSET_PERCENT = -100;
    static final int MAX_VERTICAL_OFFSET_PERCENT = 100;
    static final int DEFAULT_VERTICAL_OFFSET_PERCENT = 0;
    static final float MIN_TILT_DEGREES = -25f;
    static final float MAX_TILT_DEGREES = 25f;
    static final float DEFAULT_TILT_DEGREES = 0f;
    static final long CONFIRM_TIMEOUT_MS = 20_000L;

    private ScreenArea() { }

    static float clampInches(float inches) {
        if (Float.isNaN(inches) || Float.isInfinite(inches)) return DEFAULT_SIZE_INCHES;
        return Math.max(MIN_SIZE_INCHES, Math.min(MAX_SIZE_INCHES, inches));
    }

    static float sizeInches(SharedPreferences preferences) {
        if (preferences.contains(SIZE_INCHES_KEY)) return clampInches(preferences.getFloat(SIZE_INCHES_KEY, DEFAULT_SIZE_INCHES));
        return inchesForLegacyPercent(preferences.getInt(SIZE_KEY, DEFAULT_SIZE_PERCENT));
    }

    static float inchesForLegacyPercent(int percent) {
        int legacyPercent = clampSizePercent(percent);
        // Preserve exact preset diagonals when migrating their former rounded percentage values.
        int[] presets = {27, 32, 40, 43, 55};
        for (int preset : presets) if (percentForInches(preset) == legacyPercent) return preset;
        return clampInches(PANEL_DIAGONAL_INCHES * legacyPercent / 100f);
    }

    static int sizePercent(SharedPreferences preferences) {
        return clampSizePercent(Math.round(sizeInches(preferences) * 100f / PANEL_DIAGONAL_INCHES));
    }

    static int offsetPercent(SharedPreferences preferences) {
        return clampOffsetPercent(preferences.getInt(OFFSET_X_KEY, DEFAULT_OFFSET_PERCENT));
    }

    static int verticalOffsetPercent(SharedPreferences preferences) {
        return clampVerticalOffsetPercent(preferences.getInt(OFFSET_Y_KEY, DEFAULT_VERTICAL_OFFSET_PERCENT));
    }

    static float tiltDegrees(SharedPreferences preferences) {
        return clampTilt(preferences.getFloat(TILT_KEY, DEFAULT_TILT_DEGREES));
    }

    static int clampSizePercent(int percent) { return Math.max(MIN_SIZE_PERCENT, Math.min(MAX_SIZE_PERCENT, percent)); }
    static int clampOffsetPercent(int percent) { return Math.max(MIN_OFFSET_PERCENT, Math.min(MAX_OFFSET_PERCENT, percent)); }
    static int clampVerticalOffsetPercent(int percent) { return Math.max(MIN_VERTICAL_OFFSET_PERCENT, Math.min(MAX_VERTICAL_OFFSET_PERCENT, percent)); }
    static float clampTilt(float degrees) {
        if (Float.isNaN(degrees) || Float.isInfinite(degrees)) return DEFAULT_TILT_DEGREES;
        return Math.max(MIN_TILT_DEGREES, Math.min(MAX_TILT_DEGREES, degrees));
    }

    static float scaleForInches(float inches) { return clampInches(inches) / PANEL_DIAGONAL_INCHES; }
    static float scaleForPercent(int percent) { return clampSizePercent(percent) / 100f; }
    static float diagonalInches(int percent) { return PANEL_DIAGONAL_INCHES * scaleForPercent(percent); }
    static int percentForInches(int inches) { return clampSizePercent(Math.round(inches * 100f / PANEL_DIAGONAL_INCHES)); }

    static float horizontalOffsetPx(int widthPx, float scale, int offsetPercent) {
        float freeMargin = Math.max(0, widthPx) * (1f - Math.max(0f, Math.min(1f, scale))) / 2f;
        return freeMargin * clampOffsetPercent(offsetPercent) / 100f;
    }
    static float horizontalOffsetPx(int widthPx, int sizePercent, int offsetPercent) {
        return horizontalOffsetPx(widthPx, scaleForPercent(sizePercent), offsetPercent);
    }
    static float verticalOffsetPx(int heightPx, float scale, int offsetPercent) {
        float freeMargin = Math.max(0, heightPx) * (1f - Math.max(0f, Math.min(1f, scale))) / 2f;
        return freeMargin * clampVerticalOffsetPercent(offsetPercent) / 100f;
    }
    static float verticalOffsetPx(int heightPx, int sizePercent, int offsetPercent) {
        return verticalOffsetPx(heightPx, scaleForPercent(sizePercent), offsetPercent);
    }

    static void stage(SharedPreferences p, int sizePercent, int x, int y) {
        stage(p, PANEL_DIAGONAL_INCHES * clampSizePercent(sizePercent) / 100f, x, y, tiltDegrees(p));
    }
    static void stage(SharedPreferences p, float inches, int x, int y, float tilt) {
        float oldInches = sizeInches(p);
        int oldPercent = sizePercent(p);
        int oldX = offsetPercent(p);
        int oldY = verticalOffsetPercent(p);
        float oldTilt = tiltDegrees(p);
        float nextInches = clampInches(inches);
        p.edit()
                .putInt(PREVIOUS_SIZE_KEY, oldPercent)
                .putFloat(PREVIOUS_SIZE_INCHES_KEY, oldInches)
                .putInt(PREVIOUS_OFFSET_KEY, oldX)
                .putInt(PREVIOUS_OFFSET_Y_KEY, oldY)
                .putFloat(PREVIOUS_TILT_KEY, oldTilt)
                .putFloat(SIZE_INCHES_KEY, nextInches)
                .putInt(SIZE_KEY, Math.round(nextInches * 100f / PANEL_DIAGONAL_INCHES))
                .putInt(OFFSET_X_KEY, clampOffsetPercent(x))
                .putInt(OFFSET_Y_KEY, clampVerticalOffsetPercent(y))
                .putFloat(TILT_KEY, clampTilt(tilt))
                .putLong(PENDING_AT_KEY, SystemClock.elapsedRealtime())
                .putBoolean(PENDING_KEY, true).apply();
    }

    static boolean isPending(SharedPreferences p) { return p.getBoolean(PENDING_KEY, false); }
    static long remainingConfirmationMs(SharedPreferences p) {
        return remainingConfirmationMs(p.getLong(PENDING_AT_KEY, 0L), SystemClock.elapsedRealtime());
    }
    static long remainingConfirmationMs(long at, long now) {
        long elapsed = now - at;
        return elapsed < 0L || elapsed >= CONFIRM_TIMEOUT_MS ? 0L : CONFIRM_TIMEOUT_MS - elapsed;
    }
    static void confirm(SharedPreferences p) {
        p.edit().remove(PENDING_KEY).remove(PREVIOUS_SIZE_KEY).remove(PREVIOUS_SIZE_INCHES_KEY)
                .remove(PREVIOUS_OFFSET_KEY).remove(PREVIOUS_OFFSET_Y_KEY).remove(PREVIOUS_TILT_KEY)
                .remove(PENDING_AT_KEY).apply();
    }
    static void revert(SharedPreferences p) {
        if (!isPending(p)) return;
        float oldInches = clampInches(p.getFloat(PREVIOUS_SIZE_INCHES_KEY,
                PANEL_DIAGONAL_INCHES * clampSizePercent(p.getInt(PREVIOUS_SIZE_KEY, DEFAULT_SIZE_PERCENT)) / 100f));
        int oldX = clampOffsetPercent(p.getInt(PREVIOUS_OFFSET_KEY, DEFAULT_OFFSET_PERCENT));
        int oldY = clampVerticalOffsetPercent(p.getInt(PREVIOUS_OFFSET_Y_KEY, DEFAULT_VERTICAL_OFFSET_PERCENT));
        float oldTilt = clampTilt(p.getFloat(PREVIOUS_TILT_KEY, DEFAULT_TILT_DEGREES));
        p.edit().putFloat(SIZE_INCHES_KEY, oldInches)
                .putInt(SIZE_KEY, Math.round(oldInches * 100f / PANEL_DIAGONAL_INCHES))
                .putInt(OFFSET_X_KEY, oldX).putInt(OFFSET_Y_KEY, oldY).putFloat(TILT_KEY, oldTilt)
                .remove(PENDING_KEY).remove(PREVIOUS_SIZE_KEY).remove(PREVIOUS_SIZE_INCHES_KEY)
                .remove(PREVIOUS_OFFSET_KEY).remove(PREVIOUS_OFFSET_Y_KEY).remove(PREVIOUS_TILT_KEY)
                .remove(PENDING_AT_KEY).apply();
    }
    static void recoverIfExpired(SharedPreferences p) {
        if (isPending(p) && remainingConfirmationMs(p) == 0L) revert(p);
    }

    /** Applies the same transform to the shared Activity decor window, not only Home's content root. */
    static void apply(View decor, SharedPreferences p) {
        if (decor == null || p == null) return;
        final float scale = scaleForInches(sizeInches(p));
        final int x = offsetPercent(p), y = verticalOffsetPercent(p);
        final float tilt = tiltDegrees(p);
        decor.post(() -> {
            int width = decor.getWidth(), height = decor.getHeight();
            if (width <= 0 || height <= 0) return;
            decor.setPivotX(width / 2f);
            decor.setPivotY(height / 2f);
            decor.setScaleX(scale);
            decor.setScaleY(scale);
            decor.setTranslationX(horizontalOffsetPx(width, scale, x));
            decor.setTranslationY(verticalOffsetPx(height, scale, y));
            decor.setRotationY(tilt);
            // Android camera distance is expressed in px; 4x the larger window dimension gives a restrained perspective.
            decor.setCameraDistance(Math.max(width, height) * 4f);
        });
    }
}
