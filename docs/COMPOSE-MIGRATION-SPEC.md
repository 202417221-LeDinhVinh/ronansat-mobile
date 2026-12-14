# Migration & Alignment Specification: `ronansat-mobile` → Course PDFs (Lessons 0–9)

## 1. Executive Summary & Scope

- **What already matches Lessons 0–9 (DO NOT REWRITE):**
  - **Kotlin fundamentals (`Lesson 1–3`)**: `KotlinBasics.kt`, `ScoreCalculator.kt`, `Extensions.kt`, `domain/model/*`.
  - **Domain & Data layers (`Lesson 8–9`)**: `RonanSatDatabase` (`QuestionDao`, `AttemptDao`, `AnswerRecordDao`, `Converters`), `UserPreferences` (`DataStoreSessionStore`), `QuestionRepository`, `AttemptRepository`, `StatsRepository`, `NetworkModule` (Retrofit + Moshi + OkHttp), `NetworkMonitor`, `AppContainer` (`RonanSatApp.kt`).
  - **Extra modules (keep intact, only swap UI)**: `nativelib/NativeScore.kt` + `cpp/native-lib.c` (NDK/JNI) and `mqtt/LiveRoomClient.kt` + `LiveRoomNotifier.kt` (MQTT).
- **What diverges from Lessons 0–9 (MUST BE REFACTORED):**
  - `PLAN.md` Hard Constraint #2 (`"UI is XML Views, not Jetpack Compose"`) directly conflicts with **Lessons 4–7**, which teach **100% Jetpack Compose**, **Material 3 in Compose**, **Unidirectional Data Flow with `StateFlow<UiState>`**, **Single-Activity Navigation in Compose**, and **`coil-compose` (`AsyncImage`)**.

---

## 2. Detailed Gap Analysis & Required Changes

### Gap 1: Build Configuration & Dependencies (`Lesson 4, 6, 7, 8`)
- **Current state** (`gradle/libs.versions.toml`, `app/build.gradle.kts`):
  - Uses `kotlin-kapt`, `navigation-safeargs-kotlin`, `buildFeatures { dataBinding = true; viewBinding = true }`.
  - Uses `io.coil-kt:coil:2.7.0` (View-based), `navigation-fragment-ktx`, `navigation-ui-ktx`, `recyclerview`, `swiperefreshlayout`, `constraintlayout`.
- **Target state (per PDFs):**
  - Add Kotlin Compose Compiler plugin (`org.jetbrains.kotlin.plugin.compose` matching Kotlin `2.0.21`) and Jetpack Compose BOM (`androidx.compose:compose-bom`).
  - Enable `buildFeatures { compose = true; buildConfig = true }`.
  - Add:
    - `androidx.activity:activity-compose`
    - `androidx.compose.material3:material3` + `material3-window-size-class` (Lesson 7 Adaptive UI)
    - `androidx.compose.ui:ui`, `ui-tooling-preview`, `material-icons-extended`
    - `androidx.lifecycle:lifecycle-viewmodel-compose`, `lifecycle-runtime-compose`
    - `androidx.navigation:navigation-compose`
    - `io.coil-kt:coil-compose` (`AsyncImage` from Lesson 8)
  - Remove `kotlin-kapt`, `dataBinding`, `viewBinding`, `navigation-safeargs-kotlin`, `recyclerview`, `fragment-ktx`, `navigation-fragment-ktx`, `navigation-ui-ktx` once all XML screens are migrated. (Keep `ksp` for Room and Moshi codegen.)

---

### Gap 2: UI Paradigm — XML Views & Data Binding → Jetpack Compose (`Lesson 4, 5, 6`)
- **Current state:**
  - All screens use XML layouts (`app/src/main/res/layout/*.xml`), `Fragment` subclasses, `DataBinding` (`@={}` two-way binding), and `ui/common/BindingAdapters.kt`.
  - Custom View `ScoreRingView.kt` uses Android `Canvas` inside a `View` subclass.
- **Target state (per Lessons 4–6):**
  - Replace all XML screen layouts and `Fragment` classes with stateless/stateful `@Composable` functions.
  - Layout mapping:
    - `LinearLayout` (vertical/horizontal) → `Column` / `Row`
    - `FrameLayout` → `Box`
    - `EditText` / `TextInputLayout` → `OutlinedTextField` / `TextField` with `KeyboardOptions(keyboardType, imeAction, capitalization)` (`Lesson 5`)
    - `CheckBox`, `Switch`, `RadioButton`, `SeekBar` → Compose `Checkbox`, `Switch`, `RadioButton`, `Slider` (`Lesson 5`)
    - `TableLayout` in `ResultAdapter` → Compose `Column` of `Row`s with weighted columns
    - `ScoreRingView.kt` → Compose `Canvas` composable (`drawArc`)
  - Enforce **State Hoisting** (`Lesson 5`): UI composables must be **stateless** (`value`, `onValueChange` / event callbacks), while ViewModels or parent composables own state.
  - Enforce **Accessibility & Semantics** (`Lesson 6 Part 2`): `contentDescription = null` for decorative images, meaningful descriptions for informational images, minimum `48.dp` touch targets.
  - Delete `BindingAdapters.kt`, `BorderItemDecoration.kt`, and `res/layout/*.xml` after migration.

---

### Gap 3: Presentation State — `LiveData` & `Event<T>` → `StateFlow<UiState>` (`Lesson 5, 7, 9`)
- **Current state:**
  - ViewModels expose multiple separate `MutableLiveData` / `LiveData` fields (e.g., `TestViewModel.kt` has `currentIndex`, `answers`, `flags`, `remainingSeconds`, `studentResponse`, `navigateToResult: LiveData<Event<Long>>`).
  - Uses `ui/common/Event.kt` wrapper for one-shot events.
- **Target state (per Lessons 7 & 9):**
  - Define an immutable `data class <Screen>UiState(...)` per screen (Lesson 7 pattern: `TodoUiState`).
  - Expose a single `val uiState: StateFlow<...UiState>` from each ViewModel using `MutableStateFlow` + `.asStateFlow()`, or `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)` when backed by Room `Flow` (`Lesson 9`).
  - Update state atomically via `_uiState.update { it.copy(...) }` (`Lesson 7`).
  - Collect in Compose via `collectAsStateWithLifecycle()` / `collectAsState()` (`Lesson 7`).
  - Handle one-shot navigation/snackbars via state flags cleared on consumption or `Channel`/`SharedFlow` consumed in `LaunchedEffect`.
  - Keep `SavedStateHandle` in `TestViewModel` for `remainingSeconds` and active test state across configuration changes/process death (`Lesson 7`).
  - Keep `TestTimer` (`DefaultLifecycleObserver`) or integrate lifecycle observation cleanly via `DisposableEffect(LocalLifecycleOwner.current)`.

---

### Gap 4: Lists & Grids — `RecyclerView` → `LazyColumn` & `LazyVerticalGrid` (`Lesson 6 Part 1`)
- **Current state:**
  - `ui/result/ResultAdapter.kt` (`ListAdapter` + `DiffUtil` + 5 `viewType`s)
  - `ui/history/HistoryFragment.kt` (`HistoryAdapter` + `ItemTouchHelper` swipe-to-delete)
  - `ui/errorlog/ErrorLogFragment.kt` (`ErrorAdapter` with section headers)
  - `ui/questionbank/QuestionBankFragment.kt` (`GridLayoutManager` + `SpanSizeLookup` toggle)
  - `ui/about/AboutActivity.kt` (`ConceptAdapter`)
  - `ui/liveroom/LiveRoomFragment.kt` (`LiveMessageAdapter`)
- **Target state (per Lesson 6 Part 1):**
  - Replace all `RecyclerView.Adapter` / `ListAdapter` classes with `LazyColumn` (`items(..., key = { ... })`) and `LazyVerticalGrid(columns = GridCells.Adaptive(...))` (`QuestionBank` grid mode, `Test` question navigator grid).
  - Replace multi-view-type adapters (`Result`, `ErrorLog`) with heterogeneous `item {}` / `items {}` blocks inside `LazyColumn` (headers use `item(span = { GridItemSpan(maxLineSpan) })` in grids).
  - Replace `ItemTouchHelper` in `History` with Material 3 `SwipeToDismissBox` + `SnackbarHostState` undo action.
  - Replace `SwipeRefreshLayout` in `QuestionBank`/`History` with Material 3 `PullToRefreshBox`.

---

### Gap 5: Material Design 3, Theming & Animations (`Lesson 6 Part 2`)
- **Current state:**
  - XML themes in `res/values/themes.xml` and `res/values-night/themes.xml`, toggled via `AppCompatDelegate.setDefaultNightMode(...)` in `SettingsFragment`.
  - Animations are XML transition files (`res/anim/fade_in.xml`, `fade_out.xml`).
- **Target state (per Lesson 6 Part 2):**
  - Define `RonanSatTheme(darkTheme: Boolean, content: @Composable () -> Unit)` using `MaterialTheme(colorScheme, typography, shapes)` with semantic roles (`primary`/`onPrimary`, `surface`/`onSurface`, `background`, `error`) supporting both Light and Dark `ColorScheme`s driven reactively by `UserPreferences.darkMode` (`Flow<Boolean>`).
  - Use Compose animation APIs per Lesson 6 decision tree:
    - `AnimatedVisibility` / `Modifier.animateContentSize()` for expandable explanations in `Result` and `ErrorLog`.
    - `animate*AsState` for single-property transitions (e.g., `ScoreRing` progress sweep, selection highlight).

---

### Gap 6: Navigation & Multi-Activity Structure → Single-Activity Compose Navigation (`Lesson 7`)
- **Current state:**
  - 4 Activities (`SplashActivity`, `LoginActivity`, `MainActivity`, `AboutActivity`) + 10 XML Fragments orchestrated by `res/navigation/nav_graph.xml` and Safe Args.
- **Target state (per Lesson 7):**
  - **Single-Activity Architecture**: `MainActivity : ComponentActivity()` calling `enableEdgeToEdge()` and `setContent { RonanSatTheme { RonanSatAppRoot(...) } }`.
    - *(Note: `SplashActivity` can be replaced by `androidx.core:core-splashscreen` `installSplashScreen()` directly in `MainActivity`, and `Login`, `About` become routes inside `NavHost`. Keep external implicit intents `ACTION_VIEW` / `ACTION_SENDTO` and `ActivityResultContracts.PickVisualMedia` / `RequestPermission` via `rememberLauncherForActivityResult`.)*
  - Replace `nav_graph.xml` + `NavHostFragment` with Compose `NavHost(navController = rememberNavController(), startDestination = ...)`.
  - Define typed/string routes for all screens (`Splash/Gate`, `Login`, `Home`, `PracticeSetup` with `navDeepLink { uriPattern = "ronansat://practice" }`, `Test/{sectionName}/...`, `Result/{attemptId}`, `History`, `ErrorLog`, `QuestionBank`, `LiveRoom`, `NativeLab`, `Settings`, `About`).
  - Preserve Back stack semantics: `popUpTo(..., inclusive = true)` on Login→Home and `popUpTo(PracticeSetup)` on Test→Result; use `BackHandler` in `TestScreen` for the leave-confirmation dialog.
  - **Adaptive UI (`Lesson 7`)**: Use `calculateWindowSizeClass(activity)` to switch between `NavigationBar` (Compact), `NavigationRail` (Medium), and `PermanentNavigationDrawer` / `ModalNavigationDrawer` (Expanded).

---

### Gap 7: Image Loading (`Lesson 8`)
- **Current state:**
  - `ImageView.load(url)` inside `BindingAdapters.setImageUrl()` (`coil` artifact).
- **Target state (per Lesson 8):**
  - Replace with `AsyncImage(model = ImageRequest.Builder(LocalContext.current).data(url).placeholder(...).error(...).crossfade(true).build(), contentDescription = ...)` from `coil-compose` in `TestScreen`, `QuestionBankScreen`, and `ErrorLogScreen`.

---

### Gap 8: Testing Alignment (`Lesson 5`)
- **Current state:**
  - JVM tests in `app/src/test/` (using JUnit4, Truth, Robolectric, `MockWebServer`, `inMemoryDatabaseBuilder`).
- **Target state (per Lesson 5):**
  - **Keep all existing JVM unit tests** (`src/test/`) for `ScoreCalculator`, `PracticeFilter`, `LoginValidator`, Room DAOs, and `QuestionRepository` (`MockWebServer`) — they follow the **AAA (Arrange–Act–Assert)** pattern taught in `Lesson 5`.
  - Update ViewModel tests for `StateFlow<UiState>` (using `kotlinx-coroutines-test`).
  - Add Compose UI tests (`createComposeRule()`) for key interactive flows (`LoginScreen`, `PracticeSetupScreen`, `TestScreen` timer/answer selection).

---

## 3. Suggested Orchestration Phases for Downstream Agents

1. **Phase 1 — Gradle & Theme Foundation**: Add Kotlin Compose plugin, Compose BOM, `navigation-compose`, `coil-compose`, `lifecycle-viewmodel-compose`, `material3-window-size-class`. Create `ui/theme/{Color,Type,Shape,Theme}.kt` matching existing brand tokens.
2. **Phase 2 — ViewModel `StateFlow<UiState>` Refactor**: Convert ViewModels one by one to expose `StateFlow<UiState>` + `update { it.copy(...) }` while keeping Repository/DAO/Domain interfaces unchanged.
3. **Phase 3 — Compose Screens & Navigation**: Implement `@Composable` screens for all 12 routes, wire `MainActivity` (`ComponentActivity` + `NavHost` + `WindowSizeClass` adaptive nav + `ronansat://practice` deep link + `BackHandler`).
4. **Phase 4 — Cleanup & Verification**: Remove obsolete XML layouts (`res/layout/*.xml`), `nav_graph.xml`, `BindingAdapters.kt`, `Event.kt`, `RecyclerView` adapters, and unused `Fragment`/`Activity` classes; remove `kapt`/`dataBinding`/`safeargs` from Gradle; run unit tests + Compose tests + lint.
