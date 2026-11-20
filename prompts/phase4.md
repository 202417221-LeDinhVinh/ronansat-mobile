# Phase 4: Internet (Retrofit, Coil), NDK/JNI, MQTT, README (Ch11-13, CLO3)

Read `AGENTS.md`, `PLAN.md`, `DESIGN.md` first. Phases 1-3 exist and build (Room, ViewModels, data
binding, RecyclerViews). Run `git status` and read the existing code first. Write files one at a time.

## Ch11 Internet

- Manifest already has INTERNET + ACCESS_NETWORK_STATE; add comments explaining normal vs dangerous
  permissions. Request POST_NOTIFICATIONS at runtime on API 33+ with
  `registerForActivityResult(RequestPermission())` from Settings ("Live room notifications" switch),
  handling denied state with an explanation line (Ch11.1 runtime permissions).
- `data/remote/NetworkMonitor`: `ConnectivityManager.registerDefaultNetworkCallback` exposed as
  `Flow<Boolean>` (callbackFlow + awaitClose unregister). MainActivity shows an offline banner
  (a slim muted bar under the toolbar) while offline.
- `data/remote/QuestionApi` (Retrofit): `@GET("questions_rw.json")`, `@GET("questions_math.json")`
  returning `List<QuestionDto>`; Moshi `@JsonClass(generateAdapter = true)` DTOs; mapper DTO â†’ entity.
  `OkHttpClient` with `HttpLoggingInterceptor` (BASIC, debug only), 15s timeouts.
  Base URL `BuildConfig.QUESTIONS_BASE_URL`.
- `QuestionRepository.refreshFromNetwork(): Result<Int>` (suspend, IO): fetch both files in parallel
  with `async`, validate, upsert into Room, return count; network errors map to `Result.Failure`
  with a user-friendly message. Offline-first: UI always reads Room.
- Question bank screen: pull-to-refresh and a toolbar "Sync" action call it, show a
  `LinearProgressIndicator` while syncing, Snackbar with "Updated 48 questions" or the error.
- **Coil** (`io.coil-kt:coil`): the `app:imageUrl` BindingAdapter loads with `crossfade(true)`,
  placeholder `ic_image_placeholder`, error drawable, rounded corners transformation (radius_sm);
  used in TestFragment, error-log sheet and question-bank cards for questions with `imageUrl`.
  Tapping the image opens a full-screen `DialogFragment` with the image.
- Tests: `QuestionApiTest` with **MockWebServer** (move mockwebserver to `testImplementation`):
  parses a sample payload, sends the right path, maps an HTTP 500 to failure;
  `QuestionRepositoryRefreshTest` with MockWebServer + in-memory Room: refresh inserts rows.

## Ch12 NDK/JNI

- `app/src/main/cpp/CMakeLists.txt` (cmake 3.22.1, `add_library(ronansat-native SHARED native-lib.c)`,
  link `log`) and `app/src/main/cpp/native-lib.c` in C with JNI functions:
  `Java_com_ronansat_mobile_nativelib_NativeScore_helloFromC` (returns a string including the ABI via
  a `#if defined(__aarch64__)â€¦` chain), `..._scaleSection(jint correct, jint total)` (same 200-800
  rounding as Kotlin for unweighted input), `..._meanAndStdDev(jintArray)` returning `jdoubleArray`
  {mean, stddev} (use `GetIntArrayElements`/`ReleaseIntArrayElements`), with `__android_log_print`.
- `app/build.gradle.kts`: `externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }`,
  `ndkVersion = "27.0.12077973"`, `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }`.
- `nativelib/NativeScore` Kotlin object: `init { System.loadLibrary("ronansat-native") }` guarded so a
  failure sets `isAvailable = false` instead of crashing; `external fun` declarations; Kotlin
  reference implementations of the same functions.
- NativeLabFragment: shows "Hello from C" string, and for the user's past attempt totals (from Room)
  the C result and the Kotlin result side by side in a TableLayout with timings (`System.nanoTime`)
  for 100k iterations; a button to run the benchmark. Design per DESIGN.md.
- Test: `NativeScoreKotlinTest` for the Kotlin reference implementation (JVM tests cannot load the .so;
  say so in a comment). The `assembleDebug` build must compile the C library for all three ABIs.

## Ch13 IoT / MQTT

- `mqtt/LiveRoomClient` wrapping Eclipse Paho `MqttAsyncClient` (in-memory persistence
  `MemoryPersistence`), broker `tcp://broker.hivemq.com:1883`, clean session, random client id,
  topic `ronansat/live/<roomCode>`. Exposes `StateFlow<ConnectionState>` (sealed: Disconnected,
  Connecting, Connected, Error(message)) and `SharedFlow<LiveMessage>`. `connect`, `subscribe`,
  `publish(text)`, `disconnect`. Callbacks bridged to coroutines; all network on IO.
- `LiveMessage` JSON: `{type: "announcement"|"countdown"|"chat", text, sender, sentAt}` (org.json).
- `LiveRoomViewModel` + LiveRoomFragment: room code input (default "demo"), Connect/Disconnect
  button, connection status chip, RecyclerView of messages (multi view type: announcement card,
  countdown row with remaining minutes, chat bubble), message box + Send. Disconnect in
  `onCleared`. When a `countdown` arrives and the app is backgrounded, post a notification
  (NotificationChannel "live_room") if permission granted.
- README section explains GPIO/UART (Ch13.1-13.2) need Android Things / a USB-serial device and how
  this MQTT client would talk to an ESP32 classroom timer over the same topic; include an example
  `mosquitto_pub -h broker.hivemq.com -t ronansat/live/demo -m '{"type":"announcement",...}'`.
- Test: `LiveMessageParserTest` (valid/invalid JSON).

## README.md (CLO3 + presentation)

Write `README.md`: what the app is, screenshots placeholder list, build steps (JDK 17, SDK path,
`gradlew assembleDebug`), architecture diagram in Mermaid (UI â†’ ViewModel â†’ Repository â†’ Room / Retrofit /
DataStore / MQTT / JNI), a **syllabus mapping table** (chapter â†’ feature â†’ file paths) covering Ch1-13
using real paths that exist in the repo, a "Multiplatform comparison" section (native Kotlin vs Flutter
vs React Native vs Kotlin Multiplatform: language, UI, performance, code sharing, how this app would
be ported) and a "Demo script" (ordered steps to present each chapter in the running app).

Done when `powershell -File tools\build.ps1` (bash timeout 1500000) prints BUILD
SUCCESSFUL. Then `## Phase report` with a "Syllabus item | file" table.


## Reviewer fixes carried from phase 3 (do these too)

1. **Result screen shows the score twice**: the static ScoreRingView/stat tiles/TableLayout block AND the multi-type list's ScoreHeader. Keep ONE: the RecyclerView with the ScoreHeader item (ring + two section tiles), then a DomainTable item that contains the TableLayout breakdown (syllabus Ch5 TableLayout), then SectionHeader + QuestionReview items. Remove the duplicate static views. Wrap the buttons into a footer item or a bottom bar.
2. `Widget.RonanSat.StatTile` must visibly be a muted panel: `surface_inset` background with `radius` corners (use a shape drawable `bg_stat_tile.xml`) and `space_4` padding, used on Home and Result.
3. Strengthen thin tests (each must exercise production code): `QuestionDaoTest` ≥ 4 tests (insert/count, filter by section+domain+difficulty, getByIds, observe Flow), `AttemptDaoTest` ≥ 4 (insert + observeWithAnswers relation, cascade delete of answer records, best total, wrong-answer join), `TestViewModelTest` ≥ 5 (answer, next/previous bounds, flag toggle, SavedStateHandle restore, finish emits navigate event with the saved id).
