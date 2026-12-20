package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Debug;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Read-only, offline diagnostics for the TV and the HAIER ONE process. */
public final class DiagnosticsActivity extends BaseActivity {
    private LinearLayout systemRows;
    private LinearLayout performanceRows;
    private LinearLayout intelligenceRows;
    private TextView refresh;
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    private int generation;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(createContent());
        refresh.post(() -> refresh.requestFocus());
        refresh();
    }

    private View createContent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        scroll.setBackgroundColor(getColor(R.color.one_canvas));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        page.setPadding(dp(68), dp(34), dp(68), dp(44));
        scroll.addView(page, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText(R.string.diagnostics_title);
        title.setTextColor(getColor(R.color.one_text_primary));
        title.setTextSize(36);
        title.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.diagnostics_scope);
        subtitle.setTextColor(getColor(R.color.one_text_secondary));
        subtitle.setTextSize(16);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(8);
        page.addView(subtitle, subtitleParams);

        refresh = new TextView(this);
        refresh.setText(R.string.diagnostics_refresh);
        refresh.setTextColor(getColor(R.color.one_text_primary));
        refresh.setTextSize(18);
        refresh.setGravity(Gravity.CENTER);
        refresh.setFocusable(true);
        refresh.setClickable(true);
        refresh.setBackgroundResource(R.drawable.settings_choice_bg);
        LinearLayout.LayoutParams refreshParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        refreshParams.topMargin = dp(16);
        page.addView(refresh, refreshParams);
        refresh.setOnClickListener(v -> refresh());

        systemRows = panel(page, R.string.diagnostics_device_section);
        performanceRows = panel(page, R.string.diagnostics_performance_section);
        intelligenceRows = panel(page, R.string.intelligence_title);
        return scroll;
    }

    private LinearLayout panel(LinearLayout page, int heading) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(22), dp(18), dp(22), dp(18));
        card.setBackgroundResource(R.drawable.glass_panel);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(16);
        page.addView(card, params);

        TextView section = new TextView(this);
        section.setText(heading);
        section.setTextColor(getColor(R.color.one_text_primary));
        section.setTextSize(21);
        section.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(section);

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowsParams.topMargin = dp(8);
        card.addView(rows, rowsParams);
        return rows;
    }

    @SuppressWarnings("deprecation")
    private void refresh() {
        int token = ++generation;
        systemRows.removeAllViews();
        performanceRows.removeAllViews();
        intelligenceRows.removeAllViews();
        addRow(systemRows, R.string.diagnostics_model, Build.MANUFACTURER + " " + Build.MODEL);
        addRow(systemRows, R.string.diagnostics_android, Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        addRow(systemRows, R.string.diagnostics_build, Build.DISPLAY == null || Build.DISPLAY.isEmpty()
                ? getString(R.string.diagnostics_unavailable) : Build.DISPLAY);
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        addRow(systemRows, R.string.diagnostics_resolution,
                metrics.widthPixels + " × " + metrics.heightPixels + " · " + Math.round(metrics.densityDpi) + " dpi");
        addRow(performanceRows, R.string.diagnostics_app_memory, formatMb(Debug.getPss() / 1024L));
        addRow(performanceRows, R.string.diagnostics_cpu, getString(R.string.diagnostics_reading));
        addRow(performanceRows, R.string.diagnostics_ram, readRam());
        addRow(performanceRows, R.string.diagnostics_storage, readStorage());
        refresh.setText(R.string.diagnostics_reading);
        Config config = Config.load(this);
        int screenSize = ScreenArea.sizePercent(getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE));

        Thread worker = new Thread(() -> {
            int cpu = sampleCpu();
            String cpuText = cpu < 0 ? getString(R.string.diagnostics_unavailable)
                    : getString(R.string.diagnostics_percent, cpu);
            long[] ramValues = readRamValues();
            String ram = ramValues == null ? getString(R.string.diagnostics_unavailable)
                    : getString(R.string.diagnostics_mb_of_mb, ramValues[0], ramValues[1]);
            long[] storageValues = readStorageBytes();
            String storage = storageValues == null ? getString(R.string.diagnostics_unavailable)
                    : getString(R.string.diagnostics_gb_free_of_total,
                            formatGb(storageValues[0]), formatGb(storageValues[1]));
            long totalRam = ramValues == null ? -1 : ramValues[1];
            long freeStorageMb = storageValues == null ? -1 : storageValues[0] / (1024L * 1024L);
            List<Integer> advice = HaierIntelligence.recommendations(totalRam, freeStorageMb,
                    cpu, screenSize, config.animations, config.advancedEffects);
            main.post(() -> {
                if (isFinishing() || token != generation) return;
                replaceValue(performanceRows, R.string.diagnostics_cpu, cpuText);
                replaceValue(performanceRows, R.string.diagnostics_ram, ram);
                replaceValue(performanceRows, R.string.diagnostics_storage, storage);
                intelligenceRows.removeAllViews();
                for (int message : advice) addAdvice(intelligenceRows, message);
                refresh.setText(R.string.diagnostics_refresh);
            });
        }, "haier-one-diagnostics");
        worker.setDaemon(true);
        worker.start();
    }

    private void addRow(LinearLayout parent, int labelId, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        row.setFocusable(true);
        row.setBackgroundResource(R.drawable.settings_choice_bg);

        TextView label = new TextView(this);
        label.setText(labelId);
        label.setTextColor(getColor(R.color.one_text_secondary));
        label.setTextSize(16);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(label, labelParams);

        TextView data = new TextView(this);
        data.setTag(labelId);
        data.setText(value);
        data.setTextColor(getColor(R.color.one_text_primary));
        data.setTextSize(16);
        data.setGravity(Gravity.END);
        data.setMaxWidth(dp(560));
        data.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        row.addView(data);
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    }

    private void replaceValue(LinearLayout parent, int labelId, String value) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (!(child instanceof LinearLayout)) continue;
            LinearLayout row = (LinearLayout) child;
            for (int j = 0; j < row.getChildCount(); j++) {
                View item = row.getChildAt(j);
                if (item instanceof TextView && item.getTag() instanceof Integer
                        && ((Integer) item.getTag()) == labelId) {
                    ((TextView) item).setText(value);
                    return;
                }
            }
        }
    }

    private long[] readRamValues() {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/meminfo"))) {
            for (String line; (line = reader.readLine()) != null; ) lines.add(line);
        } catch (IOException | SecurityException ignored) {
            return null;
        }
        return MemInfo.usedOfTotalMb(lines);
    }

    private String readRam() {
        long[] used = readRamValues();
        if (used == null) return getString(R.string.diagnostics_unavailable);
        return getString(R.string.diagnostics_mb_of_mb, used[0], used[1]);
    }

    /** {available bytes, total bytes}; null when Android cannot stat the data volume. */
    private long[] readStorageBytes() {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            return new long[]{stat.getAvailableBytes(), stat.getTotalBytes()};
        } catch (IllegalArgumentException | SecurityException e) {
            return null;
        }
    }

    private String readStorage() {
        long[] values = readStorageBytes();
        if (values == null) return getString(R.string.diagnostics_unavailable);
        return getString(R.string.diagnostics_gb_free_of_total, formatGb(values[0]), formatGb(values[1]));
    }

    private void addAdvice(LinearLayout parent, int messageId) {
        TextView advice = new TextView(this);
        advice.setText(messageId);
        advice.setTextColor(getColor(R.color.one_text_primary));
        advice.setTextSize(16);
        advice.setPadding(0, dp(8), 0, dp(8));
        advice.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        parent.addView(advice, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static int sampleCpu() {
        long[] before = cpuCounters();
        if (before == null) return -1;
        SystemClock.sleep(320);
        long[] after = cpuCounters();
        if (after == null) return -1;
        long total = after[0] - before[0];
        long idle = after[1] - before[1];
        if (total <= 0) return -1;
        return Math.max(0, Math.min(100, Math.round((total - idle) * 100f / total)));
    }

    private static long[] cpuCounters() {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = reader.readLine();
            if (line == null || !line.startsWith("cpu ")) return null;
            String[] parts = line.trim().split("\\s+");
            if (parts.length < 5) return null;
            long total = 0;
            // /proc/stat's guest and guest_nice fields are already included in user/nice; stop at steal.
            for (int i = 1; i < Math.min(parts.length, 9); i++) total += Long.parseLong(parts[i]);
            long idle = Long.parseLong(parts[4]);
            if (parts.length > 5) idle += Long.parseLong(parts[5]);
            return new long[]{total, idle};
        } catch (IOException | NumberFormatException | SecurityException e) {
            return null;
        }
    }

    private static String formatGb(long bytes) {
        return String.format(Locale.ROOT, "%.1f GB", bytes / (1024d * 1024d * 1024d));
    }

    private String formatMb(long megabytes) {
        return getString(R.string.diagnostics_mb_value, megabytes);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        generation++;
        super.onDestroy();
    }
}
