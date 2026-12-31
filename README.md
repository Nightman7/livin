# Livin

I built Livin because I wanted an app that actually helped me run my projects and days without feeling like another noisy checklist app. Most productivity tools either drown you in dashboards or forget how real days work — you get distracted by Reels, carry tasks over, skip a morning step, and stop opening the app by week two.

Livin is meant to stay genuinely useful in the middle of that: calm enough to think in, strict enough to protect your attention when you ask it to, and completely offline-first on your phone. Built natively with Kotlin, Jetpack Compose, Material 3 Expressive, Room, and DataStore — no accounts required, no cloud lock-in, and no ads.

![Livin Overview](docs/screenshots/hero-banner.jpg)

## Three Interfaces, One App

Every screen in Livin runs on a shared theme-token layer with three distinct visual styles you can switch live in **Settings > Profile & Appearance**:

- **Editorial** — Instrument Serif display typography, warm paper/obsidian surfaces, soft rounded containers, and single-accent discipline.
- **Cyber** — Full JetBrains Mono telemetry across headings, numbers, and body copy, chamfered corner frames, hairline rails, and subtle background grid syntax.
- **Pop** — Neo-brutalist Bricolage Grotesque & Plus Jakarta Sans, 3D offset keycap borders, and an intentional multi-color palette (Butter Yellow, Mint, Coral Pink, Soft Tangerine, Periwinkle).

All three styles support **System**, **Light**, **Dark**, and true **AMOLED** modes alongside 12 selectable accent swatches.

## What's Inside

- **Today** — Time-aware greetings, daily progress summary, Top 3 Priorities, Upcoming Tasks, Today's Habits, Daily Mood, and a **Morning Protocol** that celebrates when you finish all steps, folds itself shut, and glides quietly down above Daily Mood.
- **Tasks, Ideas, Habits & Morning** — Connected workspace with a thumb-zone, tab-aware `+` menu (`New Task`, `Capture Idea`, `New Habit`, `New Morning Step`, `Stuck? Reset`).
  - **Priority weighting** (`Low`, `Medium`, `High`, `Critical`) visibly re-sorts lists and highlights Top 3 candidates.
  - **Habits** use recovery-oriented consistency with weekly grace days, intentional Rest Days, 28-day heatmaps, and full create/edit/delete support.
  - **Morning Protocol** supports adding, editing, reordering, skipping without breaking honesty, and gating Instagram until your first real step is complete.
- **Deep Work** — Pomodoro and custom focus timers with break controls, linked tasks, distraction counters, and session history.
- **Journal** — Rich visual editor with live bold/italic/underline/highlight/text colors, checklists, bulleted & numbered lists, dividers, voice input, quick `/` commands, live word count, auto-saved drafts, and a floating capsule toolbar that tucks into a corner chip while you type.
- **Insights & Wellbeing** — Offline Weekly Brief engine, screen-time breakdowns (with optional Lawnicons icon pack loading), and **Instagram Guard** (`Reels-only`, `Allow 1 Reel (No Scroll)`, and whole-app limits) powered by an instant `TYPE_ACCESSIBILITY_OVERLAY`.
- **Personal Coach (Optional)** — Bring your own Gemini (or OpenAI-compatible) API key directly inside **Settings > Personal Coach**. Keys stay stored locally in encrypted/excluded preferences on your device and are never baked into the app.

| Tasks & Priority | Journal Editor | Insights & Weekly Brief | Wellbeing & Guard |
| --- | --- | --- | --- |
| ![Tasks and Priority](docs/screenshots/tasks-and-priority.jpg) | ![Journal Editor](docs/screenshots/journal-editor.jpg) | ![Insights Weekly](docs/screenshots/insights-weekly.jpg) | ![Wellbeing Guard](docs/screenshots/wellbeing-guard.jpg) |

## Permissions & UPI Notice (India)

Livin keeps optional Android permissions strictly opt-in:

- **Usage Access (`PACKAGE_USAGE_STATS`)** — Needed only for Screen Time analytics and daily app-limit tracking inside Insights > Wellbeing.
- **Accessibility Service (`AccessibilityService`)** — Needed only if you turn on **Instagram / Reels Guard**. Configured strictly to monitor `com.instagram.android` (`canPerformGestures="false"`, `canTakeScreenshot="false"`), with an instant native overlay so it doesn't hijack other apps.
- **Notification Listener** — Optional, used only to count notification volume per app locally. Never reads or stores message content.

**UPI-Safe Mode:** Some Indian banking and UPI payment apps warn or refuse to run while any Accessibility Service is enabled on the device. Livin includes **UPI-Safe Mode**, which lets you pause the guard service cleanly with one tap before opening a payment app and reminds you to turn it back on afterward.

## Privacy

- **Offline-first by default.** Tasks, habits, focus sessions, journal entries, mood logs, and usage stats live locally in Room on your phone.
- **No analytics SDKs, trackers, or ads.**
- **Local backups.** Export and import JSON backups directly from Settings (backups from earlier `MORNINGOS` builds remain compatible).
- **Secure key storage.** Your optional Personal Coach API key lives in local preferences excluded from Android Auto Backup (`backup_rules.xml` and `data_extraction_rules.xml`).

## Install

1. Download the latest signed **`Livin-release.apk`** from the [Releases](https://github.com/Nightman7/livin/releases) page on your Android phone (Android 8.0 / API 26 or newer).
2. Open the APK and allow **Install unknown apps** for your browser or file manager if prompted.
3. Optional: enable Usage Access or Accessibility Guard from **Insights > Wellbeing** only if you want those features.

> Note: Upgrading from an earlier `MORNINGOS` APK works in place with all your data preserved because the internal Android package ID (`com.morningos.app`) was intentionally kept unchanged.

## Build From Source

Requirements: Android SDK (`compileSdk 36`, `targetSdk 35`, `minSdk 26`), JDK 17, Gradle 8.8+ (or Android Studio).

```bash
git clone https://github.com/Nightman7/livin.git
cd livin
cp local.properties.example local.properties
# Edit local.properties to set sdk.dir=/path/to/your/Android/Sdk

gradle assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

For unit tests and lint:

```bash
gradle testDebugUnitTest lintDebug
```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for local setup notes and guidelines on opening issues or pull requests.

## License

Released under the [MIT License](LICENSE). Copyright (c) 2026 Nightman7.
