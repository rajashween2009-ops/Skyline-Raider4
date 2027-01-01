# Skyline Raider 4 — Build & Release Signing Guide

## Prerequisites
- JDK 17+ (or the JDK bundled with Android Studio)
- Android SDK with API 37 installed (`ANDROID_SDK_ROOT` configured)
- Gradle wrapper (`./gradlew`) included in the repository

## Build a Debug APK
```bash
./gradlew :app:assembleDebug
```
Output location:
`app/build/outputs/apk/debug/app-debug.apk`

## Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```
Test reports are generated under:
`app/build/reports/tests/testDebugUnitTest/index.html`

## Generate a Release Upload Keystore (First Time Only)
Never commit your keystore file or passwords to Git.
```bash
keytool -genkey -v \
  -keystore my-upload-key.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

## Build a Signed Release APK
`app/build.gradle.kts` reads release signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) with alias `upload`:

```bash
export KEYSTORE_PATH="/absolute/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew :app:assembleRelease
```
Output location:
`app/build/outputs/apk/release/app-release.apk`

## Build a Signed Release App Bundle (Google Play)
```bash
./gradlew :app:bundleRelease
```
Output location:
`app/build/outputs/bundle/release/app-release.aab`

## Architecture Note: 3D Graphics Engine
Skyline Raider 4 uses a custom hardware-accelerated **OpenGL ES 2.0/3.0 PBR-inspired shader engine** (`com.example.game.render3d`) with zero extra native AAR bloat, broad Android API 24–37+ compatibility, dynamic day/night sky dome, procedural terrain & skyscraper windows, glossy Blinn-GGX metallic quadcopters with animated spinning rotors, and an automatic graceful fallback to the 2D `GameCanvas` renderer if OpenGL ES 2.0 is unsupported or shader compilation fails.
