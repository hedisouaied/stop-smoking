# ExSmoker

*Your body deserves better.*

A private, offline Android and iPhone app for cutting down and quitting cigarettes: smoke-free streaks, 28 badges, a
30-point recovery timeline with sources and a picture of the lungs at every point, daily missions, a daily limit,
analytics and history. In English, French and Arabic. Kotlin Multiplatform, Compose Multiplatform, Material 3, Room and DataStore. Android 13 or newer,
iOS 16 or newer.

It started as the smoking module of MY 2027 and is now a separate app: its own code, application ID
(`com.stopsmoking.app`), database and signing key. The two apps can be installed side by side and share nothing.

Up to 2.2.0 it was called Stop Smoking. The code, the application ID, the database and the signing key keep that name,
so ExSmoker updates the old app and keeps its records.

## Install

Copy `dist/ExSmoker-2.4.0.apk` to the phone, open it in the file manager and allow installs from that source.
On Samsung, if it is refused, turn off **Settings > Security and privacy > Auto Blocker** while installing.

To update, install the new file over the old app. Uninstalling deletes the records; export a backup first.

## Build

Needs JDK 21, the Android SDK with platform 37.1, and `ANDROID_HOME` set (or `sdk.dir` in `local.properties`).

```
./gradlew :shared:testAndroidHostTest  # unit and integration tests
./gradlew :app:assembleDebug      # installs beside the real app, with its own data
./gradlew :app:assembleRelease    # signed when keystore.properties exists
```

## iPhone

iOS apps can only be built on a Mac, so GitHub does it: **Actions > iOS > Run workflow**, then download
`StopSmoking-iOS`. It packs an unsigned IPA; start it by hand with `test` on to also run the tests on a simulator.

A tool such as Sideloadly signs the IPA with an Apple ID and installs it from a computer. With a free Apple ID the app
stops opening after 7 days; install it again over the old one, without deleting it, to keep the records.

On a Mac: `cd iosApp && xcodegen`, then open `StopSmoking.xcodeproj`.

## Keep the signing key

`keystore/stop-smoking.jks` and `keystore.properties` are not in version control. Back both up privately: without
them no update can be installed over the app.

More detail: [docs/TECHNICAL.md](docs/TECHNICAL.md)
