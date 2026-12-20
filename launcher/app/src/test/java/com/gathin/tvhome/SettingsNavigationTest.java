package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SettingsNavigationTest {
    @Test public void mapsPhysicalDirectionsForLeftToRightLayout() {
        assertEquals(SettingsNavigation.KEY_RIGHT, SettingsNavigation.detailKey(false));
        assertEquals(SettingsNavigation.KEY_LEFT, SettingsNavigation.sidebarKey(false));
    }
    @Test public void mapsPhysicalDirectionsForRightToLeftLayout() {
        assertEquals(SettingsNavigation.KEY_LEFT, SettingsNavigation.detailKey(true));
        assertEquals(SettingsNavigation.KEY_RIGHT, SettingsNavigation.sidebarKey(true));
    }
    @Test public void keepsFiveStableCategoriesAndClampsSelection() {
        assertEquals(5, SettingsNavigation.SECTION_COUNT);
        assertEquals(0, SettingsNavigation.clampSection(-1));
        assertEquals(4, SettingsNavigation.clampSection(5));
        assertEquals(3, SettingsNavigation.clampSection(3));
    }
}
