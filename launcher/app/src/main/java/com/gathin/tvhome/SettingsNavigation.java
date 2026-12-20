package com.gathin.tvhome;

/** Physical D-pad direction mapping for the start-aligned settings sidebar. */
final class SettingsNavigation {
    static final int SECTION_COUNT = 5;
    static final int KEY_LEFT = 21;
    static final int KEY_RIGHT = 22;
    private SettingsNavigation() {}
    static int detailKey(boolean rtl) { return rtl ? KEY_LEFT : KEY_RIGHT; }
    static int sidebarKey(boolean rtl) { return rtl ? KEY_RIGHT : KEY_LEFT; }
    static int clampSection(int section) { return Math.max(0, Math.min(section, SECTION_COUNT - 1)); }
}
