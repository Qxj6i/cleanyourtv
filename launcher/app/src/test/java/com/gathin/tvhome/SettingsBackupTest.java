package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SettingsBackupTest {
    @Test
    public void validatesLayoutAndDisplayRanges() {
        assertTrue(SettingsBackup.validValue("columns", 4));
        assertTrue(SettingsBackup.validValue("columns", 7));
        assertFalse(SettingsBackup.validValue("columns", 8));
        assertTrue(SettingsBackup.validValue(Config.ROWS_BELOW_DOCK_KEY, 3));
        assertFalse(SettingsBackup.validValue(Config.ROWS_BELOW_DOCK_KEY, -1));
        assertTrue(SettingsBackup.validValue(Config.DOCK_OPACITY_KEY, 70));
        assertFalse(SettingsBackup.validValue(Config.DOCK_OPACITY_KEY, 75));
        assertTrue(SettingsBackup.validValue(ScreenArea.SIZE_KEY, 50));
        assertTrue(SettingsBackup.validValue(ScreenArea.SIZE_KEY, 49));
        assertTrue(SettingsBackup.validValue(ScreenArea.SIZE_INCHES_KEY, 32.0));
        assertTrue(SettingsBackup.validValue(ScreenArea.SIZE_INCHES_KEY, 27.0));
        assertFalse(SettingsBackup.validValue(ScreenArea.SIZE_INCHES_KEY, 26.9));
        assertTrue(SettingsBackup.validValue(ScreenArea.TILT_KEY, -25.0));
        assertTrue(SettingsBackup.validValue(ScreenArea.TILT_KEY, 25.0));
        assertFalse(SettingsBackup.validValue(ScreenArea.TILT_KEY, 25.1));
        assertTrue(SettingsBackup.validValue(ScreenArea.OFFSET_X_KEY, -100));
        assertFalse(SettingsBackup.validValue(ScreenArea.OFFSET_X_KEY, 101));
        assertTrue(SettingsBackup.validValue(ScreenArea.OFFSET_Y_KEY, -100));
        assertTrue(SettingsBackup.validValue(Config.BACKGROUND_STYLE_KEY, "oled"));
        assertTrue(SettingsBackup.validValue(Config.BACKGROUND_STYLE_KEY, "glass"));
        assertFalse(SettingsBackup.validValue(Config.BACKGROUND_STYLE_KEY, "image"));
        assertTrue(SettingsBackup.validValue(Config.GLASS_OPACITY_KEY, 72));
        assertFalse(SettingsBackup.validValue(Config.GLASS_OPACITY_KEY, 101));
        assertTrue(SettingsBackup.validValue(Config.ICON_SCALE_KEY, 110));
        assertFalse(SettingsBackup.validValue(Config.ICON_SCALE_KEY, 121));
        assertTrue(SettingsBackup.validValue(Config.ARABIC_FONT_KEY, "naskh"));
        assertTrue(SettingsBackup.validValue(Config.SHOW_CLOCK_KEY, false));
        assertTrue(SettingsBackup.validValue(Config.SHOW_GREETING_KEY, true));
        assertTrue(SettingsBackup.validValue(Config.BACKGROUND_STYLE_KEY, "theme"));
        assertEquals(48, AppAdapter.scaledIconSizePx(48, 100));
        assertEquals(58, AppAdapter.scaledIconSizePx(48, 120));
        assertEquals(38, AppAdapter.scaledIconSizePx(48, 80));
    }

    @Test
    public void validatesOnlyKnownAppearanceChoices() {
        assertTrue(SettingsBackup.validValue(Config.CLOCK_FORMAT_KEY, "system"));
        assertTrue(SettingsBackup.validValue(Config.CLOCK_FORMAT_KEY, "24"));
        assertFalse(SettingsBackup.validValue(Config.CLOCK_FORMAT_KEY, "25"));
        assertTrue(SettingsBackup.validValue(Config.WALLPAPER_CHOICE_KEY, "none"));
        assertTrue(SettingsBackup.validValue(Config.WALLPAPER_CHOICE_KEY, "dusk-wallpaper.jpg"));
        assertFalse(SettingsBackup.validValue(Config.WALLPAPER_CHOICE_KEY, "../config.json"));
        assertTrue(SettingsBackup.validValue("animations", true));
        assertFalse(SettingsBackup.validValue("advanced_effects", "true"));
    }

    @Test
    public void validatesOpenOnStartPackageWithoutPaths() {
        assertTrue(SettingsBackup.validValue(OpenOnStart.KEY, "com.example.tv"));
        assertTrue(SettingsBackup.validValue(OpenOnStart.KEY, ""));
        assertFalse(SettingsBackup.validValue(OpenOnStart.KEY, "com.example/Activity"));
        assertFalse(SettingsBackup.validValue("unexpected_key", "value"));
    }
}
