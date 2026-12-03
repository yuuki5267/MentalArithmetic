# Mental Arithmetic

**Train your mental math.** An Android game: add and subtract columns of numbers in your head, with
as many digits and numbers as you can handle. Practice at your own pace, or chase a high score.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-25%20(Android%207.1)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/targetSdk-36%20(Android%2016)-3DDC84?logo=android&logoColor=white)

<p align="center">
  <img src="docs/screenshots/home.png" width="16%" alt="Main menu" />
  <img src="docs/screenshots/settings.png" width="16%" alt="Settings" />
  <img src="docs/screenshots/game.png" width="16%" alt="Playing a round" />
  <img src="docs/screenshots/game_correct.png" width="16%" alt="Correct answer" />
  <img src="docs/screenshots/game_over.png" width="16%" alt="High Score game over with a new best" />
  <img src="docs/screenshots/home_dark.png" width="16%" alt="Main menu in dark mode" />
</p>

## Features

**Two ways to play**
- **Practice:** endless questions at your own pace
- **High Score:** 3 hearts for the whole run. A wrong answer costs a heart and you retry the same
  question; skipping costs a heart too. When the hearts run out, the run ends and your best is saved
- Best scores are kept **per settings combination**, so a run on 1 digit never competes with one on
  6 digits; the main menu shows the best for your current settings

**Gameplay**
- Questions written out as a vertical sum, digits aligned by place value
- Three operations: **Addition**, **Subtraction** (always a positive result) and **Mixed** (positive
  and negative numbers); **Multiplication** and **Division** are coming soon
- Choose **1–8 digits** per number and **up to 10 numbers** per question
- Chunky on-screen keypad with a ± key for negative answers (hardware keyboards work too)
- Hearts in the top bar, with a **streak** (Practice) or **score** (High Score) counter; **Skip** and **Next**
- The correct answer is revealed when you run out of chances or skip
- Encouraging feedback, picked at random so it never repeats twice in a row. Compliments grow with
  your streak and change colour: green for 1–5 in a row, blue for 6–10, purple from 11
- Shake and haptic feedback on a wrong answer, a bounce on a correct one

**Settings**
- Steppers that can't go out of range, an operation picker, and a **live preview** of a sample
  question
- Every change is saved instantly; the main menu shows your current settings

**Everywhere**
- Light and dark theme in a playful pastel style
- Adapts to small and large phones, landscape (two-pane layout) and large font sizes
- Your round survives rotation, and even the system closing the app in the background
- Respects the system "remove animations" setting; screen-reader labels for TalkBack
- Fully offline, no permissions, no data collected

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.4 (100%) |
| UI | Jetpack Compose, Material 3, edge-to-edge |
| Architecture | MVVM: stateless screens, `ViewModel` + `StateFlow`, repository |
| Async | Kotlin coroutines and Flow |
| State | `SavedStateHandle` (process death), `collectAsStateWithLifecycle` |
| Persistence | Preferences DataStore behind a repository interface (migrates old SharedPreferences) |
| Dependency injection | Manual: one `AppContainer` owned by the `Application` |
| Build | Gradle 9.6 with Kotlin DSL, version catalog, AGP 9.5, R8 for release builds |
| Testing | JUnit 4, kotlinx-coroutines-test, Compose UI tests |

## Architecture

```
app/src/main/java/dev/groundshine/mentalarithmetic/
├── MainActivity.kt, SettingsActivity.kt, GameActivity.kt   thin hosts: wire ViewModels to screens
├── AppContainer.kt              Application + manual DI container (one instance of each dependency)
├── data/
│   ├── GameSettings.kt          settings model + Operation (limits and rules live here)
│   ├── QuestionGenerator.kt     pure, deterministic question generation
│   ├── PlayMode.kt              Practice / High Score as sets of rules the game reads
│   ├── BestScoreRepository.kt   best score per settings combination (DataStore, atomic compare)
│   ├── DataStores.kt            DataStore setup: corruption handling, SharedPreferences migration
│   └── SettingsRepository.kt    interface + DataStore implementation (Flow-based)
└── ui/
    ├── home/                    main menu + ViewModel (settings combined with best score)
    ├── settings/                Settings screen + ViewModel
    ├── game/                    game screen, ViewModel and round state machine
    ├── components/              reusable UI (3D "chunky" button, vertical sum, ...)
    ├── motion/                  entrance animation, reduced-motion support
    └── theme/                   colours, typography, surfaces
```

Some design decisions:
- **Screens are stateless.** Each screen takes a state object and callbacks, so it can be previewed in
  Android Studio and tested without the app running.
- **A round is a small state machine** (`Playing → Correct / Revealed / GameOver`). Illegal states, such as
  checking an answer after the round ended, can't be represented.
- **Play modes are rules, not branches.** `PlayMode` declares what a mode does (hearts last the whole run,
  skipping costs a heart, a best score is saved) and the ViewModel follows those rules, so a new mode
  is mostly a new entry.
- **Invalid settings can't exist.** `GameSettings` validates itself, and the UI uses steppers instead
  of free text.
- **Game logic is pure Kotlin**, so the generator and ViewModels are covered by fast JVM unit tests.

## Building and running

**Requirements:** Android Studio Rabbit 2 (2026.2.2) or newer, with the **Android 17 (API 37.2) SDK
Platform** installed (*Tools → SDK Manager → SDK Platforms*). The JDK bundled with Android Studio is
used for builds.

1. Clone the repository and open the folder in Android Studio.
2. Let Gradle sync, then run the **app** configuration on an emulator or device (Android 7.1+).

From the command line:

```bash
./gradlew assembleDebug                 # build the debug APK
./gradlew testDebugUnitTest             # JVM unit tests
./gradlew connectedDebugAndroidTest     # Compose UI tests (needs a running emulator or device)
./gradlew lintDebug                     # Android lint
```

## Roadmap

- [x] High Score mode with saved best scores
- [ ] Multiplication and division modes
- [ ] More modes (for example timed challenges, and maybe player vs player)
- [ ] Custom font and screen transitions
- [ ] Google Play release

## History

This started in 2023 as a small Java project with XML layouts, and was rebuilt in 2026 step by step:
first the build (AGP 9, Gradle 9, SDK 36, AndroidX), then every screen moved to Kotlin and Jetpack
Compose, finishing with the removal of the old View system. The commit history follows that path one
step per commit.

Documentation of the original version:
[project documentation](https://docs.google.com/document/d/1Urgkp6NbwSEshDnWT-ozFNrNaA9OjBNfGIu5G1JcWIo/edit#heading=h.u0gpkgkb8bh9)
· [version details](https://docs.google.com/document/d/1i1L3KYQgnkjIs3bn9oxGgujiVlwcbFYo9-SsvNxHQww/edit#heading=h.78b2sqak8zv8)
