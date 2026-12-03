<img src="docs/icon.png" width="72" align="left" alt="Gym Tracker icon" />

# Gym Tracker

[![Android CI](https://github.com/Varzden/gym-tracker/actions/workflows/android.yml/badge.svg)](https://github.com/Varzden/gym-tracker/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A small, offline-first Android app for logging strength training. Organise exercises by
training day, log weight / sets / reps in one tap, and watch the weight on each lift climb
over time. Built with Kotlin and Jetpack Compose, no backend, no account.

I built it for my own workouts and kept it deliberately focused: everything you need between
sets, nothing you need to scroll past.

<p align="center">
  <img src="docs/screenshots/home_dark.png" width="180" alt="Workout tab with rest timer, dark theme" />
  <img src="docs/screenshots/progress_dark.png" width="180" alt="Progress tab, dark theme" />
  <img src="docs/screenshots/exercise_dark.png" width="180" alt="Exercise history with progress chart, dark theme" />
  <img src="docs/screenshots/body_weight_dark.png" width="180" alt="Body weight with its chart and history, dark theme" />
  <img src="docs/screenshots/home_light.png" width="180" alt="Workout tab, light theme" />
  <img src="docs/screenshots/settings_light.png" width="180" alt="Settings, light theme" />
</p>

## Features

- **Training days as tabs.** Create as many days as your split needs (Push / Pull / Legs, Upper / Lower, ...), rename or delete them from the button at the end of the tab row. With more than three days the row scrolls.
- **Adding an exercise is always in reach:** a plus in the top bar, and a labelled button at the end of the list.
- **One-tap logging.** Each exercise card is pre-filled with your last entry, so a repeat workout is just a tap on ✓. Entries on the same calendar day update instead of duplicating, and a card you have logged today switches to a "done" look.
- **Input that explains itself.** The weight and sets fields only take what they can store, the save button is never greyed out, and saving something incomplete says what is missing under the field instead of doing nothing.
- **Opens on the right day.** A cold start lands on the day you trained least recently (or the one you started today), so a Push / Pull / Legs rotation needs no tab hunting.
- **Rest timer.** Optional countdown (1 to 3 minutes) that starts when you save a set. It runs in a foreground service with a live notification, so it survives the screen locking, and vibrates when the rest is over. +30 s and Skip from the app or the notification.
- **Progress per exercise.** Workout count, best and last weight, a weight-over-time chart (drawn on a Compose `Canvas`, no charting library) and the full history. Entries can be edited, and deleting one is instant with an Undo instead of a confirmation dialog.
- **Progress tab.** Every exercise with its best weight and a sparkline of recent entries, grouped by day, plus the number of workouts (days trained) in total and in the last 7 days.
- **Body weight.** One reading per day, logged from the Progress tab in a couple of taps. Its own screen shows the last reading, the change since the first one, a chart and the history, with the same edit and undo-able delete as an exercise. It uses the weight unit you picked and travels in the backup.
- **Backup and restore.** Export everything as a JSON file through the system file picker and restore it on any device. Android Auto Backup covers the database as well.
- **Kilograms or pounds.** The app starts in the unit of the device's region and the setting can be switched at any time: the log is stored in kilograms and converted where it is typed and shown, so nothing is rewritten and backups stay the same.
- **Targets.** Keep a free-text target like `4x8-10` next to every exercise.
- **Reorder, edit, delete** exercises from a card menu.
- **Settings screen** for the rest timer, weight unit, theme (light, dark or system, applied app-wide through AppCompat night mode with a matching splash screen), language and backups.
- **Holds up at large text.** Every screen is laid out for the largest system font size (200%): side-by-side controls stack instead of clipping, and empty states and dialogs scroll when they do not fit. Text and control outlines meet WCAG 2.2 AA contrast in both themes, section titles are exposed as headings to screen readers, and every screen passes the Accessibility Test Framework checks on a device.
- **English and Croatian**, switchable in-app via per-app language preferences (also exposed in Android 13+ system settings). The decimal separator follows the locale (`87.5 kg` or `87,5 kg`), and both are accepted when typing.
- **Private by construction.** The app does not request the internet permission, so nothing you log can leave the device unless you export it. No account, no ads, no analytics. See the [privacy policy](PRIVACY.md).

## Architecture

The app is a single module following the
[recommended app architecture](https://developer.android.com/topic/architecture): a UI layer of
Compose screens driven by `ViewModel`s that expose a single `StateFlow<UiState>`, a data layer
behind a repository interface, and plain Kotlin domain models in between.

```
ui/            Compose screens, ViewModels, UiState
  navigation/  GymTrackerApp: app shell with bottom navigation, rest timer bar and the NavHost
  home/        HomeScreen + HomeViewModel (days, exercises, logging, dialogs)
  progress/    ProgressScreen + ViewModel (per-exercise overview, weekly totals)
  bodyweight/  BodyWeightScreen + ViewModel (readings, chart, history), and the row shown on the progress tab
  exercise/    ExerciseDetailScreen + ViewModel (stats, chart, history edit/delete)
  settings/    SettingsScreen + ViewModel (rest timer, theme, language, backup)
  components/  ExerciseCard, RestTimerBar, Sparkline, StatRow, grouped list rows, dialogs, empty state, field errors
  theme/       Material 3 colour schemes, typography, the spacing scale and the icon set
domain/        WorkoutDay, Exercise, SetLog, ExerciseSummary, SetEntry, BodyWeight, WeightUnit, ThemeMode;
               suggestDay() picks the day to open on, aggregateProgress() condenses history
data/
  repository/  WorkoutRepository (interface) + OfflineWorkoutRepository (Room)
  local/       Room entities, DAOs, database, mappers
  preferences/ UserPreferencesRepository (DataStore)
  backup/      BackupCodec (JSON format) + BackupFiles (content URIs)
  legacy/      LegacyDataParser: reads the 1.x SharedPreferences layout
  AppInitializer: one-off import of 1.x data, or seeding of a starter routine
timer/         RestTimer (plain Kotlin countdown) + RestTimerService (foreground service, notifications)
di/            Hand-rolled AppContainer (the app is too small for a DI framework)
```

Key decisions:

- **Unidirectional data flow.** ViewModels combine repository `Flow`s into one immutable `UiState`; the UI sends events back through plain function calls. One-off effects (snackbars) travel through a `Channel`.
- **Dialog state lives in the ViewModel**, so an open dialog survives rotation and the theme switch that recreates the Activity.
- **Room queries do the work.** The home screen is one query that joins each exercise with its latest entry, observed as a `Flow` so the UI updates on every write.
- **Same-day upsert in the repository.** Logging twice on one day edits the existing entry; this keeps history clean without the UI knowing about it.
- **Type-safe navigation** with `@Serializable` routes and `SavedStateHandle.toRoute()`. The app shell owns the window insets and the bottom bar; screens never apply insets themselves.
- **One timer, three observers.** `RestTimer` is a plain Kotlin class anchored to an end timestamp and owned by the app container. The home screen, the foreground service and the notification actions all drive the same `StateFlow`, so the countdown survives navigation and the screen turning off.
- **Design tokens, not literals.** Screens take colours from the Material 3 scheme, type from the type scale, gaps from a `Spacing` scale and icons from one `AppIcons` object (Material Symbols as vector drawables, so only the glyphs in use ship).
- **One rule for tight layouts.** `isTextCramped()` compares the window width with the font scale; the log fields, stat tiles and progress rows all switch to a stacked layout from that single signal, which covers large fonts and narrow phones alike.
- **Validation is a pure function.** `SetEntryParser.validate()` decides what is wrong with an entry; the card and the edit dialog only display the result, and only after a failed save, so nobody is told off while still typing.
- **Testability by construction.** The repository is an interface with an in-memory fake; the legacy parser, backup codec, input parser and day suggestion are pure Kotlin; the ViewModels and the timer take a clock as a parameter.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.5, coroutines + Flow |
| UI | Jetpack Compose, Material 3, Navigation Compose (type-safe routes) |
| State | `ViewModel` + `StateFlow`, `SavedStateHandle` |
| Persistence | Room (KSP, exported schema), DataStore Preferences |
| Serialization | kotlinx.serialization (routes, legacy JSON) |
| App shell | AppCompat (night mode + per-app locales), Core SplashScreen, edge-to-edge, foreground service + notifications |
| Build | AGP 9, Gradle version catalog, R8 for release |
| Tests | JUnit 4, kotlinx-coroutines-test, Turbine, Compose UI tests on Robolectric, Roborazzi screenshot tests, AndroidX Test + in-memory Room, Accessibility Test Framework checks |
| CI | GitHub Actions: debug and release (R8) builds, unit tests, lint, instrumented tests on an emulator |

## Data model

```
workout_days 1 ──< exercises 1 ──< set_logs
  id, name, position   id, dayId, name, target, position   id, exerciseId, weightKg?, sets?, reps, loggedAt

body_weights
  id, weightKg, loggedAt
```

Foreign keys cascade, so deleting a day removes its exercises and their history. `weightKg` and
`sets` are nullable because a bodyweight exercise or a timed hold does not have them; `reps` is
free text so ranges like `8-10` or `30 s` work.

Body weight is a table of its own, added in schema version 2 with a Room auto-migration that an
instrumented test runs against a version 1 database.

The backup file mirrors this without ids (`format: "gym-tracker-backup", version: 2`), so a
restore re-creates rows with fresh ids and the format stays independent of the database schema.
Version 1 files, from before body weight existed, still restore.

## Testing

```bash
./gradlew testDebugUnitTest          # JVM: parsers, codec, day suggestion, progress aggregation, rest timer, initializer, ViewModels, Compose screens (Robolectric)
./gradlew verifyRoborazziDebug       # JVM: compares every screen with the reference screenshots in app/src/test/screenshots
./gradlew recordRoborazziDebug       # rewrites those references after an intended UI change
./gradlew connectedDebugAndroidTest  # emulator: Room repository (ordering, cascades, same-day upsert, progress, backup round trip), schema migration, accessibility checks on every screen
./gradlew lintDebug
```

Unit tests cover the input parser and validator, the 1.x data parser, the backup codec, the day
suggestion, the progress aggregation, the rest timer (against a virtual clock), the first-run
initializer and the home, progress, exercise, body weight and settings ViewModels (fake repository, fake file
store, in-memory DataStore, fixed clock). The home and progress screens have Compose UI tests that
drive the real composables against those fakes on Robolectric, so they run in CI without a device.

The instrumented tests run the real Room database in memory, one migrates a database left by
the previous schema version and checks that the log in it is untouched, and one walks through the real app
with Compose's accessibility checks switched on (touch target sizes, contrast, missing labels);
those checks need the platform accessibility tree of API 34+, which Robolectric does not provide.
CI runs them on an emulator. Locally, run them on an emulator as well: Gradle uninstalls the debug
app from the device afterwards, together with whatever was logged in it.

Screenshot tests render every screen in light, dark and at 200% font size, plus the empty states,
the validation message, a phone in landscape, a narrow phone and every screen in Croatian, and keep
the images in [`app/src/test/screenshots`](app/src/test/screenshots), so a layout regression shows
up as an image diff in review. CI runs them as layout smoke tests; the
pixel comparison is a local task, because the references are recorded on one OS and font
rasterisation differs slightly between platforms.

## Building

Requirements: a current stable Android Studio (AGP 9.5 support) with JDK 21, or just the Gradle
wrapper plus an Android SDK. The build downloads the required SDK platform automatically.

```bash
git clone https://github.com/Varzden/gym-tracker.git
cd gym-tracker
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

The application id is `com.varzden.gymtracker`; debug builds add `.debug`, so a development build
installs next to the published app instead of replacing it.

A release build (`./gradlew bundleRelease`) is shrunk with R8 and signed with the key named in a
`keystore.properties` file in the project root (`storeFile`, `storePassword`, `keyAlias`,
`keyPassword`). That file and the key are not in the repository; without them the release build is
signed with the debug key, which is enough to test it but not to publish it.

The Google Play listing (texts, graphics, screenshots) lives in `fastlane/metadata/android`, and
[`docs/publishing.md`](docs/publishing.md) lists what goes into the Play Console forms.

## Possible next steps

- Volume and estimated 1RM statistics
- Per-set logging for people who vary weight within an exercise
- Home screen widget for today's day

## License

[MIT](LICENSE)
