# Stop Smoking

*Your body deserves better.*

A private, offline Android app for quitting cigarettes, chicha and vaping: smoke-free streaks, a recovery timeline
with sources, money saved, badges and history. Kotlin, Jetpack Compose, Material 3, Room and DataStore.
Android 13 or newer.

It started as the smoking module of MY 2027 and is now a separate app: its own code, application ID
(`com.stopsmoking.app`), database and signing key. The two apps can be installed side by side and share nothing.

## Install

Copy `dist/StopSmoking-1.0.0.apk` to the phone, open it in the file manager and allow installs from that source.
On Samsung, if it is refused, turn off **Settings > Security and privacy > Auto Blocker** while installing.

To update, install the new file over the old app. Uninstalling deletes the records; export a backup first.

## Build

Needs JDK 21, the Android SDK with platform 37.1, and `ANDROID_HOME` set (or `sdk.dir` in `local.properties`).

```
./gradlew :app:testDebugUnitTest  # unit and integration tests
./gradlew :app:assembleDebug      # installs beside the real app, with its own data
./gradlew :app:assembleRelease    # signed when keystore.properties exists
```

## Keep the signing key

`keystore/stop-smoking.jks` and `keystore.properties` are not in version control. Back both up privately: without
them no update can be installed over the app.

More detail: [docs/TECHNICAL.md](docs/TECHNICAL.md)
