# HAIER ONE — Product Blueprint

Status: planning baseline, 2026-12-15  
Target device: Haier Android TV FF Pro (device `daan`, platform `m7632`, Android 14 / API 34, approximately 1.74 GiB RAM).

## Product intent

Turn the existing CleanYourTV native Android TV launcher into **HAIER ONE**: a complete, coherent TV experience with a distinct identity. Apple TV / tvOS is a quality reference for restraint, hierarchy, focus behavior and motion—not a visual copy target.

The fork is the starting point, not the product boundary. Preserve proven TV compatibility and low-resource engineering; replace or extend the presentation and product architecture where justified.

## Non-negotiable engineering principles

1. **Protect the stock TV experience.** Never disable, replace, or change the HOME resolver as part of a build or test. Keep the stock launcher available and provide a reversible, user-confirmed handover only after independent validation.
2. **No device-cleanup automation in the HAIER ONE build path.** Do not run debloat, package-disable, watchdog, accessibility-helper, or copied CleanYourTV installation scripts on the target TV.
3. **Feature-detect, do not assume.** Haier vendor APIs, HDMI/input actions, remote key mappings, picture controls and system permissions must be probed safely and treated as optional capabilities.
4. **Measure performance on the actual hardware.** Avoid permanent background polling, expensive blur, oversized bitmaps, unnecessary services, and animation work while the launcher is not visible.
5. **Remote-first and accessible.** Every essential control must be reachable by D-pad/OK/Back, with clear focus, legible type, RTL support, and reduced-motion options.
6. **Small, reviewable changes.** Work on `haier-one/development`, keep `main` untouched, run CI, inspect diffs and produce a release APK artifact before any TV installation.
7. **Respect upstream licensing.** The current base is MIT-licensed; retain required notices and track the license of every imported asset or component.

## Product pillars

### 1. HAIER ONE Home
- Rebuild the home information hierarchy: restrained top status area, contextual hero/focus region, curated dock, flexible app library and optional content modules.
- Premium dark-first visual system with balanced light mode; carefully controlled accent palettes, gradients, translucency and depth.
- Typography system with high-quality Arabic and Latin families, correct RTL shaping, optical sizing and consistent weights. Do not assume the current Outfit font covers Arabic.
- Focus-driven motion: spring focus transitions, subtle scale/elevation, parallax only where useful, graceful entry/exit, and a global reduced-motion mode.
- User-controlled app pinning, ordering, folders/categories, hide/show, favorites and per-profile layout.

### 2. Design system and personalization
- Central design tokens for color, spacing, radii, elevation, typography, focus, motion and surfaces.
- Preset identities plus user customization: accent color, wallpaper, contrast, transparency, density, card shape, dock style and animation intensity.
- Settings changes apply immediately and persist safely; export/import configuration with validation and rollback.
- Arabic/English language support, RTL-aware layouts, regional date/time formatting.

### 3. Control Center and Settings Center
- A fast overlay for connectivity status, display shortcuts, sound, sleep timer, screen mode, accessibility and recently used controls.
- A structured HAIER ONE settings center with search, categories, clear descriptions, live previews and reset/undo.
- Distinguish launcher-level preferences from Android/Haier system settings. Never present a simulated control as a system-wide control.

### 4. Active Screen Area — signature feature
- A calibration workspace with a live frame and adjustable width, height, horizontal offset and vertical offset.
- Save named profiles (e.g. full panel, cinema, compact) and restore defaults instantly.
- Clearly label the scope: launcher-only safe-area framing versus genuine system/display overscan. Only expose system-wide adjustment when a verified supported API exists.
- Explain that shrinking the active picture may reduce effective detail and does not switch off LCD pixels; do not claim sharpness can be restored beyond source/display limits.
- Add preview, confirm/cancel and automatic rollback if the user cannot confirm the new framing.

### 5. Smart features
- Contextual app suggestions and recently used apps, all locally processed where possible and user-controllable.
- Search across installed apps, settings shortcuts and supported content providers.
- Screensaver and ambient modes with clock, date, weather only when configured, photo rotation and burn-in-conscious movement.
- App usage insights, storage/memory status on demand, network diagnostics and safe maintenance guidance.
- Optional automation recipes (time-based home layout, launch preferred app, quiet hours) with explicit permissions and clear off switches.
- HAIER Intelligence can later translate natural-language requests into proposed settings changes; require preview and approval before applying any sensitive or system-level action.

### 6. Performance and reliability
- Keep the core launcher native Java for the current base; avoid adding a heavyweight cross-platform runtime without a measured benefit.
- Use lifecycle-aware work, cached app metadata, incremental package-change refresh, bounded image decoding and memory-pressure handling.
- Profile startup, idle RAM, frame pacing, input latency and APK size on the FF Pro. Establish baseline and regression budgets before optimization claims.
- No network calls or analytics in the core home screen. Any optional network feature must be explicit, minimal and documented.

## Architecture direction

- **Core Home:** app discovery, navigation, focus, launch and lifecycle.
- **Design System:** theme tokens, typography, surfaces, focus and motion.
- **Preferences:** versioned schema, migrations, import/export and recovery.
- **Device Capability Layer:** read-only feature probes and vendor-specific adapters behind interfaces.
- **Display Area Module:** launcher safe-area implementation first; vendor/system integration only after proof.
- **Control Center / Settings Center:** modular, lazy-created overlays.
- **Intelligence / Automation:** later opt-in layer, isolated from core startup and permissions.
- **Build & QA:** GitHub Actions builds, unit/lint checks, APK artifact, manifest/permission review and release notes.

## Delivery sequence

### Phase 0 — Audit and safe foundation
- Record upstream commit, branch and license.
- Map launcher screens, settings, theme/config schema, services, permissions, build workflow and existing tests.
- Identify which existing features are reusable, redundant, risky or device-specific.
- Add HAIER ONE product documentation and a build path that does not run TV cleanup scripts.

### Phase 1 — Visual foundation
- Define visual tokens, Arabic/Latin typography, focus states and motion rules.
- Redesign Home and settings surfaces in small, reviewable slices.
- Preserve D-pad behavior and add screenshot/preview evidence where practical.

### Phase 2 — Product experience
- Control Center, Settings Center, app organization, search, screensaver and profile management.
- Validate every feature against Android TV APIs and actual remote behavior.

### Phase 3 — Active Screen Area
- Deliver launcher-level safe-area calibration with profiles and rollback.
- Research genuine system-wide display/overscan controls separately; implement only if Haier exposes a verified supported interface.
- Initial safe implementation: Home-only uniform scaling (50–100%) with a bounded horizontal offset, live preview, apply/reset, a 20-second Home confirmation and automatic rollback on timeout. It does not affect other apps or video playback and makes no claim about LCD pixel power or restoring lost detail.

### Phase 4 — Intelligence and polish
- Opt-in contextual assistance, automation and HAIER Intelligence with permission boundaries.
- Performance tuning and device-specific QA.

### Phase 5 — Controlled TV validation
- Produce signed debug/release APK through CI.
- Install as a normal sideloaded app while retaining the original launcher and HOME resolver.
- Test app launch, D-pad, Back/Home behavior, sleep/wake, reboot, Arabic, settings and rollback.
- Only consider a default-home handover after all checks pass and the user explicitly approves.

## Acceptance gates

A feature is not considered complete because it compiles. It must:
- build and pass relevant tests;
- work with a TV remote and 1080p/4K display density configurations;
- support Arabic/RTL where text is shown;
- have bounded resource use and no unnecessary background work;
- degrade safely when a vendor API or permission is unavailable;
- have a clear user-facing explanation and a way to undo changes;
- avoid changing system packages, permissions or HOME defaults without explicit approval.

## Current repository audit — initial findings

- The project is a native Java Android application, compile/target SDK 34, min SDK 26, Java 17, with AndroidX RecyclerView and DynamicAnimation.
- Existing UI already has a dock, app grid, ambient glow, spring motion, themes/config overlays, app library, inputs, quick settings, screensaver and Arabic string resources.
- Existing font resources are Outfit variants; Arabic glyph coverage and fallback quality need visual verification before choosing the final Arabic typeface.
- The generic source manifest declares six reviewed permissions: `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `MODIFY_AUDIO_SETTINGS`, `WRITE_SECURE_SETTINGS`, `RECEIVE_BOOT_COMPLETED` and YaOS's `ACCESS_TV_SOURCE`. The Haier release overlay strips the three compatibility-only grants (`WRITE_SECURE_SETTINGS`, `RECEIVE_BOOT_COMPLETED`, `ACCESS_TV_SOURCE`); CI checks the compiled APK also has no `INTERNET` permission. The Home volume HUD retains `MODIFY_AUDIO_SETTINGS`, and the network pill retains network-state visibility only.
- Existing build workflow runs unit tests, lint and release APK build. It also includes unrelated maintenance/debloat tooling in the repository; HAIER ONE CI and TV test instructions must never invoke those tools.
- The current upstream launcher has a HOME intent filter. HAIER ONE testing must not make it the default HOME or disable the stock launcher automatically.
- Phase 1 implementation is underway on `haier-one/development`: semantic graphite/blue tokens are applied to the canvas, app tiles, glass, settings and top-bar focus states; Arabic locale uses native sans-serif mapping; the design-system specification records the visual and motion rules.
- The focus path audit found an existing retargetable X/Y spring highlight, but default tile focus used a 260 ms zoom with overshoot. The Haier-oriented defaults now disable overshoot and use 180 ms focus-in, 140 ms focus-out, 160 ms label and 180 ms advanced-banner timings, with a unit-test budget.
- Arabic now enables the existing explicit RTL app-grid and menu-bar paths; automatic global RTL mirroring remains disabled pending a full layout audit.
- These source-level changes leave HOME resolution, manifest permissions and TV package states untouched. GitHub Actions run #37 passed the current branch head, including Android build, unit tests, lint, README tables and repository/docs checks (4,153 tests, 84 skipped). A 621 KB release APK was uploaded; target-TV visual verification remains outstanding.


## Layered visual effects — implementation constraints

The visual direction now includes principles from layered illustration, tactile motion and physically informed glass:
- Separate hero artwork into a small, deliberate depth stack; keep the composition and focal hierarchy stable while adding restrained parallax.
- Treat glass as a material with edge response, controlled reflection/highlight, shadow and readable content—not as a translucent rectangle with a blur.
- Keep decorative rendering bounded to visible regions and stop it when offscreen or when the launcher is not active.
- Precompute or cache any costly visual data away from the UI thread. Never block remote input while preparing the next visual state.
- Prefer Android-native rendering primitives for the current Java launcher. WebGL2 raymarching, worker-based distance-field pipelines and browser animation loops are reference techniques, not dependencies to import into this low-memory Android TV build.
- A visual effect must pass readability, focus-navigation, frame-pacing and memory checks on the target TV before adoption.


## Apple design quality framework

The Apple Design skill is adopted as a translated design-review framework, not as a mandate to reproduce iOS/macOS UI. HAIER ONE must remain native to Android TV:
- Prioritize remote/D-pad reachability, persistent focus visibility, predictable Back behavior and logical focus order over touch-first patterns.
- Design for living-room legibility and the actual television output mode; do not reuse Apple phone/desktop point sizes or touch-target dimensions without TV-specific validation.
- Treat Arabic RTL and English LTR as separate audit cases; include mixed-direction strings, numerals, punctuation, dialogs and focus traversal.
- Apply purpose, agency, responsibility, familiarity, flexibility, simplicity, craft and delight as review questions for each major screen.
- Measure text contrast from actual semantic tokens in every appearance; never certify contrast by visual guess.
- Use progressive disclosure, contextual feedback, reversible personalization and explicit confirmation/recovery for consequential system actions.
- Review in this order: accessibility/remote operation, navigation, visual hierarchy, typography/RTL, motion/materials, craft.
- Do not cite Apple HIG wording or claim current-HIG verification unless the specific reference page has been opened and checked.


## UI Design Brain — native TV component standards

Use the UI Design Brain component catalog as a pattern reference for the launcher, not as a web stack requirement:
- Choose patterns by user task and keep a consistent component vocabulary across Home, app library and settings.
- Specify relevant states for every interactive component: default, D-pad focused, selected, pressed, disabled, loading, empty, error and success.
- Maintain clear primary/secondary/destructive action hierarchy and verb-led labels.
- Dialogs need a safe exit, context preservation and focus restoration; complex flows belong in a screen or panel, not nested dialogs.
- Forms require persistent labels and contextual validation; placeholders are hints only.
- Use layout-matched loading placeholders only for meaningful asynchronous waits; avoid unnecessary spinners or skeletons.
- Avoid rainbow status colors, equal-weight actions, auto-advancing carousels and decorative UI with no task.
- Translate spacing rhythm to Android dimensions and television viewing distance. Do not copy web defaults such as React/Tailwind, 44 px mobile touch targets, hover-only feedback, Cmd/Ctrl+K or desktop Escape conventions.
- TV-specific equivalents are D-pad reachability, visible focus, predictable Back behavior, remote activation and overscan-safe margins.


## Component-state implementation note

The first interaction-state pass now distinguishes transient remote activation from D-pad focus and persistent selection in the top-bar pills and launcher-settings choices. This is a visual feedback refinement only; it does not change focus traversal, selection persistence, key handling or HOME behavior. Validation on the target remote remains required.


## Popup and list visual consistency

The semantic palette and interaction-state treatment now cover the module-card prompt, module-card list, input rows and connected-state dot in addition to Home, app tiles, settings choices and top-bar pills. Pressed list rows switch both their surface and text roles together to preserve contrast. The current head passes Android build/lint/unit tests and repository/docs CI; target-TV visual verification remains required.


## App library and clock surfaces

The app library's dynamic card styling and added-to-Home indicator now use named semantic resources, while retaining a separate positive-status green. The clock screensaver's canvas and text also use the shared palette. These changes are styling-only and do not alter app launch, library selection, screensaver timing or lifecycle behavior.


## Reorder and header color roles

Reorder mode has a dedicated semantic accent token because its lighter blue is intentionally distinct from the primary action blue. The optional white-header variant and popup separators now resolve their colors from shared semantic resources. No navigation, persistence, or HOME behavior is changed by this color-centralization pass.


## CI activation checkpoint (2026-12-15)

The launcher CI workflow runs on pushes to `haier-one/**` and pull requests. The latest fully green run (#37) validated the current branch head: Android unit tests, lint, release build, APK-size gate, README tables, and repository/docs checks all passed. The release APK is retained as a 14-day GitHub Actions artifact. CI success does not replace visual, remote-navigation, RTL or frame-pacing checks on the target TV.


## Home indicator color audit

Home metadata and pagination indicators now resolve their white/muted text colors through semantic resources. Dynamic artwork scrims, ambient gradients, and per-app icon colors remain locally computed by design; they are not static UI text roles and should not be flattened into the semantic palette.


## Baseline validation checkpoint — 2026-12-17

- Branch: `haier-one/development`; source head before this hardening pass: `2cb834708a1917be06a011825e91a29e451d5f04`.
- GitHub Actions run [#50131251843](https://github.com/Qxj6i/cleanyourtv/actions/runs/50131251843) completed successfully in all three jobs: Android build/unit tests/lint/release gates, README tables, and lists/tools/docs.
- The resulting APK was 646,765 bytes against the 655,360-byte CI ceiling (8,595 bytes of remaining headroom). Keep future resources and dependencies lean; avoid adding bundled font families or heavyweight visual assets before measuring.
- The artifact was signed with an ephemeral CI debug key, not a persistent owner-managed key. It is a validation artifact only and must not be treated as a safe in-place update.
- CI success proves build-time and source-level checks, not target-TV behavior. D-pad/remote behavior, actual Arabic shaping, couch-distance readability, frame pacing, Home resolver behavior and sleep/wake/reboot still require controlled validation on the FF Pro while the stock Haier launcher remains enabled.
- New security hardening added after this checkpoint must pass a fresh CI run before its APK is considered validated.


## Status update — 2026-12-17

- Current development head at this checkpoint: `3923f28d0da13fad1738818e054025d4e96b680b`.
- GitHub Actions run [50142061550](https://github.com/Qxj6i/cleanyourtv/actions/runs/50142061550) completed successfully. Android build, unit tests, lint, APK size gate, compiled release manifest/permission gate, release metadata verification, repository list/tool/docs suite all passed.
- Release APK measured 631 KB (the CI hard limit is 640 KiB / 655,360 bytes). It remains a deliberately small build; avoid large font bundles or heavyweight visual libraries until the APK budget is expanded intentionally.
- The latest trusted push log shows `HAIER_ONE_KEYSTORE_BASE64` empty. Therefore this artifact uses the runner-generated debug key. It is not a persistent owner-signed update and must not be installed over an existing package unless its certificate is proven identical.
- Release artifact SHA-256: `713ebc08806ca4d0a934c8f9c42b9248709687721084fb7d5c10755ef5fdd537`. Signing certificate SHA-256: `9cfa2dba7e86704d9c48c6c8ccb1818d99948a6558d148f29dddb315c5c7455c`.
- Physical FF Pro validation remains outstanding: remote key matrix, HOME resolver behavior, HDMI/input transitions, sleep/wake/reboot, Arabic typography and focus/motion visual review. See the [device validation checklist](docs/haier-one-device-validation.md). Do not claim device QA from CI.
- A phone-only Termux signing-key procedure and owner-secret setup are documented in `docs/haier-one-signing.md`. The owner must create and retain the key and add the four GitHub Actions secrets; no private key or password is stored in the repository.
- The project remains an Android TV launcher, not firmware or a replacement Android OS. The stock Haier launcher and HOME resolver must remain unchanged until explicit owner approval after device validation.
- Deferred feature candidates remain separate from this foundation: phone remote, casting/mirroring, on-screen translation, prayer/notification overlay over HDMI, and any genuine panel-level size/sharpness control. Each needs its own capability investigation and acceptance tests.
