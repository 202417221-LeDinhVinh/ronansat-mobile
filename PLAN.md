# RonanSAT Mobile — Build Plan (IT4785E Mobile Programming)

A native Android SAT practice app, separate from `ronansat-platform` but modelled on its domain
(SAT sections, domains, skills, difficulty, timed practice, results, error log).
Every syllabus chapter of IT4785E must be visibly applied in code, so it can be presented.

## Hard constraints (read before writing any code)

1. **Stack is fixed.** Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.11.1 (wrapper),
   JDK 17, compileSdk 35, targetSdk 35, minSdk 24. Gradle Kotlin DSL + version catalog
   (`gradle/libs.versions.toml`). Single module `:app`, package `com.ronansat.mobile`.
2. **UI is XML Views, not Jetpack Compose.** Do not add Compose. The syllabus teaches layouts,
   widgets, fragments, data binding and RecyclerView.
3. **Data binding is required** (`buildFeatures { dataBinding = true; viewBinding = true; buildConfig = true }`,
   plugin `kotlin-kapt`). Room uses **KSP** (`com.google.devtools.ksp` 2.0.21-1.0.28).
4. **Question data is original and synthetic.** Never copy questions from College Board, Bluebook,
   or the ronansat-platform database. Write your own SAT-style questions. Domain/skill names follow
   the public SAT taxonomy (listed below).
5. **No secrets** in code or resources. No API keys.
6. **English only** for code, comments, strings, docs.
7. **No cheating.** Forbidden: `@Ignore`d tests, empty test bodies, `assertTrue(true)`, tests that
   do not exercise production code, `TODO()`/`NotImplementedError` in shipped code, stubbed
   features that just show a Toast, deleting or weakening code to make a build pass, suppressing
   lint errors with `abortOnError false` or blanket `@Suppress`. If something cannot work, say so
   in your final message instead of faking it.
8. **Verify before you finish.** Run `.\gradlew.bat assembleDebug testDebugUnitTest --console=plain`
   from the project root and fix every error. Report the final result honestly.

## SAT taxonomy (public)

- Reading and Writing: Information and Ideas; Craft and Structure; Expression of Ideas; Standard English Conventions.
- Math: Algebra; Advanced Math; Problem-Solving and Data Analysis; Geometry and Trigonometry.
- Difficulty: EASY, MEDIUM, HARD. Question types: MULTIPLE_CHOICE (4 options A-D), STUDENT_RESPONSE (numeric text answer).

## App features

| Screen | Purpose |
|---|---|
| SplashActivity | Branding, then Intent to Login or Main (based on saved session in DataStore) |
| LoginActivity | Name + email form, validation, "remember me" CheckBox. Local-only profile, no backend auth |
| MainActivity | AppBar (MaterialToolbar), NavigationDrawer, BottomNavigationView, NavHostFragment |
| HomeFragment | Greeting, stats summary (tests taken, best score), quick-start buttons |
| PracticeSetupFragment | Pick section (RadioGroup), domains (CheckBoxes), difficulty (ChipGroup/Spinner), question count, timed (ToggleButton/Switch) |
| TestFragment | One question at a time, timer, options as RadioButtons or EditText for student response, mark-for-review, question grid navigator (GridLayoutManager) |
| ResultFragment | Score, per-domain breakdown in TableLayout, list of questions (multi view type RecyclerView) |
| HistoryFragment | Past attempts from Room (RecyclerView + DiffUtil), swipe-to-delete |
| ErrorLogFragment | Questions answered wrong, grouped by domain with section headers (multi view type) |
| QuestionBankFragment | Browse questions fetched via Retrofit, images via Coil, GridLayout/Grid toggle |
| LiveRoomFragment | MQTT: join a live room topic, receive announcements/countdown from a broker |
| NativeLabFragment | NDK/JNI: score scaling and stats computed in C, shown next to Kotlin result |
| SettingsFragment | Dark mode (Switch), daily goal (SeekBar), clear data |
| AboutActivity | Explicit Intent from menu; implicit Intents (share score, open website, send email) |

## Syllabus mapping (each item must exist in code)

| Ch | Topic | Where |
|---|---|---|
| 1 | Kotlin basics, Android SDK/versions | `util/KotlinBasics.kt` showcase used by the app; `Build.VERSION` info in About |
| 2 | Kotlin functions | default/named args, extension functions, higher-order functions, lambdas, inline, `ScoreCalculator.kt`, `Extensions.kt` |
| 3 | Classes & objects | data class, sealed class `UiState`, enum `Section/Difficulty`, object singleton, companion object, interface, inheritance, generics `Result<T>` |
| 4 | App structure | `AndroidManifest.xml` (activities, permissions INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS, exported flags), resources (strings, plurals, colors, dimens, styles/themes day+night, drawables, menus, navigation), `R` usage, Logcat via `AppLogger` tag, BuildConfig |
| 5 | Basic GUI | LinearLayout, RelativeLayout, ConstraintLayout, TableLayout, GridLayout, FrameLayout; TextView, EditText, Button, ImageView, ImageButton, ToggleButton, CheckBox, RadioButton, Switch, SeekBar; click/long-click/text-change/checked-change events |
| 6 | Navigation | multiple Activities + explicit/implicit Intents with extras and `registerForActivityResult`; AppBar, options menu, context menu, popup menu, NavigationDrawer; Fragments; Navigation Component graph + Safe Args; custom back via `OnBackPressedDispatcher` (confirm leaving a test); deep link `ronansat://practice` |
| 7 | Lifecycles | `LifecycleLoggingActivity`/`LifecycleLoggingFragment` base classes logging every callback; `TestTimer : DefaultLifecycleObserver` pauses on stop; `savedInstanceState` / `SavedStateHandle`; launchMode/backstack in manifest + `popUpTo` in nav graph |
| 8 | UI architecture | MVVM, ViewModels per screen, LiveData + `MediatorLiveData`/`map`, data binding layouts (`<layout>`, `<data>`, two-way binding `@={}`), `@BindingAdapter`s, `ViewModelProvider.Factory` |
| 9 | Persistence | Room (entities Question, Attempt, AnswerRecord; DAOs with Flow/suspend; relations; TypeConverters; migration-ready `exportSchema`), DataStore Preferences for session/settings, Repository, Coroutines (`viewModelScope`, `Dispatchers.IO`, `withContext`, `async`), Flow; **DAO tests** with Robolectric + in-memory Room |
| 10 | Advanced RecyclerView | `ListAdapter` + `DiffUtil`, data binding in ViewHolders, multiple view types (header / question / summary), `GridLayoutManager` with `SpanSizeLookup`, `ItemTouchHelper` swipe, click listeners via lambdas |
| 11 | Internet | permissions, `ConnectivityManager` network check, Retrofit + Moshi/Gson + OkHttp logging, repository syncs remote JSON into Room (offline first), Coil image loading with placeholder/error; Retrofit test with MockWebServer |
| 12 | NDK/JNI | `app/src/main/cpp/native-lib.c` + `CMakeLists.txt`, `System.loadLibrary`, `external fun` returning string, scaled score and mean/stddev from IntArray |
| 13 | IoT | MQTT with Eclipse Paho (`org.eclipse.paho.client.mqttv3:1.2.5`) to a public broker (`tcp://broker.hivemq.com:1883`), subscribe/publish topic `ronansat/live/<room>`; GPIO/UART explained in README as requiring Android Things/hardware |
| CLO3 | Multiplatform | README section comparing native Android vs Flutter/React Native/KMP for this app |

## Data source

- `app/src/main/assets/questions.json`: at least 40 original questions (20 RW, 20 Math), covering all 8 domains and 3 difficulties, with `id, section, domain, skill, difficulty, type, prompt, passage?, choices?, correctAnswer, explanation, imageUrl?`.
- Seeded into Room on first launch.
- Remote: Retrofit `GET questions.json` from `BuildConfig.QUESTIONS_BASE_URL`
  (default `https://raw.githubusercontent.com/RONAN-SAT/ronansat-mobile/main/app/src/main/assets/`). On failure, fall back to Room/assets and show a Snackbar.
- Images for geometry/data questions: use `https://placehold.co/600x300/png?text=...` URLs (no copyrighted images).

## Package layout

```
com.ronansat.mobile
  RonanSatApp.kt            (Application, manual DI container `AppContainer`)
  data/local   (Room db, entities, dao, converters, DataStore)
  data/remote  (Retrofit api, dto, NetworkMonitor)
  data/repository
  domain/model  (Question, Section, Difficulty, Attempt, ScoreReport, UiState)
  domain/scoring (ScoreCalculator)
  nativelib/NativeScore.kt
  mqtt/LiveRoomClient.kt
  ui/<screen>/ (Activity/Fragment, ViewModel, Adapter)
  ui/common (BindingAdapters, lifecycle logging bases)
  util (AppLogger, Extensions, KotlinBasics)
```

## Phases

1. Skeleton: Gradle wrapper + catalog + app module, manifest, themes/resources, Application, domain models, Kotlin showcase, ScoreCalculator + unit tests, questions.json. Must build.
2. Navigation & UI: Splash/Login/Main/About activities, drawer, bottom nav, menus, nav graph + Safe Args, all fragments with real layouts, lifecycle logging, back handling, deep link.
3. Architecture & data: Room + DataStore + repository + ViewModels + LiveData + data binding + RecyclerViews (multi type, grid, DiffUtil, swipe); test flow end to end with seeded data; DAO tests.
4. Network, native, IoT: Retrofit + Coil + network monitor + MockWebServer test; NDK/JNI lab; MQTT live room; README with syllabus mapping and multiplatform comparison.
5. Audit (orchestrator): review diffs for cheating, run build + unit tests + lint.

## Verification commands

```
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug --console=plain
```
