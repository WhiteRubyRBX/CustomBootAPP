# Native UI prototype

## Scope

The first native UI pass translates the supplied `CustomBoot-prototipo.html` into Kotlin and Jetpack Compose. It is intentionally a visual and interaction prototype.

Included screens and flows:

- Four-page first-run introduction.
- Simulated login, account creation, password recovery, and guest entry.
- Four-tab shell: Home, Create, Projects, and Settings.
- Local example feed with sorting, votes, saving, and a details bottom sheet.
- Create flow states: empty, analyzing, ready, generating, done, and error presentation.
- Light/dark appearance, reduced-motion preference, and intro replay.
- Snackbar feedback and native Compose transitions.

## Explicitly not implemented in this phase

- Selecting and decoding real media.
- Real media analysis or MRC generation.
- Creating, validating, exporting, or sharing a real MRC file.
- Installing or replacing Xiaomi Theme Manager boot animations.
- Backup, restore, Shizuku, root, or Theme Manager integration.
- Real account authentication, Google sign-in, remote feed, or server persistence.

The create flow uses sample values and timed UI-only progress. The sample filename is fictional. The apply action is disabled. Login and Google controls are demonstrations only and must not be presented as real authentication.

## Design and motion notes

The implementation uses native Compose and Material 3 components, with the HTML prototype's indigo accent, rounded cards, compact spacing, dark preview stage, four-tab navigation, and screen structure. AnimatedContent is used for tab and intro changes; the preview motifs are drawn with Compose Canvas and infinite transitions.

The reduced-motion setting is persisted and is applied to the main tab transition. Further review is required to ensure every decorative animation and every transition honors it.

## Validation status

This commit is source implementation only. A successful CI build and tests are required before describing it as compiled. It has not been installed or visually validated on a physical Xiaomi device.