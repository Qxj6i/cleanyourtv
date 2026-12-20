package com.gathin.tvhome;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.regex.Pattern;

/** Versioned backup for HAIER ONE's user-facing launcher preferences only. */
final class SettingsBackup {
    private static final String FORMAT = "haier-one-settings";
    private static final int VERSION = 1;
    static final int MAX_BYTES = 32 * 1024;

    private static final Pattern PACKAGE = Pattern.compile(
            "(?:[A-Za-z_][A-Za-z0-9_]*\\.)+[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern FILE_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{0,127}");

    private static final Set<String> KEYS = new HashSet<>(Arrays.asList(
            "columns",
            Config.ROWS_BELOW_DOCK_KEY,
            Config.DOCK_OPACITY_KEY,
            Config.CLOCK_FORMAT_KEY,
            Config.BACKGROUND_STYLE_KEY,
            Config.GLASS_OPACITY_KEY,
            Config.ICON_SCALE_KEY,
            Config.ARABIC_FONT_KEY,
            Config.SHOW_CLOCK_KEY,
            Config.SHOW_GREETING_KEY,
            "animations",
            "advanced_effects",
            Config.WALLPAPER_CHOICE_KEY,
            OpenOnStart.KEY,
            ScreenArea.SIZE_KEY,
            ScreenArea.SIZE_INCHES_KEY,
            ScreenArea.TILT_KEY,
            ScreenArea.OFFSET_X_KEY,
            ScreenArea.OFFSET_Y_KEY
    ));

    private SettingsBackup() { }

    static String exportJson(SharedPreferences preferences, Config config) throws JSONException {
        JSONObject settings = new JSONObject();
        Map<String, ?> values = preferences.getAll();

        // Store effective values for core controls, not only explicitly overridden preferences, so a
        // backup remains faithful if a later HAIER ONE version changes its defaults.
        settings.put("columns", config.columns);
        settings.put(Config.ROWS_BELOW_DOCK_KEY, config.rowsBelowDock);
        settings.put(Config.DOCK_OPACITY_KEY, config.dockOpacity);
        settings.put(Config.CLOCK_FORMAT_KEY, config.clockFormat);
        settings.put("animations", config.animations);
        Object advanced = values.get("advanced_effects");
        settings.put("advanced_effects", advanced instanceof Boolean ? advanced : config.advancedEffects);
        settings.put(ScreenArea.SIZE_KEY, ScreenArea.sizePercent(preferences));
        settings.put(ScreenArea.SIZE_INCHES_KEY, (double) ScreenArea.sizeInches(preferences));
        settings.put(ScreenArea.TILT_KEY, (double) ScreenArea.tiltDegrees(preferences));
        settings.put(ScreenArea.OFFSET_X_KEY, ScreenArea.offsetPercent(preferences));
        settings.put(ScreenArea.OFFSET_Y_KEY, ScreenArea.verticalOffsetPercent(preferences));

        for (String optional : new String[]{Config.WALLPAPER_CHOICE_KEY, OpenOnStart.KEY,
                Config.BACKGROUND_STYLE_KEY, Config.GLASS_OPACITY_KEY, Config.ICON_SCALE_KEY,
                Config.ARABIC_FONT_KEY, Config.SHOW_CLOCK_KEY, Config.SHOW_GREETING_KEY}) {
            Object value = values.get(optional);
            if (validValue(optional, value)) settings.put(optional, value);
        }
        JSONObject root = new JSONObject();
        root.put("format", FORMAT);
        root.put("schema_version", VERSION);
        root.put("settings", settings);
        return root.toString(2);
    }

    static Map<String, Object> parse(String json) throws JSONException {
        if (json == null || json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new JSONException("Backup is empty or too large");
        }
        JSONObject root = new JSONObject(json);
        if (!FORMAT.equals(root.optString("format")) || root.optInt("schema_version", -1) != VERSION) {
            throw new JSONException("Unsupported HAIER ONE backup format");
        }
        JSONObject settings = root.optJSONObject("settings");
        if (settings == null) throw new JSONException("Missing settings object");

        Map<String, Object> result = new LinkedHashMap<>();
        java.util.Iterator<String> keys = settings.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            if (!KEYS.contains(key)) throw new JSONException("Unknown setting: " + key);
            Object value = settings.get(key);
            if (!validValue(key, value)) throw new JSONException("Invalid value for " + key);
            result.put(key, value);
        }
        for (String required : new String[]{"columns", Config.ROWS_BELOW_DOCK_KEY,
                Config.DOCK_OPACITY_KEY, Config.CLOCK_FORMAT_KEY, "animations", "advanced_effects",
                ScreenArea.SIZE_KEY, ScreenArea.OFFSET_X_KEY}) {
            if (!result.containsKey(required)) throw new JSONException("Missing setting: " + required);
        }
        return result;
    }

    static boolean apply(SharedPreferences preferences, Map<String, Object> values) {
        if (values == null) return false;
        for (String required : new String[]{"columns", Config.ROWS_BELOW_DOCK_KEY,
                Config.DOCK_OPACITY_KEY, Config.CLOCK_FORMAT_KEY, "animations", "advanced_effects",
                ScreenArea.SIZE_KEY, ScreenArea.OFFSET_X_KEY}) {
            if (!values.containsKey(required)) return false;
        }
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (!KEYS.contains(entry.getKey()) || !validValue(entry.getKey(), entry.getValue())) return false;
        }
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : KEYS) editor.remove(key);
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
            else if (ScreenArea.SIZE_INCHES_KEY.equals(key) || ScreenArea.TILT_KEY.equals(key)) editor.putFloat(key, ((Number) value).floatValue());
            else if (value instanceof Number) editor.putInt(key, ((Number) value).intValue());
            else if (value instanceof String) editor.putString(key, (String) value);
        }
        editor.putLong(Config.SETTINGS_REVISION_KEY,
                preferences.getLong(Config.SETTINGS_REVISION_KEY, 0L) + 1L);
        return editor.commit();
    }

    static boolean validValue(String key, Object value) {
        if (value == null) return false;
        switch (key) {
            case "columns":
                return integerIn(value, 4, 7);
            case Config.ROWS_BELOW_DOCK_KEY:
                return integerIn(value, 0, 3);
            case Config.DOCK_OPACITY_KEY:
                return value instanceof Number && (integerEquals(value, 100) || integerEquals(value, 70)
                        || integerEquals(value, 50) || integerEquals(value, 30));
            case ScreenArea.SIZE_KEY:
                return integerIn(value, ScreenArea.MIN_SIZE_PERCENT, ScreenArea.MAX_SIZE_PERCENT);
            case ScreenArea.SIZE_INCHES_KEY:
                return decimalIn(value, ScreenArea.MIN_SIZE_INCHES, ScreenArea.MAX_SIZE_INCHES);
            case ScreenArea.TILT_KEY:
                return decimalIn(value, ScreenArea.MIN_TILT_DEGREES, ScreenArea.MAX_TILT_DEGREES);
            case ScreenArea.OFFSET_X_KEY:
            case ScreenArea.OFFSET_Y_KEY:
                return integerIn(value, ScreenArea.MIN_OFFSET_PERCENT, ScreenArea.MAX_OFFSET_PERCENT);
            case Config.BACKGROUND_STYLE_KEY:
                return value instanceof String && ("theme".equals(value) || "oled".equals(value) || "glass".equals(value));
            case Config.GLASS_OPACITY_KEY:
                return integerIn(value, 20, 100);
            case Config.ICON_SCALE_KEY:
                return integerIn(value, 80, 120);
            case Config.ARABIC_FONT_KEY:
                return value instanceof String && ("system".equals(value) || "naskh".equals(value));
            case Config.SHOW_CLOCK_KEY:
            case Config.SHOW_GREETING_KEY:
            case "animations":
            case "advanced_effects":
                return value instanceof Boolean;
            case Config.CLOCK_FORMAT_KEY:
                return value instanceof String && ("system".equals(value) || "12".equals(value) || "24".equals(value));
            case Config.WALLPAPER_CHOICE_KEY:
                return value instanceof String && ("none".equals(value)
                        || FILE_NAME.matcher((String) value).matches());
            case OpenOnStart.KEY:
                return value instanceof String && ( ((String) value).isEmpty()
                        || PACKAGE.matcher((String) value).matches());
            default:
                return false;
        }
    }

    private static boolean integerIn(Object value, int min, int max) {
        if (!(value instanceof Number)) return false;
        double number = ((Number) value).doubleValue();
        return number == Math.rint(number) && number >= min && number <= max;
    }

    private static boolean decimalIn(Object value, float min, float max) {
        if (!(value instanceof Number)) return false;
        double number = ((Number) value).doubleValue();
        return !Double.isNaN(number) && !Double.isInfinite(number) && number >= min && number <= max;
    }

    private static boolean integerEquals(Object value, int expected) {
        return value instanceof Number && ((Number) value).doubleValue() == expected;
    }
}
