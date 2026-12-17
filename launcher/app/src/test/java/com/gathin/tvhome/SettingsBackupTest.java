package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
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
        assertFalse(SettingsBackup.validValue(ScreenArea.SIZE_KEY, 49));
        assertTrue(SettingsBackup.validValue(ScreenArea.OFFSET_X_KEY, -100));
        assertFalse(SettingsBackup.validValue(ScreenArea.OFFSET_X_KEY, 101));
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
