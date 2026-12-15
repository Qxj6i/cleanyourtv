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
| one_border_focus | Soft white focus edge |

## Typography and Arabic

- Do not assume Outfit contains Arabic glyphs.
- Arabic locale resources use Android native sans-serif so shaping and glyph fallback are handled by the device.
- Latin typeface selection remains open pending side-by-side rendering on the target TV.
- Do not bundle Apple's SF fonts or other proprietary fonts without a valid redistribution license.
- Arabic support is not complete until layout direction, punctuation, mixed Arabic/Latin strings, numerals, and D-pad traversal are visually tested. Font fallback alone does not establish RTL correctness.

## Motion principles

- Motion communicates focus and spatial continuity; it must not delay input.
- D-pad navigation should feel immediate, with short settle times and no long decorative transitions.
- Use one coherent focus response: scale/lift plus a matching highlight surface.
- Avoid stacking scale, large blur, parallax and opacity effects on the same element.
- Reduced-motion mode must remove overshoot and shorten transitions.
- Cancel or reuse in-flight animations when focus changes rapidly.
- Measure frame pacing and input response on the actual TV before tuning spring constants.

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

- Added semantic graphite/blue tokens and applied them to the app canvas, app tiles, glass panel and settings focus background.
- Added an Arabic-locale font resource mapping to native Android sans-serif families.
- Remaining: audit global RTL behavior; rebuild the home composition; unify component spacing/radii; refine focus motion after measuring the current implementation; verify with build and device screenshots.
