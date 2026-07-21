# Implementation Plan - Refactor GymTracker to Modular Architecture

Refactor the single-file `MainActivity.kt` into a clean, modular structure following the requested package organization.

## Proposed Changes

### [New Components]

#### [NEW] [Exercise.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/model/Exercise.kt)
- Define the `Exercise` data class in the `com.example.gymtracker.model` package.

#### [NEW] [Strings.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/util/Strings.kt)
- Implement a `Strings` object for HR and EN localization.
- Provide a `get(key, lang)` lookup function for UI strings.

#### [NEW] [StorageUtils.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/util/StorageUtils.kt)
- Move `saveExercises` and `loadExercises` logic to this utility file in `com.example.gymtracker.util`.
- Use `SharedPreferences` and `JSONArray/JSONObject` as in the current implementation.

#### [NEW] [ExerciseCard.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/ui/components/ExerciseCard.kt)
- Extract the `ExerciseCard` composable to its own file in `com.example.gymtracker.ui.components`.

### [Main Activity]

#### [MODIFY] [MainActivity.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/MainActivity.kt)
- Clean up imports.
- Update `GymTrackerApp` to use the new `Exercise` model, `StorageUtils`, and `ExerciseCard`.
- Integrate `Strings.kt` for localization.
- Maintain existing state management and dialog logic (Add, Edit, Delete).
- Add a language picker to the `TopAppBar`.

## Verification Plan

### Automated Tests
- Build the project to ensure no compilation errors after refactoring.

### Manual Verification
- Run the app and verify:
    - Tab navigation works as expected.
    - Localization (HR/EN) updates UI correctly.
    - Exercises can be added, edited, and deleted.
    - Exercise data (weight, sets, reps) is saved and loaded correctly from `SharedPreferences`.
