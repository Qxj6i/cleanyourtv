# HAIER ONE Settings — Split View

The native launcher settings screen uses a start-aligned 32/68 split: a persistent category rail and a vertically scrolling detail pane. The root follows the locale direction, so the rail appears on the right in RTL and on the left in LTR.

## Categories

1. Display / ONE Display — home grid, dock, clock and active screen area.
2. Appearance Studio — wallpaper, theme studio, motion and theme reset.
3. Sound & Remote — navigation sounds, system sound settings and opt-in ONE Remote.
4. ONE Prayer — prayer location, local alerts and overlay access.
5. System & HDMI — default home, input-source switcher, TV settings, diagnostics and backup.

## D-pad focus contract

- Up/down moves through the category rail; focusing a category selects its detail group.
- The physical D-pad direction from the rail into details is right in LTR and left in RTL.
- The opposite direction from the detail pane returns to the selected category when no in-pane horizontal target exists.
- Focused detail controls scroll into view; category changes return the detail pane to its top.
- Direction mapping and category bounds are covered by SettingsNavigationTest.

The screen uses native Android Views, the bundled IBM Plex Sans Arabic font and existing glass/focus resources. It does not change HOME resolution, system packages, TV display settings, ambient-glow rendering, Spring Scale motion or the volume HUD.
