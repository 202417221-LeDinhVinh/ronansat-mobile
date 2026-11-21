# Chapter 20: Multiplatform comparison (CLO3)

This document is the closure of the course learning outcome *multiplatform thinking*: how this app
would look ported to other platforms — Flutter, React Native, Kotlin Multiplatform (KMP), or a
native iOS rewrite — in language, UI toolkit, rendering, performance, native-API access (the
JNI/MQTT equivalents), code sharing, tooling and team skills. The ground truth for this app is
`README.md:151-157` (the comparison table) and `README.md:159-161` (the small-JSON contract note),
plus the actual stack in this repo: Android app with Kotlin 2.0.21, XML Views + data binding,
Room 2.6.1, Retrofit 2.11.0 + Moshi 1.15.1 + OkHttp 4.12.0, Eclipse Paho 1.2.5, Coil 2.7.0
(`gradle/libs.versions.toml:13-22, 64`).

**Important: no multiplatform code exists in this repo.** It is a single-module Android app:

```toml
# Source: settings.gradle.kts:17-18
rootProject.name = "RonanSAT Mobile"
include(":app")
```

with the hard constraint that the UI is XML Views, not Compose:

```
# Source: PLAN.md:9-13
1. **Stack is fixed.** Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.11.1 (wrapper),
   JDK 17, compileSdk 35, targetSdk 35, minSdk 24. Gradle Kotlin DSL + version catalog
   (`gradle/libs.versions.toml`). Single module `:app`, package `com.ronansat.mobile`.
2. **UI is XML Views, not Jetpack Compose.** Do not add Compose. The syllabus teaches layouts,
   widgets, fragments, data binding and RecyclerView.
```

Everything in this doc is a comparison and a sketch of future porting plans — not a change to the
current repository.

## 1. Comparison: native Android vs Flutter vs React Native vs Kotlin Multiplatform vs iOS native

| Aspect | Native Android (this app) | Flutter | React Native | Kotlin Multiplatform (KMP) | iOS native |
|---|---|---|---|---|---|
| Language | Kotlin 2.0.21 | Dart | JavaScript / TypeScript | Kotlin, compiled to each target | Swift (+ Objective-C legacy) |
| UI toolkit | XML Views + data binding, Fragments, RecyclerView, Material Components | Flutter widget tree (Material, Cupertino, DataTable, GridView) | React Native components, rendered as native views | Jetpack Compose Multiplatform, or XML on Android + Compose elsewhere | SwiftUI (modern) or UIKit |
| Rendering | Native view system, inflated by the framework, drawn by ART | Skia / Impeller (GPU), own engine | Native views via the RN renderer (GPU-accelerated since 0.76) | Per platform: ART, UIKit/SwiftUI, DOM | Native views; Metal via UIKit |
| Performance | Direct execution, no bridge; JNI/NDK for the native math (`native-lib.c`) | AOT-compiled to native ARM/x86 binaries, own renderer | JS-thread + native modules; new architecture reduces the bridge | Native speed per platform; shared code compiled via Kotlin/Native | Direct native UI; no bridge |
| Access to native APIs | Full Android SDK + NDK (JNI, Paho, Room, Camera2, ...) | Dart FFI + platform channels | Native modules (JSI/TurboModules, Expo SDK) | expect/actual + platform libraries (Ktor, SQLDelight, KMQTT) | Full Apple SDK directly (Network, Core Data/SwiftData, UNUserNotificationCenter, ...) |
| Code sharing | Only within `:app` (the whole repo) | UI + logic across mobile/desktop/web | UI + logic across platforms | Domain, data and network layers shared; UI per platform | None with Android (unless via shared KMP or C interop) |
| Tooling | Android Studio + Gradle 8.11.1 (AGP 8.7.3), KSP, CMake | Flutter/Dart CLI, `flutter test`, fastlane | Metro bundler, Expo CLI, EAS Build | IntelliJ/Gradle, `ksp`, Ktor codegen, C interop | Xcode, App Store Connect |
| Team skills | Android/Kotlin engineers (what students learn on this stack) | Dart team; web-like development model | JS/TS team; RN ecosystem knowledge | Kotlin team — this team already exists (it builds this app) | Swift team; CocoaPods/SPM ecosystem |

Notes on performance: all five options deliver far more performance than a practice app needs;
the differences matter when a profile shows heavy animation, large lists or frequent scrolling.
The JNI benchmark (`NativeLabFragment`) in this app is the example of where native speed buys
something.

Notes on native-API access, phrased per option:

- This app: JNI through `System.loadLibrary("ronansat-native")` (`NativeScore.kt:15-21`) — the C
  benchmark math — and Paho over TCP for MQTT.
- Flutter: `dart:ffi` for C interop; MQTT via `mqtt_client` (a real Flutter MQTT package; it is only a
  suggested replacement, not named in `PLAN.md`); other native features via platform channels.
- React Native: JSI/native modules (`expo-sqlite`, `mqtt.js`, `paho-mqtt` on the JSI path);
  TurboModules make native module calls less indirection-heavy than the old bridge.
- KMP: `expect/actual` (Kotlin) plus real libraries — see section 2.3; Mosquitto's C client
  (`libmosquitto`) on native targets is a real option for the MQTT layer.
- iOS native: everything is direct — `URLSession` for HTTP, Mosquitto's C client
  (`libmosquitto`) or Moscapp-style wrappers / MQTTKit for MQTT, `Core Data` / `SwiftData` for the
  database, `UserNotifications` for live room countdowns.

## 2. Concrete porting plan for THIS app

### 2.1 What could be shared unchanged (to different degrees)

| Target | Shared unchanged |
|---|---|
| KMP | `domain/model` (`Question.kt`, `Section.kt`, `Domain.kt`, `Difficulty.kt`, `QuestionType.kt`, `Attempt.kt`, `ScoreReport.kt`, `Result.kt`, `UiState.kt`), `domain/scoring/ScoreCalculator.kt` (pure Kotlin math), the MQTT models `mqtt/LiveMessage.kt` + `mqtt/LiveMessageType` (the JSON wire format is portable; `org.json` has no direct KMP equivalent, so a small port to `kotlinx.serialization` is expected), `LiveRoomClient`'s protocol constants (`ronansat/live/<roomCode>`, QoS 0, keep-alive 30 s, broker URL), and the `QuestionParser` logic (the parsing rules are portable; `QuestionParser.kt:17-84` uses `org.json`). |
| Flutter | Same domain/scoring/MQTT-model layers as above (port `Question` etc. to Dart classes, `ScoreCalculator` to Dart, `LiveMessage.parse/toJson` to Dart), plus `QuestionParser` logic. |
| React Native | Same idea in TS: domain models, `ScoreCalculator`, `LiveMessage` JSON logic, and the question schema (the JSON contract is the point — `README.md:159-161`). |
| iOS native | `domain/model` and `ScoreCalculator` can move to Swift/shared Kotlin Native, but there is no other app in this repo to share with; iOS starts from zero. |

The "wire contract" framing is explicit in the README: "the same `{type, text, sender, sentAt}`
messages and question schema can be consumed by any of the stacks above without changing the
broker or the question feed" (`README.md:159-161`).

### 2.2 What must be rewritten (Android-specific)

- All layouts: `app/src/main/res/layout/*.xml` (question bank items, settings, live room screens,
  native lab, ...). Data binding (`<layout>`, `@BindingAdapter`) is XML-Views-specific.
- All Activities and Fragments: `ui/questionbank/QuestionBankFragment.kt`,
  `ui/liveroom/LiveRoomFragment.kt`, `ui/nativelab/NativeLabFragment.kt`, ... — on Flutter/RN
  these become screens/pages; on KMP either new Compose screens or Android-XML screens.
- `ui/common/BindingAdapters.kt` — the `app:imageUrl` adapter pattern becomes a platform equivalent
  (a `Coil` replacement on Android/KMP-Android; `Image.network` + plugins elsewhere).
- `AndroidManifest.xml` permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`) —
  become platform equivalents (Info.plist `NSUserNotifications` usage descriptions on iOS, etc.).
- `mqtt/LiveRoomNotifier.kt` — `NotificationCompat`/`NotificationChannel` become
  `UNUserNotificationCenter` (iOS) or `flutter_local_notifications` / RN notification libraries.
- `data/remote/` Retrofit + Moshi + OkHttp — becomes `dio` (Flutter), `fetch`/`axios` +
  `mqtt.js` (RN), `Ktor` (KMP), `URLSession` (iOS).
- `data/local/` Room + KSP — becomes Drift/Isar (README.md:157), `SQLDelight` (KMP),
  `Core Data`/`SwiftData` (iOS).
- `app/src/main/cpp/native-lib.c` — the JNI benchmark math becomes `dart:ffi` (Flutter) or
  expect/actual native code (KMP); iOS gets a direct Swift implementation of the same formulas.

### 2.3 Libraries that replace Room / Retrofit / Paho / Coil / JNI on each platform

| Target | Local storage | HTTP + JSON | MQTT | Image loading | Notifications |
|---|---|---|---|---|---|
| Native Android | Room 2.6.1 (`gradle/libs.versions.toml:13`) | Retrofit 2.11.0 + Moshi 1.15.1 + OkHttp 4.12.0 (`gradle/libs.versions.toml:18-20`) | Eclipse Paho 1.2.5 (`gradle/libs.versions.toml:22`) | Coil 2.7.0 + `RoundedCornersTransformation` (`gradle/libs.versions.toml:21`) | NotificationCompat + channel |
| Flutter | Drift (README.md:157 names Drift/Isar) | dio + `json_serializable` / `json_decode` | `mqtt_client` (suggested Flutter MQTT package; not stated in `PLAN.md`) | `Image.network` (+ `cached_image_network`) | flutter_local_notifications |
| React Native | `expo-sqlite` or `react-native-sqlite-storage` | fetch / axios + JSON | `mqtt.js` or `react-native-mqtt` | `Image` (+ fast-image) | react-native-notifications family |
| Kotlin Multiplatform | SQLDelight + sqlite drivers | Ktor (the JetBrains HTTP client — the Retrofit equivalent) | KMQTT (community MQTT client) or Eclipse Mosquitto's C client via expect/actual | Per-platform loaders (Coil on Android, Glide/Picasso/Pintail on others) | expect/actual + `UNUserNotificationCenter` |
| iOS native | Core Data / SwiftData | URLSession (Alamofire is an option) | Mosquitto's C client (`libmosquitto`) wrapped from Swift (e.g. Moscapp) or MQTTKit | SDWebImage / Kingfisher | UserNotifications |

The KMP column is what the app would become on its most natural target: shared
`domain/` + `data/` + `mqtt/` in `commonMain`, platform code behind expect/actual, Ktor for
networking, SQLDelight for persistence, native UI via Compose Multiplatform or XML on Android.
The porting sketch is based on the README's own comparison (`README.md:151-157`): "Move
`domain/`, `data/` and `mqtt/` into `commonMain`, keep XML screens as the Android UI and add
SwiftUI on iOS".

### 2.4 Sketch of a migration, phased

1. Extract the shared modules (`domain/model`, `domain/scoring`, `mqtt/` models, the question
   JSON contract) so the *contracts* are defined before any UI moves.
2. Rewrite the screens for the chosen target (Flutter screens; RN screens; KMP Compose screens or
   Android-XML screens).
3. Replace the storage/network/MQTT/image libraries per the table in 2.3.
4. Port the native math: `NativeScore.scaleSection`/`meanAndStdDev` → expect/actual or FFI.
5. Port notifications (`LiveRoomNotifier`) and the Settings permission flow (`SettingsFragment`,
   `POST_NOTIFICATIONS` → target equivalent).
6. Keep the demo contract (`ronansat/live/demo` topic, the same JSON messages) so the MQTT demo
   guide in `docs/15-mqtt-iot.md` keeps working unchanged.

## 3. How to demo this (CLO3)

There is nothing to run in this repo — the porting plan is a sketch, and no multiplatform code
exists (`settings.gradle.kts:18`). The lecturer can demonstrate the comparison by:

1. Showing the comparison table and walking through a "port of question bank to Flutter": the
   `Question` model (`domain/model/Question.kt`) maps 1:1 to Dart, `ScoreCalculator` to Dart, the
   `app:imageUrl` binding adapter to `CachedNetworkImage`/`Image.network`, and `Retrofit.QuestionApi`
   to `dio` calls.
2. Pointing out the two forcing functions of the port: the XML/data-binding constraint
   (`PLAN.md:9-13`) and the public JSON contract (`README.md:159-161`).
3. Asking "which layers are shared?" — domain/scoring/MQTT models — and "which are rewritten?" —
   all screens and platform glue.

## 4. Questions the lecturer may ask (CLO3)

1. **Q: Why would you share the domain layer but not the screens?**
   A: Domain code (`Question`, `ScoreCalculator`, `LiveMessage`) is pure data/logic with no
   platform dependencies, so it compiles on every target; screens are inseparable from the UI
   toolkit that renders them, so they must be rewritten per platform (`PLAN.md:9-13` forbids the
   Android toolkit being forced on other platforms).
2. **Q: What is the JSON contract and why does it matter for porting?**
   A: The app consumes simple JSON feeds (question JSON, live room messages) with a fixed shape
   (`README.md:159-161`); a port can reuse any HTTP/JSON library and keep the same payloads, so
   the backend contract, not the client stack, is the compatibility boundary.
3. **Q: If we choose KMP, what replaces Retrofit/Room/Paho?**
   A: Ktor for HTTP, SQLDelight for storage, KMQTT or Mosquitto's C client (via expect/actual) for
   MQTT, and the platform image loaders where Android's Coil has no equivalent elsewhere.
4. **Q: Is Flutter "just" a rewrite of the app?**
   A: It is a rewrite of the UI and platform glue; the domain/scoring logic and the question JSON
   can be ported nearly verbatim (sections 2.1).
5. **Q: What is the difference between RN and KMP?**
   A: React Native is JavaScript-first: more UI is shared (React components), but the framework
   crosses a bridge; KMP is Kotlin-first: the same Kotlin language and libraries run on every
   target, so the team already fluent in this app's stack (Android) leads the port.
6. **Q: What about the native benchmark (`NativeLabFragment`)?**
   A: On non-Android targets the equivalent is FFI (`dart:ffi`, Rust-style libraries on KMP) or a
    platform-native implementation of `scaleSection`/`meanAndStdDev`; the math is portable: C
    `floor()`/`sqrt()` from `<math.h>` (`native-lib.c:48, 84`) is mirrored by `kotlin.math.roundToInt`/
    `kotlin.math.sqrt` in `NativeScore.kt:33, 41`.
7. **Q: Why is "iOS native" a separate option if KMP covers iOS?**
   A: Because KMP shares the *Kotlin* layers and can reuse Android-side screens; iOS native means
   Swift + SwiftUI with no shared logic — direct access to Apple's frameworks and native rendering.
8. **Q: Which option is best for a teaching port of this app?**
   A: KMP for a Kotlin team; Flutter/RN for rapid cross-platform iteration with a different
   language team; iOS native for maximum integration with Apple's ecosystem.
9. **Q: What about GPIO/UART on these platforms?**
   A: Still out of scope: GPIO/UART need Android Things/USB-serial hardware (`README.md:130-137`);
   on other platforms the hardware story is similar — an ESP32-style device publishes to the same
   MQTT topic, and that part of the app does not change.
10. **Q: How should the team be trained?**
    A: On the option chosen: a Dart course for Flutter, a JS/TS course for RN, IntelliJ + KMP +
      Ktor + SQLDelight for KMP, and Xcode + SwiftUI + SwiftData for iOS native. The domain layer
      translation (Kotlin→Dart/TS/Swift) is the lowest-risk step and can start before UI work.

## 5. Key takeaways

- No multiplatform code exists in this repo: it is the single module `:app` (`settings.gradle.kts:18`)
  with XML Views (`PLAN.md:9-13`).
- This app's stack: Kotlin, Room, Retrofit + Moshi + OkHttp, Eclipse Paho, Coil, JNI
  (`gradle/libs.versions.toml:13-22, 64`).
- Platform replacements: Flutter → Drift/dio/mqtt_client/Image.network; React Native →
  expo-sqlite/axios/mqtt.js/Image; KMP → SQLDelight/Ktor/KMQTT/per-platform loaders; iOS native →
  Core Data/SwiftData/URLSession/MQTT C client.
- Shared unchanged: `domain/model`, `domain/scoring`, MQTT models, `ScoreCalculator`, and the
  question JSON contract (`README.md:159-161`).
- Must be rewritten: all XML layouts and Activities/Fragments, data binding, platform glue
  (permissions, notifications, manifest), and the C math moves to FFI/expect-actual.
- The public JSON contract (`ronansat/live/<roomCode>`, the `LiveMessage` wire format, the question
  schema) is the stable interface every port keeps.
- Migration is best planned in phases: share the contracts first, then rewrite screens, then swap
  the platform libraries, then the native math, then notifications and settings.
