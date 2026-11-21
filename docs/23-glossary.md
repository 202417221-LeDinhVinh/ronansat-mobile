# Glossary — RonanSAT Mobile

Terms used in the app and the IT4785E course, each with a short definition and where it appears.

**Activity** — A single screen with a window; the four activities are `SplashActivity`, `LoginActivity`, `MainActivity`, `AboutActivity` (`app/src/main/AndroidManifest.xml:23-57`).

**Adapter (RecyclerView)** — Bridges data to view holders; `ResultAdapter`, `HistoryAdapter`, `LiveMessageAdapter`, `QuestionBankAdapter` (`ui/result/ResultAdapter.kt`).

**AGP (Android Gradle Plugin)** — Builds the Android app; version 8.7.3 (`gradle/libs.versions.toml:2`).

**ABI** — Application Binary Interface for native code; three are built: arm64-v8a, armeabi-v7a, x86_64 (`app/build.gradle.kts:23`).

**AppBar** — Top app bar; `MaterialToolbar` set as support action bar (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:49`).

**AppContainer** — Manual DI container holding lazy singletons (`app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:50-89`).

**AppLogger** — Tagged logging helper used by base lifecycle classes (`util/AppLogger.kt`).

**Architecture Components** — ViewModel, LiveData, Room, Navigation, DataStore used throughout.

**Async/await** — Coroutine parallel work; `async { api.questionsRw() }` (`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:62`).

**BindingAdapter** — Static method annotated `@BindingAdapter` to bind custom attributes (`app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt:20-98`).

**BottomNavigationView** — Bottom tab bar wired to the nav controller (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:64`).

**BuildConfig** — Generated constants; `QUESTIONS_BASE_URL` (`app/build.gradle.kts:21`) and `VERSION_NAME` (`app/build.gradle.kts:19`).

**callbackFlow** — Turns a callback (ConnectivityManager) into a Flow (`app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:22`).

**CMake** — Native build system; `CMakeLists.txt` builds `libronansat-native.so` (`cpp/CMakeLists.txt:1-18`).

**Coil** — Image loading library; `view.load(url)` in `app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt:86`.

**Companion object** — Factory inside a class: `DemoSession.create` (`app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:330-334`); `NativeScore` is a separate `object` (`app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:13`).

**ConnectivityManager** — System service for network state (`app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:4`).

**ConstraintLayout** — Flexible layout used in many screens (`res/layout/`).

**Coroutine** — Lightweight thread for async work; `viewModelScope`, `withContext` (`QuestionRepository.kt`).

**DAO** — Data Access Object; `QuestionDao`, `AttemptDao`, `AnswerRecordDao` (`data/local/db/`).

**Data binding** — XML `<layout>` + `<data>` with expressions and `@={}` two-way (`app/build.gradle.kts:53`).

**Data class** — Auto `equals`/`hashCode`/`copy`; `Question`, `Attempt`, `Concept` (`domain/model/Question.kt:18`).

**DataStore** — Preferences store for session/settings (`data/local/prefs/UserPreferences.kt`).

**DefaultLifecycleObserver** — Interface for lifecycle-aware objects; `TestTimer` implements it (`app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:14-19`).

**DiffUtil** — Computes list changes for RecyclerView (`ui/result/ResultAdapter.kt`).

**Dispatcher** — Coroutine thread pool; `Dispatchers.IO`, `Dispatchers.Main` (`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:16`).

**Domain** — SAT content domain enum (`domain/model/Domain.kt`).

**Enum** — Fixed set of constants; `Section`, `Difficulty`, `QuestionType` (`domain/model/`).

**Extension function** — Adds a method to an existing type; `String.shout`, `Int.toPercentOf` (`util/Extensions.kt`).

**Flow** — Cold async stream; DAOs return `Flow<List<...>>` (`app/src/main/java/com/ronansat/mobile/data/local/db/QuestionDao.kt`).

**Fragment** — Reusable UI chunk hosted by an activity; 12 fragments under `ui/`.

**Fun (function)** — `fun` keyword; top-level and member functions.

**Generics** — Type parameters; `Result<T>`, `UiState<out T>` (`domain/model/Result.kt:7`).

**GridLayoutManager** — RecyclerView layout in a grid; used in question bank (`ui/questionbank/`).

**Higher-order function** — Takes or returns a function; `score(..., weightOf)` (`app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:39`).

**Hilt** — Not used; manual `AppContainer` instead.

**Intent** — Message to start an activity; explicit and implicit (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:112`, `app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:67`).

**ItemTouchHelper** — Swipe gestures in RecyclerView (`ui/history/HistoryFragment.kt`).

**JNI** — Java Native Interface; `external fun` declarations (`app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:23-25`).

**JUnit** — Unit test framework; `@Test` in `app/src/test/`.

**kapt** — Annotation processor for data binding/Moshi (`app/build.gradle.kts:3-4`).

**KDoc** — Documentation comments; `/** ... */`.

**Kotlin** — Primary language; version 2.0.21 (`gradle/libs.versions.toml:3`).

**KSP** — Kotlin Symbol Processing; Room compiler (`app/build.gradle.kts:5`).

**Lambda** — Anonymous function literal; `{ it * 2 }` (`app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:152`).

**ListAdapter** — RecyclerView adapter backed by DiffUtil (`ui/result/ResultAdapter.kt`).

**LiveData** — Lifecycle-aware observable; ViewModels expose it.

**Logcat** — Android log viewer; `AppLogger` tag.

**Manifest** — `AndroidManifest.xml` declaring app components/permissions.

**Moshi** — JSON (de)serialization for Retrofit (`app/src/main/java/com/ronansat/mobile/data/remote/NetworkModule.kt`).

**MQTT** — Pub/sub IoT protocol; Eclipse Paho client (`mqtt/LiveRoomClient.kt`).

**MVVM** — Model-View-ViewModel architecture.

**NDK** — Native Development Kit; C library built with CMake (`cpp/`).

**NetworkMonitor** — Flow of online/offline state (`data/remote/NetworkMonitor.kt`).

**Null safety** — `?`, `?.`, `?:` operators (`app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:35-37`).

**OkHttp** — HTTP client with logging interceptor (`app/src/main/java/com/ronansat/mobile/data/remote/NetworkModule.kt`).

**OnBackPressedDispatcher** — Custom back handling (`app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt`).

**Permission (normal/dangerous)** — Install-time vs runtime; POST_NOTIFICATIONS runtime (`app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt`).

**Paho** — Eclipse MQTT client library (`gradle/libs.versions.toml:22`).

**Question** — Domain model with `isCorrect` (`domain/model/Question.kt`).

**QoS** — MQTT quality of service; 0 here (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:146`).

**RecyclerView** — Scrollable list/grid widget.

**Repository** — Mediates between data sources and ViewModels (`data/repository/`).

**Result (sealed)** — Success/Failure type (`domain/model/Result.kt:7-10`).

**Retrofit** — HTTP API client (`data/remote/QuestionApi.kt`).

**Room** — SQLite ORM; entities/DAOs/database (`data/local/db/`).

**Safe Args** — Type-safe nav arguments plugin (`app/build.gradle.kts:6`).

**SavedStateHandle** — Survives process death for ViewModel state.

**Scope function** — `let`, `apply`, `also`, `run`, `with` (`app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:268-271`).

**Sealed class/interface** — Closed hierarchy for `when` exhaustiveness (`app/src/main/java/com/ronansat/mobile/domain/model/UiState.kt:7`).

**Section** — SAT section enum RW/Math (`domain/model/Section.kt`).

**SharedFlow** — Hot stream for MQTT messages (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:47`).

**SpanSizeLookup** — Controls item span in a grid (`ui/questionbank/`).

**StateFlow** — Hot observable state; connection state (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:44`).

**SwipeRefreshLayout** — Pull-to-refresh in question bank.

**TableLayout** — Grid of rows; result breakdown (`res/layout/item_result_domain_table.xml`).

**ToggleButton** — On/off button for timed practice (`PracticeSetupFragment`).

**TypeConverter** — Converts non-primitive types for Room (`app/src/main/java/com/ronansat/mobile/data/local/db/Converters.kt`).

**UiState** — Sealed loading/empty/success/error (`domain/model/UiState.kt`).

**ViewModel** — Survives config changes; holds UI state.

**ViewModelProvider.Factory** — Creates ViewModels with dependencies (`app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt`).

**View binding** — Generated binding classes (`app/build.gradle.kts:54`).

**withContext** — Switches coroutine dispatcher (`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:48`).

**WorkManager** — Not used in this app (offline sync is manual).

**XML Views** — UI declared in XML layouts (not Compose).

**Zip/async** — Parallel fetch of two feeds (`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:62-63`).

**ABI filter** — `ndk.abiFilters` (`app/build.gradle.kts:22-24`).

**SplashScreen API** — `androidx.core:core-splashscreen` (`app/src/main/java/com/ronansat/mobile/ui/splash/SplashActivity.kt`).

**NavigationDrawer** — Side menu (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:67`).

**NavHostFragment** — Hosts the nav graph (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:51`).

**AppBarConfiguration** — Defines top-level destinations and drawer (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:55-62`).

**Deep link** — `ronansat://practice` intent-filter (`app/src/main/AndroidManifest.xml:45-50`).

**Explicit intent** — Named target class; About from menu (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:112`).

**Implicit intent** — Action-based; open website, send email, share (`app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:67-78`).

**registerForActivityResult** — Modern activity result API (`app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:29`).

**Saved instance state** — Bundle passed to `onCreate`/`onSaveInstanceState` (`LifecycleLoggingActivity.kt:47`).

**LifecycleEventLog** — In-memory log shown in Settings (`ui/common/LifecycleEventLog.kt`).

**Robolectric** — JVM Android simulation for tests (version 4.14.1).

**MockWebServer** — Fake HTTP server in tests (version 4.12.0 OkHttp).

**Truth** — Assertion library for tests.

**Coroutines test** — `runTest`, `Dispatchers.setMain` for ViewModel tests.

**Arch core testing** — `InstantTaskExecutorRule` for LiveData.

**Room testing** — In-memory database builder for DAO tests.

**Migration** — Schema change handling; `exportSchema` ready.

**Foreign key** — On `attemptId` with `onDelete CASCADE` (`app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordEntity.kt:14-20`).

**Index (DB)** — Room auto-indexes primary keys.

**Transaction** — `withTransaction` for attempt + answers (`app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt:36`).

**Single source of truth** — Room for questions.

**Offline banner** — Shown when `NetworkMonitor` reports offline (`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:80-89`).

**Snackbar** — Short message; sync result (`QuestionBankFragment`).

**Toast** — Used for the history-cleared confirmation in Settings (`app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt:116`).

**Material Components** — Material3 widgets (MaterialToolbar, chips).

**Theme (day/night)** — `Theme.RonanSat` + night variant (`res/values-night/`).

**Dimens** — `dimens.xml` for spacing/radii.

**Styles** — `styles.xml` for reusable styles.

**Colors** — `colors.xml` tokens.

**Strings** — All copy in `strings.xml`.

**Plurals** — `plurals.xml` for counts.

**Menus** — `res/menu/` for drawer/overflow.

**Navigation graph** — `res/navigation/nav_graph.xml`.

**Safe Args** — Generated `*Directions`/`*Args`.

**ViewBinding** — Generated `*Binding` classes.

**DataStore Preferences** — Key-value store.

**Repository pattern** — Wraps data sources.

**Use case** — Not a separate layer here; ViewModels call repositories.

**Singleton** — `object` declarations.

**Factory** — `RonanSatViewModelFactory`.

**Observer** — `observe(viewLifecycleOwner)`.

**Lifecycle owner** — Fragment/activity implementing `LifecycleOwner`.

**View lifecycle** — `viewLifecycleOwner` for fragment views.

**Coroutine scope** — `viewModelScope`, `lifecycleScope`.

**Job** — Coroutine handle; cancelled on scope cancel.

**Structured concurrency** — Parent cancels children.

**Cancellation** — Cooperative; `ensureActive`.

**Flow collection** — `collect`, `first()`.

**SharedFlow vs StateFlow** — Hot streams with/without replay.

**Cold vs hot** — Flow cold, StateFlow hot.

**Backpressure** — Not handled explicitly (SharedFlow buffer 64).

**ABI filter** — Limits built ABIs.

**ProGuard/R8** — Disabled in debug; rules file present.

**minifyEnabled** — false in release here.

**versionCode/versionName** — 1 / 1.0 (`app/build.gradle.kts:18-19`).

**applicationId** — `com.ronansat.mobile`.

**namespace** — Same as applicationId.

**compileSdk** — 35.

**targetSdk** — 35.

**JDK** — 17.

**Gradle** — 8.11.1.

**Wrapper** — `gradlew.bat`.

**Daemon** — Warm daemon reused.

**Lint** — `abortOnError = true` (`app/build.gradle.kts:58-60`).

**testInstrumentationRunner** — `AndroidJUnitRunner`.

**includeAndroidResources** — Robolectric resources (`app/build.gradle.kts:67`).

**room.schemaLocation** — ksp arg (`app/build.gradle.kts:63`).

**exportSchema** — Room schema export.

**questions_rw.json / questions_math.json** — Assets with 48 questions total.

**QuestionParser** — Loads/parses asset JSON (`data/local/QuestionParser.kt`).

**SyncException** — Localised sync error (`data/remote/SyncException.kt`).

**Result.Success/Failure** — Outcome wrapper (`domain/model/Result.kt`).

**PracticeFilter** — Filters questions by section/domain/difficulty (`domain/PracticeFilter.kt`).

**LoginValidator** — Validates login form (`domain/LoginValidator.kt`).

**ScoreReport** — Final score summary (`domain/model/ScoreReport.kt`).

**DomainScore** — Per-domain correct/total.

**Attempt** — Saved test attempt (`domain/model/Attempt.kt`).

**AnswerRecord** — Per-question answer in an attempt.

**NativeLabFragment** — JNI demo screen.

**LiveRoomFragment** — MQTT demo screen.

**SettingsFragment** — Preferences + permission.

**ErrorLogFragment** — Wrong answers grouped by domain.

**HistoryFragment** — Past attempts with swipe delete.

**ResultFragment** — Score + breakdown + review list.

**TestFragment** — One question at a time.

**HomeFragment** — Greeting + stats.

**QuestionBankFragment** — Offline-first bank + images.

**AboutActivity** — Version/device/concepts/intents.

**SplashActivity** — Branding then route.

**FullscreenImageDialog** — Full-screen Coil image.

**ScoreRingView** — Custom view for score ring.

**BorderItemDecoration** — RecyclerView divider.

**ConceptAdapter** — About list adapter.

**Event** — Single-consumption LiveData wrapper (`ui/common/Event.kt`).

**AppForegroundTracker** — Tracks foreground state for notifications (`util/AppForegroundTracker.kt`).

**LiveRoomNotifier** — Posts countdown notifications (`mqtt/LiveRoomNotifier.kt`).

**LiveRoomViewModel** — MQTT screen ViewModel.

**SettingsViewModel** — Settings state.

**QuestionBankViewModel** — Bank state.

**ResultViewModel** — Result state.

**TestViewModel** — Test state.

**PracticeSetupViewModel** — Setup state.

**HomeViewModel** — Home state.

**LoginViewModel** — Login state.

**HistoryViewModel** — History state.

**ErrorLogViewModel** — Error log state.

**StatsRepository** — Aggregates stats for Home (`data/repository/StatsRepository.kt`).

**QuestionRepository** — Question data access + sync.

**AttemptRepository** — Attempt persistence.

**LiveRoomClient** — Paho wrapper.

**LiveMessage** — MQTT message model.

**ConnectionState** — Sealed connection states.

**LiveMessageType** — Announcement/countdown/chat.

**NetworkModule** — Retrofit/OkHttp setup.

**QuestionApi** — Retrofit interface.

**QuestionDto** — Remote DTO.

**SyncException** — Sync error.

**QuestionEntity** — Room entity.

**AttemptEntity** — Room entity.

**AnswerRecordEntity** — Room entity.

**Converters** — Room TypeConverters.

**RonanSatDatabase** — Room database.

**SessionStore** — DataStore session.

**UserPreferences** — DataStore prefs.

**RonanSatApp** — Application class.

**isRobolectricEnvironment** — Detects test environment.

**KotlinBasics** — Language showcase.

**Extensions** — Extension functions.

**Result (domain model)** — `Result<T>` outcome.

**ScoreCalculator** — Scoring logic.

**PracticeFilter** — Filtering logic.

**LoginValidator** — Validation logic.

**Question.isCorrect** — Answer checking.

**toNumericValue** — Fraction/decimal parse.

**formatAsTimer** — mm:ss formatting.

**toPercentOf** — Percentage.

**isValidEmail** — Email regex.

**second()** — List second element.

**shout()** — Uppercase + !

**applyTwice** — Higher-order demo.

**trace** — Inline demo.

**sumAll** — Vararg demo.

**largerOf** — Generic demo.

**greet** — Default/named args demo.

This glossary intentionally exceeds 100 entries; definitions are kept to one or two sentences.

