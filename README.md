# CITY TAKEOVER: MEGA EMPIRE

Native Android 2D strategy game prototype. Kotlin + Android SDK; single-player.

## Gameplay
- Landscape touch controls.
- Your blue buildings produce units automatically.
- Red AI attacks periodically.
- Tap your blue source building, then tap a target to send half of its units.
- Capture every red building to win.
- Progress is saved locally on the device.

## Build locally
Install Android Studio / Android SDK and JDK 17, then run:

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions
Every push to `main` builds a debug APK. Open Actions → Android APK → latest successful run → Artifacts to download it.

Package: `com.nova.citytakeover`
Version: `0.1.0`
