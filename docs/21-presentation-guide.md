# Presentation guide — RonanSAT Mobile

This guide is the playbook for presenting RonanSAT Mobile to the lecturer of IT4785E Mobile
Programming. It contains a 15-minute and a 30-minute version, a live demo script ordered by
syllabus chapter, a preparation checklist, a team split and a failure-recovery playbook.

## How to use this guide

- Rehearse the 15-minute version first; it is the spine of every longer version.
- Keep the app open on the phone and Android Studio open on the laptop with the cited files.
- Every "show" item names a screenshot in `docs/images/` or a `file:line` reference; open that file
  before you speak so the lecturer can read it.
- Speak in English. Sentence-case slide titles. Keep each slide to 2-4 bullets.

## 15-minute version (10 slides)

| # | Slide title | What to say (2-4 bullets) | What to show |
|---|---|---|---|
| 1 | RonanSAT Mobile | SAT practice app for IT4785E; 48 original questions; offline first; native Android | `docs/images/home-light.png` |
| 2 | Stack and constraints | Kotlin 2.0.21, AGP 8.7.3, SDK 35, minSdk 24; XML Views not Compose; Room KSP, data binding kapt | `app/build.gradle.kts:9-60` |
| 3 | Architecture | MVVM + Repository + Room single source of truth; network only refreshes cache | `README.md` architecture mermaid |
| 4 | App structure | Manifest permissions, activities, deep link `ronansat://practice`, day/night themes | `app/src/main/AndroidManifest.xml:1-59` |
| 5 | Navigation | Drawer + bottom nav + NavHost + Safe Args; explicit/implicit intents | `app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:44-77` |
| 6 | Lifecycle and saved state | Base logging classes, `TestTimer` pauses on stop, SavedStateHandle | `app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:34-46` |
| 7 | MVVM and data binding | ViewModels, LiveData, `<layout>`, `@BindingAdapter`, factory | `app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt:18-99` |
| 8 | Persistence and coroutines | Room entities/DAOs/Flow, DataStore, `viewModelScope`, `withContext` | `app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt:26-62` |
| 9 | Advanced lists + internet | ListAdapter/DiffUtil, multi-type, grid, swipe; Retrofit/Coil/offline banner | `app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:18-50` |
| 10 | Native + IoT + tests | JNI C vs Kotlin benchmark; MQTT live room; 117 unit tests | `app/src/main/cpp/native-lib.c:29-52` |

## 30-minute version (20 slides)

Add, after slide 10 above, these extra slides that go deeper:

| # | Slide title | What to say | What to show |
|---|---|---|---|
| 11 | Kotlin basics showcase | `val`/`var`, null safety, `when`, loops, collections on About screen | `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:22-280` |
| 12 | Functions | default/named args, extensions, higher-order, inline, vararg | `app/src/main/java/com/ronansat/mobile/util/Extensions.kt:10-53` |
| 13 | Classes and objects | data class, sealed `UiState`, enums, object, companion, interface, generics `Result<T>` | `app/src/main/java/com/ronansat/mobile/domain/model/UiState.kt:7-12` |
| 14 | GUI widgets | RadioGroup, CheckBox, chips, ToggleButton (practice setup timed), SeekBar, TableLayout, GridLayout, Switch (Settings) | `app/src/main/res/layout/fragment_practice_setup.xml` |
| 15 | RecyclerView advanced | ListAdapter + DiffUtil, multi view type, GridLayoutManager + SpanSizeLookup, ItemTouchHelper | `app/src/main/java/com/ronansat/mobile/ui/result/ResultAdapter.kt` |
| 16 | Room schema | entities, DAOs with Flow/suspend, relations, converters, migration-ready exportSchema | `app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt` |
| 17 | Coroutines and Flow | `viewModelScope`, `Dispatchers.IO`, `withContext`, `async`, `callbackFlow` | `app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:60-79` |
| 18 | Networking | permissions, ConnectivityManager, Retrofit + Moshi + OkHttp logging, Coil, MockWebServer test | `app/src/main/java/com/ronansat/mobile/data/remote/QuestionApi.kt` |
| 19 | NDK/JNI | `System.loadLibrary`, `external fun`, CMake three ABIs, safe fallback, timings | `app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:13-43` |
| 20 | MQTT and IoT | broker, topic `ronansat/live/<room>`, QoS 0, three message types, ESP32 hardware note | `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:142-149` |

## Live demo script (by syllabus chapter)

Run these in order. Each step: tap, expected result, file to open next to it.

1. **Ch1 — Kotlin basics.** Open About from the drawer overflow. Expected: version, device info, and a list of Kotlin concepts with computed output. Open `app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:36-54`.
2. **Ch2 — functions.** Same screen, scroll the concept list; point at `shout()`, `applyTwice`, `trace`. Open `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:135-174`.
3. **Ch3 — classes.** Point at the `Concept` data class and `UiState` sealed interface. Open `app/src/main/java/com/ronansat/mobile/domain/model/UiState.kt:7-12`.
4. **Ch4 — app structure.** Open the manifest in Android Studio and the drawer. Expected: permissions and exported flags. Open `app/src/main/AndroidManifest.xml:4-51`.
5. **Ch5 — widgets.** Open Practice setup. Expected: RadioGroup section, domain CheckBoxes, difficulty chips, count, timed ToggleButton. Open `app/src/main/res/layout/fragment_practice_setup.xml`.
6. **Ch6 — navigation.** Run `adb shell am start -a android.intent.action.VIEW -d ronansat://practice`. Expected: app opens on practice setup. Then use drawer and bottom nav. Open `app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:44-77`.
7. **Ch7 — lifecycle.** Open Settings, scroll the lifecycle log. Rotate the test screen. Expected: log entries and restored timer. Open `app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:34-46`.
8. **Ch8 — MVVM.** Open Result after a test. Point at binding adapter and factory. Open `app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt:20-24` and `app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt:16-41`.
9. **Ch9 — persistence.** Finish a 3-question test, reopen History and Error log. Expected: saved attempt and wrong answers. Open `app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt:26-62`.
10. **Ch10 — RecyclerView.** On Result point at the score header, the `TableLayout` breakdown item and the review sections. Open `app/src/main/java/com/ronansat/mobile/ui/result/ResultAdapter.kt`.
11. **Ch11 — internet.** Turn off network: offline banner appears. Reconnect, open Question bank, pull to refresh, read the Snackbar, tap a diagram for full-screen image. Open `app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:22-50`.
12. **Ch12 — NDK.** Open Native lab, read "Hello from C on …", tap Run benchmark, compare C/Kotlin columns and timings. Open `app/src/main/cpp/native-lib.c:29-52`.
13. **Ch13 — IoT.** Open Live room, connect to `demo`, publish the two `mosquitto_pub` commands from the README, background the app to see the countdown notification. Open `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:54-93`.

## Preparation checklist

- [ ] Install the debug APK on the phone: `.\gradlew.bat assembleDebug` then `adb install`.
- [ ] Charge the phone and the laptop; bring a charging cable.
- [ ] Test MQTT beforehand: connect to `demo` and publish both sample messages; confirm they appear.
- [ ] Prepare an offline fallback: airplane mode on, open Question bank to show cached rows.
- [ ] Have Logcat filter ready: `adb logcat -s RonanSAT` (tag from `AppLogger`).
- [ ] Put backup screenshots in `docs/images/` and open them if the live demo fails.
- [ ] Open Android Studio with the cited files already in tabs.
- [ ] Rehearse the 15-minute version at least twice with a timer.

## Team split (CLO4 teamwork)

| Member | Chapters | Screens to own | Code to open |
|---|---|---|---|
| Member A | Ch1, Ch2, Ch3 | About, Kotlin concepts | `util/KotlinBasics.kt`, `domain/model/` |
| Member B | Ch4, Ch5, Ch6 | Splash, Login, Main, navigation | `AndroidManifest.xml`, `MainActivity.kt` |
| Member C | Ch7, Ch8 | Test, lifecycle log | `TestTimer.kt`, `BindingAdapters.kt` |
| Member D | Ch9, Ch10 | Result, History, Error log | `AttemptRepository.kt`, `ResultAdapter.kt` |
| Member E | Ch11, Ch12, Ch13 | Question bank, Native lab, Live room | `NetworkMonitor.kt`, `native-lib.c`, `LiveRoomClient.kt` |

Adjust names and chapters to match your actual team; every member must speak and open code.

## If something fails live

- **No network / broker down:** use the offline fallback (cached questions) and show `NetworkMonitor` code; explain MQTT needs a broker.
- **App crashes:** show the backup screenshots in `docs/images/` and walk through the code path instead.
- **Emulator/phone not mirroring:** hold the phone up and narrate taps; the screenshots already show each state.
- **Timer seems wrong after rotation:** explain `TestTimer` pauses on `onStop` and restores `remainingSeconds`; open `TestTimer.kt:14-46`.
- **Native library missing on device ABI:** explain `NativeScore.isAvailable` fallback and show Kotlin reference numbers; open `NativeScore.kt:15-21`.
- **Permission denied:** Settings shows the explanation line and switches the preference off; open `SettingsFragment.kt`.

## Questions the lecturer may ask

See `docs/22-qa-bank.md` for the full bank. The most likely live questions are the "why not X" and edge-case groups.

## Appendix A: speaking notes per chapter

### Ch1 — Kotlin basics

Open About and scroll slowly. For each concept read the `code` line, then the `output` line, then explain
why Kotlin chose that syntax (null safety, ranges, collection pipelines). Do not rush; the lecturer
wants to see that the output is computed, not hard-coded (`KotlinBasics.kt:19-22`).

### Ch2 — functions

Highlight default and named arguments, then the extension function `shout()`, then `applyTwice` with a
lambda. State clearly that `trace` is `inline` to avoid allocating the lambda (`KotlinBasics.kt:344`).

### Ch3 — classes and objects

Show `Concept` as a `data class`, `UiState` as a `sealed interface`, `DemoLevel` as an enum with a
property, `DemoCounter` as an `object`, and `DemoSession` with a companion factory. Explain exhaustiveness
of `when` on sealed types (`UiState.kt:7-12`).

### Ch4 — app structure

Open the manifest and point at permissions, exported flags, launchMode and the deep-link intent-filter.
Then open `RonanSatApp.kt` and explain `AppContainer` as manual DI (`RonanSatApp.kt:50-89`).

### Ch5 — widgets

Open Practice setup and name every widget aloud: RadioGroup, CheckBox, ChipGroup, ToggleButton (timed), plus the count
field. Mention that all strings come from `strings.xml`.

### Ch6 — navigation

Run the deep link live. Then open the drawer, switch tabs with bottom nav, and open About from the
overflow menu to show an explicit intent. Mention Safe Args and `popUpTo`.

### Ch7 — lifecycle

Open Settings and scroll the lifecycle log while navigating. Rotate the test screen and show the timer
restoring. Explain `DefaultLifecycleObserver` (`TestTimer.kt:14-19`).

### Ch8 — MVVM and data binding

Open `BindingAdapters.kt` and read `visibleIf` and `imageUrl`. Then open `RonanSatViewModelFactory.kt`
and explain how the factory switches on `modelClass`. Mention two-way binding with `@={}`.

### Ch9 — persistence

Open `AttemptRepository.saveAttempt` and walk through the transaction: insert attempt, insert answer
records, all inside `withTransaction` (`AttemptRepository.kt:36-60`). Then open a DAO test.

### Ch10 — RecyclerView

On Result point at the header, the `TableLayout` breakdown item and the review sections. Explain
`ListAdapter` + `DiffUtil` and the `SpanSizeLookup` in the question bank.

### Ch11 — internet

Turn off the network and show the offline banner. Reconnect, open Question bank, pull to refresh and
read the Snackbar. Tap a diagram to open `FullscreenImageDialog`. Show `NetworkMonitor` code.

### Ch12 — NDK

Open Native lab and read the greeting. Tap Run benchmark and compare columns and timings. Explain the
ABI detection in C and the safe `isAvailable` fallback (`NativeScore.kt:15-21`).

### Ch13 — IoT

Open Live room, connect to `demo`, then publish both `mosquitto_pub` commands. Background the app to
show the countdown notification. Explain why GPIO is not on the phone.

## Appendix B: backup screenshots

If the live demo fails, open the matching file in `docs/images/`:

- `home-light.png`, `home-dark.png`
- `practice-light.png`, `practice-dark.png`
- `test-mc-light.png`, `test-mc-dark.png`
- `result-light.png`, `result-dark.png`
- `history-light.png`, `history-dark.png`
- `errorlog-light.png`, `errorlog-dark.png`
- `questionbank-light.png`, `questionbank-dark.png`
- `settings-light.png`, `settings-dark.png`
- `about-light.png`, `about-dark.png`
- `liveroom-light.png`, `liveroom-dark.png`
- `nativelab-light.png`, `nativelab-dark.png`

## Appendix C: timing for the 15-minute version

| Slide | Minutes | Cumulative |
|---|---|---|
| 1 Title | 0.5 | 0.5 |
| 2 Stack | 1.0 | 1.5 |
| 3 Architecture | 1.0 | 2.5 |
| 4 Structure | 1.0 | 3.5 |
| 5 Navigation | 1.5 | 5.0 |
| 6 Lifecycle | 1.5 | 6.5 |
| 7 MVVM | 1.5 | 8.0 |
| 8 Persistence | 1.5 | 9.5 |
| 9 Lists + internet | 2.0 | 11.5 |
| 10 Native + IoT + tests | 2.0 | 13.5 |
| Q&A buffer | 1.5 | 15.0 |

## Appendix D: questions to rehearse aloud

- "Why XML Views and not Compose?" — syllabus scope and visible widgets.
- "How does the timer survive rotation?" — `TestTimer` pauses on stop and keeps `remainingSeconds`; `TestViewModel` stores it in `SavedStateHandle` and `TestFragment` builds the timer with `initialSeconds`.
- "What is the single source of truth?" — Room; network only upserts.
- "How is DI done?" — manual `AppContainer`.
- "What happens offline?" — banner + cached data + `Result.Failure`.
- "How does JNI fall back?" — `isAvailable` plus Kotlin references.
- "Why no Hilt/Firebase/backend?" — teaching scope and determinism.

## Key takeaways

- The app is a real, runnable SAT practice client, not a mock.
- Every syllabus chapter 1-13 maps to concrete code that can be opened on demand.
- Offline-first design keeps the app usable without a network.
- Native code is optional at runtime thanks to the Kotlin fallback.
- The presentation is reproducible: same taps, same expected results, same files.
