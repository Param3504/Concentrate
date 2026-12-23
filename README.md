# Concentrate

Focus mode for Android. Pick the apps you need, and Concentrate cuts internet access for everything else until you stop the session.

## How it works

Concentrate uses Android's `VpnService`, which is the built-in, non-root way for an app to control other apps' network traffic.

- Apps you keep online are excluded from the VPN, so they use the normal connection.
- Every other app is routed into a virtual network interface.
- Concentrate reads those packets and drops them, so those apps get no internet.

Stopping the session closes the interface and restores normal access.

## Limits

- Concentrate does not make your mobile connection faster. The radio link, carrier, and signal set the speed.
- Blocking background traffic can reduce lag spikes caused by sync and updates. Results depend on what else your phone is doing.
- Only one VPN can be active at a time, so Concentrate conflicts with other VPN apps.
- Android shows a key icon while the VPN is active.
- Android only. iOS doesn't allow this kind of per-app blocking.

## Status

Early stage. The focus VPN service, the app picker, and the start and stop controls are in place. Next up is measuring ping and jitter before and after a session.

## Project layout

- `app/src/main/java/com/param/concentrate/MainActivity.kt`: the Compose screen with the start and stop controls and the app picker.
- `app/src/main/java/com/param/concentrate/FocusVpnService.kt`: the `VpnService` that builds the tunnel, excludes the kept-online apps, and drops all other traffic.
- `app/src/main/AndroidManifest.xml`: permissions and the VPN service declaration.
- `app/src/main/res/values/strings.xml`: user-visible strings, such as the app name.
- `app/build.gradle.kts`: SDK levels, Java and Kotlin targets, and dependencies.
- `build.gradle.kts`, `settings.gradle.kts`: root plugin versions and the repositories Gradle uses.
- `gradle.properties`: JVM memory and AndroidX settings.
- `.gitignore`: build outputs, IDE files, and signing keys that stay out of the repository.
- `.github/workflows/build.yml`: the CI job that builds the debug APK on every push to `main` and every pull request.

## Build

[![Build](https://github.com/Param3504/Concentrate/actions/workflows/build.yml/badge.svg)](https://github.com/Param3504/Concentrate/actions/workflows/build.yml)

Every push to `main` and every pull request builds a debug APK on GitHub Actions. Download it from the workflow run's artifacts.

Open the project in Android Studio (Hedgehog or newer), let Gradle sync, and run on a device with Android 8.0 (API 26) or newer.

To build from the command line, use JDK 17 and Gradle 8.9, the same versions CI uses. The build needs the Android SDK, so set `ANDROID_HOME` to its location or add `sdk.dir=/path/to/Android/Sdk` to a `local.properties` file in the repository root. That file is git-ignored. The project has no Gradle wrapper, so run `gradle assembleDebug` from the repository root. The APK is written to `app/build/outputs/apk/debug/`.

To install the debug build on a connected device with USB debugging enabled, run `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Permissions

- `INTERNET` is required to route traffic through the focus VPN.
- `QUERY_ALL_PACKAGES` lists installed apps in the picker. Google Play restricts this permission, so a public release would need a declared use or a narrower approach.
- The VPN consent dialog appears the first time you start a session.
