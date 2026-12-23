# PlexStream

PlexStream is an Android YouTube web app built with Mozilla GeckoView. On first launch it checks for uBlock Origin in PlexStream's own browser runtime; add-ons installed in the separate Firefox app are not shared. If uBlock Origin is missing, PlexStream offers to install the signed extension from Mozilla, open its AMO listing, or continue without it.

## Requirements

- JDK 21
- Android SDK platform 37
- Android device or emulator running Android 8.0 (API 26) or later

The app uses `compileSdk 37`, `targetSdk 36`, and `minSdk 26`.

The launcher icon is sourced from `app/src/main/assets/images/icon.png` and packaged as `app/src/main/res/mipmap-nodpi/ic_launcher.png`.

## Build and run locally

Run tests, lint, and build the debug APK with one command.

PowerShell:

```powershell
.\gradlew.bat verify
```

Git Bash on Windows, macOS, or Linux:

```bash
bash ./gradlew verify
```

The `verify` task runs `testDebugUnitTest`, `lintDebug`, and `assembleDebug`. To run one check by itself in PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

In Git Bash, prefix each command with `bash ./gradlew`, for example `bash ./gradlew :app:lintDebug`.

The lint report is written to `app\build\reports\lint-results-debug.html`.
The APK is written to `app\build\outputs\apk\debug\app-debug.apk`. Install it on a connected device with:

```powershell
.\gradlew.bat installDebug
```

The `Makefile` offers shortcuts such as `make verify`; run `make help` to list them.

The build requires network access to download Gradle dependencies, Android SDK components, and GeckoView. At runtime, PlexStream needs internet access to load YouTube and fetch uBlock Origin from Mozilla.

## Continuous integration

The GitHub Actions workflow runs the unit-test task, Android lint, and a debug APK build for pull requests and pushes to `main` (the project currently has no unit-test sources). Successful builds publish the debug APK as a 14-day Actions artifact. To test the actual hosted pipeline on demand before a release, open **Actions → Android CI and Release → Run workflow**, select `main`, and start the run. Manual runs execute CI only. You can also run the same Gradle verification locally with `make verify`.

## Signed releases

On a push to `main`, CI compares `appVersionName` in `gradle.properties` with the latest `vMAJOR.MINOR.PATCH` tag. If it is a newer version, the workflow builds and verifies signed APKs for `armeabi-v7a`, `arm64-v8a`, and `x86_64`, creates the matching tag and GitHub Release, and attaches all three architecture-specific APKs. Users download the APK matching their device. If the version has not changed, it runs CI without creating a release. The APKs' version code is the GitHub Actions run number. A manually pushed version tag is also accepted if it matches `appVersionName`. This publishes to GitHub Releases; Google Play publishing is not configured.


### Make a release

In Git Bash, update the version for a release:

```bash
git checkout main
git pull --ff-only
git fetch --tags origin
make bump-patch
```

Use `make bump-patch` for fixes, `make bump-minor` for compatible features, or `make bump-major` for breaking changes. Each command runs `make verify` and updates `appVersionName` in `gradle.properties`; it does not create or push a tag. Review `git status --short`, stage the intended app/version files (never signing keys or credentials), and commit:

```bash
git commit -m "Release vX.Y.Z"
git push origin main
```

The workflow compares the new version with the latest release and automatically creates the signed GitHub Release, including the APK asset. Version bumps must be made from `main`. The release workflow fails rather than publishing an unsigned APK if signing secrets are missing or invalid.
