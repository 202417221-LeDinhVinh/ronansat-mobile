# Android app structure (syllabus chapter 4)

This document is the "hello world" of the whole project: where execution starts, how the
`AndroidManifest.xml` declares everything to the OS, how the `res/` folders are organised, how Gradle
builds the APK, and how to debug it. Every claim below comes from the files in this repository.

## The hello-world view of this app

A Kotlin "hello world" prints to a console. An Android app has no `main()` that we write; the system
calls lifecycle methods on components declared in the manifest. The chain is:

1. Linux starts the Zygote, which creates a process for package `com.ronansat.mobile`.
2. Android instantiates `RonanSatApp : Application` (`RonanSatApp.kt:32`) and calls `onCreate()`, which
   installs the foreground tracker (`RonanSatApp.kt:33-36`).
3. Because `SplashActivity` has the `MAIN`/`LAUNCHER` intent filter (`AndroidManifest.xml:22-31`), the
   launcher starts it. `SplashActivity.onCreate` installs the system splash screen, reads the saved
   session and starts `MainActivity` or `LoginActivity` (`SplashActivity.kt:24-37`).
4. `MainActivity` inflates `activity_main.xml`, finds the `NavHostFragment` and wires the drawer,
   bottom bar and toolbar (`MainActivity.kt:44-77`).

So the "print" of an Android app is a window plus lifecycle callbacks, not stdout. The generated `R`
class and `BuildConfig` class are the compile-time bridges between resources/Gradle and Kotlin.

```mermaid
flowchart TD
    A[System launcher] --> B[SplashActivity]
    B --> C{Saved display name?}
    C -->|yes| D[MainActivity]
    C -->|no| E[LoginActivity]
    E --> D
    D --> F[NavHostFragment + nav_graph]
```

## `AndroidManifest.xml` element by element

The manifest is the contract between the app and Android. Open it at
`app/src/main/AndroidManifest.xml:1-59`.

### Root and permissions

```xml
<!-- Source: app/src/main/AndroidManifest.xml:2-11 -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <!-- Syllabus Ch4: INTERNET and ACCESS_NETWORK_STATE are normal permissions. The system grants
         them when the app is installed, so no runtime request is needed. -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <!-- Syllabus Ch11: POST_NOTIFICATIONS is a dangerous (runtime) permission on API 33+.
         SettingsFragment requests it with registerForActivityResult(RequestPermission()). -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

Line-by-line: the root `<manifest>` declares the Android namespace. `INTERNET` lets Retrofit and the
MQTT client open sockets; `ACCESS_NETWORK_STATE` lets `NetworkMonitor` query `ConnectivityManager`.
Both are **normal** permissions: Android grants them at install time, no dialog. `POST_NOTIFICATIONS`
is **dangerous** on API 33+, so `SettingsFragment` requests it at runtime with
`registerForActivityResult(RequestPermission())` (`SettingsFragment.kt:36-44`, `126-136`). The
manifest comment at lines 9–10 records that distinction.

### `<application>`

```xml
<!-- Source: app/src/main/AndroidManifest.xml:13-20 -->
<application
    android:name=".RonanSatApp"
    android:allowBackup="true"
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:label="@string/app_name"
    android:theme="@style/Theme.RonanSat"
    android:supportsRtl="true">
```

`android:name` points at the custom `Application` subclass; the leading dot expands to the package.
`allowBackup` permits cloud backup. `icon`/`roundIcon` resolve to adaptive icons in
`mipmap-anydpi-v26`. `label` is the app name shown in the launcher. `theme` is the default theme for
all activities. `supportsRtl` lets layout mirroring work.

### The four activities

| Activity | Manifest lines | `exported` | Why that value |
|---|---|---|---|
| `SplashActivity` | 23–31 | `true` | Launcher entry, must be reachable by the system launcher. |
| `LoginActivity` | 33–37 | `false` | Only started by app code with an explicit intent. |
| `MainActivity` | 39–51 | `true` | Receives the `ronansat://practice` deep link, so it must be exported. |
| `AboutActivity` | 53–57 | `false` | Only reached from menus inside the app. |

`exported` is mandatory from API 31 onward when an intent filter exists. `LoginActivity` also sets
`windowSoftInputMode="adjustResize"` so the keyboard does not cover the form.

```xml
<!-- Source: app/src/main/AndroidManifest.xml:22-31 -->
<activity
    android:name=".ui.splash.SplashActivity"
    android:exported="true"
    android:theme="@style/Theme.RonanSat">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

This is the classic launcher filter: `MAIN` says "entry point", `LAUNCHER` says "show an icon".

`MainActivity` carries three extra pieces:

```xml
<!-- Source: app/src/main/AndroidManifest.xml:39-51 -->
<activity
    android:name=".ui.MainActivity"
    android:exported="true"
    android:launchMode="singleTop"
    android:theme="@style/Theme.RonanSat">
    <nav-graph android:value="@navigation/nav_graph" />
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="ronansat" android:host="practice" />
    </intent-filter>
</activity>
```

Line-by-line: `launchMode="singleTop"` reuses the existing task when MainActivity is already at the
top (chapter 7). The `<nav-graph>` tag lets the Navigation component route deep links from the graph.
The `<intent-filter>` is an implicit `VIEW` filter with `BROWSABLE`, and `<data>` matches the scheme
`ronansat` and host `practice`, i.e. the URL `ronansat://practice` declared at
`app/src/main/res/navigation/nav_graph.xml:31`.

`AboutActivity` declares `android:parentActivityName=".ui.MainActivity"`, which gives it an automatic
"up" affordance; the code additionally calls `setDisplayHomeAsUpEnabled(true)` and finishes on toolbar
navigation (`AboutActivity.kt:41-43`).

## Resources folder by folder

`app/src/main/res/` is where non-code assets live. Android compiles them into the `R` class and picks
the best variant for the current device.

| Folder | Contents in this app | Role |
|---|---|---|
| `values/` | `strings.xml`, `plurals.xml`, `arrays.xml`, `colors.xml`, `dimens.xml`, `styles.xml`, `themes.xml`, `type.xml`, `attrs.xml`, `ic_launcher_background.xml` | Default strings, plurals, arrays, colours, dimensions, widget styles, theme, text appearances, custom-view attributes. |
| `values-night/` | `colors.xml`, `themes.xml` | Dark-mode overrides of the *same* resource names. |
| `values-sw600dp/` | `dimens.xml` | Overrides `page_gutter` to 24dp on tablets (`values-sw600dp/dimens.xml:3`). |
| `drawable/` | 30+ vector XML files (`ic_home.xml`, `bg_stat_tile.xml`, …) | Icons and shape backgrounds that scale without bitmaps. |
| `mipmap-anydpi-v26/` | `ic_launcher.xml`, `ic_launcher_round.xml` | Adaptive launcher icons for API 26+. |
| `font/` | `dm_sans.xml`, `bricolage_grotesque.xml` plus the `.ttf` files | Font families referenced as `@font/dm_sans`. |
| `color/` | `chip_bg_selector.xml`, `nav_drawer_item_color.xml`, etc. | State lists: the colour changes with `state_checked`. |
| `anim/` | `fade_in.xml`, `fade_out.xml` | 200 ms alpha animations used by navigation actions. |
| `menu/` | `drawer_menu.xml`, `bottom_nav_menu.xml`, `main_overflow.xml`, `menu_question_bank.xml`, `question_item.xml` | Options, drawer, bottom and popup menus. |
| `navigation/` | `nav_graph.xml` | The fragment graph (chapter 6). |
| `layout/` | Activities, fragments and list items (32 XML files) | The view hierarchy (chapter 5). |
| `assets/` | `questions_rw.json`, `questions_math.json` | Raw question bank read by `QuestionParser`. |

### Strings, plurals and arrays

`strings.xml:1-257` holds every piece of user-facing text. Positional format arguments such as
`Android %1$s (API %2$d) on %3$s` (`strings.xml:177`) work like `printf`. Plurals avoid the English
"1 questions" bug:

```xml
<!-- Source: app/src/main/res/values/plurals.xml:3-6 -->
<plurals name="questions_count">
    <item quantity="one">%d question</item>
    <item quantity="other">%d questions</item>
</plurals>
```

`arrays.xml:3-11` defines section and difficulty string arrays for spinner-style data.

### Themes, styles and text appearances

`app/src/main/res/values/themes.xml:3-38` defines `Theme.RonanSat`, extending `Theme.Material3.DayNight.NoActionBar`, and maps
Material colour roles to our tokens (`colorPrimary=brand`, `colorSurface=surface`, etc.). It also sets
the default `materialButtonStyle`, `materialCardViewStyle`, `textInputStyle`, `radioButtonStyle` and
`checkboxStyle` so any plain Material widget looks correct without per-screen styling.

```xml
<!-- Source: app/src/main/res/values/themes.xml:3-10 -->
<style name="Theme.RonanSat" parent="Theme.Material3.DayNight.NoActionBar">
    <item name="colorPrimary">@color/brand</item>
    <item name="colorOnPrimary">@color/on_brand</item>
    <item name="colorPrimaryContainer">@color/brand_tint</item>
    <item name="colorOnPrimaryContainer">@color/ink</item>
    <item name="colorSecondary">@color/ink</item>
    <item name="colorOnSecondary">@color/surface</item>
```

`styles.xml:3-165` defines reusable widget styles (`Widget.RonanSat.Button`, `.Card`, `.Chip`, …).
`type.xml:3-86` defines text appearances such as `TextAppearance.RonanSat.Headline` (Bricolage
Grotesque 22sp) and `.Reading` (serif 17sp with 1.5 line spacing). `attrs.xml:3-9` declares the four
custom attributes consumed by `ScoreRingView`.

Dark mode is a parallel set of resources: `values-night/colors.xml:3-28` gives different hex values to
the *same* names (for example `paper_bg` is `#FAF9F7` light and `#141210` dark), and
`values-night/themes.xml:26-27` flips the system-bar icon flags to `false`.

### Qualifiers

A folder name like `values-night` or `values-sw600dp` is a **qualifier** appended to the base folder.
At runtime Android picks the best match: on a 600dp-wide tablet the `page_gutter` from
`values-sw600dp` wins; at night the colours from `values-night` win; everything else falls back to
`values/`. This lets one APK serve many devices.

### `R` and `nonTransitiveRClass`

Every resource gets an integer ID in the generated `R` class. Kotlin code uses `R.string.app_name`
and layouts use `@string/app_name`; both refer to the same ID. With
`android.nonTransitiveRClass=true` (`gradle.properties:4`), each module's `R` contains only its own
resources and references to dependencies are namespaced. This makes builds faster and avoids ID
collisions as the project grows. The namespace that generates `R` is set at
`app/build.gradle.kts:10`.

### `BuildConfig`

`buildFeatures { buildConfig = true }` (`app/build.gradle.kts:52-56`) generates a `BuildConfig` class.
Three fields are used in this app:

- `BuildConfig.DEBUG` in `AppLogger.d/i` (`AppLogger.kt:13-19`) suppresses verbose logging in release.
- `BuildConfig.VERSION_NAME` in About (`AboutActivity.kt:45`), generated from `versionName = "1.0"`.
- `BuildConfig.QUESTIONS_BASE_URL`, a custom field declared in `defaultConfig`
  (`app/build.gradle.kts:21`) and used by `NetworkModule` for the Retrofit base URL.

## Gradle build files and the version catalog

Gradle is the build system: it downloads dependencies, compiles Kotlin and C++, processes resources
and packages the APK.

```kotlin
// Source: settings.gradle.kts:9-18
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "RonanSAT Mobile"
include(":app")
```

`FAIL_ON_PROJECT_REPOS` forces all modules to use the repositories declared centrally. `:app` is the
only module. The root `build.gradle.kts` (lines 1-7) declares the plugins with `apply false`, meaning "make
them available to subprojects but do not apply them here"; `app/build.gradle.kts:1-7` applies them.

The version catalog centralises every version:

```toml
# Source: gradle/libs.versions.toml:1-5
[versions]
agp = "8.7.3"
kotlin = "2.0.21"
ksp = "2.0.21-1.0.28"
coreKtx = "1.15.0"
```

The `[libraries]` section (lines 32–73) maps aliases such as `androidx-core-ktx` to Maven coordinates,
and `[plugins]` (lines 75–80) maps aliases such as `navigation-safeargs-kotlin`. Gradle generates the
`libs` accessor, so the app module writes `implementation(libs.androidx.core.ktx)`
(`app/build.gradle.kts:72`) instead of repeating a version string. Upgrading a library is a one-line
change in the catalog.

Other notable `app/build.gradle.kts` settings: `dataBinding = true`, `viewBinding = true`,
`buildConfig = true` (lines 52–56); `ksp { arg("room.schemaLocation", ...) }` (lines 62–64) which
writes the Room schema to `app/schemas/`; `ndkVersion` and `abiFilters` (lines 12, 22–24) for the C
library; and `lint { abortOnError = true }` (lines 58–60) so lint failures break the build.

## `AppLogger` and Logcat

The whole app logs through one wrapper with a stable tag:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/AppLogger.kt:10-19
object AppLogger {
    private const val TAG = "RonanSAT"

    fun d(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) log(Log.DEBUG, message, throwable)
    }

    fun i(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) log(Log.INFO, message, throwable)
    }
```

`d` and `i` only log in debug builds; `w` and `e` always log (`AppLogger.kt:21-27`). The private `log`
uses `Log.println` with an optional stack trace (`AppLogger.kt:29-35`). Because every message uses the
same `TAG`, filtering is easy: in Android Studio's Logcat, type `tag:RonanSAT` in the search box, or
from a terminal run `adb logcat RonanSAT:D *:S`. Debug and info rows disappear in release because of
`BuildConfig.DEBUG`.

## Debugging tips

- **Breakpoints.** Click the gutter next to `TestTimer.scheduleTick()` (`TestTimer.kt:76-93`) in debug
  mode to watch `remainingSeconds` fall each tick, or next to `ScoreCalculator.scaledFor`
  (`ScoreCalculator.kt:82-105`) to inspect the weights.
- **Logcat.** Filter `tag:RonanSAT`. The lifecycle base classes log entries like `MainActivity.onCreate`
  and `TestFragment.onViewCreated` through `AppLogger.d` (`LifecycleLoggingActivity.kt:52-56`). Filter
  `TestTimer` messages to see `onStart`/`onStop` of the countdown.
- **Lifecycle log screen.** Settings keeps the last 100 callbacks in `LifecycleEventLog`, an in-memory
  `ArrayDeque` (`LifecycleEventLog.kt:8-30`), and shows the newest 15 as TextViews
  (`SettingsFragment.kt:101-107`). This is useful when no USB debugging is available.
- **Inspect the database.** Room exports its schema to `app/schemas/com.ronansat.mobile.data.local.db.RonanSatDatabase/1.json`
  thanks to the KSP argument at `app/build.gradle.kts:63`.
- **Slow motion.** Animations are 200 ms (`res/anim/fade_in.xml:3`) and the design system asks us to
  respect `ANIMATOR_DURATION_SCALE` (`DESIGN.md:150-152`), so disable animations on the device when
  recording a deterministic demo.

## Git usage and the commit history

The repository is a Git working tree: `git status` shows changed files, `git diff` shows uncommitted
edits and `git log --oneline` prints the commit history one line per commit. The recommended loop is
`git status` → `git add <files>` → `git commit -m "Short imperative message"` → `git push`. In this
project the reviewer performs the commits (see `AGENTS.md`), so contributors leave changes in the
working tree. Run `git log --oneline` yourself to see the actual commit list; the documentation rules
forbid this agent from running Git commands, so no fabricated hashes are reproduced here.

Git protects the team from losing work: a commit is a snapshot of the tree, and branches let the
network/NDK/IoT phases be developed without breaking the stable navigation phase. Never commit build
outputs (`app/build/`, `.gradle/`) or `local.properties`, which holds the local SDK path.

## How to demo this

1. Open `AndroidManifest.xml` in Android Studio and point to the launcher filter (lines 27–30), then
   to the deep-link filter (lines 45–50).
2. Show the folder tree in `res/` and switch between `values/colors.xml` and `values-night/colors.xml`
   to explain qualifiers. Toggle dark mode in Settings to see the resource switch live.
3. Open `gradle/libs.versions.toml` and `app/build.gradle.kts` together; change a version mentally and
   show how every `libs.*` alias reads from the catalog.
4. Run the app with Logcat open, filter `tag:RonanSAT`, and open/about screens to see the tagged rows.
5. Open Settings → "Lifecycle log" to show the same callbacks without Logcat.
6. In a terminal run `git status` and `git log --oneline` to show the real history (the reviewer's job
   in this phase is to commit the result).

## Questions the lecturer may ask

**1. What is the Android equivalent of a `main()` function?**
There is none that we write. The system creates the `Application` and calls lifecycle methods on the
components declared in the manifest; our entry point is `SplashActivity` via the `MAIN`/`LAUNCHER`
filter (`AndroidManifest.xml:22-31`).

**2. Why is `SplashActivity` exported but `LoginActivity` not?**
`SplashActivity` is launched by the system, so it must be visible externally. `LoginActivity` is only
started from our own code with an explicit intent, so `exported="false"` reduces the attack surface
(`AndroidManifest.xml:25,35`).

**3. Which permissions need a runtime request and why?**
`POST_NOTIFICATIONS` on API 33+; `INTERNET` and `ACCESS_NETWORK_STATE` are normal and granted on
install. `SettingsFragment.kt:126-136` guards the request with `Build.VERSION.SDK_INT`.

**4. What happens when the device is a 600dp tablet?**
Android resolves qualifiers and takes `page_gutter` from `values-sw600dp/dimens.xml:3` (24dp instead of
16dp). All other dimensions still come from `values/dimens.xml`.

**5. How do themes differ from styles here?**
A theme (`Theme.RonanSat`) applies to a whole window/context and maps Material roles; a style
(`Widget.RonanSat.Button`) applies to one view type. Text appearances are styles for `TextView` text.
See `app/src/main/res/values/themes.xml:3-38`, `app/src/main/res/values/styles.xml:3-12` and `app/src/main/res/values/type.xml:3-11`.

**6. What is `R` and why is `nonTransitiveRClass` set?**
`R` is the generated class of resource IDs. With `nonTransitiveRClass=true` in `gradle.properties:4`,
the app's `R` contains only its own resources, which speeds up incremental builds and avoids ID
collisions between modules.

**7. Which `BuildConfig` fields does this app read?**
`DEBUG` for `AppLogger`, `VERSION_NAME` for About, and the custom `QUESTIONS_BASE_URL` for Retrofit
(`app/build.gradle.kts:21`).

**8. How would you filter Logcat to see only this app?**
Use `tag:RonanSAT` in Android Studio or `adb logcat RonanSAT:D *:S`. Every call goes through the single
`TAG` constant in `AppLogger.kt:11`.

**9. Why does the project use a version catalog?**
`gradle/libs.versions.toml` puts versions in one place and generates type-safe `libs.*` accessors, so
`app/build.gradle.kts` has no version numbers to keep in sync.

**10. How is dark mode implemented without duplicating layouts?**
Only the resource values change: `values-night/colors.xml` redefines names such as `paper_bg` and
`ink`, and `values-night/themes.xml` flips the light-system-bar flags. Layouts keep referencing the
same names.

## Key takeaways

- The manifest declares the application, four activities, three permissions and the deep link.
- `exported` controls outside access; launcher/deep-link activities are exported, internal ones are not.
- `res/` is divided into base and qualified folders; Android selects the best variant at runtime.
- `R` is generated from resources; `nonTransitiveRClass` keeps the ID table module-local.
- `BuildConfig` exposes `DEBUG`, `VERSION_NAME` and `QUESTIONS_BASE_URL` to Kotlin.
- Gradle's version catalog in `gradle/libs.versions.toml` is the single source of dependency versions.
- All logging uses the `RonanSAT` tag through `AppLogger`, so Logcat filtering is one expression.
- Settings' lifecycle log mirrors Logcat on-device via `LifecycleEventLog`.
