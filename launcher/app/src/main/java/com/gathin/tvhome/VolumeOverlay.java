package com.gathin.tvhome;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * HAIER ONE's in-launcher volume HUD. It consumes volume keys only while Home owns the window;
 * other apps and Android's own volume UI are left untouched.
 */
final class VolumeOverlay {
    private static final long HIDE_DELAY_MS = 1_150L;
    private static final int FADE_MS = 120;

    private final AudioManager audio;
    private final FrameLayout panel;
    private final TextView percent;
    private final View fill;
    private final int trackWidthPx;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hide = this::hide;
    private boolean closed;

    VolumeOverlay(Context context, FrameLayout root) {
        audio = context.getSystemService(AudioManager.class);
        float density = context.getResources().getDisplayMetrics().density;
        trackWidthPx = Math.round(270 * density);

        panel = new FrameLayout(context);
        panel.setFocusable(false);
        panel.setClickable(false);
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel.setAlpha(0f);
        panel.setVisibility(View.GONE);
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(0xE61C1C1E);
        surface.setCornerRadius(22f * density);
        surface.setStroke(Math.max(1, Math.round(density)), 0x30FFFFFF);
        panel.setBackground(surface);
        panel.setElevation(18f * density);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        content.setPadding(Math.round(20 * density), Math.round(14 * density),
                Math.round(20 * density), Math.round(16 * density));
        panel.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        heading.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.ic_sound);
        icon.setColorFilter(0xFFF5F5F7);
        heading.addView(icon, new LinearLayout.LayoutParams(
                Math.round(22 * density), Math.round(22 * density)));

        TextView title = new TextView(context);
        title.setText(R.string.volume_label);
        title.setTextColor(0xFFF5F5F7);
        title.setTextSize(16);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        title.setPaddingRelative(Math.round(10 * density), 0, 0, 0);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        heading.addView(title, titleParams);

        percent = new TextView(context);
        percent.setTextColor(0xFFF5F5F7);
        percent.setTextSize(16);
        percent.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        heading.addView(percent);
        content.addView(heading);

        FrameLayout track = new FrameLayout(context);
        GradientDrawable trackBackground = new GradientDrawable();
        trackBackground.setColor(0x38FFFFFF);
        trackBackground.setCornerRadius(4f * density);
        track.setBackground(trackBackground);
        track.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(4, Math.round(5 * density)));
        trackParams.topMargin = Math.round(14 * density);
        content.addView(track, trackParams);

        fill = new View(context);
        GradientDrawable fillBackground = new GradientDrawable();
        fillBackground.setColor(0xFF0A84FF);
        fillBackground.setCornerRadius(4f * density);
        fill.setBackground(fillBackground);
        track.addView(fill, new FrameLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START));

        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                Math.round(310 * density), ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        panelParams.topMargin = Math.round(88 * density);
        panelParams.rightMargin = Math.round(64 * density);
        panelParams.leftMargin = Math.round(64 * density);
        root.addView(panel, panelParams);
    }

    static boolean isVolumeKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN;
    }

    static int percent(int level, int maximum) {
        if (maximum <= 0) return 0;
        return Math.max(0, Math.min(100, Math.round(level * 100f / maximum)));
    }

    /** Returns true only for volume keys; the caller invokes this from its foreground Activity. */
    boolean handle(KeyEvent event) {
        if (closed || audio == null || event == null || !isVolumeKey(event.getKeyCode())) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int direction = event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP
                    ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER;
            try {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
            } catch (SecurityException unavailable) {
                dismiss();
                return false;
            }
            show();
        } else if (event.getAction() == KeyEvent.ACTION_UP) {
            update();
            scheduleHide();
        }
        return true;
    }

    private void show() {
        handler.removeCallbacks(hide);
        panel.animate().cancel();
        update();
        if (panel.getVisibility() != View.VISIBLE) {
            panel.setVisibility(View.VISIBLE);
            panel.setAlpha(0f);
        }
        panel.animate().alpha(1f).setDuration(FADE_MS).start();
        scheduleHide();
    }

    private void update() {
        int maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int level = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
        int value = percent(level, maximum);
        percent.setText(panel.getContext().getString(R.string.volume_percent, value));
        updateFill(value);
    }

    private void updateFill(int value) {
        if (closed) return;
        ViewGroup.LayoutParams params = fill.getLayoutParams();
        params.width = Math.round(trackWidthPx * value / 100f);
        fill.setLayoutParams(params);
    }

    private void scheduleHide() {
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, HIDE_DELAY_MS);
    }

    private void hide() {
        if (closed || panel.getVisibility() != View.VISIBLE) return;
        panel.animate().cancel();
        panel.animate().alpha(0f).setDuration(FADE_MS).withEndAction(() -> {
            if (!closed) panel.setVisibility(View.GONE);
        }).start();
    }

    void dismiss() {
        handler.removeCallbacks(hide);
        panel.animate().cancel();
        panel.setAlpha(0f);
        panel.setVisibility(View.GONE);
    }

    void close() {
        closed = true;
        handler.removeCallbacks(hide);
        panel.animate().cancel();
        panel.setVisibility(View.GONE);
        panel.setAlpha(0f);
    }
}
