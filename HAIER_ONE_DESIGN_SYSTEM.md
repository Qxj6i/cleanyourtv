# HAIER ONE — Visual Design System

Status: implementation direction, 2026-12-15

## Design intent

Build an original Android TV interface informed by the restraint, hierarchy, spatial depth and focus clarity of Apple tvOS. This is a quality reference, not a reproduction of Apple's proprietary interface, assets, typefaces or animations.

The interface should feel calm at viewing distance, immediate with a remote, and light enough for a TV with approximately 1.7 GiB RAM.

## Visual language

- **Canvas:** near-black graphite, not blue-black.
- **Surfaces:** neutral charcoal layers with small luminance steps; use translucency sparingly.
- **Accent:** system blue is an action/focus cue, not a decorative wash across the whole screen.
- **Focus:** one unmistakable focused state, bright edge and restrained lift/scale; no multiple competing glows.
- **Typography:** strong hierarchy, generous line-height, short labels, tabular numerals for clocks and metrics.
- **Composition:** generous negative space, consistent alignment, a clear hero/focus region, compact utility shelf and calm app grid.
- **Imagery:** high-quality cinematic stills with controlled scrims; never let artwork compromise label contrast.
- **Shape:** consistent rounded geometry; radius should reflect component scale, not vary randomly.

## Initial semantic tokens

| Token | Direction |
|---|---|
| one_canvas | Near-black #08080A |
| one_surface | Graphite #1C1C1E |
| one_surface_raised | Raised charcoal #2C2C2E |
| one_surface_selected | Selected graphite #3A3A3C |
| one_text_primary | Soft white #F5F5F7 |
| one_text_secondary | Neutral gray #98989D |
| one_accent | System blue #0A84FF |
| one_accent_active | Active reorder blue with controlled translucency |
| one_text_on_focus | Dark text on the light focused top-bar surface |
| one_border_focus | Soft white focus edge |

## Typography and Arabic

- Do not assume Outfit contains Arabic glyphs.
- Arabic locale resources use Android native sans-serif so shaping and glyph fallback are handled by the device.
- Arabic now explicitly enables the existing RTL app-grid and menu-bar paths, matching the project's tested Hebrew layout mechanism; global automatic RTL mirroring remains off until the rest of the layouts are audited.
- Latin typeface selection remains open pending side-by-side rendering on the target TV.
- Do not bundle Apple's SF fonts or other proprietary fonts without a valid redistribution license.
- Arabic support is not complete until punctuation, mixed Arabic/Latin strings, numerals, popups, and D-pad traversal are visually tested. Resource-direction flags are a source-level foundation, not proof of correct rendering.

## Motion principles

- Motion communicates focus and spatial continuity; it must not delay input.
- Treat D-pad navigation as a high-frequency interaction: no default bounce, no long transition, and no animation that blocks the next key.
- Use one coherent focus response: restrained scale plus a matching highlight surface; keep the focus indicator and tile motion synchronized.
- The glass highlight uses independent X/Y springs and retargets with `animateToFinalPosition`, so rapid focus changes continue from the current presentation rather than restarting a scripted keyframe.
- Normal focus timings are bounded to 180 ms in, 140 ms out, and 160 ms for the label; advanced banner scaling is capped at 180 ms. Reduced motion remains capped at 90 ms.
- Focus overshoot is now off by default for the Haier-oriented fork profile; it remains an explicit config/theme opt-in for later experimentation.
- Avoid stacking scale, large blur, parallax and opacity effects on the same element. Avoid animating layout dimensions or adding a motion dependency.
- Measure frame pacing and input response on the actual TV before any further spring tuning.

## Remote-first interaction

- Every interactive control is reachable by D-pad and actionable by OK.
- Back always has a predictable destination; Home behavior remains stock until a separately approved handover.
- Focus is visible at 1080p and 4K output and never clipped at screen edges.
- Settings changes preview immediately where safe and always provide cancel/reset for consequential display changes.

## Performance and accessibility gates

- No continuous blur or permanent polling on the home screen.
- Prefer cached artwork, bounded image sizes and native drawing.
- Verify contrast and readable type at normal couch distance.
- Support reduced motion, clear focus, Arabic strings and screen-reader labels.
- A design change is not complete until it builds, passes tests, and is checked on the target TV.

## Current implementation

- Added semantic graphite/blue tokens and applied them to the app canvas, app tiles, glass panel, settings focus background and top-bar focus/text states.
- Rebuilt the launcher-settings typography hierarchy with shared title, section, hint and choice styles; Arabic resolves those styles through the native-sans font mapping.
- Added an Arabic-locale font resource mapping to native Android sans-serif families and enabled the existing explicit RTL menu/grid behavior for Arabic without turning on global automatic mirroring.
- Audited the existing focus path: the highlight already uses separate, retargetable X/Y springs; tile focus previously used a 260 ms default zoom with overshoot enabled by default.
- Changed the Haier-oriented default to no focus overshoot and bounded normal focus/label/banner timings to 180/140/160/180 ms. Added a unit test for the timing budget.
- Build, lint and unit-test execution are still unverified because GitHub Actions has not started a run for the open draft PR.
- Remaining: audit global RTL behavior; rebuild the home composition; unify component spacing/radii; verify Arabic rendering and focus behavior with device screenshots; obtain a successful CI build before any TV installation.
