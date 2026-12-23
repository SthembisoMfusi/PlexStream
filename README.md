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

The GitHub Actions workflow runs the unit-test task, Android lint, and a debug APK build for pull requests and pushes to `main` (the project currently has no unit-test sources). Successful builds publish the debug APK as a 14-day Actions artifact. To test the actual hosted pipeline on demand before a release, open **Actions → Android CI and Release → Run workflow**, select `main`, and start the run. Manual runs execute CI only; the signed release job runs only for version-tag pushes. You can also run the same Gradle verification locally with `make verify`.

## Signed releases

Pushing a tag in `vMAJOR.MINOR.PATCH` format (for example `v1.0.0`) runs the release job after CI passes. The job builds and verifies a signed APK, then publishes it as a GitHub Release asset. The APK version name comes from the tag; its version code is the GitHub Actions run number. This publishes to GitHub Releases; Google Play publishing is not configured.


### Make a release

Commit and push your changes to `main`, then make sure its CI run passes. In Git Bash, refresh tags and choose the version bump:

```bash
git checkout main
git pull --ff-only
git fetch --tags origin
make bump-major
```

For the first release, `make bump-major` creates `v1.0.0`. Later releases can use `make bump-patch` (for fixes), `make bump-minor` (for compatible features), or `make bump-major` (for breaking changes). Each bump runs `make verify` and creates a local annotated tag; it does not push automatically. Review the created tag, then run:

```bash
make publish
```

This pushes the tag at `HEAD` to `origin`, triggering CI and the signed GitHub Release. The helpers require a clean worktree and the `main` branch. The release workflow fails rather than publishing an unsigned APK if signing secrets are missing or invalid.
