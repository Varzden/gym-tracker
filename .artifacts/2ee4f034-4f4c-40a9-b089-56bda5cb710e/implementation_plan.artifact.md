# Implementation Plan - GymTracker Code Optimization

Refine the modularized codebase to improve state management, reduce code duplication, and follow modern Android development best practices.

## Proposed Changes

### [UI / Theme]

#### [NEW] [Color.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/ui/theme/Color.kt)
- Centralize all app colors (AccentLime, DarkSurface, etc.) to remove duplication across files.

#### [NEW] [LanguageProvider.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/util/LanguageProvider.kt)
- Implement `CompositionLocal` for the current language (`LocalLanguage`) to avoid manual prop drilling to every composable.

### [UI Components]

#### [NEW] [ExerciseDialog.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/ui/components/ExerciseDialog.kt)
- Create a reusable dialog component for both "Add" and "Edit" operations to reduce boilerplate in `MainActivity.kt`.

### [Refactor]

#### [MODIFY] [ExerciseCard.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/ui/components/ExerciseCard.kt)
- Use centralized colors from the theme.
- Consume the language from `LocalLanguage` instead of a parameter.

#### [MODIFY] [MainActivity.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/MainActivity.kt)
- Wrap the app in `LanguageProvider`.
- Replace inline dialog logic with the new `ExerciseDialog` component.
- Use centralized theme colors.

## Verification Plan

### Automated Tests
- Build the project to ensure no compilation errors or broken imports.

### Manual Verification
- Verify that the app still behaves exactly as before:
    - Language toggle updates all strings (including cards and dialogs).
    - Adding and editing exercises works correctly via the consolidated dialog.
    - Persistence remains functional.
