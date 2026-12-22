## Notes & Setup Checklist

* **Tips and observations:** Check these docs for observations: https://docs.google.com/document/d/1OMfslkadLtYtr8LZSThd6c5vP0NA_ID19RHOKF822yM/edit?usp=sharing
* **Android SDK configuration:** Make sure to configure your Android SDK and native module build to match the requirements below.
* **Puerto Princesa routing tiles:** Download the existing `tiles.tar` for Puerto Princesa (PPC) and place it in your local setup directory before pushing to the device: https://drive.google.com/drive/folders/1BatLEYZ9lmKlAuzJBK9eqjzxYj9TDGHL?usp=drive_link. Or just follow the google docs

## Android SDK & Native Module Configuration

The `ValhallaModule` library (`com.valhallamodule`) expects the following Android build baseline (via your root project or module `build.gradle`):

* **SDK / Build levels:** `compileSdkVersion` / `targetSdkVersion` fallback `34`, `minSdkVersion` fallback `23`
* **JVM / Kotlin:** JDK 17 (`jvmTarget = '17'`)
* **Maven repositories:** `google()`, `mavenCentral()`, and `https://jitpack.io`
* **Core dependencies:** `expo-modules-core` (autolinked) and `io.github.rallista:valhalla-mobile:0.6.1` (note: check for duplicate/conflicting transitive `valhalla-models`, `valhalla-models-config`, or Moshi declarations before upgrading)

## Pushing Tiles to a Debuggable Device

Because Android restricts direct writes to `/data/user/0/`, stage the archive in `/data/local/tmp/` and copy it into the app sandbox with `run-as`:

```powershell
adb push tiles.tar /data/local/tmp/
adb shell "run-as com.anonymous.ValhallaOffline cp /data/local/tmp/tiles.tar /data/user/0/com.anonymous.ValhallaOffline/files/tiles.tar"
```

## Running the App

1. Install dependencies: `npm install`
2. Build and install the native dev client once (or whenever native/module code changes): `npx expo run:android`
3. Start Metro for JS/UI changes without wiping internal storage: `npx expo start`
