# Armis Music v0.1.0 — Android source preview

A personal lightweight native Android music player for Redmi A1+ (Android 12 Go). No dedicated backend, no required app account and no persistent downloads from streaming providers. Source preview, **not a compiled or device-tested release**.

## Generate the APK without Android Studio (recommended)

1. Create a new **private** repository on GitHub (e.g. `armis-music`), without a README. Extract this ZIP. The repository root must contain `settings.gradle`, `app/` and `.github/workflows/android.yml` (include the hidden `.github` folder).
2. Open Command Prompt in the extracted `Armis_Music_v0_1_0` directory. With Git installed and GitHub authentication configured, run:
   ```cmd
   git init -b main
   git add .
   git commit -m "Armis Music v0.1.0 source preview"
   git remote add origin https://github.com/YOUR_USERNAME/armis-music.git
   git push -u origin main
   ```
3. On GitHub, open the repository's Actions tab, enable workflows if required, then select **Build Android APK**. The push should start the job; otherwise select Run workflow. Check the actual build and lint results. If it fails, send the failing log (no credentials).
4. If successful, download the `Armis-Music-v0.1.0-debug` artifact from the run, unzip it and transfer `app-debug.apk` to the phone. Install using Android's normal APK installer; allow installation from that source only if you trust this build. Disable that permission afterward. This is a debug-signed personal prototype, not a production distribution.
5. Each hosted CI runner may generate a different debug signing key. Future APK upgrades may require uninstalling the old app (which deletes likes/history). A persistent signing key and library export are planned before normal updates.

Alternative: Android Studio with JDK 17, SDK platform 35, build tools 35.0.0 and Gradle 8.9. Open the project and configure a local Gradle distribution; no Gradle wrapper binary is included. Run `gradle :app:assembleDebug :app:lintDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`. Do not assume build success until confirmed.

## First use

- Home searches Audius trending tracks; Search queries Audius and optionally Jamendo. Both online providers need network access and may impose rate limits or account/region restrictions.
- Jamendo: register an application at https://devportal.jamendo.com/ and enter its public client ID in Settings. No secret is required for public track search. Audius public access is attempted without an API key; authentication may become necessary depending on its current limits.
- Library → Import selects audio you already have permission to use, using Android's document picker. No duplicate audio is copied. Local file titles are based on filenames in this version.
- Tap a track to play the displayed list from that track. Heart toggles likes, + adds to the queue. The player supports pause, skip, seek, shuffle, repeat, retry and queue selection/clear. Recent history records selected/transitioned tracks, not a verified completed listen.
- Background playback and lock-screen controls use Media3. Validate these on the actual device before relying on them.
- If online results fail, the status shows the provider issue. Try local files or the other provider. No unsupported stream extraction or bypasses. The app does not guarantee mainstream song availability.

## Source layout

`MainActivity.java` native view UI and parallel search; `Providers.java` API adapters; `Track.java` source identity/validation; `Catalog.java` deduplication and local search; `Library.java` local metadata persistence; `PlaybackService.java` playback and media session. `tests/` is dependency-free JVM core testing. `docs/` contains architecture, test gates and catalogue coverage input.

## Verification

Run `bash tests/run.sh` (JDK required). Sixteen core assertions passed in the authoring environment. Android compile, Android lint, real API calls, APK install, background playback and performance are **not verified** because the Android SDK and network access are absent in the authoring environment. GitHub Actions is included but has not been executed. See `docs/QUALITY_AND_ROADMAP.md` for acceptance tests and known limitations.
