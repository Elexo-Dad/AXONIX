# AXONIX

Android gaming utility app. Current stage: **Home Screen UI only** (Kotlin, Jetpack Compose, Material 3).

All buttons show a Toast message. No game, Macro, Shizuku, GFX or overlay feature is implemented in this phase.

## Build

Requirements:

- JDK 17
- Android SDK Platform 35 (compileSdk / targetSdk 35, minSdk 26)
- Android SDK Build-Tools 35.0.0
- Gradle 8.11.1 (or Android Studio with bundled Gradle 8.x)

Build a debug APK:

```bash
gradle assembleDebug
```

Or generate the Gradle wrapper once, then use it:

```bash
gradle wrapper --gradle-version 8.11.1
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Project structure

```
app/src/main/java/com/axonix/app/
  MainActivity.kt                  Entry point, immersive full-screen mode
  ui/theme/AxonixTheme.kt          Color palette and Material 3 theme
  ui/home/AxonixHomeScreen.kt      Root landscape layout, panel weights, bottom bar
  ui/home/LeftPanel.kt             Brand, profile, search bar, navigation menu
  ui/home/CenterPanel.kt           Shizuku status, featured game card, quick shortcuts
  ui/home/RightPanel.kt            Top actions, Game Tools grid, Recent list
  ui/home/Components.kt            Shared card and icon button composables, Toast helper
```
