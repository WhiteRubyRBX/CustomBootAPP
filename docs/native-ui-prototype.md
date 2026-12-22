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

The HTML contains two embedded WebP expressions. Their visual appearance and behavior were inspected. The current Kotlin branch includes native vector redraws for the normal and wide-eyed expressions so the UI compiles and the interaction can be reviewed. **These vector files are approximations, not the original embedded WebP files.** Replacing them with the exact original WebP assets remains an outstanding fidelity item; do not describe the mascot artwork as pixel-identical yet.

## Explicitly not implemented in this phase

- Selecting and decoding real media.
- Real media analysis or MRC generation.
- Creating, validating, exporting, or sharing a real MRC file.
- Installing or replacing Xiaomi Theme Manager boot animations.
- Backup, restore, Shizuku, root, or Theme Manager integration.
- Real account authentication, Google sign-in, remote feed, or server persistence.

The create flow uses sample values and timed UI-only progress. The sample filename is fictional. The apply action is disabled. Login and Google controls are demonstrations only and must not be presented as real authentication.

## Design and motion notes

The current pass removes generic prototype labels, restores the HTML's indigo gradient hero and compact card treatment, and implements the onboarding pager and password/entry mascot states in Compose. The Android UI is structurally native; exact pixel parity with a browser is not guaranteed because typography metrics, text fields, insets, and rendering differ between platforms. Remaining work includes a full screen-by-screen visual comparison, exact mascot asset replacement, custom HTML-matched text fields/navigation/details transitions, and device screenshot review.

Reduced-motion behavior and all transitions still require a dedicated audit.

## Validation status

A successful CI build and tests are required before describing this revision as compiled. It has not yet been installed or visually validated on a physical Xiaomi device. The workflow is intended to run only for `pull_request` events.
