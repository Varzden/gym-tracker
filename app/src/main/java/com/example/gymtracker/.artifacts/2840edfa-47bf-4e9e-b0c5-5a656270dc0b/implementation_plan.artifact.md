# Theme Switcher Implementation Plan

This plan outlines the steps to add a manual theme switcher (Light, Dark, System) to the GymTracker app. This will allow users to override the system theme preference.

## User Review Required

> [!IMPORTANT]
> The theme toggle will be placed in the `TopAppBar` next to the language switcher. It will cycle through three modes: **System**, **Light**, and **Dark**.

## Proposed Changes

### [Theme Component]

#### [Theme.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/ui/theme/Theme.kt)
- Update `GymTrackerTheme` to better handle manual overrides.

### [Main App Component]

#### [MainActivity.kt](file:///C:/Users/varzd/AndroidStudioProjects/GymTracker/app/src/main/java/com/example/gymtracker/MainActivity.kt)
- Add state management for `themeMode` (System, Light, Dark).
- Persist the selected theme in `SharedPreferences`.
- Add an `IconButton` to the `TopAppBar` to toggle between modes.
- Move `GymTrackerTheme` call to a location where it can react to the `themeMode` state (likely within `GymTrackerApp`).

## Verification Plan

### Automated Tests
- Run `./gradlew :app:compileDebugKotlin` to verify the build.

### Manual Verification
- Deploy the app.
- Toggle the theme button and verify that:
    - **System Mode**: Follows the Android system setting.
    - **Light Mode**: Forces the light color scheme regardless of system setting.
    - **Dark Mode**: Forces the dark color scheme regardless of system setting.
    - The preference is saved and restored after closing and reopening the app.
