# Contributing to Livin

Thanks for checking out Livin. Contributions, bug reports, and UI polish ideas are welcome.

## Local Setup

1. Fork and clone the repository.
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir` to your Android SDK location.
3. Open the project in Android Studio (JDK 17) or build from the terminal:
   ```bash
   gradle testDebugUnitTest lintDebug
   gradle assembleRelease
   ```
4. Never commit `local.properties`, keystores (`.jks`, `.keystore`), APKs, or real API keys.

## Guidelines

- **Keep it offline-first.** Features should work without requiring a network connection or third-party account.
- **Respect the three interface styles.** New components and screens should read from `MorningTheme` tokens so they work across **Editorial**, **Cyber**, and **Pop** (in Light, Dark, and AMOLED modes).
- **Preserve existing data.** Any Room schema changes need a non-destructive migration; do not wipe or break existing local preferences.
- **No unnecessary permissions or dependencies.** Only ask for Android permissions when the user explicitly turns on the feature that needs them.

## Reporting Issues

When opening an issue, include:
- Android version and phone model
- Livin version (`Settings` top-right badge)
- Active interface style (`Editorial`, `Cyber`, or `Pop`) and theme mode
- Short steps to reproduce (or a screenshot if it's a visual bug)
