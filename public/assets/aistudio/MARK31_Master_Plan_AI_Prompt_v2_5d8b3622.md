# MARK 31 — Master Product Plan & AI Development Prompt

**Document type:** Single source of truth for product requirements, architecture, permissions, security, and phased implementation  
**Project:** MARK 31 Android Launcher  
**Date:** 2 December 2026  
**Status:** PLANNING ONLY — no application source code has been implemented or verified by this document.
**Revision:** v2 — Home Screen design decision, dual-agent workflow, Google AI Studio constraints, and low-latency performance plan added.

> **For the developer:** This file is the single source of truth, not a one-shot command to generate the entire app. Give it to the coding agent together with the actual project. Start with **Phase 0 audit only**. Approve and implement one phase at a time. Keep VS Code/local Git as the canonical source repository; use Google AI Studio according to the Android-specific limitations in Part K.

## Hindi summary

यह MARK 31 का consolidated Master Plan है। इसमें अब तक तय किए गए Home, Privacy, Themes, Customization, Liquid Glass, Widgets, Control Center, Wallpapers, Ghost Vault, Second Space, Unified Island, Notification Banners, Avi AI hook, Permissions Center, Security और Launcher Recovery की आवश्यकताएँ एक जगह रखी गई हैं।

**अभी केवल योजना तैयार है।** कोई APK नहीं बनी, कोई फोन Permission सक्रिय नहीं की गई, और किसी मौजूदा Project File को बदला नहीं गया है।

---

# PART A — MASTER INSTRUCTIONS FOR EVERY CODING AI

## A1. Role and objective

Act as a senior Android platform engineer, launcher architect, Kotlin/Jetpack Compose developer, security reviewer, and test engineer. Build **MARK 31**, a native Android home-screen replacement, using original code and original/licensed assets.

The product is a genuine Android application, not a web mockup. Use Kotlin, Jetpack Compose, Material 3 as a base, MVVM + StateFlow, Room/DataStore, and the project's existing dependency-injection approach.

- **Minimum Android version:** API 26 (Android 8.0).
- **Compile SDK and Target SDK:** choose the latest stable SDK available at the actual implementation date; verify release status from official Android documentation. Do not hard-code an outdated SDK based on this planning document.
- **Architecture:** preserve the current project's architecture. Prefer the existing Hilt/manual DI choice; do not migrate DI without a written reason and approval.
- **Network:** offline-first. No developer-owned backend, cloud database, analytics, advertising tracker, telemetry, remote configuration, or hidden upload of device data.
- **Brand:** app name remains **MARK 31** unless the developer explicitly changes it.

## A2. Absolute project-preservation rules

1. Treat the existing Android project as the source of truth. Before editing, inspect the full project tree, Gradle files, Manifest, package names, navigation, theme, DI, DataStore/Room, haptic utilities, gesture code, and any existing `feature/island` package.
2. Do not rewrite, rename, delete, replace, or migrate existing modules just to fit a preferred template.
3. If `feature/island` already exists, reuse it. Do not create a second Island engine.
4. Reuse the existing Glass/Theme system, spring animation helpers, haptic helper, settings navigation, permission infrastructure, and repositories where available.
5. Before each phase, list every file to be added and every existing file to be modified, with the reason for each modification. Keep the modified-file list minimal.
6. Preserve the current Git state. Recommend a branch or backup before changes. Never overwrite the only working copy.
7. Deliver complete, compile-ready contents for every changed file. Do not provide partial snippets that require guessing where to insert them.
8. Work one phase at a time. Build and test the phase before beginning the next. Do not silently skip a feature or mark a feature complete merely because its screen renders.
9. Do not leave TODOs, fake APIs, placeholder implementations, dead buttons, or claims that an untested feature works.
10. If a requested capability is blocked by Android, say exactly why and implement the closest legitimate fallback. Do not bypass platform security or pretend an ordinary app has system privileges.
11. Do not replace a native Android implementation with React, HTML, or a WebView. If Google AI Studio cannot create/build the native Gradle project in its current environment, explain the limitation and provide native Kotlin project files for Android Studio/Gradle instead.
12. Do not start coding until the developer has reviewed the project audit and approved the proposed first phase.

## A3. Mandatory research-before-code rule

Before using any Android API, permission, role, service, setting intent, or Gradle library:

- Verify the current official Android Developers documentation.
- Record the API level introduced, protection/access type, prerequisites, behavior changes, and fallback.
- For Google Play-sensitive items, check the current Play policy even though the first release is private/sideloaded.
- Never infer that user consent can grant a signature, privileged, internal, or OEM-only capability.
- Pin stable dependencies compatible with the project's Kotlin, AGP, Gradle, and compile SDK. Do not use alpha/beta artifacts without explicit approval.

## A4. Required response after every phase

Report:

- What was added or changed.
- Exact files added/modified and why.
- Build/test commands and actual results.
- What works and was verified.
- What remains missing or device-dependent.
- Permission state and denial/revocation behavior.
- Known risks and the next phase proposal.

Never claim an actual phone test unless it was run on a real device and the result is supplied.

---

# PART B — OFFICIAL BRANDING AND DESIGN SYSTEM

## B1. Official logo asset

Use the attached file **`MARK31_Official_Glass_Logo_First_Chosen.png`** as the selected master logo. It is the first approved generated composition: a translucent rounded square, circle, and overlapping rounded triangle on black.

- Keep the supplied master artwork unchanged.
- Do not regenerate, redraw, rearrange, recolor, sharpen, or add text to the master logo.
- For Android adaptive icons, derive separately approved foreground/background crops or safe-zone variants from the master; never overwrite the master.
- Do not use Apple, Nothing, Rockstar, PUBG, Garena, Marvel, or other third-party logos as MARK 31 branding.

## B2. MARK 31 Liquid Glass language

Core palette: black, graphite, smoky grey, translucent white, soft silver highlights. Use accent colors only where a specific theme or status requires them.

Glass materials to expose as reusable design tokens/components:

1. Clear Glass — high transparency and subtle edge.
2. Frosted Glass — soft backdrop blur and milky surface.
3. Smoky Glass — dark translucent gradient.
4. Liquid Glass — fluid reflective surface and moving highlights.
5. Crystal Glass — faceted/refraction-inspired highlights.
6. Mirror Glass — restrained metallic reflection.
7. 3D Glass — depth, perspective, layered parallax.
8. Black Obsidian — deep glossy black.

Shared properties: controlled transparency, blur/fallback, edge highlight, subtle shadow, material depth, corner geometry, reflection, motion, and accessibility contrast. Use the exact same material tokens across Home, Customization, Themes, Wallpapers, Widgets, Control Center, Ghost Vault, and Island.

Do not assume Compose `Modifier.blur` blurs content behind a component. Use an appropriate platform backdrop/cross-window blur approach only where supported; otherwise render an attractive solid/translucent fallback. On API 31+ check actual blur support and disable it gracefully when unavailable. Avoid expensive real-time blur on scrolling grids.

## B3. Motion design

- Spring-based, interruptible transitions.
- Touch must be able to cancel/redirect an animation.
- No animation should block app launching or scrolling.
- Support reduced motion, battery saver, and low-performance fallback.
- Aim for 60fps and use 120Hz when the display and device can sustain it; do not promise a universal fixed FPS.

---

# PART C — PRODUCT NAVIGATION AND FEATURE REQUIREMENTS

The main bottom navigation has four sections, in this order:

1. **Home**
2. **Privacy**
3. **Themes**
4. **Customization**

All four use the shared MARK 31 design system and existing bottom-navigation architecture. The active tab uses a smooth glass indicator/transition. Android gesture and three-button navigation insets must be respected.

**Important two-layer navigation decision:** The real Android Launcher Desktop is the uncluttered device Home Screen. The four-section **MARK 31 Hub/management shell** (Home, Privacy, Themes, Customization) is a separate in-app navigation surface opened from a MARK 31 Hub shortcut/settings entry. Do not permanently overlay the four-tab management bar on top of the desktop icon grid/dock. The Hub's Home destination returns to or manages the Launcher Home experience. Implement this with the existing navigation/Activity architecture; do not add extra Activities or modules unless the audit proves they are required.

## C1. Home — native launcher

### Launcher registration and startup

- Provide a real `MAIN + HOME + DEFAULT` intent filter.
- Add `LAUNCHER` only if a normal app-drawer icon is also required.
- API 29+: check `RoleManager.isRoleAvailable(ROLE_HOME)` and `isRoleHeld`; request the role through the Activity Result flow.
- API 26–28: use the supported Home chooser/settings flow; verify on device.
- Re-check Home role on resume and show a non-blocking prompt if it is no longer default.
- Handle `onNewIntent`, Home presses, Back behavior, process death, rotation, and cold startup.
- Choose `launchMode`, `excludeFromRecents`, `stateNotNeeded`, and transparent/wallpaper theme attributes only after validating launcher task behavior. Do not set them blindly.

### Home screen visual direction and layout (the developer delegates the visual design)

**Design decision:** create a calm, premium, dark home canvas inspired by the clarity and spatial organization of modern mobile home screens, while keeping MARK 31 original. The chosen glass logo is the brand mark; do not make the desktop visually busy by repeating the logo everywhere. The wallpaper and app icons should remain the visual focus.

- Default palette: deep black/graphite, soft silver text, subtle smoky-glass surfaces, with accent color used sparingly. Respect the selected Theme and Wallpaper.
- Top safe area: respect the system status bar and camera cutout. Put the optional MARK 31 Island below/around the cutout according to its own Mode A layout. A small date/time or optional glance widget may be shown below it, but do not hard-code a weather card or require Internet.
- Main canvas: widget slots and an adaptive icon grid. Default proposal is **4 columns and up to 6 rows** when the usable height permits; on short screens reduce rows rather than squeezing labels or overlapping the dock. Larger screens may offer 5 columns. Let the user adjust columns, rows, icon size, labels, spacing, and page visibility. Compute the usable area from WindowInsets; never hard-code screen dimensions.
- App icons: default 56–64 dp visual size (responsive and user-adjustable), consistent squircle mask/container, correct adaptive foreground/background handling, legacy icon fallback, centered artwork, and one/two-line labels with readable contrast. Do not modify the original package icon on disk.
- Page structure: multiple reorderable Home pages; page dots above the dock; optional hidden pages; an App Library page after the last normal page. Preserve page and item order in Room.
- Dock: bottom floating dark-glass pill, default 4 pinned apps and optional 5th when width allows; user chooses the apps. Keep it above system navigation insets. Do not place the four management tabs in the desktop dock.
- Widgets: user can place real external widgets in the grid with provider-defined size constraints; MARK 31-native widgets and widget stacks can share the same grid system. Do not force third-party widget internals to adopt MARK 31 styling.
- Folders: create by drop-on-icon; open with a zoom/spring surface; 3x3 mini preview; rename; multiple pages; support keyboard/accessibility and touch operation.
- Edit mode: long-press a blank area or icon; subtle jiggle only while editing; drag pickup/drop haptics; visible drop targets; cancel drag safely; do not make the screen continuously animate when idle.
- Search: swipe down from a safe region inside the Home canvas (not from the extreme top system edge); search apps immediately, then optional contacts/usage integrations only with their access. Keep the Android Notification Shade gesture untouched.
- Bottom system navigation: never steal the OS gesture-navigation edge. A launcher-level swipe-up action may start only above the reserved system gesture inset; otherwise provide an App Library/launcher control. Do not claim to replace system Home/Recents gesture animations.
- First-run experience: concise, skippable setup for default launcher, grid, dock suggestions, wallpaper, and essential explanation. Never require sensitive permissions just to display the Home Screen.
- Accessibility: at least 48 dp touch targets where practical, scalable text, content descriptions, contrast, and a Reduce Motion option.
- App opening: provide responsive icon press feedback and use supported ActivityOptions/launch transitions where available. Do not promise control over another app's internal opening/closing animation.

### Home interaction and responsiveness

- iPhone-inspired spring motion, but original Android code and assets. Animations must be interruptible by new touches.
- Use stable item identity (`packageName + user/profile identity`), stable Compose keys, diff-based updates, and transactional drag/drop persistence.
- Cache launcher layout for the first frame; render the last saved Home layout immediately, then refresh app inventory and icons asynchronously. Never wait for a full app scan before showing Home.
- Use a bounded in-memory LRU icon cache and background loading; avoid decoding full-resolution wallpaper art for tiny previews.
- Avoid continuous per-frame work when the screen is idle. Stop/pause visual effects when Home is not visible or battery saver/reduced motion is active.
- Haptic feedback for pickup, drop, folder open, long press, and page snap; user toggle.
- Optional Focus Modes (Work, Personal, Sleep) select pages/apps manually or by schedule. Schedule access is requested only if a real scheduled behavior is implemented.

### App discovery and launch

- Use `LauncherApps` and launcher activity discovery; handle user/profile boundaries and app install/update/uninstall callbacks.
- Use the narrowest package visibility needed. Consider `QUERY_ALL_PACKAGES` only if the actual launcher use case requires it and document its policy implications.
- Cache icons in an LRU cache and load on background dispatchers.
- Use stable IDs and never block the main thread.
- Gracefully handle disabled, suspended, missing, restricted-profile, or unlaunchable apps.
- App names and icons can be customized **inside MARK 31 only**. A third-party launcher cannot rewrite the real label/icon shown by the OEM launcher, Android Settings, Play Store, or other launchers.

### App Library, Spotlight, and recent items

- App Library is a final page after home pages, with category cards and an alphabetical list/search.
- Prefer `ApplicationInfo.category`; fallback to a documented heuristic map. User can correct categories.
- Spotlight search searches launchable apps immediately; contacts are optional and require `READ_CONTACTS`; recent usage suggestions require Usage Access; web fallback is optional and off in the offline baseline.
- Android's true system Recents/Overview screen is controlled by the system launcher/recents provider. MARK 31 may provide its own in-launcher app switcher and, only if an explicitly enabled AccessibilityService is justified, invoke supported global actions such as Recents. Do not pretend to replace the OS Recents UI or system gesture animations.

## C2. Widgets

Two categories:

**External Android Widgets**
- Host real third-party widgets using `AppWidgetHost`, `AppWidgetManager`, `AppWidgetHostView`, provider discovery, widget ID allocation, resize options, configure activities, deletion/release, lifecycle start/stop listening, and persistence.
- If `bindAppWidgetIdIfAllowed()` returns false, use the documented `ACTION_APPWIDGET_BIND` user-consent flow. Do not assume a normal app can grant itself `BIND_APPWIDGET`; verify the current API docs and do not use a privileged permission as a shortcut.
- External widget content and interactions remain controlled by the provider app. MARK 31 may place a compatible glass frame/container around it, but cannot force every provider's internal RemoteViews design to become Liquid Glass.

**MARK 31 Native Widgets**
- Build original widgets (clock, timer, calendar, battery, weather only if a data source is configured, media controls where supported, etc.) using official widget APIs/Jetpack Glance where suitable.
- Widget stacks: multiple widgets in one slot, vertical swipe to switch, optional scheduled smart rotation. Respect host limits and provider update rules.
- Widget positions, IDs, sizes, and configuration must survive restart and process death.

**API/SDK decision rule:** first evaluate free official Android APIs and compatible open-source libraries. Use them if they meet the feature requirements and license. If they do not, build a native MARK 31 implementation. No paid SDK/API without explicit approval.

## C3. Customization

### App labels and icons
- Scan launchable apps and show name, package identity, original icon, and profile.
- Let users set a custom label and select a built-in icon or import a personal image using Android Photo Picker/Storage Access Framework.
- Persist customization locally, keyed by package + user/profile identity.
- On MARK 31 Home/App Drawer/App Library, show custom label/icon consistently after app close, process removal, reboot, and app update.
- Provide reset-to-original and missing/uninstalled app cleanup.
- Never claim that a normal launcher can change an app's system-wide label/icon in other launchers or Settings.

### Control Center Gallery
- Offer selectable designs: Liquid Glass, Frosted Glass, Classic, Minimal, Bold, Futuristic, Motion Glass, 3D Glass, and other original designs.
- Selection in Customization is a pending preference; it does not immediately activate.
- When a Theme is applied, activate the user's selected Control Center design. If a theme suggests a different design, preserve the user's explicit selection unless the user confirms replacement.
- A regular app cannot fully replace the OEM Android Notification Shade/Quick Settings system UI. Build a MARK 31 custom panel (launcher/overlay subject to permission) and integrate selected official `TileService` Quick Settings tiles where possible. System tiles retain Android-controlled visuals and restrictions.
- State clearly which controls can only open system settings/panels instead of directly toggling hardware/system state. Examples include modern Android Wi‑Fi/Bluetooth restrictions.

## C4. Themes

### Theme categories
- Liquid Glass, Clear Glass, Frosted Glass, Smoky Glass, Crystal Glass, Mirror Glass, 3D Glass, Black Obsidian.
- Classic, Minimal, Bold, Futuristic, Sci-Fi, Adventure, Cinematic/Movie-inspired, Gaming-inspired, Nature, Abstract, Monochrome, Nothing-inspired dot-matrix/minimal styles.
- Original themes only; do not copy third-party product logos or proprietary assets.

### Theme Apply Engine
Support:
1. Full Theme Apply.
2. Custom/partial apply (icons, labels, wallpaper, font, colors, layout, widgets, Control Center, Island style where supported).
3. Live preview without applying.
4. Restore previous/last-known-good theme.

Theme changes may affect MARK 31's own UI and compatible integrations only. Do not promise control of other apps' internal themes, OEM Settings, status bar, lock screen, or actual system shade.

### Typography
- Free and license-verified fonts only (e.g., Roboto/Inter plus selected dot-matrix family for Island/clock).
- Include license text with bundled font assets.
- Changing launcher fonts does not change fonts inside other apps.

## C5. Wallpaper Studio

Categories requested:
- Black/AMOLED and Liquid Glass.
- Free Fire-inspired, PUBG/Battle Royale-inspired, DMR (keep this label reserved until the developer clarifies the exact title/category), GTA series (GTA 1–6 including Vice City and other major entries), PS2-era Spider-Man game-inspired, Avengers/Endgame-inspired, Hulk/Iron-armor/Captain-inspired hero categories, gaming, cinematic, sci-fi, space, nature, abstract, and custom images.

Asset rules:
- Use only original, licensed, or user-supplied assets. Do not rip game/movie assets, logos, posters, copyrighted fonts, or proprietary art. For recognizable franchise characters/scenes, obtain proper rights or use genuinely original non-infringing genre-inspired artwork; do not claim it is official.
- Use high-resolution sources. Reject blurry, pixelated, stretched, watermarked, or poor-quality assets.
- AI image generation may be used for original assets only when a suitable free/approved generation route exists. Do not assume unlimited free generation or a free hosted API. Pre-generate and bundle approved assets so the installed launcher can work offline.

Wallpaper types:
- Static image.
- Image-plus-motion: a high-quality still background with separate animated layers (particles, glow, rain, lightning, energy-like motion, depth/parallax).
- Live Wallpaper using official `WallpaperService` where supported.
- 3D/parallax/interactive motion only when performance and battery tests pass.

Apply options: Home, Lock Screen, or Both where the OS/OEM permits. Lock-screen Live Wallpaper support varies by device. Do not claim a normal launcher can replace the secure lock screen or control its unlock animation.

## C6. Privacy — Hide Apps, Ghost Vault, and Second Space

### Hide Apps
- Preferred: integrate Android Private Space on supported Android 15+ devices.
- A launcher must hold `ROLE_HOME`, declare the documented `ACCESS_HIDDEN_PROFILES` permission, provide a separate launcher container for private profile apps, and correctly hide/show and lock/unlock that container. While locked, private apps must not leak into launcher search or normal app lists.
- Use `LauncherApps` and documented profile APIs; verify the exact SDK and OEM behavior.
- Do not claim that a launcher-only hidden-app list hides an app from Android Settings, other launchers, package inventory, or ADB.
- For older/unsupported devices, provide an honest launcher-level hide + authentication fallback. Do not call it system-wide hiding.

### Ghost Vault
- Secret entry: long-press a designated MARK 31 Home Screen/logo area; open authentication; after successful authentication, show the hidden/private-app entry screen.
- Backup entry: optional user-added Quick Settings tile where supported.
- Do not use Power + Volume Down as a global secret shortcut: this is commonly reserved for system screenshot behavior and is not a reliable ordinary-app global key hook.
- Password formats: numeric, alphabetic, or alphanumeric; use salted slow password hashing, lockout/rate limiting, Android Keystore-backed encryption for protected data, and biometric/device credential options.
- Avoid storing OTP/notification content in vault state.

### Second Space
- Desired UX: setup wizard lets the user choose which categories/apps/accounts/files should exist in a separate space; separate apps and data; apps newly installed in the secondary profile remain there; lock/switch/delete flows.
- Preferred implementation: documented Android multi-user/secondary-user or Private Space APIs only when the device exposes them and permits the app's role/operation. `UserManager.supportsMultipleUsers()` and `createUserCreationIntent()` are capability/setup entry points, not a promise that every normal app can silently create/manage a new OS user.
- On Android 15+ Private Space, users install separate copies; existing app data cannot simply be moved into it. Users must reinstall/login or use an app's supported backup/restore. Respect profile lock behavior and system setup.
- OEM Second Space/System Cloner/Secure Folder are vendor-controlled. Detect/guide to official OEM settings where possible; do not assume MARK 31 can manage proprietary OEM spaces from a normal app.
- If unsupported, offer Secure Vault/launcher-level fallback and clearly label it as not a full OS second space.
- No server is required. Cross-space import must be user-selected and authorized. Do not silently copy contacts, SMS, photos, accounts, or app data.
- Deleting a profile can delete all of its app data. Show an explicit permanent-data-loss warning and confirmation.

## C7. Control Center

- Build a MARK 31 custom Liquid Glass Control Center with theme gallery, selectable layouts, compact/expanded modes, brightness/volume UI where APIs permit, and controls/status for Wi-Fi, Bluetooth, airplane mode, flashlight, rotation, DND, battery saver, hotspot, location, recording, etc. only to the extent public Android APIs and device permissions allow.
- The user chooses the visual design in Customization; it becomes active only when a Theme is applied.
- Integrate official Quick Settings tiles (`TileService`) for supported actions, with the user adding/pinning tiles where required.
- A normal third-party app cannot replace the OEM system shade/Quick Settings UI. Never request hidden or privileged permissions to pretend otherwise.
- Respect system restrictions on toggling Wi-Fi/Bluetooth/hotspot and open the relevant system panel/settings when direct control is unavailable.

## C8. Unified MARK 31 Island + notification banner system

There must be **one shared engine**, not two islands.

- If `feature/island` exists, reuse its state machine, overlay host, notification listener, activity model, data sources, lifecycle, and settings. If absent, create a style-agnostic engine first.
- `IslandStyle` enum: `IOS` and `NOTHING`; only renderer, shape, typography, palette, and animation curves change.
- Nothing has no official feature named “Nothing Island.” The visual inspiration is Nothing's monochrome/dot-matrix language and the hardware Glyph Progress concept, re-created as an original on-screen design. Never claim access to Glyph LEDs on other devices.
- iOS style: pure black pill, compact leading/trailing content, rounded-card expansion, smooth shape morph, subtle content fade/scale.
- Nothing style: monochrome black/white/grey, dot-matrix numbers, one red accent for alerts/recording/active states, segmented light patterns, sharp minimalism.

### Island locations
- Mode A default: inside MARK 31 Home Screen, below status bar/cutout; no overlay special permission.
- Mode B optional: system-wide `TYPE_APPLICATION_OVERLAY`, only after clear disclosure and user-granted `SYSTEM_ALERT_WINDOW`; gracefully fall back to Mode A if denied/revoked.
- Use DisplayCutout/WindowInsets; handle centered/left/right punch holes, no cutout, landscape, rotation, foldables, and varying screen sizes. Never hard-code a single camera coordinate.

### Island presentation states
- Idle/Hidden (or tiny pill by setting).
- Compact (one activity with leading icon/art and trailing progress/waveform/timer).
- Minimal (two activities: primary pill and secondary bubble).
- Expanded (full controls/details).
- Banner (temporary notification popup; then return to previous live activity state).
- All state transitions use interruptible spring physics. User touch can cancel or redirect motion.

### Live activities
1. Media: MediaSessionManager/MediaController after Notification Access; art, title, artist, progress, waveform-style visualization (do not claim actual waveform unless audio data is available), play/pause/next/previous only when session advertises them.
2. In-app timer/stopwatch with stable timebase and process-death recovery.
3. Calls: identify supported incoming/ongoing call notifications/state; show duration where data exists. Answer/decline/mute/speaker only through genuine available actions or eligible Telecom integration. Do not request Default Dialer role solely to decorate Island.
4. Charging/battery: BatteryManager/charging broadcasts.
5. Navigation/ride/delivery/sports/download progress: use actual public progress notifications/ProgressStyle/Live Updates data where exposed; generic progress fallback; do not invent progress values.
6. Screen recording/hotspot/VPN/location indicators only where detectable through public APIs, callbacks, or user-authorized notifications. No hidden APIs.
7. Avi AI: provide a small internal interface/hook for Avi AI to publish listening/thinking/speaking/activity state later. Do not implement microphone recording until explicitly approved and permissioned.

### Notification banners
- Rounded translucent banner with app icon, title, preview, time; configurable duration; swipe up dismiss; tap opens original PendingIntent.
- Long-press/pull-down expands text and exposes only genuine Notification Actions/RemoteInput.
- Group by package/conversation; queue sequentially without overlapping; priority calls, then messages, then other notifications, with Android ranking and user allow-list respected.
- Coexist with active Island: temporary expansion then return to previous activity.
- System notification shade remains untouched. Do not cancel original notifications merely to hide duplicates. Explain that OEM/system Heads-Up banners may still appear; universal suppression is not promised.
- Respect DND/Focus Mode and locked-device sensitive-content rules. “Time Sensitive” is visual priority only and never bypasses DND or OS restrictions.

### Gestures
- Tap: expand/collapse or open, configurable.
- Long press: expand or open owning app according to setting.
- Swipe up: dismiss Island presentation only, not the underlying activity/notification.
- Swipe left/right: switch activities.
- Banner pull-down: expand.
- Haptic feedback uses existing utility and a settings toggle.
- Prevent conflicts with Home swipe-down Spotlight, edit mode, and system navigation insets.

## C9. Avi AI hook

Provide an internal interface to feed assistant state into the shared Island engine (listening, thinking, speaking, processing, result available). It must not force the whole launcher to become the default assistant. If the developer later opts into Android `ROLE_ASSISTANT`, implement the requirements for `VoiceInteractionService` or `ACTION_ASSIST`, verify role eligibility and its separate permissions, and ask for the system role. The assistant role is optional and device/OEM-dependent.

---

# PART D — PERMISSION, ROLE, AND ONBOARDING SYSTEM

## D1. Core rule: request all permissions that a real feature needs, not every permission that exists

The developer is willing to grant permissions for private device testing. Therefore, do not omit a genuinely required permission merely to make the permission list look small. However:

- Permission requests must be directly tied to an implemented and user-enabled feature.
- Do not request dangerous or special access for unrelated features.
- User consent cannot grant signature/privileged/internal/OEM permissions to an ordinary app.
- Do not put impossible permissions into the Manifest as if they will work.
- Never bypass Android security, hide permission usage, or force-enable a revoked grant.
- Every permission must have a user-facing explanation, status check, denial fallback, and revocation handling.

## D2. Permissions Matrix — candidate inventory

This is a planning matrix, not a command to put every listed item in the final Manifest. Before implementation, verify the exact current protection level/API level in the official Manifest.permission reference and mark each as `INCLUDE`, `CONDITIONAL`, or `DO NOT INCLUDE`.

### Group A — install-time/manifest candidates

| Permission | Candidate use | Decision rule |
|---|---|---|
| `VIBRATE` | Haptics | Include if direct vibration API is used; otherwise use view haptic feedback. |
| `INTERNET` | Online weather/assets only | Exclude from offline baseline; add only after online feature approval. |
| `ACCESS_NETWORK_STATE` | Optional online-state awareness | Conditional. |
| `ACCESS_WIFI_STATE` | Wi-Fi status where publicly available | Conditional; account for newer privacy restrictions. |
| `CHANGE_WIFI_STATE` | Legacy Wi-Fi operations | Do not promise modern Wi-Fi toggle; platform restrictions apply. |
| `WAKE_LOCK` | Only a justified active background task | Avoid permanent wake locks. |
| `RECEIVE_BOOT_COMPLETED` | Restore legitimate schedules/state | Conditional; never auto-open a disruptive UI at boot. |
| `FOREGROUND_SERVICE` | Only if a real user-visible task requires it | Conditional; declare correct type permissions on newer Android. |
| `SET_WALLPAPER` | Direct WallpaperManager apply | Conditional; system wallpaper picker is fallback. |
| `REQUEST_DELETE_PACKAGES` | User-confirmed uninstall from launcher | Conditional; use system uninstall confirmation. |
| `REQUEST_INSTALL_PACKAGES` | Optional APK install flow | Not required for normal launcher updates; verify protection/policy and avoid self-update manager unless approved. |
| `NFC` | No current core feature | Exclude unless a real NFC feature is approved. |
| legacy `BLUETOOTH` / `BLUETOOTH_ADMIN` | Legacy device integration | If required, cap to API 30; use new runtime permissions on 31+. |
| `USE_BIOMETRIC` | BiometricPrompt integration | Declare/use only for actual vault authentication; check device enrollment. |
| `QUERY_ALL_PACKAGES` | Full app inventory | Use LauncherApps and narrow `<queries>` first; include only if core launcher discovery truly requires it and document policy. |
| `ACCESS_HIDDEN_PROFILES` | Android 15+ Private Space launcher integration | Only with `ROLE_HOME` and the documented launcher container/locking implementation. |
| `EXPAND_STATUS_BAR` | Status shade expansion | Do not rely on it to replace system shade; use public Settings/Quick Settings intents or TileService. |

### Group B — runtime/dangerous candidates

| Permission | Feature | Rule |
|---|---|---|
| `POST_NOTIFICATIONS` (API 33+) | MARK 31's own timer/foreground notifications | Request only if MARK 31 posts notifications. It is not the same as Notification Access. |
| `READ_CONTACTS` | Optional Spotlight contact search | User opt-in only. |
| `READ_CALENDAR` | MARK 31 native calendar integration | Only if native feature needs it; external calendar widget may not need it. |
| `READ_PHONE_STATE` | Cellular call-state indicator (API-dependent) | Optional and limited; do not imply call control. |
| `ANSWER_PHONE_CALLS` | Answer calls | Do not request unless implementing a legitimate qualifying call role/service. |
| `CALL_PHONE` | Direct call initiation | Prefer `ACTION_DIAL`; request only if direct calling is a real feature. |
| `READ_CALL_LOG` | Call log | Exclude unless a qualifying core use and policy/legal basis are established. Not needed for a simple call pill. |
| `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` (API 33+) | Broad media access | Prefer Photo Picker/SAF; request only for a feature that genuinely needs broad library access. |
| `READ_MEDIA_VISUAL_USER_SELECTED` (API 34+) | User-selected partial media access | Follow current Android media permission model; Photo Picker preferred. |
| `RECORD_AUDIO` | Avi AI voice input | Only after explicit voice feature activation and disclosure. |
| `CAMERA` | Camera feature, if added | Not needed for core launcher; exclude until implemented. |
| `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | Optional location-based weather/features | User opt-in; foreground only unless an approved feature truly needs background location. |
| `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` (API 31+) | Nearby Bluetooth device state/actions | Only if that feature actually uses Bluetooth APIs; scan may trigger location/privacy rules. |
| `NEARBY_WIFI_DEVICES` (API 33+) | Nearby Wi-Fi device discovery | Only if a real nearby Wi-Fi feature exists. |

### Group C — special app access, settings grants, or roles

| Access/role | Feature | Handling |
|---|---|---|
| Notification Listener access | Island banners, media sessions | Declare proper listener service; user enables in Settings. Recheck on resume. |
| `SYSTEM_ALERT_WINDOW` | Island Mode B overlay | Special Settings approval; Mode A must work without it. |
| Accessibility Service | Optional global actions/explicit assistive behavior | Never use as hidden automation or general screen scraping. Explain sensitive access. User manually enables. |
| Usage Access / `PACKAGE_USAGE_STATS` | Usage-based suggestions/recent items | Special Usage Access screen; fallback without it. |
| `WRITE_SETTINGS` | Modify brightness/system settings if actually included | Special settings grant; prefer system panel intents. |
| `ACCESS_NOTIFICATION_POLICY` | Read/change DND policy for a user-enabled Focus feature | Special approval; do not bypass DND. |
| `SCHEDULE_EXACT_ALARM` | User-visible exact timer/schedule | Special access rules vary; check `canScheduleExactAlarms()` and fallback. |
| `USE_EXACT_ALARM` | Only eligible alarm-clock/calendar use cases | Do not use as general launcher permission; subject to policy. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Only if a user-visible core function is genuinely disrupted | Do not request by default; Play policy and device rules apply. Prefer OEM guidance and resilient scheduling. |
| `MANAGE_EXTERNAL_STORAGE` | Broad all-files access | Do not use for layout backup; prefer SAF. Only consider for a legitimate qualifying file-manager use case. |
| Install unknown apps / `REQUEST_INSTALL_PACKAGES` | Optional user-approved APK install | Not needed for ordinary launcher; special access/policy checks required. |
| `USE_FULL_SCREEN_INTENT` | Full-screen call/alarm notifications | Not for ordinary banners/island; Android 14+ eligibility restricted to calling/alarm use cases. |
| Device Admin | Device lock or policy features | Avoid unless a clearly necessary user-enabled feature; explain deactivation and policy impact. |
| `ROLE_HOME` | Default launcher | API 29+ RoleManager consent; API 26–28 system Home chooser. |
| `ROLE_ASSISTANT` | Optional Avi AI as system assistant | Must implement qualifying VoiceInteractionService or ACTION_ASSIST flow; not needed for the internal Island hook. |
| Private Space launcher integration | Private apps container | API 35+ `ROLE_HOME` + `ACCESS_HIDDEN_PROFILES` and documented behavior. |
| Restricted Settings | Sideloaded app enabling sensitive services | On affected Android 13+ devices, explain Settings > Apps > MARK 31 > menu > Allow restricted settings; exact UI can vary by OEM. |

### Group D — not normally obtainable by a third-party app

Never add these to the Manifest as if a user can grant them. Verify exact current protection levels before writing any permission matrix:

- `STATUS_BAR`, `STATUS_BAR_SERVICE` and other system status-bar control privileges.
- `MANAGE_ACTIVITY_TASKS`, `GET_TOP_ACTIVITY_INFO`, task-removal/force-stop privileges such as `REMOVE_TASKS` and `FORCE_STOP_PACKAGES`.
- `ACCESS_HIDDEN_PROFILES_FULL` and full cross-user/profile management privileges.
- `READ_FRAME_BUFFER`, `INJECT_EVENTS`, `DUMP`.
- `MANAGE_USERS`, `INTERACT_ACROSS_USERS_FULL` and Device Owner/Profile Owner management privileges.
- `WRITE_SECURE_SETTINGS` (not a normal third-party permission; development/ADB behavior varies by build and is not a product requirement).
- `BIND_APPWIDGET` is not a self-grantable third-party shortcut. Use documented AppWidget binding and system user-consent flow.
- `INSTALL_PACKAGES` and other package install privileges reserved for system/installer roles.

`CHANGE_COMPONENT_ENABLED_STATE` must be checked against the current API reference before any proposal. For MARK 31's own components, use supported PackageManager component APIs; do not seek broad control over other apps.

**ADB note:** ADB may grant some development/app-op permissions on a user-owned debug device, but it cannot turn an ordinary app into a system-signed, privileged, OEM, or Device Owner app. Never make a production feature depend on an ADB-only grant. If an ADB test is proposed, label device/build/API prerequisites and reversal commands.

## D3. Permission Manager and Permissions Center

Create one permission/access abstraction (e.g. `PermissionManager` or existing project's equivalent) that exposes:

- `Granted`, `NotGranted`, `Restricted`, `Unavailable`, `NotApplicable`, and `NeedsUserAction` states.
- Current state re-check on Activity resume and after settings return.
- Correct Settings intent for each special access; check that the destination Activity exists before launching.
- Feature gating: each feature asks its own requirement and degrades gracefully.
- A status row showing the feature, why access is needed, current state, and exact settings action.
- No crash on permission denial, revocation, unavailable settings page, or restricted setting.

Permissions Center groups A/B/C/D and clearly marks D as “not available to a normal app” rather than an enable button.

## D4. First-run onboarding

1. Welcome and product explanation.
2. Set MARK 31 as Default Launcher (user-confirmed system flow).
3. Essential permissions only for the features enabled during setup.
4. Optional permissions shown one by one with one-line explanations and Skip.
5. Explain sensitive access (Notification Listener, Accessibility, Overlay, Usage Access, Contacts, Microphone, Location) before opening system Settings.
6. Show diagnostics and current feature availability at the end.

Do not ask all sensitive permissions in one frightening dialog. The user may grant every permission for private tests, but each grant is contextual and revocable.

## D5. Diagnostics / Safe Mode

Provide a local diagnostics screen:

- Current Home role and launcher startup health.
- Permission status and feature gates.
- Listener/service connection state.
- Widget Host state.
- Island Mode A/B state.
- Database health and last successful migration.
- Last known good theme/layout.
- Recent local errors with private content redacted.
- Safe Mode toggle/reset path.

Do not upload diagnostics. Offer user-controlled local export only, with secrets/notification contents removed.

## D6. Sideload and restricted settings

- Provide accurate instructions for Play Protect or install-block warnings; do not instruct the user to disable device protection blindly.
- For affected Android 13+ sideloads, explain the official “Allow restricted settings” path when Accessibility/Notification access is blocked. OEM UI varies.
- Use a stable signing key for repeat updates. Back up the keystore securely; losing it can prevent update-over-install.
- ADB helper scripts are a later deliverable. Before writing them, verify every `pm grant`, `appops`, notification listener, accessibility, HOME role, and reset command on the exact Android version/device. Mark minimum API and failures. Never include commands that falsely imply they grant signature/privileged permissions.

---

# PART E — SYSTEM LIMITS THAT MUST BE STATED HONESTLY

1. A normal launcher cannot replace the OEM System UI/Notification Shade/Quick Settings or fully control status-bar icons.
2. A normal launcher cannot replace the system Recents provider or take over OEM gesture-navigation animations. An in-launcher app switcher is the fallback; Accessibility global actions are optional and policy-sensitive.
3. A normal launcher can customize app labels/icons only within its own UI, not in other launchers or Android Settings.
4. External app widgets are controlled by their provider apps; a glass frame can be added, but the internal widget UI cannot be forcibly rewritten for every provider.
5. Private Space/Second Space availability depends on API level, OEM and device policy. Existing app data generally cannot be moved into Android Private Space; separate copies/re-login are expected.
6. A regular app cannot silently create/manage arbitrary Android users or assume OEM System Cloner control.
7. Power + Volume Down is not a reliable app-level secret shortcut and is commonly reserved for screenshot behavior. Use a MARK 31 launcher long-press gesture and optional Quick Settings tile for Ghost Vault.
8. A regular app cannot change system-wide app labels/icons, OEM lock-screen behavior, other apps' themes, or force all apps' widgets into its own design.
9. A regular app cannot obtain signature/privileged/OEM-only permissions by user consent or by declaring them in its Manifest.
10. Zero-crash / zero-error guarantees are impossible. Use staged rollout, validation, recovery, fallback, and device testing; never promise perfect compatibility on every Android phone.
11. A normal third-party app cannot automatically switch the device back to the OEM launcher after a crash without the system's role flow/user action. Preserve a manual recovery route and never disable/uninstall the OEM launcher.
12. Lock-screen live wallpaper and overlay behavior vary by OEM. Never claim support without device testing.

---

# PART F — LAUNCHER SAFETY AND RECOVERY

Before requesting the HOME role:

- Validate Manifest and HOME intent resolution.
- Validate database initialization and migration.
- Validate first-run state and critical app discovery.
- Validate a minimal safe Home UI.
- Confirm the original OEM launcher remains installed/enabled.

Recovery architecture:

1. Feature-level fallback: disable only the failing effect (blur, animation, widget, overlay) and keep Home usable.
2. Safe Mode: basic app grid, dock, settings, app launch, and recovery controls; turn off experimental animations/overlays/widgets.
3. Last Known Good: persist a previously verified layout/theme/settings snapshot; restore after failed migration/configuration.
4. Manual OEM fallback: show clear instructions to choose the original launcher in Android Home settings. Do not claim the app can unilaterally assign the OEM launcher.
5. Do not use an arbitrary one-minute global timeout. Give each initialization task a specific timeout/retry policy and report actual progress.

---

# PART G — DEVELOPMENT PHASES AND ACCEPTANCE GATES

## Phase 0 — Existing project audit (no code changes)

- Receive/open the actual project folder or ZIP.
- Record Gradle/AGP/Kotlin/Compose versions, package ID, min/target/compile SDK, current DI, navigation, theme, haptics, persistence, modules, and `feature/island` presence.
- Build the untouched project as a baseline.
- Produce a file-change map and risk report.

**Gate:** do not edit until the baseline build and file map are reported and the developer approves.

## Phase 1 — Launcher foundation and roles

- HOME Manifest filters, launcher Activity, role request, API 26–28 fallback, `onResume` checks, `onNewIntent`, home behavior.
- Minimal safe Home screen, preserve OEM launcher.
- Startup diagnostics and safe bootstrap.

**Gate:** successful build, install, HOME chooser/role flow, Home press and restart tests.

## Phase 2 — Permission architecture and onboarding

- PermissionManager, Permissions Center state model, special Settings deep links, onboarding, diagnostics, denial/revocation behavior.
- Keep Manifest minimal and auditable.

**Gate:** each permission state and settings-return recheck verified.

## Phase 3 — App discovery and core Home

- LauncherApps, profile handling, icon cache, stable package/profile identity, grid, dock, pages, app launch, install/update/uninstall updates.
- Implement the Home layout in Part C1, including the top safe region, adaptive 4x6 baseline grid, widget placement, page dots, 4–5 app glass dock, App Library end page, and accessible edit mode.
- Keep the 4-tab MARK 31 Hub navigation separate from the uncluttered device desktop as specified in Part C.

**Gate:** app inventory and launcher behavior on supported API test devices; verify first saved Home frame appears before the full app scan completes; test grid/dock on short and tall devices.

## Phase 4 — Gestures, folders, App Library, search, haptics

- Spring animations, long press, edit mode, drag/drop, folders, App Library, Spotlight search, optional contacts/usage integrations, focus modes.

**Gate:** gesture conflict, process-death, state-persistence, permission denial tests.

## Phase 5 — Widget system

- AppWidgetHost lifecycle, binding consent, configure Activity, resize, remove, persistence, Widget Stacks, native MARK 31 widgets.

**Gate:** host at least one real third-party widget and survive restart/rotation.

## Phase 6 — Customization

- App labels/icons in MARK 31, icon gallery, Photo Picker import, reset, control-center design selection stored as pending preference.

**Gate:** label/icon persistence after app update/reboot and no changes to other launchers.

## Phase 7 — Theme Engine and Wallpaper Studio

- Theme preview/apply/partial apply/restore, fonts, all Glass Materials, wallpapers, image-plus-motion layers, Live Wallpaper where supported, battery-aware fallback.
- Use the selected Control Center preference when Theme Apply occurs.

**Gate:** apply/restore/process death, lock-screen/OEM wallpaper compatibility, performance.

## Phase 8 — Privacy, Hide Apps, Ghost Vault, Second Space

- Android Private Space launcher container where API 35+ and eligibility permit.
- Ghost Vault long-press inside MARK 31 and optional Quick Settings tile.
- Extra authentication, secure storage, rate limiting.
- Multi-user/Second Space capability detection, OEM guidance, user-selected import, separate profile, explicit delete warning.

**Gate:** locked private apps not leaked in launcher search; unsupported device fallback labeled honestly; data-loss test and user confirmation.

## Phase 9 — Control Center

- Original MARK 31 custom panel, design gallery, official Quick Settings tiles where supported, system-panel fallbacks, deferred activation at Theme Apply.

**Gate:** verify which settings can be changed and which only open Android Settings; no claim of replacing system shade.

## Phase 10 — Unified Island and banners

- Reuse existing island engine or create one style-agnostic engine.
- `IslandStyle.IOS | NOTHING`; Mode A/B; media, timer, battery, call state, progress, notification banners, queue/grouping/RemoteInput, Avi AI hook.

**Gate:** Mode A works without overlay access; Mode B denial/revocation falls back; no fake progress/actions.

## Phase 11 — Final integration, security, compatibility, and release candidate

- Merged Manifest audit, dependency audit, permissions audit, security tests, lifecycle/leak/performance profiling, API compatibility matrix, OEM test, signing, APK/AAB build instructions.
- Build a stable debug key for private testing; separate release key strategy and secure backup.

**Gate:** all promised phase acceptance tests pass; list remaining device-dependent items explicitly.

---

# PART H — REQUIRED DELIVERABLES FROM THE CODING AI

1. A project audit report before editing.
2. An architecture/folder tree that matches the existing repository.
3. A `PERMISSION_MATRIX.md` with each permission's protection/access type, introduced/changed API level, feature reason, grant mechanism, Play-policy note, availability to normal apps, and fallback.
4. A file-change list for every phase.
5. Complete source files for each approved phase.
6. Updated Manifest and Gradle files only when needed.
7. ADB test/reset scripts only after exact-device/API research and with warnings for unsupported commands.
8. Unit/instrumentation/manual test checklist and real test results.
9. Merged Manifest audit and dependency permission audit.
10. Final known-limitations list and reproducible build instructions.

# PART I — OPEN ITEMS TO CONFIRM LATER (DO NOT GUESS)

1. **DMR wallpaper category:** keep the name reserved; ask the developer what exact game/franchise/category “DMR” means before generating or naming content.
2. **Existing project source:** no actual current source tree was included with this planning document. Phase 0 must inspect it before naming or editing existing files.
3. **Phone-specific compatibility:** actual Android version, OEM model, memory, display cutout, and policy state must be read from the test device; do not assume Redmi/Xiaomi behavior from another model.
4. **Licensed art:** user must supply licensed assets or approve original genre-inspired alternatives for copyrighted games/films.
5. **Online features:** weather, online wallpaper downloads, web search, or remote AI are not part of the offline baseline; each requires separate user approval and a clear network/data policy.

---

# PART J — OFFICIAL REFERENCE LINKS

Use the latest versions of these official documents at implementation time:

- Android permissions overview: https://developer.android.com/guide/topics/permissions/overview
- Manifest permissions reference: https://developer.android.com/reference/android/Manifest.permission
- Package visibility: https://developer.android.com/training/package-visibility/declaring
- RoleManager: https://developer.android.com/reference/android/app/role/RoleManager
- LauncherApps: https://developer.android.com/reference/android/content/pm/LauncherApps
- Private Space behavior: https://developer.android.com/about/versions/15/behavior-changes-all
- Private Space overview: https://developer.android.com/about/versions/15/features
- UserManager: https://developer.android.com/reference/android/os/UserManager
- App Widget host guide: https://developer.android.com/develop/ui/views/appwidgets/host
- AppWidgetManager: https://developer.android.com/reference/android/appwidget/AppWidgetManager
- NotificationListenerService: https://developer.android.com/reference/android/service/notification/NotificationListenerService
- MediaSessionManager: https://developer.android.com/reference/android/media/session/MediaSessionManager
- Notification.ProgressStyle / Android 16 behavior: https://developer.android.com/about/versions/16/behavior-changes-16
- Overlay window types: https://developer.android.com/reference/android/view/WindowManager.LayoutParams
- AccessibilityService: https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- Exact alarms: https://developer.android.com/develop/background-work/services/alarms
- Android 14 exact alarm behavior: https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
- Android 14 full-screen intent behavior: https://developer.android.com/about/versions/14/behavior-changes-14
- Settings intents: https://developer.android.com/reference/android/provider/Settings
- Restricted Settings user guidance: https://support.google.com/android/answer/12623953
- Android photo picker: https://developer.android.com/training/data-storage/shared/photopicker
- WallpaperService: https://developer.android.com/reference/android/service/wallpaper/WallpaperService
- Compose animation: https://developer.android.com/develop/ui/compose/animation
- Compose gestures: https://developer.android.com/develop/ui/compose/touch-input/pointer-input
- Android 17 setup (verify current release): https://developer.android.com/about/versions/17/setup-sdk

**Final instruction:** keep this document as the single source of truth. If a new requirement is added later, append it to the correct module and update dependencies/permissions/tests without deleting or silently changing an already approved requirement.


---

# PART K — TWO-TOOL WORKFLOW: GOOGLE AI STUDIO + VS CODE CODE AGENT

## K1. Canonical source of truth

- The Git repository is the canonical source of truth. The primary local working copy opened in VS Code is the authoritative source tree.
- Keep a private GitHub repository as the remote backup/collaboration point if the developer chooses to use GitHub.
- `main` (or the developer's protected default branch) must contain only reviewed, build-verified work. Do not let either AI agent make unreviewed direct changes to the protected branch.
- Keep this Master Plan, `PROJECT_STATUS.md`, `DECISIONS.md`, `PERMISSION_MATRIX.md`, and phase reports in the repository so a different agent can resume without relying on chat history.
- Never commit signing keystores, passwords, API secrets, notification content, personal exports, local SDK paths, or private test data. Use `.gitignore` and local secret storage.

## K2. Current Google AI Studio Android constraints (verify again at use time)

Google AI Studio can generate native Android projects using Kotlin and Jetpack Compose, preview them in a browser-based Android emulator, and install them on a physical device through browser ADB/WebUSB. Its Android-specific documentation currently states these constraints:

- Android projects are client-side only; no Android server-side runtime is generated.
- The Android builder supports a single Activity and a single Gradle module.
- Jetpack Compose is supported; Java/XML layout projects are not supported by the Android builder.
- The browser emulator lacks several hardware/Play Services capabilities, including camera, NFC, Bluetooth, real GPS, and Google Play services; those must be tested on a physical device.
- The Android-specific export documentation currently describes ZIP download and says GitHub export is not yet available for Android projects. The general Build Mode documentation describes GitHub import/sync for apps, so do not assume that full two-way GitHub sync works for native Android. Confirm the actual Android project UI before relying on it.

Official references:
- https://aistudio.google.com/docs/aistudio-android
- https://aistudio.google.com/docs/aistudio-build-mode

**Compatibility rule:** if the existing repository has multiple Gradle modules, custom build logic, native services, or project conventions that the AI Studio Android builder cannot preserve, VS Code/Android Studio is the implementation environment. AI Studio may be used for visual exploration or isolated Compose prototypes, but must not flatten or replace the real project.

## K3. Recommended division of work

**VS Code Code Agent — primary implementation agent**
- Open the canonical local repository.
- Perform Phase 0 audit and baseline build.
- Make approved changes on a feature branch or isolated Git worktree.
- Run Gradle builds, tests, lint, inspect Manifest merge, use Logcat/ADB, and profile actual-device behavior.
- Commit reviewed changes and push the verified branch to GitHub when the developer approves.

**Google AI Studio — design/prototype/isolated generation assistant**
- Use Native Android mode, not the default React/Web mode, whenever the output is intended for MARK 31 Android.
- Use it for UI exploration, Compose prototypes, or isolated code experiments that fit its current single-activity/single-module limitations.
- Do not treat a browser emulator preview as proof of launcher, notification listener, overlay, telephony, Bluetooth, private profile, or OEM behavior.
- Export Android work as ZIP where GitHub two-way sync is not supported. Unzip into a temporary review folder, compare it with the canonical repository, and selectively port only reviewed files into a dedicated feature branch. Never overwrite the canonical project with the entire ZIP.

## K4. One-writer-at-a-time rule

- Do not have AI Studio and a VS Code agent edit the same repository/files simultaneously.
- Before switching tools: stop the current agent, inspect `git status`, run required checks, save a handoff report, commit or stash the work, and ensure the working tree is clean.
- When AI Studio produces a ZIP, compare file-by-file. Do not copy its `settings.gradle`, root Gradle files, Manifest, package ID, signing config, or dependencies wholesale unless the audit proves they are needed and the developer approves.
- After any imported change: run the same baseline build and relevant tests locally before merging.
- If native Android GitHub sync becomes officially available later, still use one active writer at a time, clean commits, and diff review.

## K5. Handoff files and agent continuity

Maintain these repo documents and update them at the end of every approved phase:

- `MARK31_Master_Plan_AI_Prompt.md` — this product specification.
- `PROJECT_STATUS.md` — current phase, last verified commit, build status, open blockers, next action.
- `DECISIONS.md` — approved product/architecture decisions; append, do not silently rewrite.
- `PERMISSION_MATRIX.md` — verified permission/API/protection/access/policy/fallback matrix.
- `PHASE_REPORTS/PHASE_XX.md` — files changed, commands, test results, screenshots/log references, remaining risks.
- `AI_HANDOFF.md` — concise context for the next tool/agent, including exact branch/commit and what must not be changed.

When AI Studio quota is exhausted, the VS Code agent resumes from the Git repository and these files—not from the AI Studio conversation. Conversely, after a VS Code phase is committed, upload/import the current project snapshot into AI Studio only if a specific visual/prototyping task needs it.

## K6. Prompt size and execution strategy

This Master Prompt is a complete specification, not an instruction to implement every feature in one generation. Do not paste it and ask an AI to build the entire launcher in one step. First provide the project and request Phase 0 audit only. Then provide the relevant Master Plan sections and one phase-specific task at a time. The agent must stop at each acceptance gate and wait for approval.

---

# PART L — HOME SCREEN FINAL DESIGN DECISION

The developer delegates the visual composition of the Home Screen to the engineering/design agent. Use the following as the approved proposed baseline; preserve all existing features and allow user customization.

## L1. Two distinct surfaces

1. **Launcher Desktop:** the actual Android HOME experience. It is a calm, full-screen canvas containing widgets, app pages, folders, dock, page indicator, and the App Library page.
2. **MARK 31 Hub:** the product-management surface containing the four agreed destinations: Home, Privacy, Themes, Customization. The four-section bottom navigation belongs to this Hub, not permanently overlaid on the device desktop. The Hub is opened from a MARK 31 Hub/settings shortcut. Its Home destination returns to or manages the Launcher Desktop. Reuse the existing navigation structure and avoid extra Activities/modules unless Phase 0 demonstrates a requirement.

This separation preserves the agreed four sections while preventing the management tabs from consuming the phone's desktop/dock area.

## L2. Default desktop composition

- Background: selected wallpaper with a restrained dark scrim only where needed for icon-label contrast.
- Top safe zone: system status bar and cutout respected; optional Island below/around cutout; a small clock/date glance may be enabled, but never force a network-dependent weather element.
- Widget region: flexible grid area. A user may place a widget at the top, middle, or between app rows. Empty space is intentional and should not be filled with arbitrary cards.
- App grid: baseline 4 columns and up to 6 rows, dynamically reduced on short devices; optionally 5 columns on wide/large screens. Icon size and label visibility are configurable.
- Page indicator: subtle dots between canvas and dock; active page uses a restrained silver/liquid-glass indicator.
- Dock: floating dark-glass pill with 4 pinned apps by default and optional 5th when width allows. Apps are user-selectable. Keep above navigation gesture/three-button insets.
- App Library: final page after the Home pages; category cards, alphabetical list, and local app search.
- Folders: centered floating glass panel, 3x3 preview, rename, multi-page, accessible open/close.
- Search: swipe down within the safe Home content region; do not steal the system's extreme-edge status/notification gesture.

## L3. Visual quality

- Consistent squircle icon presentation and consistent label typography.
- Use the selected official Square + Circle + Triangle Glass logo as the MARK 31 app/Hub brand asset. The source PNG is immutable. Create separate adaptive icon assets only as derivatives and keep the master.
- Glass surfaces should be selective: dock, folder, search overlay, widget frames, Island, Hub cards. Avoid blurring every item in a large app grid; use translucent solids/fallbacks for performance.
- Use black/graphite/silver as the base. Avoid excessive neon, bright gradients, or too many competing effects. Red accent is reserved for alert/recording states in the Nothing-style Island unless the user chooses a different theme.
- The Home Screen must remain readable with busy wallpapers; include automatic contrast scrim or label surfaces.
- Motion is subtle: icon press, folder zoom, page spring, dock response, and edit-mode jiggle. Support Reduce Motion and Battery Saver.

## L4. Home interaction acceptance criteria

- A saved layout appears immediately on Home; app inventory refresh occurs asynchronously.
- No frame waits for disk, package scan, icon decode, network, or large wallpaper decode.
- Drag/drop persists atomically; cancelling a drag restores the original position.
- Moving apps across pages/folders preserves package/profile identity.
- Widget sizes obey provider minimum/resize rules and screen bounds.
- Home swipe-down search does not open the system notification shade accidentally; bottom-edge gestures remain owned by Android.
- Device Back/Home behavior never traps the user in an editing or folder state.
- A minimal, usable Home remains available if blur, Island, a widget provider, or a theme fails.

---

# PART M — ULTRA-RESPONSIVE / LOW-LATENCY PERFORMANCE PLAN

The requirement is a low-latency, smooth launcher experience—not an unmeasured claim of zero latency. Record an untouched baseline during Phase 0, then compare every phase against it.

## M1. Interaction and rendering

- Never perform disk I/O, database queries, PackageManager scans, image decode, network access, or large sorting operations on the main thread.
- Render the last saved Home layout first; refresh package inventory and icons asynchronously.
- Use stable `key` and `contentType` in lazy grids/lists, immutable UI models where appropriate, `remember` for expensive local calculations, and `derivedStateOf`/deferred reads for rapidly changing state.
- Diff app inventory updates; do not rebuild the entire Home model for one install/update.
- Use bounded LRU caches for icons/thumbnails; release bitmap references and cancel obsolete loads.
- Avoid per-item real-time blur and infinite animations. Animate only visible components and stop or reduce effects when not visible, Battery Saver is active, or Reduce Motion is enabled.
- Use Room/DataStore asynchronously; batch layout writes during drag and commit at drop rather than writing every pointer movement.
- Keep event-driven services. Do not poll media, notifications, battery, or app inventory continuously.

## M2. Measurable performance targets (targets, not guarantees)

- 60 Hz frame budget: 16.67 ms; 120 Hz frame budget: 8.33 ms. Profile and report missed frames/jank on actual devices.
- Target responsive visual acknowledgement after a user tap/gesture within approximately 100 ms under normal load; this is an engineering target, not a universal guarantee.
- Establish cold/warm startup measurements on the developer's named reference device in Phase 0. Set a realistic target from the measured baseline rather than inventing a device-independent startup guarantee.
- Home page swipe, app-grid scroll, folder open/close, search typing, and drag/drop must be benchmarked in release-like builds.
- Aim for less than 1% janky frames in repeatable core Home journeys on the agreed reference device; report the actual measurement and test conditions, not only the target.
- Maintain memory budgets and test large app inventories, low-RAM conditions, and long uptime.

## M3. Profiling and optimization tools

- Use Macrobenchmark/StartupTimingMetric for startup and critical journeys where the project supports it.
- Use FrameTiming/JankStats or the current official profiling toolchain to measure jank.
- Use Android Studio Profiler/Perfetto for CPU, memory, frame timing, allocations, and battery analysis.
- Create a Baseline Profile after critical journeys stabilize; use R8/minification in release builds where safe.
- Test both 60 Hz and 120 Hz devices, but do not force a refresh rate or claim 120 fps if the device/system does not allow it.

## M4. AI latency boundary

The launcher UI must remain responsive even while Avi AI is processing. The initial offline build contains only an Avi AI interface/state hook; it does not imply an AI model is bundled or that remote inference exists. Local inference, remote API calls, microphone capture, and network access each require a separate model/resource/privacy decision. Remote AI response latency depends on model, connection, and provider and cannot be guaranteed by UI code.

Official performance references:
- https://developer.android.com/develop/ui/compose/performance
- https://developer.android.com/develop/ui/compose/performance/bestpractices
- https://developer.android.com/topic/performance/baselineprofiles/overview
- https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview

---

# PART N — GOOGLE AI STUDIO AND VS CODE STARTER PROMPTS

## N1. First request to any coding agent (Phase 0 only)

> Read `MARK31_Master_Plan_AI_Prompt.md` completely and inspect the supplied existing repository. Do not edit any files. Produce: (1) repository tree and module map, (2) Gradle/AGP/Kotlin/Compose/SDK/package ID inventory, (3) existing Home/navigation/theme/DI/Room/DataStore/haptic/gesture/island implementation map, (4) baseline build/test results, (5) current Manifest and merged-permission audit, (6) compatibility gaps, (7) exact per-file proposed change list for Phase 1 only, and (8) a short handoff report. Preserve all existing code. Stop and wait for approval.

## N2. Rules for Google AI Studio

Select the **Android** platform explicitly. Do not use the default React/web builder for the native launcher. First confirm whether the current project can be represented without violating its existing Gradle/module structure. If the existing repository is multi-module or uses unsupported build logic, do not flatten it; recommend VS Code/Android Studio as the primary implementation environment and use AI Studio only for a detached Compose design prototype.

Because the Android-specific AI Studio docs currently specify single-Activity/single-module support and ZIP export, do not claim a fully synchronized Android GitHub workflow unless the actual product UI and current official documentation prove it. No coding starts until Phase 0 is reviewed.

## N3. Rules for VS Code Code Agent

Open the canonical local Git repository. Use a feature branch or a separate worktree. Read this Master Plan and the current `PROJECT_STATUS.md`/`AI_HANDOFF.md`. Do not start from a blank project, do not replace Gradle files wholesale, do not edit protected modules without a per-file reason, and do not move past the approved phase gate.

---

**FINAL STATUS: PLANNING ONLY. Home Screen design is now specified. Dual-agent workflow and low-latency acceptance targets are documented. No source code, permissions, APK, or device configuration has been changed by this plan.**


## Current AI toolchain references (verified 2 December 2026)

- Google AI Studio Android app builder and limitations: https://aistudio.google.com/docs/aistudio-android
- Google AI Studio Build Mode: https://aistudio.google.com/docs/aistudio-build-mode
- Android agentic development tool choices: https://developer.android.com/tools/agents/quickstart
- VS Code agent sessions/workspaces: https://code.visualstudio.com/docs/agents/run/agents-window
- VS Code Git branches/worktrees: https://code.visualstudio.com/docs/sourcecontrol/branches-worktrees
- VS Code agent worktrees: https://code.visualstudio.com/docs/agents/run/worktrees
