package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.graphics.Rect;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Remote-friendly settings owned by the launcher; system settings stay one row away. */
public final class LauncherSettingsActivity extends BaseActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    private SharedPreferences choices;
    private final TextView[] columnChoices = new TextView[4];
    private final TextView[] rowChoices = new TextView[4];
    private static final int[] DOCK_OPACITIES = {100, 70, 50, 30};
    private final TextView[] dockChoices = new TextView[DOCK_OPACITIES.length];
    private static final String[] CLOCK_FORMATS = {"system", "12", "24"};
    private final TextView[] clockChoices = new TextView[CLOCK_FORMATS.length];
    private TextView wallpaperChoice;
    private TextView themeStudioChoice;
    private TextView screenAreaChoice;
    private TextView screenAreaHint;
    private TextView animationsChoice;
    private TextView advancedChoice;
    private TextView followThemeChoice;
    private TextView openOnStartChoice;
    private int columns;
    private int rowsBelowDock;
    private int dockOpacity;
    private String clockFormat;
    private boolean animations;
    private boolean advancedEffects;
    private static final int SECTION_DISPLAY = 0, SECTION_APPEARANCE = 1, SECTION_AUDIO = 2, SECTION_PRAYER = 3, SECTION_SYSTEM = 4;
    private final View[] sectionNav = new View[5];
    private final View[] sectionPanels = new View[5];
    private int activeSection = SECTION_DISPLAY;
    private TextView previewTitle, previewSummary, previewIcon;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_launcher_settings);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = Config.load(this);
        View reorderChoice = findViewById(R.id.reorderChoice);
        reorderChoice.setVisibility(config.launcherSettingsButton ? View.VISIBLE : View.GONE);
        reorderChoice.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        columns = config.columns;
        rowsBelowDock = config.rowsBelowDock;
        dockOpacity = config.dockOpacity;
        clockFormat = config.clockFormat;
        animations = config.animations;
        advancedEffects = config.animations && config.advancedEffects;

        int[] ids = {R.id.columns4, R.id.columns5, R.id.columns6, R.id.columns7};
        for (int i = 0; i < ids.length; i++) {
            final int value = i + 4;
            columnChoices[i] = findViewById(ids[i]);
            columnChoices[i].setOnClickListener(v -> {
                if (columns == value) return;
                columns = value;
                choices.edit().putInt("columns", value).apply();
                changed();
                refresh();
            });
        }
        int[] rowIds = {R.id.rows0, R.id.rows1, R.id.rows2, R.id.rows3};
        for (int i = 0; i < rowIds.length; i++) {
            final int value = i;
            rowChoices[i] = findViewById(rowIds[i]);
            rowChoices[i].setOnClickListener(v -> {
                if (rowsBelowDock == value) return;
                rowsBelowDock = value;
                choices.edit().putInt(Config.ROWS_BELOW_DOCK_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] dockIds = {R.id.dock100, R.id.dock70, R.id.dock50, R.id.dock30};
        for (int i = 0; i < dockIds.length; i++) {
            final int value = DOCK_OPACITIES[i];
            dockChoices[i] = findViewById(dockIds[i]);
            dockChoices[i].setOnClickListener(v -> {
                if (dockOpacity == value) return;
                dockOpacity = value;
                choices.edit().putInt(Config.DOCK_OPACITY_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] clockIds = {R.id.clockSystem, R.id.clock12, R.id.clock24};
        for (int i = 0; i < clockIds.length; i++) {
            final String value = CLOCK_FORMATS[i];
            clockChoices[i] = findViewById(clockIds[i]);
            clockChoices[i].setOnClickListener(v -> {
                if (value.equals(clockFormat)) return;
                clockFormat = value;
                choices.edit().putString(Config.CLOCK_FORMAT_KEY, value).apply();
                changed();
                refresh();
            });
        }
        screenAreaChoice = findViewById(R.id.screenAreaChoice);
        screenAreaHint = findViewById(R.id.screenAreaHint);
        screenAreaChoice.setOnClickListener(v -> showScreenAreaDialog());
        // Mirror text alignment without globally opting the launcher into RTL. Numeric rows
        // still need explicit ordering in Android's no-supportsRtl compatibility mode.
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getResources().getBoolean(R.bool.rtl_app_grid)) {
            reverseRow(columnChoices);
            reverseRow(rowChoices);
            reverseRow(dockChoices);
            reverseRow(clockChoices);
        }
        wallpaperChoice = findViewById(R.id.wallpaperChoice);
        wallpaperChoice.setOnClickListener(v -> showWallpaperPicker());
        themeStudioChoice = findViewById(R.id.themeStudioChoice);
        themeStudioChoice.setOnClickListener(v -> showThemeStudio());
        animationsChoice = findViewById(R.id.animationsChoice);
        animationsChoice.setOnClickListener(v -> {
            animations = !animations;
            if (!animations) advancedEffects = false;
            choices.edit().putBoolean("animations", animations)
                    .putBoolean("advanced_effects", advancedEffects).apply();
            changed();
            refresh();
        });
        advancedChoice = findViewById(R.id.advancedChoice);
        advancedChoice.setOnClickListener(v -> {
            if (advancedEffects) {
                setAdvanced(false);
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.advanced_effects)
                        .setMessage(R.string.advanced_effects_warning)
                        .setPositiveButton(R.string.enable, (dialog, which) -> setAdvanced(true))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        });
        openOnStartChoice = findViewById(R.id.openOnStartChoice);
        if (config.openOnStartChoice) {
            openOnStartChoice.setVisibility(View.VISIBLE);
            openOnStartChoice.setOnClickListener(v -> showOpenOnStartPicker());
        }
        followThemeChoice = findViewById(R.id.followThemeChoice);
        followThemeChoice.setOnClickListener(v -> {
            if (!hasOnTvChoices()) return;
            choices.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY).remove("animations")
                    .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
                    .remove(Config.DOCK_OPACITY_KEY).remove(Config.CLOCK_FORMAT_KEY).remove(OpenOnStart.KEY)
                    .remove(Config.BACKGROUND_STYLE_KEY).remove(Config.GLASS_OPACITY_KEY)
                    .remove(Config.ICON_SCALE_KEY).remove(Config.ARABIC_FONT_KEY)
                    .remove(Config.SHOW_CLOCK_KEY).remove(Config.SHOW_GREETING_KEY)
                    .remove(ScreenArea.SIZE_KEY).remove(ScreenArea.SIZE_INCHES_KEY).remove(ScreenArea.OFFSET_X_KEY)
                    .remove(ScreenArea.OFFSET_Y_KEY).remove(ScreenArea.TILT_KEY).commit();
            Config current = Config.load(this);
            columns = current.columns;
            rowsBelowDock = current.rowsBelowDock;
            dockOpacity = current.dockOpacity;
            clockFormat = current.clockFormat;
            animations = current.animations;
            advancedEffects = current.animations && current.advancedEffects;
            changed();
            refresh();
        });
        findViewById(R.id.defaultHomeChoice).setOnClickListener(v ->
                open(new Intent(this, HomeSettingsActivity.class)));
        findViewById(R.id.tvSettingsChoice).setOnClickListener(v ->
                open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));
        findViewById(R.id.hdmiSourcesChoice).setOnClickListener(v ->
                open(new Intent("com.android.tv.action.VIEW_INPUTS")));
        findViewById(R.id.diagnosticsChoice).setOnClickListener(v ->
                open(new Intent(this, DiagnosticsActivity.class)));
        findViewById(R.id.backupChoice).setOnClickListener(v ->
                open(new Intent(this, SettingsBackupActivity.class)));
        refresh();
        appendOneFeaturesPanel();
        appendSystemStatusPanel();
        setupSettingsNavigation();
        ScrollView settingsScroll = findViewById(R.id.settingsScroll);
        settingsScroll.setSmoothScrollingEnabled(true);
        settingsScroll.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        installFocusAutoScroll(settingsScroll, settingsScroll);
        sectionNav[SECTION_DISPLAY].requestFocus();
    }


    /** ONE services are grouped into Audio and Prayer glass cards. */
    private void appendOneFeaturesPanel() {
        LinearLayout audioContent = findViewById(R.id.audioContent);
        LinearLayout audioPanel = oneGlassPanel(R.string.settings_category_audio);
        TextView sound = oneFeatureRow(R.string.one_ui_sounds);
        sound.setText(getString(R.string.one_ui_sounds) + " · "
                + (choices.getBoolean("ui_sounds", true) ? getString(R.string.on) : getString(R.string.off)));
        sound.setOnClickListener(v -> {
            boolean enabled = !choices.getBoolean("ui_sounds", true);
            choices.edit().putBoolean("ui_sounds", enabled).apply();
            sound.setText(getString(R.string.one_ui_sounds) + " · "
                    + (enabled ? getString(R.string.on) : getString(R.string.off)));
        });
        audioPanel.addView(sound);
        TextView remote = oneFeatureRow(R.string.one_remote_title);
        remote.setOnClickListener(v -> {
            if (OneRemoteServer.isRunning()) {
                OneRemoteServer.stop();
                remote.setText(getString(R.string.one_remote_title) + " · " + getString(R.string.off));
                remote.setContentDescription(remote.getText());
                Toast.makeText(this, R.string.one_remote_stopped, Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                OneRemoteServer.Session session = OneRemoteServer.start(this);
                remote.setText(getString(R.string.one_remote_title) + " · " + getString(R.string.on));
                remote.setContentDescription(remote.getText());
                new AlertDialog.Builder(this).setTitle(R.string.one_remote_title)
                        .setMessage(getString(R.string.one_remote_session, session.address, session.pin))
                        .setPositiveButton(android.R.string.ok, null).show();
            } catch (java.io.IOException | SecurityException e) {
                Toast.makeText(this, R.string.one_remote_unavailable, Toast.LENGTH_LONG).show();
            }
        });
        remote.setText(getString(R.string.one_remote_title) + " · "
                + (OneRemoteServer.isRunning() ? getString(R.string.on) : getString(R.string.off)));
        remote.setContentDescription(remote.getText());
        audioPanel.addView(remote);
        TextView soundSettings = oneFeatureRow(R.string.quick_sound);
        soundSettings.setOnClickListener(v -> open(SystemSettings.intent(this, Settings.ACTION_SOUND_SETTINGS)));
        audioPanel.addView(soundSettings);
        addRemoteButtonAssignments(audioPanel);
        audioContent.addView(audioPanel, panelLayoutParams());

        LinearLayout prayerContent = findViewById(R.id.prayerContent);
        LinearLayout prayerPanel = oneGlassPanel(R.string.one_prayer_title);
        TextView prayer = oneFeatureRow(R.string.one_prayer_city_setting);
        refreshPrayerCityRow(prayer);
        prayer.setOnClickListener(v -> showPrayerCityPicker(prayer));
        prayerPanel.addView(prayer);
        TextView prayerAlerts = oneFeatureRow(R.string.one_prayer_alerts);
        refreshPrayerAlertsRow(prayerAlerts);
        prayerAlerts.setOnClickListener(v -> {
            boolean enabled = !OnePrayerService.alertsEnabled(this);
            getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE).edit()
                    .putBoolean(OnePrayerService.KEY_ENABLED, enabled).apply();
            if (enabled) {
                OnePrayerService.schedule(this);
                android.app.AlarmManager alarmManager = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
                        && alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                    try {
                        startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (ActivityNotFoundException ignored) { }
                }
            } else OnePrayerService.cancel(this);
            refreshPrayerAlertsRow(prayerAlerts);
        });
        prayerPanel.addView(prayerAlerts);
        TextView prayerOverlay = oneFeatureRow(R.string.one_prayer_overlay_permission);
        refreshPrayerOverlayRow(prayerOverlay);
        prayerOverlay.setOnClickListener(v -> {
            if (android.provider.Settings.canDrawOverlays(this)) {
                Toast.makeText(this, R.string.one_prayer_overlay_enabled, Toast.LENGTH_SHORT).show();
            } else {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:" + getPackageName())));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(this, R.string.one_prayer_overlay_unavailable, Toast.LENGTH_LONG).show();
                }
            }
        });
        prayerPanel.addView(prayerOverlay);
        TextView note = new TextView(this);
        note.setText(R.string.one_services_note);
        note.setTextColor(0xFF9EADBF); note.setTextSize(12); note.setPadding(0, dp(12), 0, 0);
        prayerPanel.addView(note);
        prayerContent.addView(prayerPanel, panelLayoutParams());
    }

    private void addRemoteButtonAssignments(LinearLayout panel) {
        TextView heading = new TextView(this);
        heading.setText(R.string.remote_button_assignments);
        heading.setTextColor(0xFFF4F7FC); heading.setTextSize(17);
        heading.setPadding(0, dp(16), 0, dp(4));
        panel.addView(heading);
        String[] keys = {"remote_red", "remote_green", "remote_yellow", "remote_blue", "remote_info"};
        int[] labels = {R.string.remote_red, R.string.remote_green, R.string.remote_yellow,
                R.string.remote_blue, R.string.remote_info};
        for (int i = 0; i < keys.length; i++) {
            final String prefKey = keys[i];
            TextView row = oneFeatureRow(labels[i]);
            refreshRemoteButtonRow(row, prefKey);
            row.setOnClickListener(v -> {
                String[] actions = {"none", "hdmi", "prayer", "remote", "tilt"};
                CharSequence[] names = {getString(R.string.remote_action_none), getString(R.string.remote_action_hdmi),
                        getString(R.string.remote_action_prayer), getString(R.string.remote_action_remote),
                        getString(R.string.remote_action_tilt)};
                new AlertDialog.Builder(this).setTitle(labelsForRemoteKey(prefKey))
                        .setItems(names, (dialog, which) -> {
                            choices.edit().putString(prefKey, actions[which]).apply();
                            refreshRemoteButtonRow(row, prefKey);
                        }).show();
            });
            panel.addView(row);
        }
    }

    private int labelsForRemoteKey(String key) {
        if ("remote_red".equals(key)) return R.string.remote_red;
        if ("remote_green".equals(key)) return R.string.remote_green;
        if ("remote_yellow".equals(key)) return R.string.remote_yellow;
        if ("remote_blue".equals(key)) return R.string.remote_blue;
        return R.string.remote_info;
    }

    private void refreshRemoteButtonRow(TextView row, String key) {
        String action = choices.getString(key, "none");
        int label = "hdmi".equals(action) ? R.string.remote_action_hdmi
                : "prayer".equals(action) ? R.string.remote_action_prayer
                : "remote".equals(action) ? R.string.remote_action_remote
                : "tilt".equals(action) ? R.string.remote_action_tilt : R.string.remote_action_none;
        row.setText(getString(labelsForRemoteKey(key)) + " · " + getString(label));
    }

    private void appendSystemStatusPanel() {
        LinearLayout section = findViewById(R.id.settingsSectionSystem);
        LinearLayout panel = oneGlassPanel(R.string.system_live_status);
        String wifi = getString(R.string.diagnostics_unavailable);
        String ip = getString(R.string.diagnostics_unavailable);
        try {
            android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) getApplicationContext()
                    .getSystemService(WIFI_SERVICE);
            if (wm != null) {
                android.net.wifi.WifiInfo info = wm.getConnectionInfo();
                if (info != null && info.getSSID() != null) wifi = info.getSSID().replace("\"","").trim();
                if (info != null && info.getIpAddress() != 0) {
                    int raw = info.getIpAddress();
                    ip = (raw & 255) + "." + ((raw >> 8) & 255) + "." + ((raw >> 16) & 255) + "." + ((raw >> 24) & 255);
                }
            }
        } catch (SecurityException ignored) { }
        addSystemInfoRow(panel, R.string.system_wifi, wifi + " · " + ip);
        String bluetooth = getString(R.string.diagnostics_unavailable);
        try {
            android.bluetooth.BluetoothAdapter adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) bluetooth = getString(R.string.system_not_supported);
            else bluetooth = adapter.isEnabled() ? getString(R.string.on) : getString(R.string.off);
        } catch (SecurityException ignored) { }
        addSystemInfoRow(panel, R.string.system_bluetooth, bluetooth);
        android.os.StatFs stat = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
        long total = stat.getTotalBytes() / (1024L * 1024L * 1024L);
        long free = stat.getAvailableBytes() / (1024L * 1024L * 1024L);
        addSystemInfoRow(panel, R.string.diagnostics_storage, getString(R.string.diagnostics_gb_free_of_total,
                free + " GB", total + " GB"));
        addSystemInfoRow(panel, R.string.diagnostics_cpu, android.os.Build.HARDWARE + " · "
                + android.os.Build.SUPPORTED_ABIS[0]);
        TextView sound = oneFeatureRow(R.string.quick_sound);
        sound.setOnClickListener(v -> open(SystemSettings.intent(this, Settings.ACTION_SOUND_SETTINGS)));
        panel.addView(sound);
        TextView picture = oneFeatureRow(R.string.quick_picture);
        picture.setOnClickListener(v -> open(SystemSettings.displayIntent(this)));
        panel.addView(picture);
        TextView apps = oneFeatureRow(R.string.quick_apps);
        apps.setOnClickListener(v -> open(SystemSettings.intent(this, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)));
        panel.addView(apps);
        section.addView(panel, 0, panelLayoutParams());
    }

    private void addSystemInfoRow(LinearLayout panel, int title, String value) {
        TextView row = new TextView(this);
        row.setText(getString(title) + " · " + value);
        row.setTextColor(0xFFDCE6F2); row.setTextSize(14);
        row.setPadding(0, dp(9), 0, dp(9));
        panel.addView(row);
    }

    private LinearLayout oneGlassPanel(int titleResource) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(18), dp(22), dp(18));
        GradientDrawable glass = new GradientDrawable();
        glass.setColor(0xE61A2432); glass.setCornerRadius(dp(22));
        glass.setStroke(dp(1), 0x334E91D8); panel.setBackground(glass);
        TextView title = new TextView(this);
        title.setText(titleResource); title.setTextColor(0xFFF4F7FC);
        title.setTextSize(20); title.setTypeface(title.getTypeface(), Typeface.BOLD);
        panel.addView(title);
        return panel;
    }

    private LinearLayout.LayoutParams panelLayoutParams() {
        LinearLayout.LayoutParams card = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        card.topMargin = dp(4);
        return card;
    }

    private void setupSettingsNavigation() {
        sectionNav[SECTION_DISPLAY] = findViewById(R.id.navDisplay);
        sectionNav[SECTION_APPEARANCE] = findViewById(R.id.navAppearance);
        sectionNav[SECTION_AUDIO] = findViewById(R.id.navAudio);
        sectionNav[SECTION_PRAYER] = findViewById(R.id.navPrayer);
        sectionNav[SECTION_SYSTEM] = findViewById(R.id.navSystem);
        sectionPanels[SECTION_DISPLAY] = findViewById(R.id.settingsSectionDisplay);
        sectionPanels[SECTION_APPEARANCE] = findViewById(R.id.settingsSectionAppearance);
        sectionPanels[SECTION_AUDIO] = findViewById(R.id.settingsSectionAudio);
        sectionPanels[SECTION_PRAYER] = findViewById(R.id.settingsSectionPrayer);
        sectionPanels[SECTION_SYSTEM] = findViewById(R.id.settingsSectionSystem);
        previewTitle = findViewById(R.id.settingsPreviewTitle);
        previewSummary = findViewById(R.id.settingsPreviewSummary);
        previewIcon = findViewById(R.id.settingsPreviewIcon);
        int[] labels = {R.string.settings_category_display, R.string.settings_category_appearance,
                R.string.settings_category_audio, R.string.settings_category_prayer, R.string.settings_category_system};
        int[] icons = {R.id.navDisplayIcon, R.id.navAppearanceIcon, R.id.navAudioIcon, R.id.navPrayerIcon, R.id.navSystemIcon};
        int[] colors = {0xFF55B8FF, 0xFFB68CFF, 0xFF65D6C2, 0xFFFFC56D, 0xFFFF8C85};
        int[] glyphs = {0x25A3, 0x2726, 0x266B, 0x25F7, 0x2302};
        for (int i = 0; i < sectionNav.length; i++) {
            final int section = i;
            TextView icon = findViewById(icons[i]);
            icon.setText(new String(Character.toChars(glyphs[i])));
            icon.setTextColor(colors[i]);
            sectionNav[i].setOnClickListener(v -> selectSettingsSection(section, true));
            sectionNav[i].setOnFocusChangeListener((v, focused) -> {
                if (focused) selectSettingsSection(section, false);
                v.setSelected(activeSection == section);
            });
            sectionNav[i].setContentDescription(getString(labels[i]));
        }
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(R.id.settingsRoot).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        selectSettingsSection(SECTION_DISPLAY, false);
    }

    private void selectSettingsSection(int section, boolean resetScroll) {
        activeSection = SettingsNavigation.clampSection(section);
        for (int i = 0; i < sectionPanels.length; i++) {
            sectionPanels[i].setVisibility(i == activeSection ? View.VISIBLE : View.GONE);
            sectionNav[i].setSelected(i == activeSection);
        }
        int[] titles = {R.string.settings_preview_display_title, R.string.settings_preview_appearance_title,
                R.string.settings_preview_audio_title, R.string.settings_preview_prayer_title,
                R.string.settings_preview_system_title};
        int[] summaries = {R.string.settings_preview_display_summary, R.string.settings_preview_appearance_summary,
                R.string.settings_preview_audio_summary, R.string.settings_preview_prayer_summary,
                R.string.settings_preview_system_summary};
        int[] glyphs = {0x25A3, 0x2726, 0x266B, 0x25F7, 0x2302};
        previewTitle.setText(titles[activeSection]);
        previewSummary.setText(summaries[activeSection]);
        previewIcon.setText(new String(Character.toChars(glyphs[activeSection])));
        if (resetScroll) ((ScrollView) findViewById(R.id.settingsScroll)).smoothScrollTo(0, 0);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            View focused = getCurrentFocus();
            boolean rtl = getResources().getBoolean(R.bool.rtl_menu_bar);
            int towardDetails = SettingsNavigation.detailKey(rtl);
            int towardSidebar = SettingsNavigation.sidebarKey(rtl);
            if (focused != null && isInside(focused, findViewById(R.id.settingsNav))) {
                if (event.getKeyCode() == towardDetails) {
                    View first = firstFocusable(sectionPanels[activeSection]);
                    if (first != null) { first.requestFocus(); return true; }
                }
            } else if (focused != null && isInside(focused, sectionPanels[activeSection])
                    && event.getKeyCode() == towardSidebar) {
                int focusDirection = towardSidebar == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT : View.FOCUS_RIGHT;
                View candidate = focused.focusSearch(focusDirection);
                if (candidate == null || !isInside(candidate, sectionPanels[activeSection])) {
                    sectionNav[activeSection].requestFocus();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private boolean isInside(View child, View parent) {
        View current = child;
        while (current != null) {
            if (current == parent) return true;
            if (!(current.getParent() instanceof View)) return false;
            current = (View) current.getParent();
        }
        return false;
    }

    private View firstFocusable(View view) {
        if (view == null || view.getVisibility() != View.VISIBLE) return null;
        if (view.isFocusable() && view.isEnabled()) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = firstFocusable(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void refreshPrayerCityRow(TextView row) {
        row.setText(getString(R.string.one_prayer_city_setting) + " · " + OnePrayerService.cityLabel(this));
        row.setContentDescription(row.getText());
    }
    private void refreshPrayerAlertsRow(TextView row) {
        row.setText(getString(R.string.one_prayer_alerts) + " · "
                + getString(OnePrayerService.alertsEnabled(this) ? R.string.on : R.string.off));
        row.setContentDescription(row.getText());
    }
    private void refreshPrayerOverlayRow(TextView row) {
        row.setText(getString(R.string.one_prayer_overlay_permission) + " · "
                + getString(android.provider.Settings.canDrawOverlays(this)
                        ? R.string.one_prayer_overlay_granted : R.string.one_prayer_overlay_required));
        row.setContentDescription(row.getText());
    }
    private void showPrayerCityPicker(TextView row) {
        OnePrayerService.City[] cities = OnePrayerService.cities();
        String[] labels = new String[cities.length + 1];
        for (int i = 0; i < cities.length; i++) labels[i] = OnePrayerService.cityLabel(this, cities[i].id);
        labels[cities.length] = getString(R.string.one_prayer_custom_coordinates);
        new AlertDialog.Builder(this).setTitle(R.string.one_prayer_choose_city).setItems(labels, (d, which) -> {
            if (which == cities.length) showPrayerCoordinatesDialog(row);
            else { OnePrayerService.saveCity(this, cities[which]); OnePrayerService.schedule(this); refreshPrayerCityRow(row); }
        }).show();
    }
    private void showPrayerCoordinatesDialog(TextView row) {
        LinearLayout fields = new LinearLayout(this); fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(22), dp(8), dp(22), dp(4));
        android.widget.EditText lat = new android.widget.EditText(this); lat.setSingleLine(true);
        lat.setHint(R.string.one_prayer_latitude);
        lat.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        android.widget.EditText lon = new android.widget.EditText(this); lon.setSingleLine(true);
        lon.setHint(R.string.one_prayer_longitude);
        lon.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        fields.addView(lat); fields.addView(lon);
        new AlertDialog.Builder(this).setTitle(R.string.one_prayer_custom_coordinates).setView(fields)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    try {
                        OnePrayerService.saveCustom(this, Double.parseDouble(lat.getText().toString().trim()),
                                Double.parseDouble(lon.getText().toString().trim()), java.util.TimeZone.getDefault().getID());
                        OnePrayerService.schedule(this); refreshPrayerCityRow(row);
                    } catch (RuntimeException e) {
                        Toast.makeText(this, R.string.one_prayer_invalid_coordinates, Toast.LENGTH_LONG).show();
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private TextView oneFeatureRow(int label) {
        TextView row = new TextView(this);
        row.setText(label); row.setTextColor(0xFFF0F5FC); row.setTextSize(16);
        row.setFocusable(true); row.setClickable(true);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x1FFFFFFF); bg.setCornerRadius(dp(12));
        row.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(9); row.setLayoutParams(lp);
        return row;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (choices == null) return;
        Config current = Config.load(this);
        columns = current.columns;
        rowsBelowDock = current.rowsBelowDock;
        dockOpacity = current.dockOpacity;
        clockFormat = current.clockFormat;
        animations = current.animations;
        advancedEffects = current.animations && current.advancedEffects;
        if (OnePrayerService.alertsEnabled(this)) OnePrayerService.schedule(this);
        refresh();
    }


    /** Keep every focused D-pad target visible, including the lower display and tilt controls. */
    private void installFocusAutoScroll(View view, ScrollView scroll) {
        if (view.isFocusable()) {
            view.setOnFocusChangeListener((target, focused) -> {
                if (!focused) return;
                scroll.post(() -> {
                    Rect bounds = new Rect(0, 0, target.getWidth(), target.getHeight());
                    scroll.requestChildRectangleOnScreen(target, bounds, true);
                });
            });
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) installFocusAutoScroll(group.getChildAt(i), scroll);
        }
    }

    private void reverseRow(TextView[] views) {
        LinearLayout row = (LinearLayout) views[0].getParent();
        row.removeAllViews();
        for (int i = views.length - 1; i >= 0; i--) row.addView(views[i]);
    }

    private void showThemeStudio() {
        Config config = Config.load(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(8), dp(22), dp(4));

        panel.addView(studioLabel(R.string.theme_background));
        RadioGroup backgrounds = new RadioGroup(this);
        backgrounds.setOrientation(RadioGroup.VERTICAL);
        String savedBackground = choices.getString(Config.BACKGROUND_STYLE_KEY, "theme");
        String[] backgroundValues = {"theme", "oled", "glass"};
        int[] backgroundLabels = {R.string.theme_background_theme, R.string.theme_background_oled,
                R.string.theme_background_glass};
        int backgroundId = View.generateViewId();
        for (int i = 0; i < backgroundValues.length; i++) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(backgroundLabels[i]);
            option.setTextColor(getColor(R.color.one_text_primary));
            option.setTextSize(15);
            option.setTag(backgroundValues[i]);
            backgrounds.addView(option);
            if (backgroundValues[i].equals(savedBackground)) backgroundId = option.getId();
        }
        backgrounds.check(backgroundId);
        panel.addView(backgrounds);

        panel.addView(studioLabel(R.string.theme_columns));
        RadioGroup studioColumns = new RadioGroup(this);
        studioColumns.setOrientation(RadioGroup.HORIZONTAL);
        int studioColumnsId = View.generateViewId();
        for (int value = 4; value <= 7; value++) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(String.valueOf(value));
            option.setTag(value);
            option.setTextColor(getColor(R.color.one_text_primary));
            option.setTextSize(15);
            studioColumns.addView(option);
            if (value == columns) studioColumnsId = option.getId();
        }
        studioColumns.check(studioColumnsId);
        panel.addView(studioColumns);

        int initialOpacity = Math.max(20, Math.min(100,
                choices.getInt(Config.GLASS_OPACITY_KEY, 88)));
        TextView opacityLabel = studioLabel(R.string.theme_glass_opacity_value, initialOpacity);
        panel.addView(opacityLabel);
        SeekBar opacity = studioSeekBar(80, initialOpacity - 20);
        panel.addView(opacity);
        opacity.setOnSeekBarChangeListener(studioValueListener(progress ->
                opacityLabel.setText(getString(R.string.theme_glass_opacity_value, progress + 20))));

        int initialScale = Math.max(80, Math.min(120,
                choices.getInt(Config.ICON_SCALE_KEY, 100)));
        TextView scaleLabel = studioLabel(R.string.theme_icon_size_value, initialScale);
        panel.addView(scaleLabel);
        SeekBar scale = studioSeekBar(40, initialScale - 80);
        panel.addView(scale);
        scale.setOnSeekBarChangeListener(studioValueListener(progress ->
                scaleLabel.setText(getString(R.string.theme_icon_size_value, progress + 80))));

        panel.addView(studioLabel(R.string.theme_arabic_font));
        RadioGroup fonts = new RadioGroup(this);
        fonts.setOrientation(RadioGroup.VERTICAL);
        String savedFont = choices.getString(Config.ARABIC_FONT_KEY, "system");
        String[] fontValues = {"system", "naskh"};
        int[] fontLabels = {R.string.theme_font_system, R.string.theme_font_naskh};
        int fontId = View.generateViewId();
        for (int i = 0; i < fontValues.length; i++) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(fontLabels[i]);
            option.setTextColor(getColor(R.color.one_text_primary));
            option.setTextSize(15);
            option.setTag(fontValues[i]);
            fonts.addView(option);
            if (fontValues[i].equals(savedFont)) fontId = option.getId();
        }
        fonts.check(fontId);
        panel.addView(fonts);

        CheckBox showClock = new CheckBox(this);
        showClock.setText(R.string.theme_show_clock);
        showClock.setTextColor(getColor(R.color.one_text_primary));
        showClock.setChecked(choices.getBoolean(Config.SHOW_CLOCK_KEY, true));
        panel.addView(showClock);
        CheckBox showGreeting = new CheckBox(this);
        showGreeting.setText(R.string.theme_show_greeting);
        showGreeting.setTextColor(getColor(R.color.one_text_primary));
        showGreeting.setChecked(choices.getBoolean(Config.SHOW_GREETING_KEY, config.showGreeting));
        panel.addView(showGreeting);

        new AlertDialog.Builder(this)
                .setTitle(R.string.theme_studio)
                .setView(panel)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    RadioButton bg = backgrounds.findViewById(backgrounds.getCheckedRadioButtonId());
                    RadioButton font = fonts.findViewById(fonts.getCheckedRadioButtonId());
                    RadioButton column = studioColumns.findViewById(studioColumns.getCheckedRadioButtonId());
                    if (bg == null || font == null || column == null) return;
                    columns = (Integer) column.getTag();
                    choices.edit()
                            .putInt("columns", columns)
                            .putString(Config.BACKGROUND_STYLE_KEY, String.valueOf(bg.getTag()))
                            .putInt(Config.GLASS_OPACITY_KEY, opacity.getProgress() + 20)
                            .putInt(Config.ICON_SCALE_KEY, scale.getProgress() + 80)
                            .putString(Config.ARABIC_FONT_KEY, String.valueOf(font.getTag()))
                            .putBoolean(Config.SHOW_CLOCK_KEY, showClock.isChecked())
                            .putBoolean(Config.SHOW_GREETING_KEY, showGreeting.isChecked())
                            .apply();
                    applyWindowFraming();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private TextView studioLabel(int resource, Object... args) {
        TextView label = new TextView(this);
        label.setText(getString(resource, args));
        label.setTextColor(getColor(R.color.one_text_primary));
        label.setTextSize(15);
        label.setPadding(0, dp(10), 0, dp(3));
        return label;
    }

    private SeekBar studioSeekBar(int max, int progress) {
        SeekBar bar = new SeekBar(this);
        bar.setMax(max);
        bar.setProgress(progress);
        bar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.one_accent)));
        bar.setThumbTintList(ColorStateList.valueOf(getColor(R.color.one_text_primary)));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.one_border_subtle)));
        bar.setFocusable(true);
        return bar;
    }

    private interface StudioProgress {
        void changed(int progress);
    }

    private SeekBar.OnSeekBarChangeListener studioValueListener(StudioProgress callback) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                callback.changed(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        };
    }

    private void showScreenAreaDialog() {
        float initialInches = ScreenArea.sizeInches(choices);
        int initialOffset = ScreenArea.offsetPercent(choices);
        int initialVerticalOffset = ScreenArea.verticalOffsetPercent(choices);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(8), dp(22), dp(4));
        TextView scope = new TextView(this);
        scope.setText(R.string.screen_area_scope_hint);
        scope.setTextColor(getColor(R.color.one_text_secondary));
        scope.setTextSize(14);
        panel.addView(scope, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout previewCanvas = new FrameLayout(this);
        previewCanvas.setBackgroundColor(getColor(R.color.one_canvas));
        previewCanvas.setClipChildren(true);
        previewCanvas.setClipToPadding(true);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(dp(320), dp(180));
        previewParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        previewParams.topMargin = dp(14);
        previewParams.bottomMargin = dp(8);
        panel.addView(previewCanvas, previewParams);
        FrameLayout previewContent = new FrameLayout(this);
        previewContent.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{getColor(R.color.one_surface_raised), getColor(R.color.one_surface)}));
        FrameLayout.LayoutParams contentParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        contentParams.setMargins(dp(12), dp(8), dp(12), dp(8));
        previewCanvas.addView(previewContent, contentParams);
        TextView previewTitle = new TextView(this);
        previewTitle.setText(R.string.screen_area_preview_label);
        previewTitle.setTextColor(getColor(R.color.one_text_primary));
        previewTitle.setTextSize(16);
        previewTitle.setPadding(dp(12), dp(8), dp(12), dp(4));
        previewContent.addView(previewTitle, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout previewCards = new LinearLayout(this);
        previewCards.setOrientation(LinearLayout.HORIZONTAL);
        FrameLayout.LayoutParams cardsParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42), android.view.Gravity.BOTTOM);
        cardsParams.setMargins(dp(12), 0, dp(12), dp(10));
        previewContent.addView(previewCards, cardsParams);
        for (int i = 0; i < 4; i++) {
            View card = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(getColor(i == 0 ? R.color.one_accent_soft : R.color.one_surface_selected));
            shape.setCornerRadius(dp(8));
            card.setBackground(shape);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(0, dp(34), 1f);
            if (i > 0) cardParams.setMarginStart(dp(8));
            previewCards.addView(card, cardParams);
        }
        TextView sizeValue = new TextView(this);
        sizeValue.setTextColor(getColor(R.color.one_text_primary));
        sizeValue.setTextSize(15);
        sizeValue.setPadding(0, dp(4), 0, 0);
        panel.addView(sizeValue);
        SeekBar sizeBar = new SeekBar(this);
        sizeBar.setMax(Math.round((ScreenArea.MAX_SIZE_INCHES - ScreenArea.MIN_SIZE_INCHES) * 10f));
        sizeBar.setProgress(Math.round((initialInches - ScreenArea.MIN_SIZE_INCHES) * 10f));
        sizeBar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.one_accent)));
        sizeBar.setThumbTintList(ColorStateList.valueOf(getColor(R.color.one_text_primary)));
        sizeBar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.one_border_subtle)));
        sizeBar.setFocusable(true);
        panel.addView(sizeBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
        LinearLayout presets = new LinearLayout(this);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        presets.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int[] presetInches = {27, 32, 40, 43, 55};
        for (int inches : presetInches) {
            TextView preset = new TextView(this);
            preset.setText(String.format(java.util.Locale.US, "%.1f″", (float) inches));
            preset.setTextColor(getColor(R.color.one_text_primary));
            preset.setTextSize(13);
            preset.setGravity(android.view.Gravity.CENTER);
            preset.setFocusable(true);
            preset.setClickable(true);
            preset.setBackgroundResource(R.drawable.settings_choice_bg);
            LinearLayout.LayoutParams presetParams = new LinearLayout.LayoutParams(0, dp(38), 1f);
            presetParams.setMargins(dp(2), dp(2), dp(2), dp(2));
            presets.addView(preset, presetParams);
            preset.setOnClickListener(v -> sizeBar.setProgress(Math.round((inches - ScreenArea.MIN_SIZE_INCHES) * 10f)));
        }
        panel.addView(presets);
        TextView offsetValue = new TextView(this);
        offsetValue.setTextColor(getColor(R.color.one_text_primary));
        offsetValue.setTextSize(15);
        offsetValue.setPadding(0, dp(8), 0, 0);
        panel.addView(offsetValue);
        SeekBar offsetBar = new SeekBar(this);
        offsetBar.setMax(ScreenArea.MAX_OFFSET_PERCENT - ScreenArea.MIN_OFFSET_PERCENT);
        offsetBar.setProgress(initialOffset - ScreenArea.MIN_OFFSET_PERCENT);
        offsetBar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.one_accent)));
        offsetBar.setThumbTintList(ColorStateList.valueOf(getColor(R.color.one_text_primary)));
        offsetBar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.one_border_subtle)));
        offsetBar.setFocusable(true);
        panel.addView(offsetBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
        TextView verticalOffsetValue = new TextView(this);
        verticalOffsetValue.setTextColor(getColor(R.color.one_text_primary));
        verticalOffsetValue.setTextSize(15);
        verticalOffsetValue.setPadding(0, dp(8), 0, 0);
        panel.addView(verticalOffsetValue);
        SeekBar verticalOffsetBar = new SeekBar(this);
        verticalOffsetBar.setMax(ScreenArea.MAX_VERTICAL_OFFSET_PERCENT - ScreenArea.MIN_VERTICAL_OFFSET_PERCENT);
        verticalOffsetBar.setProgress(initialVerticalOffset - ScreenArea.MIN_VERTICAL_OFFSET_PERCENT);
        verticalOffsetBar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.one_accent)));
        verticalOffsetBar.setThumbTintList(ColorStateList.valueOf(getColor(R.color.one_text_primary)));
        verticalOffsetBar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.one_border_subtle)));
        verticalOffsetBar.setFocusable(true);
        panel.addView(verticalOffsetBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
        TextView tiltValue = new TextView(this);
        tiltValue.setTextColor(getColor(R.color.one_text_primary));
        tiltValue.setTextSize(15);
        tiltValue.setPadding(0, dp(8), 0, 0);
        panel.addView(tiltValue);
        SeekBar tiltBar = new SeekBar(this);
        tiltBar.setMax(Math.round((ScreenArea.MAX_TILT_DEGREES - ScreenArea.MIN_TILT_DEGREES) * 10f));
        tiltBar.setProgress(Math.round((ScreenArea.tiltDegrees(choices) - ScreenArea.MIN_TILT_DEGREES) * 10f));
        tiltBar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.one_accent)));
        tiltBar.setThumbTintList(ColorStateList.valueOf(getColor(R.color.one_text_primary)));
        tiltBar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.one_border_subtle)));
        tiltBar.setFocusable(true);
        panel.addView(tiltBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
        Runnable updatePreview = () -> {
            float inches = ScreenArea.MIN_SIZE_INCHES + sizeBar.getProgress() / 10f;
            int offset = ScreenArea.MIN_OFFSET_PERCENT + offsetBar.getProgress();
            int verticalOffset = ScreenArea.MIN_VERTICAL_OFFSET_PERCENT + verticalOffsetBar.getProgress();
            float tilt = ScreenArea.MIN_TILT_DEGREES + tiltBar.getProgress() / 10f;
            sizeValue.setText(getString(R.string.screen_area_size_value, inches));
            offsetValue.setText(getString(R.string.screen_area_offset_value, offset));
            verticalOffsetValue.setText(getString(R.string.screen_area_vertical_offset_value, verticalOffset));
            tiltValue.setText(getString(R.string.screen_area_tilt_value, tilt));
            previewContent.post(() -> {
                int width = previewContent.getWidth();
                int height = previewContent.getHeight();
                if (width <= 0 || height <= 0) return;
                float scale = ScreenArea.scaleForInches(inches);
                previewContent.setPivotX(width / 2f);
                previewContent.setPivotY(height / 2f);
                previewContent.setScaleX(scale);
                previewContent.setScaleY(scale);
                previewContent.setTranslationX(ScreenArea.horizontalOffsetPx(width, scale, offset));
                previewContent.setTranslationY(ScreenArea.verticalOffsetPx(height, scale, verticalOffset));
                previewContent.setRotationY(tilt);
                previewContent.setCameraDistance(Math.max(width, height) * 4f);
            });
        };
        sizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview.run(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        offsetBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview.run(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        verticalOffsetBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview.run(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        tiltBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { updatePreview.run(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        previewContent.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> updatePreview.run());
        updatePreview.run();
        TextView centerButton = new TextView(this);
        centerButton.setText(R.string.screen_area_center);
        centerButton.setTextColor(getColor(R.color.one_text_primary));
        centerButton.setTextSize(14);
        centerButton.setGravity(android.view.Gravity.CENTER);
        centerButton.setFocusable(true);
        centerButton.setClickable(true);
        centerButton.setBackgroundResource(R.drawable.settings_choice_bg);
        LinearLayout.LayoutParams centerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        centerParams.topMargin = dp(6);
        panel.addView(centerButton, centerParams);
        centerButton.setOnClickListener(v -> {
            offsetBar.setProgress(-ScreenArea.MIN_OFFSET_PERCENT);
            verticalOffsetBar.setProgress(-ScreenArea.MIN_VERTICAL_OFFSET_PERCENT);
            tiltBar.setProgress(Math.round((0f - ScreenArea.MIN_TILT_DEGREES) * 10f));
            updatePreview.run();
        });
        ScrollView dialogScroll = new ScrollView(this);
        dialogScroll.setFillViewport(false);
        dialogScroll.setSmoothScrollingEnabled(true);
        dialogScroll.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        dialogScroll.addView(panel, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AlertDialog displayDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.screen_area_title)
                .setView(dialogScroll)
                .setPositiveButton(R.string.screen_area_apply, (dialog, which) -> {
                    ScreenArea.stage(choices,
                            ScreenArea.MIN_SIZE_INCHES + sizeBar.getProgress() / 10f,
                            ScreenArea.MIN_OFFSET_PERCENT + offsetBar.getProgress(),
                            ScreenArea.MIN_VERTICAL_OFFSET_PERCENT + verticalOffsetBar.getProgress(),
                            ScreenArea.MIN_TILT_DEGREES + tiltBar.getProgress() / 10f);
                    applyWindowFraming();
                    changed();
                    refresh();
                })
                .setNeutralButton(R.string.screen_area_reset, (dialog, which) -> {
                    ScreenArea.stage(choices, ScreenArea.DEFAULT_SIZE_INCHES, ScreenArea.DEFAULT_OFFSET_PERCENT, ScreenArea.DEFAULT_VERTICAL_OFFSET_PERCENT, ScreenArea.DEFAULT_TILT_DEGREES);
                    applyWindowFraming();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        displayDialog.setOnShowListener(dialog -> {
            if (displayDialog.getWindow() != null) ScreenArea.apply(displayDialog.getWindow().getDecorView(), choices);
        });
        displayDialog.show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showWallpaperPicker() {
        File dir = Config.dir(this);
        List<File> images = new java.util.ArrayList<>(WallpaperRotation.images(
                dir == null ? null : new File(dir, "wallpapers")));
        // A theme with a single wallpaper.jpg offers that picture too (Config maps the choice back to it).
        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);
        String[] labels = new String[images.size() + 1];
        for (int i = 0; i < images.size(); i++) labels[i] = images.get(i).getName();
        labels[images.size()] = getString(R.string.wallpaper_none);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        int checked = "none".equals(current) ? images.size()
                : indexOf(images, current);
        new AlertDialog.Builder(this)
                .setTitle(R.string.wallpaper_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == images.size()) {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, "none").apply();
                    } else {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY,
                                images.get(which).getName())
                                .putString(Config.BACKGROUND_STYLE_KEY, "theme").apply();
                    }
                    changed();
                    Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNeutralButton(R.string.wallpaper_theme_default, (dialog, which) -> {
                    choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Off, then every app with a TV entry point by name. Saved at once; it is read on the next boot. */
    private void showOpenOnStartPicker() {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.open_on_start_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) choices.edit().remove(OpenOnStart.KEY).apply();
                    else {
                        OpenOnStart.skipThisBoot(this);
                        choices.edit().putString(OpenOnStart.KEY, apps.get(which - 1)[1]).apply();
                    }
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The picked app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        String pkg = choices.getString(OpenOnStart.KEY, "");
        if (pkg.isEmpty()) return getString(R.string.off);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static int indexOf(List<File> images, String name) {
        if (name == null) return -1;
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    private void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    private void setAdvanced(boolean enabled) {
        advancedEffects = enabled;
        choices.edit().putBoolean("advanced_effects", enabled).apply();
        changed();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < columnChoices.length; i++) {
            columnChoices[i].setSelected(columns == i + 4);
        }
        for (int i = 0; i < rowChoices.length; i++) {
            rowChoices[i].setSelected(rowsBelowDock == i);
        }
        for (int i = 0; i < dockChoices.length; i++) {
            dockChoices[i].setSelected(dockOpacity == DOCK_OPACITIES[i]);
        }
        for (int i = 0; i < clockChoices.length; i++) {
            clockChoices[i].setSelected(CLOCK_FORMATS[i].equals(clockFormat));
        }
        animationsChoice.setText(getString(R.string.animations_state,
                getString(animations ? R.string.on : R.string.off)));
        advancedChoice.setText(getString(R.string.advanced_effects_state,
                getString(advancedEffects ? R.string.on : R.string.off)));
        advancedChoice.setEnabled(animations);
        advancedChoice.setAlpha(animations ? 1f : 0.5f);
        String wallpaperCurrent = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        wallpaperChoice.setText(getString(R.string.wallpaper_state,
                "none".equals(wallpaperCurrent) ? getString(R.string.wallpaper_none)
                        : wallpaperCurrent != null ? wallpaperCurrent
                        : getString(R.string.wallpaper_theme_default)));
        String backgroundStyle = choices.getString(Config.BACKGROUND_STYLE_KEY, "theme");
        int glassOpacity = choices.getInt(Config.GLASS_OPACITY_KEY, 88);
        int iconScale = choices.getInt(Config.ICON_SCALE_KEY, 100);
        themeStudioChoice.setText(getString(R.string.theme_studio_summary,
                getString("glass".equals(backgroundStyle) ? R.string.theme_background_glass
                        : "oled".equals(backgroundStyle) ? R.string.theme_background_oled
                        : R.string.theme_background_theme),
                glassOpacity, iconScale, columns));
        openOnStartChoice.setText(getString(R.string.open_on_start_state, openOnStartLabel()));
        int screenSize = ScreenArea.sizePercent(choices);
        int screenOffset = ScreenArea.offsetPercent(choices);
        int screenVerticalOffset = ScreenArea.verticalOffsetPercent(choices);
        screenAreaChoice.setText(getString(R.string.screen_area_row_label));
        screenAreaChoice.setContentDescription(getString(R.string.screen_area_state, screenSize, screenOffset)
                + " · " + getString(R.string.screen_area_vertical_offset_value, screenVerticalOffset));
        screenAreaHint.setText(getString(R.string.screen_area_hint_state, screenSize, screenOffset));
        screenAreaChoice.setSelected(screenSize != ScreenArea.DEFAULT_SIZE_PERCENT
                || screenOffset != ScreenArea.DEFAULT_OFFSET_PERCENT
                || screenVerticalOffset != ScreenArea.DEFAULT_VERTICAL_OFFSET_PERCENT);
        followThemeChoice.setSelected(!hasOnTvChoices());
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains("animations") || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY) || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY) || choices.contains(OpenOnStart.KEY)
                || choices.contains(Config.BACKGROUND_STYLE_KEY) || choices.contains(Config.GLASS_OPACITY_KEY)
                || choices.contains(Config.ICON_SCALE_KEY) || choices.contains(Config.ARABIC_FONT_KEY)
                || choices.contains(Config.SHOW_CLOCK_KEY) || choices.contains(Config.SHOW_GREETING_KEY)
                || choices.contains(ScreenArea.SIZE_KEY) || choices.contains(ScreenArea.SIZE_INCHES_KEY)
                || choices.contains(ScreenArea.OFFSET_X_KEY) || choices.contains(ScreenArea.OFFSET_Y_KEY)
                || choices.contains(ScreenArea.TILT_KEY);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
