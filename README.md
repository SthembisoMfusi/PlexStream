# PlexStream

PlexStream is an Android app that runs YouTube inside a Firefox browser (GeckoView) with uBlock Origin ad-blocker pre-installed.

## Features

- **Firefox Engine**: Built on GeckoView (Mozilla's Firefox browser for Android)
- **uBlock Origin**: Pre-installed ad-blocker extension (v1.77.4)
- **YouTube**: Loads YouTube directly on app launch
- **Min SDK**: Android 5.0 (API 21)
- **Target SDK**: Android 13 (API 36)

## Prerequisites

Before building, you need:

1. **Java JDK 17 or 21** — installed and on your PATH
   - [Microsoft Build of OpenJDK](https://learn.microsoft.com/en-us/java/openjdk/download)
   - [Oracle JDK](https://www.oracle.com/java/technologies/downloads/)
2. **Android SDK** — with platform `android-36` and build-tools installed
3. **Android device or emulator** — API 21+ for testing

## Project Structure

```
PlexStream/
├── build.gradle                  # Project-level Gradle config
├── settings.gradle               # Module inclusion
├── gradle.properties             # AndroidX and build settings
├── gradlew / gradlew.bat         # Gradle wrapper scripts
├── gradle/wrapper/               # Gradle wrapper properties
├── app/
│   ├── build.gradle              # App module config (GeckoView dependency)
│   ├── src/main/
│   │   ├── AndroidManifest.xml   # App manifest with internet permission
│   │   ├── java/com/plexstream/youtube/
│   │   │   └── MainActivity.java # GeckoView + uBlock Origin + YouTube
│   │   ├── res/layout/activity_main.xml  # Full-screen GeckoView layout
│   │   ├── res/values/strings.xml        # App name and YouTube URL
│   │   └── assets/
│   │       └── ublock_origin-1.77.4.xpi  # uBlock Origin extension
│   └── ...
```

## How to Build

### 1. Set up environment variables

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:ANDROID_HOME = "C:\Users\thand\AppData\Local\Android\Sdk"
```

### 2. Build the debug APK

```powershell
cd C:\Users\thand\Documents\Projects\PlexStream
.\gradlew.bat assembleDebug
```

Or if you don't have the Gradle wrapper working:

```powershell
& "$env:TEMP\gradle_86_extract\gradle-8.6\bin\gradle.bat" assembleDebug
```

### 3. Install on device

```powershell
.\gradlew.bat installDebug
```

Or manually:

```powershell
adb install app/build/outputs/apk/debug/app-debug.apk
```

## How It Works

1. `MainActivity` initializes a `GeckoRuntime` (Firefox runtime)
2. Creates a `GeckoSession` attached to a full-screen `GeckoView`
3. Copies `ublock_origin-1.77.4.xpi` from `assets/` to the app cache
4. Installs uBlock Origin via `WebExtensionController.install()`
5. Loads `https://www.youtube.com` with uBlock Origin active

## Updating uBlock Origin

To update the ad-blocker extension:

1. Download the latest uBlock Origin Android `.xpi` from [addons.mozilla.org](https://addons.mozilla.org/en-US/firefox/addon/ublock-origin/)
2. Replace `app/src/main/assets/ublock_origin-1.77.4.xpi` with the new file
3. Update the filename reference in `MainActivity.java` if needed
4. Rebuild the app

## License

MIT License