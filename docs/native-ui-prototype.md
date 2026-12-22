# Native UI prototype

## Source of truth

The visual and interaction reference is the user-supplied `CustomBoot-prototipo (3).html`. This is a native Jetpack Compose implementation, not an embedded WebView. The HTML's layout, color tokens, spacing, typography, component shapes, screen states, and motion are the design baseline. Android-native controls are adapted only where platform behavior requires it.

## Included screens and flows

- Four-page onboarding with horizontal paging, page indicator, skip action, and native transitions.
- Simulated login, account creation, password recovery, email-sent state, and guest entry.
- Mascot expression state: normal at rest; wide-eyed while the password field is focused and while login/Google entry is in progress.
- Four-tab shell: Home, Create, Projects, and Settings.
- Local example feed with sorting, votes, saving, and detail presentation.
- Create flow states: empty, analyzing, ready, generating, done, and error presentation.
- Light/dark appearance, reduced-motion preference, and intro replay.
- Snackbar feedback and Compose transitions.

## Mascot asset status

The branch contains the user's original WebP assets `sticker_1797300513740.webp` (normal) and `sticker_1797300518756.webp` (wide-eyed). They are referenced from `drawable-nodpi` without re-encoding. The old approximate vector drawings were removed. Compose reproduces the HTML frame (176 × 164 dp), `ContentScale.Fit`, bottom alignment, overlapping layers, 3-second vertical float, 160 ms opacity crossfade, and a spring scale response with its transform origin at the bottom center. The wide-eyed image is shown while the password field is focused and while the simulated sign-in is in progress.

## Explicitly not implemented in this phase

- Selecting and decoding real media.
- Real media analysis or MRC generation.
- Creating, validating, exporting, or sharing a real MRC file.
- Installing or replacing Xiaomi Theme Manager boot animations.
- Backup, restore, Shizuku, root, or Theme Manager integration.
- Real account authentication, Google sign-in, remote feed, or server persistence.

The create flow uses sample values and timed UI-only progress. The sample filename is fictional. The apply action is disabled. Login and Google controls are demonstrations only and must not be presented as real authentication.

## Design and motion notes

The latest motion pass uses short, intentional transitions rather than applying one spring to every interaction: the mascot uses the HTML's 160 ms opacity / 380 ms overshooting scale behavior; tab changes use a restrained 26 px directional slide with a fade; auth headings use a short vertical fade/slide; and auth layout changes animate their size. The reduced-motion preference disables these transitions and the mascot float. The implementation uses Compose animation APIs, not a JavaScript motion dependency. Spring is used for interruptible, state-driven mascot scale; tween is used for fixed-duration opacity and navigation transitions. This follows the project motion requirements: movement communicates state, durations are consistent by interaction type, and decorative motion stops when reduced motion is enabled.

The Android UI is structurally native; exact pixel parity with a browser is not guaranteed because typography metrics, text fields, insets, and rendering differ between platforms. Remaining work includes a full screen-by-screen visual comparison, custom HTML-matched text fields/navigation/details transitions, and device screenshot review.

## Validation status

A successful CI build and tests are required before describing this revision as compiled. It has not yet been installed or visually validated on a physical Xiaomi device. The workflow is intended to run only for `pull_request` events.
