# Docs task D: syllabus chapters 11-13 and multiplatform

Read `prompts/docs-rules.md` first and follow it exactly. For every topic: concept → where in this
app (file:line) → verbatim excerpt → line-by-line explanation.

## `docs/13-networking.md` (syllabus Ch11)
Permissions model (normal INTERNET/ACCESS_NETWORK_STATE vs runtime POST_NOTIFICATIONS, the runtime
request flow in Settings and the denied state). `NetworkMonitor` (ConnectivityManager callback →
`callbackFlow`) and the offline banner. Retrofit: `QuestionApi`, `NetworkModule` (OkHttp client,
timeouts, logging interceptor, Moshi), DTOs and codegen, mapping DTO → entity. The offline-first
refresh in `QuestionRepository` (parallel fetch, validation, upsert, error → message). Where the
base URL comes from and what happens if that GitHub URL does not exist (the app keeps working from
Room). Coil image loading via the binding adapter (placeholder, error, crossfade, rounded corners)
and the full-screen image dialog. MockWebServer tests. A Mermaid sequence diagram of a sync.

## `docs/14-ndk-jni.md` (syllabus Ch12)
What the NDK and JNI are, why native code is used and when it is not worth it. Setup: NDK and CMake
versions, `externalNativeBuild`, `abiFilters`, `CMakeLists.txt` explained line by line.
`native-lib.c` function by function (JNI naming convention, `JNIEnv`, `jint`, `jintArray`,
`GetIntArrayElements/ReleaseIntArrayElements`, `NewStringUTF`, `NewDoubleArray`, Android log).
`NativeScore.kt` (`System.loadLibrary`, `external`, safe fallback `isAvailable`). Native lab screen
and benchmark. Why JVM unit tests cannot load the `.so` and how the Kotlin reference is tested
instead. How to verify the `.so` files are in the APK (unzip / Android Studio APK analyzer).

## `docs/15-mqtt-iot.md` (syllabus Ch13)
IoT and MQTT concepts (broker, topic, publish/subscribe, QoS, clean session, client id). Eclipse
Paho in this app: `LiveRoomClient` method by method, connection state flow, message JSON format
(`LiveMessage`), `LiveRoomViewModel`, Live room screen and multi-type message list, notifications
(`LiveRoomNotifier`, channel, permission). **A step-by-step demo guide**: send messages from a laptop
with `mosquitto_pub` (install on Windows, exact commands for announcement, countdown and chat) or the
HiveMQ web client, and what appears in the app. GPIO (13.1) and UART (13.2): explain clearly they
are not implemented because they need hardware/Android Things, and describe how an ESP32 timer would
publish to the same topic. Public broker privacy caveat.

## `docs/20-multiplatform.md` (CLO3)
Native Android (this app) vs Flutter vs React Native vs Kotlin Multiplatform vs iOS native: language,
UI toolkit, rendering, performance, access to native APIs (JNI/MQTT equivalents), code sharing,
tooling, team skills. A concrete porting plan for THIS app to each option: which layers/classes could
be shared unchanged (domain/model, scoring, parser), which must be rewritten (XML layouts,
fragments), and which libraries replace Room/Retrofit/Paho on each platform (name real libraries,
e.g. SQLDelight/Ktor for KMP, sqflite/dio/mqtt_client for Flutter). Mark clearly that no
multiplatform code exists in this repo.
