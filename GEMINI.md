# Project Overview: 安心守望 (Anxin Shouwang)

This directory contains the source code for an Android application named "安心守望" (Safe Watch/Monitoring). It is designed with a focus on voice interaction and user monitoring ("守望模式").

## Architecture and Features

*   **Platform:** Android (Min SDK 29, Target SDK 36)
*   **Language:** Kotlin (JavaVersion 11 compatibility)
*   **Build System:** Gradle (AGP 9.0.0, Kotlin Plugin 2.1.0)
*   **Core Libraries:** AndroidX Core, AppCompat, Material Design, ConstraintLayout, Navigation Component.
*   **Key Features:**
    *   **User Authentication:** Includes Login and Registration flows (`LoginActivity`, `RegisterActivity`), currently utilizing `SharedPreferences` via `UserManager` for local credential storage and session management.
    *   **Voice Activity Detection (VAD) / Interaction:** The `MainActivity` features a "Watch Mode" (守望模式) with simulated Voice Activity Detection (VAD) UI states (Listening, AI Speaking) and visual feedback (Orb animations, Status dots).
    *   **UI Structure:** Uses a Bottom Navigation menu to switch between Home, Settings, and Profile views within a single `MainActivity`. ViewBinding is enabled for type-safe view access.
    *   **Customization:** Includes a role selector (e.g., "👩‍⚕️ 热心大姐", "👨‍⚕️ 沉稳大哥") in the settings.

## Development Setup & Commands

This project uses the standard Gradle Wrapper (`gradlew`). 

### Building and Running

*   **Build Debug APK:**
    ```bash
    ./gradlew assembleDebug
    ```
*   **Run on Connected Device/Emulator:**
    (Usually handled via Android Studio IDE, but can be done via CLI if adb is set up)
    ```bash
    ./gradlew installDebug
    ```
*   **Clean Build:**
    ```bash
    ./gradlew clean
    ```

### Testing

*   **Run Unit Tests:**
    ```bash
    ./gradlew test
    ```
*   **Run Instrumented (UI) Tests:**
    ```bash
    ./gradlew connectedAndroidTest
    ```

## Development Conventions

*   **UI Implementation:** The app relies on XML layouts (`app/src/main/res/layout/`) paired with **ViewBinding** in Activity classes (`ActivityMainBinding.inflate`, etc.). Avoid `findViewById`.
*   **Local Storage:** Basic user data and session state are managed using `SharedPreferences` (see `UserManager.kt`).
*   **Navigation:** While dependencies for AndroidX Navigation (`navigation-fragment-ktx`) are present in `libs.versions.toml`, the main navigation currently appears to be handled manually by toggling View visibility in `MainActivity.kt` based on Bottom Navigation selection.
