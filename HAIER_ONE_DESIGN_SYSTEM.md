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
- App tiles expose one screen-reader label containing the app/card name and optional caption; duplicate visual text nodes are hidden from accessibility traversal, and empty dock slots clear recycled labels.
- Added a launcher-only Active Screen Area control with proportional Home scaling, bounded horizontal positioning, preview, reset and a 20-second Home confirmation with automatic rollback if not confirmed. It does not change Android display settings, other apps or video playback, and does not claim to turn off LCD pixels or restore image detail.
- GitHub Actions runs #14, #20, #22, #32 and #37 passed the Android build, unit tests, lint, APK-size gate and repository/docs checks. Run #37 validates the current branch head and passed 4,153 tests (84 skipped); its 621 KB release APK was uploaded as `haier-one-release-apk`.
- Remaining: complete the broader global RTL/D-pad audit; verify Arabic rendering, focus order, contrast and frame pacing with target-TV screenshots; address any device-specific defects. Automated Android build, unit-test, lint and APK-size gates have passed. Do not treat the interface as visually verified until it has been checked on the target TV.


## Depth, glass and layered artwork

- Glass is a material treatment, not a synonym for opacity or blur. A surface should retain readable content, a restrained edge highlight, a believable shadow and a clear relationship to the surface beneath it.
- Prefer native Android elevation, tonal surface separation, gradients and lightweight edge strokes. Use blur only for a bounded, justified region; never apply continuous full-screen blur to the home screen.
- Keep translucency subordinate to contrast: text, focus outlines and actionable controls must remain legible over changing artwork.
- Layered artwork follows a stable depth order: background, atmospheric treatment, hero subject, foreground accents and interactive controls. Each layer must have a purpose and must not create accidental seams when motion occurs.
- Use subtle parallax only for large decorative layers and only when it does not compete with D-pad focus. Interactive controls remain spatially stable and predictable.
- Shape or scene transitions should preserve spatial continuity. Prefer morphing or coherent movement when a lightweight native implementation is practical; do not cross-fade duplicate heavy scenes just to imitate a material effect.
- No WebGL/SDF renderer is planned for the native launcher unless profiling proves a specific user-visible benefit and the target device can sustain it within memory and frame-time budgets.

## Motion and rendering efficiency

- Decorative motion must be lifecycle-aware: stop or settle when the launcher is hidden, the display is off, or the view is detached.
- Prepare expensive artwork before it is needed; never measure masks, decode large images, or perform avoidable geometry work on the UI thread during a focus transition.
- Preserve crisp text outside any localized material effect. Any softening must be intentional, bounded and must not reduce label or focus clarity.
- Keep day/night palette changes coherent across the stage, its surrounding surface and shadows; avoid visible seams between adjacent layers.
- Validate at native output size and at enlarged crops, including corners and layer boundaries, before treating an effect as finished.


## Apple design principles translated for Android TV

Apple's design principles are used as a quality framework, not as a source of iOS/macOS control conventions. HAIER ONE remains an Android TV launcher operated primarily by a remote and D-pad.

- **Purpose:** the home screen prioritizes resume/continue, source and app access; every element must support a clear viewing or navigation task.
- **Agency:** users can rearrange and personalize supported areas, undo reversible changes, and leave settings without losing context.
- **Responsibility:** explain the effect of system-level actions; require confirmation for consequential changes and provide a recovery path.
- **Familiarity:** preserve Android TV remote conventions, Back behavior, predictable D-pad traversal and expected focus feedback.
- **Flexibility:** support Arabic RTL and English LTR deliberately, varied TV resolutions/densities, overscan-safe margins, and reduced-motion preferences.
- **Simplicity:** keep one dominant visual focus, a small number of clear levels, and progressive disclosure for advanced settings.
- **Craft:** use a coherent semantic token system, disciplined typography, consistent alignment and measured animation.
- **Delight:** reserve expressive motion and artwork for a few meaningful moments; decoration must never compete with content or remote navigation.

### TV-specific accessibility and interaction gates

- Remote-only operation is mandatory: every actionable control must be reachable by D-pad, have an unmistakable focused state, and preserve a logical traversal order.
- Focus must remain visible over bright, dark and moving artwork; never communicate selected/focused state by color alone.
- Text and controls must be sized for a living-room viewing distance. Do not transplant Apple's point sizes or touch-target dimensions from phone/desktop guidance; validate legibility on the actual 55-inch 4K panel and the active output mode.
- Arabic and English layouts must be audited independently, including mixed-direction labels, numerals, punctuation, dialogs and focus order. Keep global automatic RTL mirroring off until the complete layout audit passes.
- Respect system font scaling where supported, high-contrast needs and reduced-motion settings. Motion must not carry information by itself.
- Use semantic colors and measure actual contrast ratios for foreground/background pairs in every shipped appearance. Do not claim compliance from visual estimation.
- Settings should be grouped by user goal, with safe defaults, concise descriptions and progressive disclosure for infrequent advanced controls.
- Feedback should appear in context. Destructive or hard-to-reverse operations require a clear warning, Cancel and a recovery route; reversible personalization should prefer undo/reset.
- Keep navigation and content visually distinct. Translucent materials belong on functional floating surfaces, not behind dense text or app artwork where they reduce legibility.

### Design review sequence

Review each screen in this order: accessibility and remote operation; navigation conventions; hierarchy and semantic color; typography and RTL; motion and materials; final craft. Record measurable defects separately from aesthetic judgments. Only cite a specific Apple guideline page when its text has actually been consulted; this project currently uses the supplied skill's principles as a translated design framework, not as verified quotations from Apple's live HIG.


### Initial semantic-token contrast check

Calculated from the current sRGB hex tokens using the WCAG relative-luminance contrast formula (token-pair check only; not a full-screen accessibility certification):

| Foreground | Background | Contrast |
|---|---|---:|
| Primary text #F5F5F7 | Canvas #08080A | 18.38:1 |
| Secondary text #98989D | Canvas #08080A | 6.97:1 |
| Primary text #F5F5F7 | Surface #1C1C1E | 15.63:1 |
| Secondary text #98989D | Surface #1C1C1E | 5.93:1 |
| Primary text #F5F5F7 | Raised surface #2C2C2E | 12.80:1 |
| Secondary text #98989D | Raised surface #2C2C2E | 4.85:1 |
| Primary text #F5F5F7 | Selected surface #3A3A3C | 10.42:1 |
| Secondary text #98989D | Selected surface #3A3A3C | 3.95:1 |

The secondary-text/selected-surface pair is below 4.5:1 and must not be used for ordinary small text. Keep secondary labels off that combination or introduce a brighter selected-state secondary token before using it. The remaining pairs above exceed 4.5:1. Focus, disabled, translucent-over-artwork and other composed states still require separate measurement.


## UI Design Brain — component-pattern translation

The UI Design Brain skill is a pattern library for web interfaces. Its component catalog is a reference for interaction intent and state completeness, not a mandate to import React, Tailwind or browser-specific behavior into this native Android TV launcher.

- Select components by task: navigation for moving between destinations; cards/tiles for entities; dialogs for short focused decisions; drawers/panels for secondary detail; search for finding content; lists/tables for structured settings; toasts/snackbars for brief feedback; skeletons for genuinely asynchronous content.
- Keep one clear primary action per functional region. Use verb-led action labels and distinguish primary, secondary and destructive actions.
- Define every component's states before styling: default, focused (D-pad), selected, pressed, disabled, loading, empty, error and success as applicable. Never rely on hover as the only feedback.
- Dialogs must have an explicit safe exit, preserve context on close and return focus to the invoking control. Avoid nested dialogs; use a dedicated settings/detail screen for complex flows.
- Forms use persistent labels and explain validation errors close to the affected field. Do not make placeholder text carry the label.
- Loading placeholders should match the final content geometry; use them only when the delay is meaningful. Avoid decorative skeletons for instant local content.
- Avoid rainbow status colors, equal-weight actions, auto-advancing carousels, placeholder-only fields and tiny secondary text.
- Preserve the skill's restraint, typographic hierarchy, deliberate asymmetry and spacing rhythm, but adapt its 8 px grid to the existing Android dimension system and TV viewing distance.
- Do not transplant web-only rules such as 44 px mobile touch targets, Cmd/Ctrl+K, Escape-key behavior, hover states, or React/Tailwind stack defaults. Replace them with TV-specific D-pad focus, Back handling, remote activation, overscan-safe layout and living-room legibility.
- Keep the component vocabulary consistent across Home, app library, quick settings and system settings; do not invent a new visual pattern for every screen.


## Remote activation state

- Interactive pills and settings choices now define a short pressed state separately from persistent D-pad focus and persistent selection.
- The pressed treatment uses a restrained translucent fill and edge, while focused controls retain the high-contrast focus treatment and selected choices retain the blue selection edge.
- Selector ordering intentionally gives the brief press state priority only while the remote activation is down; it does not replace the saved selected state.


## Popup and list component pass

- Extended the semantic color roles into the module-card prompt, module-card list, input rows and status indicator.
- Input and module-card rows now distinguish pressed, focused and default surfaces; primary and secondary text selectors follow the same state so dark text is not left on a translucent dark pressed surface.
- Connected status green is named as a semantic status token rather than an inline color.
- The source-level color-reference audit for the reviewed popup/list files found no unresolved color references.


## App library and screensaver alignment

- The app-library dialog now consumes named palette roles for its header, counts, guidance, card surfaces, subtle border and added-to-Home status marker; its positive green status remains semantic rather than being mistaken for the global action accent.
- The clock screensaver uses the same canvas and text roles as the rest of HAIER ONE instead of carrying a separate set of inline color literals.
- The reviewed AppLibraryDialog, library-check vector and clock layout have no remaining inline hex colors or unresolved color-resource references.


## Reorder and dynamic header accents

- The reorder-mode glass tint is now a named `one_accent_reorder` semantic token, keeping its distinct lighter blue without embedding a raw color in activity logic.
- The optional white-header mode resolves its date and divider colors through the shared white text role; popup separators use the shared subtle-border role.
- These are resource-centralization changes only: reorder key handling, focus behavior, and header layout remain unchanged.


## Home metadata and indicator roles

- Hero recency metadata, selected/idle hero dots, race pager dots, and the upcoming race-session label use the shared white/muted text roles instead of local white literals.
- This keeps the intended contrast hierarchy while leaving cinematic scrim/glow gradients, theme-provided accents, and extracted app-icon colors intentionally dynamic.
