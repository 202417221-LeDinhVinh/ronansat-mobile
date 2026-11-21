# Q&A bank — RonanSAT Mobile

At least 80 likely lecturer questions with concise answers grounded in the codebase. Grouped by topic.
Citations are `file:line` in the repository.

## General and design decisions

**Q1. What is RonanSAT Mobile?**
A native Android SAT practice app with 48 original questions, timed practice, scoring, an error log,
an offline-first question bank, a JNI benchmark lab and an MQTT live room. It is the mobile companion
to the RonanSAT web platform.

**Q2. Why native Android instead of a cross-platform stack?**
The course (IT4785E) teaches Android XML Views, fragments, data binding and RecyclerView, so a native
app lets every syllabus item be demonstrated in code. See the multiplatform table in `README.md`.

**Q3. What is the minimum SDK and why?**
minSdk 24 (`app/build.gradle.kts:16`). That covers about 98% of active devices while allowing modern
APIs; target/compile SDK is 35 (`app/build.gradle.kts:11,17`).

**Q4. How is dependency injection done?**
Manually via `AppContainer` in `RonanSatApp.kt:50-89`. There is no Hilt/Dagger; the container exposes
lazy singletons and is read by `RonanSatViewModelFactory` (`ui/common/RonanSatViewModelFactory.kt:16-41`).

**Q5. Where is the single source of truth for questions?**
Room. `QuestionRepository.questions` maps `QuestionDao.observeAll()` to domain objects (`data/repository/QuestionRepository.kt:38-40`).
The network only upserts rows.

**Q6. Why is the app offline-first?**
The UI reads Room exclusively; a refresh only inserts rows. If the network fails, `Result.Failure` is
shown and cached data remains (`QuestionRepository.kt:55-79`).

**Q7. How many questions ship in the bundle?**
48 (24 reading/writing, 24 math) in `app/src/main/assets/questions_rw.json` and
`app/src/main/assets/questions_math.json`, parsed by `QuestionParser.kt` and seeded on first launch
(`QuestionRepository.ensureSeeded`, `QuestionRepository.kt:48-53`).

**Q8. Is there a backend login?**
No. Login is local only: name + email form with validation and "remember me", stored in DataStore
(`ui/login/LoginActivity.kt`, `data/local/SessionStore.kt`).

## Kotlin (Ch1-3)

**Q9. Show a `val` vs `var`.**
`val base = 10` is immutable, `var total = base` is mutable (`util/KotlinBasics.kt:25-27`).

**Q10. How is null safety demonstrated?**
Elvis `?:` and safe call `?.let` (`util/KotlinBasics.kt:35-37`): `val fallback = nickname ?: "guest"`.

**Q11. Where is a `when` with ranges?**
`when (score) { in 90..100 -> "A" ... }` (`util/KotlinBasics.kt:46-51`).

**Q12. What collection operations are shown?**
`filter`, `map`, `groupBy`, `fold`, `sortedByDescending` (`util/KotlinBasics.kt:83-115`).

**Q13. Where are default and named arguments?**
`fun greet(name: String = "student", greeting: String = "Hello")` (`util/KotlinBasics.kt:338`).

**Q14. Where is an extension function?**
`fun String.shout()` and `Int.toPercentOf`, `Long.formatAsTimer` (`util/KotlinBasics.kt:340`, `util/Extensions.kt:10-36`).

**Q15. Where is a higher-order function and lambda?**
`applyTwice(value, operation)` (`util/KotlinBasics.kt:342`) and `score(..., weightOf = ...)` (`domain/scoring/ScoreCalculator.kt:39`).

**Q16. What is `inline` used for?**
`inline fun scaledFor` and `trace` (`ScoreCalculator.kt:82`, `KotlinBasics.kt:344`) to avoid lambda allocation.

**Q17. Show a data class.**
`AnswerChoice`, `Question`, `Concept`, `Attempt`, `ScoreReport` (`domain/model/Question.kt:9-12`).

**Q18. Show a sealed type.**
`sealed interface UiState` and `sealed class Result` (`domain/model/UiState.kt:7-12`, `domain/model/Result.kt:7-10`).

**Q19. Show an enum with properties.**
`Section`, `Domain`, `Difficulty`, `QuestionType`, `LiveMessageType` (`domain/model/Section.kt`, `Difficulty.kt`).

**Q20. Where is an object singleton?**
`ScoreCalculator`, `NativeScore`, `BindingAdapters`, `KotlinBasics`, `DemoCounter` (`domain/scoring/ScoreCalculator.kt:22`).

**Q21. Where is a companion object factory?**
`DemoSession.create` (`util/KotlinBasics.kt:330-334`) and `Question` companion (`domain/model/Question.kt:18-52`).

**Q22. Where are generics?**
`Result<T>`, `UiState<out T>`, `largerOf<T : Comparable<T>>`, `List<T>.second()` (`domain/model/Result.kt:7`, `util/Extensions.kt:50`).

**Q23. What is `lateinit` and `by lazy`?**
`DemoConfig.endpoint` is `lateinit`; `lazyBanner` uses `by lazy` (`util/KotlinBasics.kt:324-326,259-260`).

## App structure (Ch4)

**Q24. Which activities exist?**
`SplashActivity`, `LoginActivity`, `MainActivity`, `AboutActivity` (`AndroidManifest.xml:23-57`).

**Q25. Which permissions and why?**
`INTERNET`, `ACCESS_NETWORK_STATE` (normal, granted at install) and `POST_NOTIFICATIONS` (dangerous on API 33+) (`AndroidManifest.xml:6-11`).

**Q26. What is exported and why?**
`SplashActivity` and `MainActivity` are `exported="true"` (launcher and deep link); others `false` (`AndroidManifest.xml:25,41,55`).

**Q27. How are resources organised?**
strings, plurals, colors, dimens, styles/themes day+night, drawables, menus, navigation graph (`app/src/main/res/`).

**Q28. How is Logcat used?**
`AppLogger` tag; base logging classes call `AppLogger.d` (`ui/common/LifecycleLoggingActivity.kt:54`).

**Q29. What is BuildConfig used for?**
`QUESTIONS_BASE_URL` (`app/build.gradle.kts:21`) is read in `NetworkModule.kt:21` for the question feeds; `AboutActivity` reads `VERSION_NAME` at `AboutActivity.kt:45`.

## Basic GUI (Ch5)

**Q30. Which layouts are used?**
LinearLayout, RelativeLayout, ConstraintLayout, TableLayout, GridLayout, FrameLayout across `res/layout/`.

**Q31. Which widgets are used?**
TextView, EditText, Button, ImageView, ImageButton, ToggleButton, CheckBox, RadioButton, SeekBar (Practice setup and Test); Switch only in Settings.

**Q32. Where are click/long-click/text-change/checked-change events?**
Practice setup and Test fragments (`ui/practice/PracticeSetupFragment.kt`, `ui/test/TestFragment.kt`).

## Navigation (Ch6)

**Q33. How many Activities and Fragments?**
4 activities and 12 fragments (see `ui/` packages).

**Q34. How do explicit and implicit Intents differ here?**
Explicit: `startActivity(Intent(this, AboutActivity::class.java))` (`MainActivity.kt:112`). Implicit: `ACTION_VIEW`, `ACTION_SEND`, `ACTION_SENDTO` (`AboutActivity.kt:67-78`).

**Q35. What is `registerForActivityResult` used for?**
Photo picking in About (`AboutActivity.kt:29-34`) and notification permission in Settings (`SettingsFragment.kt`).

**Q36. What navigation components are used?**
AppBar (MaterialToolbar), NavigationDrawer, BottomNavigationView, NavHostFragment, Navigation Component graph + Safe Args, custom back via `OnBackPressedDispatcher` (`MainActivity.kt:49-64`).

**Q37. What is the deep link?**
`ronansat://practice` handled by MainActivity intent-filter (`AndroidManifest.xml:45-50`).

**Q38. How is back handling customised?**
`TestFragment` confirms leaving a test via `OnBackPressedDispatcher` (custom back).

## Lifecycle (Ch7)

**Q39. How are lifecycle callbacks logged?**
`LifecycleLoggingActivity` and `LifecycleLoggingFragment` override every callback and record to `LifecycleEventLog` (`ui/common/LifecycleLoggingActivity.kt:17-56`).

**Q40. How does the timer pause on background?**
`TestTimer : DefaultLifecycleObserver`; `onStop` calls `pause()`, `onStart` calls `resume()` (`ui/test/TestTimer.kt:34-46`).

**Q41. How is saved state handled?**
`savedInstanceState` in fragments and `SavedStateHandle` built by `TestFragment`/`ResultFragment` from arguments (`TestFragment.kt:41`, `ResultFragment.kt:37`).

**Q42. What is `launchMode`?**
`singleTop` for MainActivity (`AndroidManifest.xml:42`).

**Q43. What is `popUpTo` used for?**
Clearing the back stack in the nav graph (e.g. after login).

## MVVM and data binding (Ch8)

**Q44. What is the MVVM split?**
View (Fragment/Activity) observes ViewModel LiveData; ViewModel calls repositories; repositories talk to Room/network.

**Q45. Which ViewModels exist?**
Home, PracticeSetup, Test, Result, History, ErrorLog, QuestionBank, Settings, Login, LiveRoom (see `ui/*/`).

**Q46. What is `MediatorLiveData`/`map` used for?**
Combining or transforming LiveData in ViewModels (e.g. HomeViewModel).

**Q47. How is data binding enabled?**
`buildFeatures { dataBinding = true; viewBinding = true }` plus kapt plugin (`app/build.gradle.kts:52-56, 3-4`).

**Q48. What are `@BindingAdapter`s?**
`visibleIf`, `sectionTag`, `scoreText`, `answerState`, `imageUrl`, `formattedTimer` in `BindingAdapters.kt:20-98`.

**Q49. How is the ViewModel factory built?**
`RonanSatViewModelFactory` reads `AppContainer` and switches on `modelClass` (`ui/common/RonanSatViewModelFactory.kt:20-41`).

**Q50. What is two-way binding?**
`@={}` in layouts for editable fields (e.g. settings).

## Persistence (Ch9)

**Q51. Which Room entities exist?**
`QuestionEntity`, `AttemptEntity`, `AnswerRecordEntity` (`data/local/db/`).

**Q52. What do the DAOs expose?**
Flow (`observeAll`) and suspend functions (`insert`, `filter`) (`QuestionDao.kt`).

**Q53. Are there relations?**
`AttemptWithAnswers` embeds an attempt and its answer records (`data/local/db/AttemptWithAnswers.kt`).

**Q54. What are TypeConverters?**
`Converters.kt` converts enums/lists for Room columns.

**Q55. Is the schema exported?**
Yes, `exportSchema` via ksp arg `room.schemaLocation` (`app/build.gradle.kts:62-64`), migration-ready.

**Q56. What stores session/settings?**
DataStore Preferences via `UserPreferences`/`SessionStore` (`data/local/SessionStore.kt`, `prefs/UserPreferences.kt`).

**Q57. Where are coroutines used?**
`viewModelScope`, `Dispatchers.IO`, `withContext`, `async`, `callbackFlow` (`QuestionRepository.kt:60-63`, `NetworkMonitor.kt:22`).

**Q58. How is Flow used?**
DAOs return `Flow`; ViewModels collect; `NetworkMonitor.isOnline` is a `Flow` (`NetworkMonitor.kt:22`).

**Q59. Are there DAO tests?**
Yes, Robolectric + in-memory Room (`AttemptDaoTest.kt`, `QuestionDaoTest.kt`).

## RecyclerView (Ch10)

**Q60. What advanced RecyclerView features are used?**
`ListAdapter` + `DiffUtil`, data binding in ViewHolders, multiple view types, `GridLayoutManager` with `SpanSizeLookup`, `ItemTouchHelper` swipe, lambda click listeners (`ui/result/ResultAdapter.kt`).

**Q61. Where is DiffUtil?**
`ResultAdapter` and `HistoryAdapter` use `ListAdapter` with a `DiffUtil.ItemCallback`.

**Q62. Where are multiple view types?**
Result (header/question/summary), Error log (section headers), Live room (announcement/countdown/chat) (`ui/liveroom/LiveMessageAdapter.kt`).

**Q63. Where is GridLayoutManager with SpanSizeLookup?**
Question bank and result grids (`ui/questionbank/QuestionBankFragment.kt`).

**Q64. Where is swipe-to-delete?**
History screen with `ItemTouchHelper` (`ui/history/HistoryFragment.kt`).

## Internet (Ch11)

**Q65. Which networking libraries?**
Retrofit + Moshi + OkHttp logging interceptor (`NetworkModule.kt`).

**Q66. How is the network monitored?**
`NetworkMonitor` uses `ConnectivityManager.registerDefaultNetworkCallback` exposed as Flow (`NetworkMonitor.kt:31-49`).

**Q67. How are images loaded?**
Coil with placeholder/error and rounded corners (`BindingAdapters.kt:76-92`).

**Q68. How is the remote data synced?**
`refreshFromNetwork()` fetches RW and Math feeds in parallel with `async`, validates, upserts (`QuestionRepository.kt:60-79`).

**Q69. Is there a networking test?**
Yes, Retrofit + MockWebServer (`QuestionApiTest.kt`).

**Q70. What happens when the network is off?**
Offline banner in MainActivity driven by `NetworkMonitor` (`MainActivity.kt:80-89`).

## NDK/JNI (Ch12)

**Q71. What does the native library do?**
`helloFromC`, `scaleSection`, `meanAndStdDev` in C (`cpp/native-lib.c:29-94`).

**Q72. How is it loaded?**
`System.loadLibrary("ronansat-native")` guarded in `NativeScore.isAvailable` (`NativeScore.kt:15-21`).

**Q73. How many ABIs?**
Three: `arm64-v8a`, `armeabi-v7a`, `x86_64` (`app/build.gradle.kts:23`).

**Q74. What is the build system?**
CMake 3.22.1 (`CMakeLists.txt:1`, `app/build.gradle.kts:27-32`).

**Q75. What if the native lib is unavailable?**
Kotlin reference implementations keep every feature working (`NativeScore.kt:28-42`).

**Q76. How is the benchmark run?**
100,000 iterations timed with `System.nanoTime()` in `NativeLabFragment`.

## MQTT/IoT (Ch13)

**Q77. Which MQTT library?**
Eclipse Paho `org.eclipse.paho.client.mqttv3:1.2.5` (`gradle/libs.versions.toml:22,64`).

**Q78. Which broker and topic?**
`tcp://broker.hivemq.com:1883`, topic `ronansat/live/<roomCode>` (`LiveRoomClient.kt:145,142`).

**Q79. What QoS is used?**
QoS 0 (`LiveRoomClient.kt:146`).

**Q80. What message types exist?**
Announcement, countdown, chat (`LiveMessage.kt:9-12`).

**Q81. How is JSON handled?**
`org.json.JSONObject` parse/serialize in `LiveMessage` (`LiveMessage.kt:30-54`).

**Q82. Is GPIO available on the phone?**
No. GPIO/UART require Android Things or an adapter; the ESP32 drives pins and publishes over MQTT (`README.md` Ch13 notes).

## Testing

**Q83. How many tests?**
117 unit tests across 18 test classes.

**Q84. Which frameworks?**
JUnit4, Robolectric 4.14.x, kotlinx-coroutines-test, arch core testing, MockWebServer.

**Q85. What is tested?**
ScoreCalculator, Question.isCorrect, extensions, KotlinBasics, DAOs, repositories, networking, MQTT parsing, timers, ViewModels.

## Multiplatform (CLO3)

**Q86. Compare native vs Flutter vs React Native vs KMP.**
See the table in `README.md`: native has direct ART execution and JNI; Flutter uses Skia; RN uses a bridge; KMP shares logic with native UI.

**Q87. What makes a port practical?**
The small JSON contract for questions and live messages (`README.md` multiplatform section).

## "Why not X"

**Q88. Why not Jetpack Compose?**
The syllabus teaches layouts, widgets, fragments, data binding and RecyclerView; XML Views make each item visible. Compose is explicitly out of scope (`PLAN.md` hard constraint 2).

**Q89. Why not Hilt?**
Manual `AppContainer` is simpler for a teaching app and shows `ViewModelProvider.Factory` directly (`RonanSatViewModelFactory.kt`).

**Q90. Why not Firebase?**
No backend/auth needed; data is local + a static JSON feed; keeps the app offline-capable and secret-free.

**Q91. Why not a real backend?**
The goal is syllabus demonstration, not a product; a static feed + Room keeps tests deterministic and offline.

## Tricky edge cases

**Q92. What happens on rotation during a test?**
`TestTimer` pauses on `onStop` and keeps `remainingSeconds`; the fragment restores state from `savedInstanceState`/`SavedStateHandle` (`TestTimer.kt:23-46`).

**Q93. What happens on process death?**
Saved state and Room persist; `TestViewModel` restores `remainingSeconds` from `SavedStateHandle`
(`KEY_REMAINING_SECONDS`) and `TestFragment` builds `TestTimer` with `initialSeconds`, so the countdown resumes
instead of resetting (`TestViewModel.kt:57-60`, `TestFragment.kt:83-91`).

**Q94. What happens offline?**
Offline banner shows; cached questions remain; sync returns `Result.Failure` and a Snackbar (`QuestionRepository.kt:60-87`).

**Q95. What happens if notification permission is denied?**
Settings shows an explanation line and switches the preference off (`SettingsFragment.kt`).

**Q96. What happens to the timer when the app is backgrounded?**
It pauses via `onStop` and resumes on `onStart` (`TestTimer.kt:34-46`).

**Q97. What happens if the native library is missing?**
`isAvailable = false` and Kotlin references are used (`NativeScore.kt:15-21`).

**Q98. What happens on an empty question filter?**
`pickForPractice` returns an empty list; the question bank renders a blank list (no empty state is implemented); Practice setup disables Start via `PracticeSetupFragment.update()` and shows the no-matches label (`PracticeSetupFragment.kt:143-161`, `fragment_practice_setup.xml:130-149`).
