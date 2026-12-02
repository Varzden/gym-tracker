# Gym Tracker

[![Android CI](https://github.com/Varzden/gym-tracker/actions/workflows/android.yml/badge.svg)](https://github.com/Varzden/gym-tracker/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A small, offline-first Android app for logging strength training. Organise exercises by
training day, log weight / sets / reps in one tap, and watch the weight on each lift climb
over time. Built with Kotlin and Jetpack Compose, no backend, no account.

I built it for my own workouts and kept it deliberately focused: everything you need between
sets, nothing you need to scroll past.

<p align="center">
  <img src="docs/screenshots/home_dark.png" width="200" alt="Home screen, dark theme" />
  <img src="docs/screenshots/exercise_dark.png" width="200" alt="Exercise history with progress chart, dark theme" />
  <img src="docs/screenshots/home_light.png" width="200" alt="Home screen, light theme" />
  <img src="docs/screenshots/exercise_light.png" width="200" alt="Exercise history, light theme" />
</p>

## Features

- **Training days as tabs.** Create as many days as your split needs (Push / Pull / Legs, Upper / Lower, ...), rename or delete them.
- **One-tap logging.** Each exercise card is pre-filled with your last session, so a repeat workout is just a tap on ✓. Entries on the same calendar day update instead of duplicating.
- **Progress per exercise.** Session count, best and last weight, a weight-over-time chart (drawn on a Compose `Canvas`, no charting library) and the full history with delete.
- **Targets.** Keep a free-text target like `4x8-10` next to every exercise.
- **Reorder, edit, delete** exercises from a card menu.
- **Light, dark or system theme**, applied app-wide through AppCompat night mode, with a matching splash screen.
- **English and Croatian**, switchable in-app via per-app language preferences (also exposed in Android 13+ system settings).
- **Seamless upgrade from 1.x.** The original SharedPreferences data is imported into the database on first launch.
- Fully offline; the database is included in Android Auto Backup.

## Architecture

The app is a single module following the
[recommended app architecture](https://developer.android.com/topic/architecture): a UI layer of
Compose screens driven by `ViewModel`s that expose a single `StateFlow<UiState>`, a data layer
behind a repository interface, and plain Kotlin domain models in between.

```
ui/            Compose screens, ViewModels, UiState, navigation
  home/        HomeScreen + HomeViewModel (days, exercises, logging, dialogs)
  exercise/    ExerciseDetailScreen + ViewModel (stats, chart, history)
  components/  ExerciseCard, dialogs, empty state, formatting helpers
  theme/       Material 3 colour schemes and typography
domain/model/  WorkoutDay, Exercise, SetLog, ExerciseSummary, SetEntry, ThemeMode
data/
  repository/  WorkoutRepository (interface) + OfflineWorkoutRepository (Room)
  local/       Room entities, DAOs, database, mappers
  preferences/ UserPreferencesRepository (DataStore)
  legacy/      LegacyDataParser: reads the 1.x SharedPreferences layout
  AppInitializer: one-off import of 1.x data, or seeding of a starter routine
di/            Hand-rolled AppContainer (the app is too small for a DI framework)
```

Key decisions:

- **Unidirectional data flow.** ViewModels combine repository `Flow`s into one immutable `UiState`; the UI sends events back through plain function calls. One-off effects (snackbars) travel through a `Channel`.
- **Dialog state lives in the ViewModel**, so an open dialog survives rotation and the theme switch that recreates the Activity.
- **Room queries do the work.** The home screen is one query that joins each exercise with its latest session, observed as a `Flow` so the UI updates on every write.
- **Same-day upsert in the repository.** Logging twice on one day edits the existing entry; this keeps history clean without the UI knowing about it.
- **Type-safe navigation** with `@Serializable` routes and `SavedStateHandle.toRoute()`.
- **Testability by construction.** The repository is an interface with an in-memory fake; the legacy parser and input parser are pure Kotlin; the initializer takes its clock and sample routine as parameters.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.2, coroutines + Flow |
| UI | Jetpack Compose, Material 3, Navigation Compose (type-safe routes) |
| State | `ViewModel` + `StateFlow`, `SavedStateHandle` |
| Persistence | Room (KSP, exported schema), DataStore Preferences |
| Serialization | kotlinx.serialization (routes, legacy JSON) |
| App shell | AppCompat (night mode + per-app locales), Core SplashScreen, edge-to-edge |
| Build | AGP 9, Gradle version catalog, R8 for release |
| Tests | JUnit 4, kotlinx-coroutines-test, Turbine, AndroidX Test + in-memory Room |
| CI | GitHub Actions: build, unit tests, lint |

## Data model

```
workout_days 1 ──< exercises 1 ──< set_logs
  id, name, position   id, dayId, name, target, position   id, exerciseId, weightKg?, sets?, reps, loggedAt
```

Foreign keys cascade, so deleting a day removes its exercises and their history. `weightKg` and
`sets` are nullable because a bodyweight exercise or a timed hold does not have them; `reps` is
free text so ranges like `8-10` or `30 s` work.

## Testing

```bash
./gradlew testDebugUnitTest          # JVM: parsers, initializer, HomeViewModel
./gradlew connectedDebugAndroidTest  # device/emulator: Room repository (ordering, cascades, same-day upsert)
./gradlew lintDebug
```

Unit tests cover the input parser, the 1.x data parser, the first-run initializer (against a real
DataStore in a temp folder) and the home ViewModel (against the in-memory fake repository).
The instrumented test runs the real Room database in memory.

## Building

Requirements: a current stable Android Studio (AGP 9.3 support) with JDK 21, or just the Gradle
wrapper plus an Android SDK. The build downloads the required SDK platform automatically.

```bash
git clone https://github.com/Varzden/gym-tracker.git
cd gym-tracker
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

The application id is still `com.example.gymtracker` on purpose: it keeps existing installs
(and their data) upgrading in place. The Kotlin namespace is `com.varzden.gymtracker`.

## Possible next steps

- Rest timer between sets
- Export / import as JSON
- Volume and estimated 1RM statistics
- Home screen widget for today's day

## License

[MIT](LICENSE)
