package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** User-controlled import/export of the launcher's non-sensitive appearance and layout preferences. */
public final class SettingsBackupActivity extends BaseActivity {
    private TextView exportAction;
    private static final int REQUEST_EXPORT = 41;
    private static final int REQUEST_IMPORT = 42;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(createContent());
        exportAction.post(() -> exportAction.requestFocus());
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
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText(R.string.backup_title);
        title.setTextColor(getColor(R.color.one_text_primary));
        title.setTextSize(36);
        title.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
        page.addView(title);

        TextView description = new TextView(this);
        description.setText(R.string.backup_scope);
        description.setTextColor(getColor(R.color.one_text_secondary));
        description.setTextSize(16);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(10);
        page.addView(description, descriptionParams);

        exportAction = action(R.string.backup_export);
        exportAction.setOnClickListener(v -> chooseExport());
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        actionParams.topMargin = dp(24);
        page.addView(exportAction, actionParams);

        TextView importBackup = action(R.string.backup_import);
        importBackup.setOnClickListener(v -> chooseImport());
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        importParams.topMargin = dp(12);
        page.addView(importBackup, importParams);
        return scroll;
    }

    private TextView action(int label) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(getColor(R.color.one_text_primary));
        view.setTextSize(18);
        view.setGravity(android.view.Gravity.CENTER_VERTICAL);
        view.setPadding(dp(18), 0, dp(18), 0);
        view.setBackgroundResource(R.drawable.settings_choice_bg);
        view.setFocusable(true);
        view.setClickable(true);
        return view;
    }

    private void chooseExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "haier-one-settings.json");
        launchPicker(intent, REQUEST_EXPORT);
    }

    private void chooseImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        launchPicker(intent, REQUEST_IMPORT);
    }

    @SuppressWarnings("deprecation")
    private void launchPicker(Intent intent, int request) {
        try {
            startActivityForResult(intent, request);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQUEST_EXPORT) exportTo(uri);
        else if (requestCode == REQUEST_IMPORT) importFrom(uri);
    }

    private void exportTo(Uri uri) {
        try {
            android.content.SharedPreferences preferences =
                    getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
            String json = SettingsBackup.exportJson(preferences, Config.load(this));
            try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                if (output == null) throw new IOException("No output stream");
                output.write(json.getBytes(StandardCharsets.UTF_8));
                output.flush();
            }
            Toast.makeText(this, R.string.backup_export_success, Toast.LENGTH_LONG).show();
        } catch (IOException | JSONException | SecurityException e) {
            Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void importFrom(Uri uri) {
        try {
            String json = readLimited(uri);
            Map<String, Object> values = SettingsBackup.parse(json);
            if (!SettingsBackup.apply(getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE), values)) {
                throw new IOException("Could not save preferences");
            }
            Object startPackage = values.get(OpenOnStart.KEY);
            if (startPackage instanceof String && !((String) startPackage).isEmpty()) {
                OpenOnStart.skipThisBoot(this);
            }
            setResult(RESULT_OK);
            Toast.makeText(this, R.string.backup_import_success, Toast.LENGTH_LONG).show();
        } catch (IOException | JSONException | SecurityException e) {
            Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_LONG).show();
        }
    }

    private String readLimited(Uri uri) throws IOException {
        try (InputStream input = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IOException("No input stream");
            byte[] buffer = new byte[4096];
            int total = 0;
            for (int count; (count = input.read(buffer)) != -1; ) {
                total += count;
                if (total > SettingsBackup.MAX_BYTES) throw new IOException("Backup too large");
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
