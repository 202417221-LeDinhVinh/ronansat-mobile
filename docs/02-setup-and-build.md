# Setup and build

This document explains how to build and run RonanSAT Mobile on Windows. Every command and path is
taken from the repository as it exists today, and the version numbers come from the version catalog
and Gradle scripts rather than from memory.

## Toolchain

| Component | Version / path |
|---|---|
| JDK | 17 at `C:\Users\MHC\android-toolchain\jdk17` |
| Android SDK | `C:\Users\MHC\android-toolchain\sdk` |
| SDK platforms | `platforms;android-35` |
| Build tools | `build-tools;35.0.0` |
| NDK | `ndk;27.0.12077973` |
| CMake | `cmake;3.22.1` |
| Gradle | 8.11.1 (wrapper, downloaded on first run) |
| Gradle JVM args | `-Xmx3g -Dfile.encoding=UTF-8` (`gradle.properties`) |

The wrapper downloads Gradle 8.11.1 automatically; the offline distribution is also available at
`C:\Users\MHC\android-toolchain\gradle-8.11.1`.

The version catalog `gradle/libs.versions.toml:1-30` is the single source of truth for library and
plugin versions: AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.28, Room 2.6.1, Retrofit 2.11.0,
Robolectric 4.14.1 and the rest. The app module sets `compileSdk = 35`, `ndkVersion =
"27.0.12077973"` and Java 17 source/target compatibility at `app/build.gradle.kts:9-12` and
`app/build.gradle.kts:44-50`.

## `local.properties`

The file at the project root contains one line:

```
sdk.dir=C\:\\Users\\MHC\\android-toolchain\\sdk
```

Gradle reads this to find the SDK. If you move the SDK, edit this line; do not commit a machine-specific
path to version control. The file is already present in this checkout.

## Fresh Windows machine, step by step

These steps assume nothing is installed yet and aim for the exact configuration the project was
built with. A student with Android Studio already installed can start at step 4.

1. **Install Android Studio.** Download the current stable Windows installer from the Android
   developer site and run it. Accept the default "Standard" installation, which includes the SDK
   platform tools and a recent JDK. The IDE is only the editor and the launcher; the actual build is
   still done by the Gradle wrapper in this repo.

2. **Install JDK 17.** The project requires Java 17 because `compileOptions` and `kotlinOptions` both
   specify version 17 (`app/build.gradle.kts:44-50`). An already prepared JDK lives at
   `C:\Users\MHC\android-toolchain\jdk17`. If you use your own, set the environment variable
   `JAVA_HOME` to its folder and add `%JAVA_HOME%\bin` to `Path`. Verify in a new terminal with
   `java -version`; the first line must report version 17, not 21.

3. **Install the matching SDK packages.** Open Android Studio -> Tools -> SDK Manager -> SDK
   Platforms and tick **Android 15 (API 35)**, because `compileSdk` and `targetSdk` are 35
   (`app/build.gradle.kts:11,17`). In the SDK Tools tab tick:
   - **Android SDK Build-Tools 35.0.0**;
   - **NDK (Side by side) 27.0.12077973** — the exact revision pinned by `ndkVersion`;
   - **CMake 3.22.1** — the exact revision pinned in `externalNativeBuild.cmake`;
   - **Android SDK Platform-Tools** — supplies `adb` for Logcat and installation.
   Both NDK and CMake are mandatory here because the native lab builds `libronansat-native.so` from
   `app/src/main/cpp/CMakeLists.txt` during every assemble.

   Also open the SDK Platforms tab's "Show Package Details" and add a system image with ABI
   **x86_64** and API 35 if you plan to use an emulator. The app's `abiFilters` include `x86_64`
   (`app/build.gradle.kts:22-24`), so that ABI is the natural choice on a Windows PC.

4. **Set the SDK environment variable.** Set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) to
   `C:\Users\MHC\android-toolchain\sdk` and add `%ANDROID_HOME%\platform-tools` to `Path`. This is a
   convenience for terminal commands; Gradle itself reads `local.properties` as described above.

5. **Open the project.** File -> Open -> select `C:\Users\MHC\Desktop\ronansat-mobile`. Do not open
   a parent folder. Android Studio detects the Gradle wrapper and starts a sync. The project uses the
   version catalog at `gradle\libs.versions.toml`, so all library coordinates resolve from one file.

6. **Choose JDK 17 in Gradle settings.** Settings -> Build, Execution, Deployment -> Build Tools ->
   Gradle -> **Gradle JDK** -> select the JDK 17 installation from step 2. If the field still shows a
   newer JDK, the Kotlin compiler can fail with "Unsupported class file major version" even though
   `java -version` in the terminal looks correct.

7. **Confirm the SDK path in the IDE.** Settings -> Languages & Frameworks -> Android SDK -> SDK
   Location must be `C:\Users\MHC\android-toolchain\sdk`. If it is empty, Gradle reports "SDK
   location not found" and the fix is the `sdk.dir` line in `local.properties`.

8. **Let the first sync and native configure finish.** Gradle downloads the plugins declared in
   `app/build.gradle.kts:1-7`, KSP generates Room and Moshi code, and CMake configures the C library.
   The first run takes several minutes; later runs use the warm daemon and cached dependencies.

9. **Create an x86_64 AVD.** Tools -> Device Manager -> Create Device -> choose a phone such as Pixel
   7 -> Next -> select the API 35 image with ABI **x86_64** -> Finish. The image must match one of the
   packaged ABIs, otherwise the APK will be installed without its `.so` file and the native lab will
   fall back to Kotlin. Enable hardware acceleration in the BIOS if the emulator warns about it.

10. **Run the app.** Select the AVD in the device dropdown and press Shift+F10 (or the green Run
    arrow). Android Studio assembles the debug APK, installs it and launches `SplashActivity`, which
    is the launcher activity in `app/src/main/AndroidManifest.xml:23-31`. On first launch it routes
    to Login; after signing in, Home appears.

11. **Open Logcat.** View -> Tool Windows -> Logcat. Create a custom filter with the tag `RonanSAT`
    and another with `RonanSAT-Native`. The first tag comes from `AppLogger`
    (`app/src/main/java/com/ronansat/mobile/util/AppLogger.kt:10-11`); the second is used by the C
    library. Select the running `com.ronansat.mobile` process so only this app's messages appear.
    Navigating between fragments and starting a timed test produces lifecycle and timer lines, which
    is a quick way to prove the app is alive without adding debug prints.

The equivalent terminal filter is:

```
adb logcat -s RonanSAT RonanSAT-Native
```

## How to build

The recommended entry point is `tools\build.ps1`:

```
powershell -File tools\build.ps1
```

It performs these steps:

1. Sets `JAVA_HOME` to the JDK 17 path and `ANDROID_HOME` to the SDK path.
2. Changes to the project root.
3. Runs `assembleDebug testDebugUnitTest` (add `lintDebug` with `-Lint`).
4. Writes all Gradle output to `build\last-build.log` through a detached `cmd.exe` so the warm
   daemon cannot hold the caller's output pipe open.
5. Prints only error lines, test counts and the final `BUILD SUCCESSFUL` / `BUILD FAILED` line.
6. Exits 0 on success and 1 on failure.

The script's task list and detached-launch logic are visible at `tools/build.ps1:9-15`; the filtering
and test-count summary are at `tools/build.ps1:17-30`. When calling it from an automation tool, always
allow a long timeout because the first build compiles the native library and downloads Robolectric's
Android jar.

Add `-Lint` to also run lint:

```
powershell -File tools\build.ps1 -Lint
```

Plain Gradle commands (run from the project root, with `JAVA_HOME` and `ANDROID_HOME` set):

```
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

Or combined:

```
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
```

Do not pass `--no-daemon`, do not run `gradlew --stop` and do not run `clean`; a warm daemon is
already running for you. `lint.abortOnError = true` in `app/build.gradle.kts:58-60`, so a lint error
fails the build rather than merely printing a warning.

## Where outputs land

| Artifact | Path |
|---|---|
| Debug APK | `app\build\outputs\apk\debug\app-debug.apk` |
| Unit test XML | `app\build\test-results\testDebugUnitTest\*.xml` |
| Unit test HTML report | `app\build\reports\tests\testDebugUnitTest\index.html` |
| Lint report | `app\build\reports\lint-results-debug.html` |
| Screenshots (Robolectric) | `app\build\screenshots\` (PNGs captured by `ScreenshotTest`) |
| Room schema export | `app\schemas\com.ronansat.mobile.data.local.db.RonanSatDatabase\1.json` |
| Native libraries | `app\build\intermediates\cxx\` and inside the APK under `lib/<abi>/` |
| Gradle log | `build\last-build.log` |

## Running a single unit test

All tests are JVM unit tests under `app/src/test/`; there is no `androidTest` source set, so the
Gradle task is always `testDebugUnitTest`.

### From Android Studio

1. Open a test class such as `ScoreCalculatorTest.kt` from
   `app/src/test/java/com/ronansat/mobile/domain/scoring/`.
2. Click the green run icon in the left gutter next to the class declaration to run every method in
   the file, or next to one `@Test` method to run only that method.
3. Alternatively, right-click the class and choose **Run 'ScoreCalculatorTest'**.
4. Read the result in the Run tool window. A green bar means the assertions passed; a red bar opens
   the failing assertion and its stack trace.

Because `unitTests.isIncludeAndroidResources = true` (`app/build.gradle.kts:66-68`), Robolectric can
inflate real layouts in these JVM tests. The first Robolectric run downloads an Android jar and can
take a few minutes; the Run window shows a progress indicator while that happens.

### From the command line

Use Gradle's `--tests` filter with the fully qualified class name:

```
.\gradlew.bat testDebugUnitTest --tests "com.ronansat.mobile.domain.scoring.ScoreCalculatorTest" --console=plain
```

To run a single method, append a dot and the method name. For example, `TestTimerTest` contains
`pausesOnStopAndResumesOnStart` at
`app/src/test/java/com/ronansat/mobile/ui/test/TestTimerTest.kt:30`:

```
.\gradlew.bat testDebugUnitTest --tests "com.ronansat.mobile.ui.test.TestTimerTest.pausesOnStopAndResumesOnStart" --console=plain
```

Wildcards are allowed, so `--tests "com.ronansat.mobile.data.local.db.*"` runs the DAO tests only.
The per-class XML results are written under `app\build\test-results\testDebugUnitTest\` and the
readable HTML dashboard is `app\build\reports\tests\testDebugUnitTest\index.html`; the dashboard is
the easiest place to see the exact number of tests executed.

## Viewing the screenshots produced by ScreenshotTest

`ScreenshotTest` is a JVM test class, not a robot driving a device. It is annotated with
`@RunWith(RobolectricTestRunner::class)`, `@GraphicsMode(GraphicsMode.Mode.NATIVE)` and a fixed
411x891dp xxhdpi qualifier at
`app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt:39-42`. The helper that
draws a view to a bitmap writes a PNG named `<screen>-<light|dark>.png` into `build/screenshots`
(`app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt:44-56`). `setNight` switches the
qualifier to `+night` for the dark captures (`:58-64`).

To produce and view them:

1. Run the whole class from Android Studio (gutter icon on `ScreenshotTest`) or from a terminal:

```
.\gradlew.bat testDebugUnitTest --tests "com.ronansat.mobile.screenshots.ScreenshotTest" --console=plain
```

2. Wait for `BUILD SUCCESSFUL`. There is one light and one dark test method per screen, so both sets
   of files are written in the same run.
3. Open `app\build\screenshots\` in File Explorer, or in Android Studio use File -> Open File and
   paste a path such as `app\build\screenshots\home-dark.png`. Double-clicking a PNG opens the image
   viewer; keep a light and a dark file open side by side to compare token values.
4. The generated files are build outputs and are not committed. The curated copies used by the
   documentation are in `docs/images/`; `docs/17-design-system.md` embeds the light/dark pairs.

Expected file stems are `login`, `home`, `practice`, `test-mc`, `test-sr`, `result`, `history`,
`errorlog`, `questionbank`, `settings`, `about`, `liveroom` and `nativelab`, each with a `-light` and
a `-dark` suffix. If a file is missing, check that the matching test method ran rather than looking
for a device screenshot.

## Installing and running on a phone

1. Enable developer options: Settings -> About phone -> tap Build number seven times.
2. Enable USB debugging: Settings -> Developer options -> USB debugging.
3. Connect the phone and accept the RSA key prompt.
4. Install the debug APK:

```
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

5. Launch the app from the launcher, or:

```
adb shell am start -n com.ronansat.mobile/.ui.splash.SplashActivity
```

6. Watch logs:

```
adb logcat -s RonanSAT RonanSAT-Native
```

The tags come from `AppLogger` (`RonanSAT`) and the native library (`RonanSAT-Native`).

## Installing and running on an emulator

1. Open the project in Android Studio.
2. Tools -> Device Manager -> Create Device -> pick a phone (e.g. Pixel 7) and a system image
   with API 35 (x86_64).
3. Click Run. Android Studio builds and installs the APK automatically.
4. If the emulator has no network, the offline banner appears under the toolbar.

## Opening the project in Android Studio

1. File -> Open -> select `C:\Users\MHC\Desktop\ronansat-mobile`.
2. Let Gradle sync finish. The project uses the version catalog at `gradle\libs.versions.toml`.
3. Make sure the JDK is set to 17: Settings -> Build, Execution, Deployment -> Build Tools ->
   Gradle -> Gradle JDK.
4. Make sure the SDK path points to `C:\Users\MHC\android-toolchain\sdk`.

## Inspecting the Room database with App Inspection

App Inspection attaches to a running **debug** process and can query Room without rooting the device.
The database is named `ronansat.db` in `RonanSatDatabase.build`
(`app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt:37-48`) and has three tables:
`questions`, `attempts` and `answer_records`, as declared by the `@Entity(tableName = ...)` annotations
in `QuestionEntity.kt:17`, `AttemptEntity.kt:13` and `AnswerRecordEntity.kt:12-13`.

1. Build and run the debug variant on the AVD or phone. Release builds cannot be inspected, so make
   sure the Run configuration uses the debug APK.
2. Use the app normally: finish at least one short practice test so an attempt exists.
3. Open View -> Tool Windows -> **App Inspection** (in older IDE versions this is Database Inspector).
4. Select the Database Inspector tab, then choose the running `com.ronansat.mobile` process from the
   dropdown. A fresh device may show an empty list until the app has opened the database; navigating
   to Home already triggers the question seed through `QuestionRepository.ensureSeeded`.
5. Expand `ronansat.db`. Double-click `questions` to see the 48 seeded rows; double-click `attempts`
   to see one row per finished test with `total`, `correctCount`, `rwScaled` and `mathScaled` columns;
   double-click `answer_records` to see the per-question answers and the `correct` flag.
6. Use the query console to run SQL, for example
   `SELECT questionId, answer, correct FROM answer_records WHERE correct = 0`. This is the same set
   rows that `ErrorLogFragment` displays.
7. Keep the inspector open and finish another test: new rows appear because the DAO exposes `Flow`
   and App Inspection refreshes the table view.

The exported schema at `app\schemas\com.ronansat.mobile.data.local.db.RonanSatDatabase\1.json` is a
readable fallback when no device is attached; `exportSchema = true` is set in
`app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt:14-19`.

## Gradle build features and plugins in `app/build.gradle.kts`

Plugins applied:

- `com.android.application`
- `org.jetbrains.kotlin.android`
- `org.jetbrains.kotlin.kapt` (data binding)
- `com.google.devtools.ksp` (Room and Moshi codegen)
- `androidx.navigation.safeargs.kotlin` (generated Directions/Args)

Build features enabled:

- `dataBinding = true`
- `viewBinding = true`
- `buildConfig = true`

Other notable settings:

- `compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`
- `ndkVersion = "27.0.12077973"`
- `abiFilters = arm64-v8a, armeabi-v7a, x86_64`
- `externalNativeBuild.cmake.version = "3.22.1"`
- `lint.abortOnError = true`
- `ksp.arg("room.schemaLocation", ...)` exports the Room schema
- `testOptions.unitTests.isIncludeAndroidResources = true`

## Troubleshooting

- **Wrong JDK.** Symptom: "Unsupported class file major version" or Kotlin daemon errors. Fix:
  set `JAVA_HOME` to `C:\Users\MHC\android-toolchain\jdk17` and select JDK 17 in Android Studio.
- **SDK not found.** Symptom: "SDK location not found". Fix: check `local.properties` points at
  `C:\Users\MHC\android-toolchain\sdk` with escaped backslashes.
- **NDK missing.** Symptom: "NDK not configured" or CMake errors. Fix: install
  `ndk;27.0.12077973` and `cmake;3.22.1` into the SDK.
- **Daemon hangs.** Use `tools\build.ps1`, which detaches Gradle. Do not run `gradlew --stop`.
- **AAPT resource errors.** Usually a typo in an XML name or a missing string. Read the full log in
  `build\last-build.log`; the AAPT line names the file and line.
- **Robolectric first-run download.** The first test run downloads the Android jar for API 35; this
  can take minutes and needs network. Subsequent runs are cached.
- **Out of memory.** `gradle.properties` sets `-Xmx3g`. Raise it if the build OOMs on a small
  machine, but do not commit the change.
- **Native lab says the library is unavailable.** The AVD ABI may not be packaged. Check the APK with
  APK Analyzer as below, or recreate the AVD with an x86_64 image.
- **App Inspection shows no process.** The app must be running and debuggable; align with a debug APK
  and keep the app in the foreground while opening the tool window.

## Native library verification

The `.so` files are packaged in the APK. The CMake target is named `ronansat-native`
(`app/src/main/cpp/CMakeLists.txt:5-9`), so the packaged file is `libronansat-native.so`, and
`NativeScore` loads it with `System.loadLibrary("ronansat-native")`
(`app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:15-21`). A failed load is caught and
logged as a warning instead of crashing; the Kotlin reference functions then serve as fallbacks.

### From a terminal

```
cd app\build\outputs\apk\debug
jar tf app-debug.apk | findstr "\.so"
```

Expected entries: `lib/arm64-v8a/libronansat-native.so`,
`lib/armeabi-v7a/libronansat-native.so` and `lib/x86_64/libronansat-native.so`, matching the
`abiFilters` in `app/build.gradle.kts:22-24`.

### With Android Studio APK Analyzer

1. Build the debug APK, then choose Build -> **Analyze APK...**.
2. Select `app\build\outputs\apk\debug\app-debug.apk`. Android Studio shows the APK contents, the
   download size and the method/resource counts.
3. Expand `lib/` and confirm the three ABI folders above. Expand each one and confirm the single
   `libronansat-native.so` file inside.
4. Click a `.so` file to see what the analyzer can report about it, and use the comparison link to
   compare against an older APK if one exists.
5. Expand `classes.dex` and search for `NativeScore` to confirm the Kotlin JNI bridge is packaged
   alongside the native code.

If an ABI folder is missing, the cause is almost always an SDK install that skipped the pinned NDK or
CMake revision. Reinstall those from SDK Manager and rebuild; do not edit `abiFilters` to work around
it.

## Logcat filters

```
adb logcat -s RonanSAT
adb logcat -s RonanSAT-Native
```

`AppLogger` tags every lifecycle and sync message with `RonanSAT`; the C code uses `RonanSAT-Native`.
Verbose debug and info lines are suppressed in release builds because the wrapper checks
`BuildConfig.DEBUG` (`app/src/main/java/com/ronansat/mobile/util/AppLogger.kt:13-19`).

## First-day checklist

- `java -version` reports 17 and Android Studio's Gradle JDK is the same installation.
- SDK Manager shows API 35, Build-Tools 35.0.0, NDK 27.0.12077973 and CMake 3.22.1 installed.
- Gradle sync completes without a red error banner.
- `powershell -File tools\build.ps1` ends with BUILD SUCCESSFUL and prints a unit-test count.
- The AVD uses an x86_64 API 35 image and the app reaches Home after a local sign-in.
- Logcat filtered to `RonanSAT` shows lines while navigating between fragments.
- `app\build\screenshots\home-light.png` and `home-dark.png` exist after the screenshot test.
- App Inspection can show the three Room tables on a running debug build.
- APK Analyzer shows `libronansat-native.so` under all three ABI folders.

## Quick verification

After a successful build:

```
powershell -File tools\check-docs.ps1
```

and open `app\build\reports\tests\testDebugUnitTest\index.html` to confirm the test count.

The Gradle wrapper version is fixed at 8.11.1 by gradle/wrapper/gradle-wrapper.properties.
