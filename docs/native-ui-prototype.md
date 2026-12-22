# Native UI prototype

## Source of truth

The visual and interaction reference is the user-supplied `CustomBoot-prototipo (3).html`. This is a native Jetpack Compose implementation, not an embedded WebView. The HTML's layout, color tokens, spacing, typography, component shapes, screen states, and motion are the design baseline. Android-native controls are adapted only where platform behavior requires it.

## Included screens and flows

- Four-page onboarding with horizontal paging, page indicator, skip action, directional page movement, and HTML-matched staggered content reveal (520 ms, 70 ms per child, 48 px directional offset, 0.96 → 1 scale, cubic-bezier .22/1/.36/1). The illustration enters first, followed by the title and description. Reduced motion skips the reveal and uses immediate page changes.
- Simulated login, account creation, password recovery, email-sent state, and guest entry.
- Mascot expression state: normal at rest; wide-eyed while the password field is focused and while login/Google entry is in progress.
- Four-tab shell: Home, Create, Projects, and Settings.
- Local example feed with sorting, votes, saving, and detail presentation.
- Create flow states: empty, analyzing, ready, generating, done, and error presentation.
- Light/dark appearance, reduced-motion preference, and intro replay.
- Snackbar feedback and Compose transitions.

## Mascot asset status

The supplied HTML contains both transparent WebP data URIs (M1 normal and M2 wide-eyed). Their decoded source dimensions are 360 × 332 RGBA and 454 × 480 RGBA respectively, each with a real alpha channel. The current drawable assets in this branch have not yet been replaced with those extracted payloads; this transfer is pending. The Compose mascot keeps the existing 3-second float, 160 ms crossfade, and spring expression response. The wide-eyed expression is shown while the password field is focused and during simulated sign-in.

## Explicitly not implemented in this phase

- Selecting and decoding real media.
- Real media analysis or MRC generation.
- Creating, validating, exporting, or sharing a real MRC file.
- Installing or replacing Xiaomi Theme Manager boot animations.
- Backup, restore, Shizuku, root, or Theme Manager integration.
- Real account authentication, Google sign-in, remote feed, or server persistence.

The create flow uses sample values and timed UI-only progress. The sample filename is fictional. The apply action is disabled. Login and Google controls are demonstrations only and must not be presented as real authentication.

## Design and motion notes

The motion system combines Jetpack Compose transitions with Airbnb Lottie Compose 6.7.1 (Apache-2.0). The mascot preserves the HTML's 160 ms opacity / overshooting scale response and 3-second float using Compose state-driven animation. Tab changes use a restrained directional slide with fade; auth headings use a short vertical fade/slide; auth layout changes animate their size; and onboarding replays the HTML's complete staggered reveal on every page change. Lottie is reserved for expressive vector feedback: a continuously rotating segmented loader during the analysis state and a one-shot overshooting success mark on completion. The mascot's original WebP artwork remains untouched. Reduced motion replaces Lottie playback with static Compose indicators and also disables the mascot float and decorative transitions. Both Lottie files are bundled locally and do not require network access.

The Android UI is structurally native; exact pixel parity with a browser is not guaranteed because typography metrics, text fields, insets, and rendering differ between platforms. Remaining work includes a full screen-by-screen visual comparison, custom HTML-matched text fields/navigation/details transitions, and device screenshot review.

## Animation dependencies and assets

- `com.airbnb.android:lottie-compose:6.7.1` (Apache-2.0) provides native vector animation playback in Compose.
- `res/raw/boot_loader.json` is the looping segmented loader used during the analysis demonstration.
- `res/raw/boot_success.json` is the one-shot success confirmation.
- Compose remains responsible for navigation, mascot state, layout and simple transitions. Lottie is reserved for authored vector feedback.
- Reduced motion uses static Compose fallbacks for both Lottie states.

## Validation status

A successful CI build and tests are required before describing this revision as compiled. It has not yet been installed or visually validated on a physical Xiaomi device. The workflow is intended to run only for `pull_request` events.


## Reference-library compatibility decisions

The current `skills.md` is normative: its web/React/CSS references (Motion for JavaScript, Anime.js, Motion Canvas, Manim, Two.js, Konva, TweenJS, Shifty, Ola, React Bits, Magic UI, Aceternity UI, Motion Primitives and similar catalogs) are research sources, not Android runtime dependencies. They are not copied into the APK because they target browsers, JavaScript, Python, or video production. Their applicable motion principles are translated into Compose. Lottie Compose is the currently adopted external Android animation runtime; Compose owns state-driven transitions, paging, stagger, accessibility, and reduced-motion behavior. Dependencies are added only when a concrete native use case and maintenance/license/size trade-off are justified.


## Login visual refresh and system appearance

The login screen has a layered, theme-aware Material 3 composition with dynamic wallpaper-derived colors on Android 12+ when Appearance is set to System, tonal surfaces, restrained outline/elevation, icon-led fields, stronger typographic hierarchy, and a vertical staggered entrance. Reduced motion bypasses the sequence. Authentication and Google sign-in remain demonstrations.

## Home detail motion

Selecting a sample preview opens the detail sheet with a 480 ms scale-up on the preview and a top-to-bottom reveal. Text and metadata use 360 ms transitions with a 120 ms initial delay plus 60 ms per subsequent element. Reduced motion presents the final state immediately.
