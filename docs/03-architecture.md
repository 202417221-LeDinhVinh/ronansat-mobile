# Architecture

RonanSAT Mobile is a single-module Android app organised in layers: UI, ViewModel, Repository, and
data sources (Room, DataStore, Retrofit, MQTT, JNI). The UI never talks to the database or the
network directly.

## Layered architecture

```mermaid
flowchart TD
    UI[Activities / Fragments / Adapters] --> VM[ViewModels]
    VM --> Repo[Repositories]
    Repo --> Room[(Room: questions, attempts, answer_records)]
    Repo --> DS[(DataStore Preferences)]
    Repo --> Net[Retrofit / OkHttp]
    VM --> MQTT[LiveRoomClient (Paho)]
    UI --> JNI[NativeScore (JNI / C)]```

## Package responsibilities

- `com.ronansat.mobile`: `RonanSatApp` and `AppContainer`; the manual DI root.
- `data.local`: Room database, entities, DAOs, converters, DataStore-backed `SessionStore`.
- `data.remote`: `QuestionApi`, `QuestionDto`, `NetworkModule`, `NetworkMonitor`.
- `data.repository`: `QuestionRepository`, `AttemptRepository`, `StatsRepository`.
- `domain.model`: pure data classes and enums (`Question`, `Section`, `Difficulty`, `Attempt`,
  `ScoreReport`, `UiState`, `Result`).
- `domain.scoring`: `ScoreCalculator` and the `Scorer` interface.
- `nativelib`: `NativeScore` JNI bridge with Kotlin fallbacks.
- `mqtt`: `LiveRoomClient`, `LiveMessage`, `LiveRoomNotifier`.
- `ui.<screen>`: Activity/Fragment, ViewModel, adapters.
- `ui.common`: binding adapters, lifecycle logging bases, `RonanSatViewModelFactory`, `Event`,
  `ScoreRingView`.
- `util`: `AppLogger`, `Extensions`, `KotlinBasics`, `AppForegroundTracker`.

## Manual dependency injection

`RonanSatApp` creates one `AppContainer` lazily; activities and fragments read from it. There is no
Hilt or Dagger.

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:50-89
class AppContainer(
    val appContext: Context,
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    allowMainThreadQueries: Boolean = false,
) {
    val database: RonanSatDatabase by lazy { RonanSatDatabase.getInstance(appContext, allowMainThreadQueries) }

    val userPreferences: UserPreferences by lazy { UserPreferences(appContext, ioDispatcher) }

    val session: SessionStore by lazy { userPreferences }

    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }

    /** Creates one MQTT client per live room ViewModel. Syllabus: Ch13 IoT */
    fun createLiveRoomClient(): LiveRoomClient = LiveRoomClient(appContext, ioDispatcher)

    val questionRepository: QuestionRepository by lazy {
        QuestionRepository(database.questionDao(), appContext, NetworkModule.questionApi(), ioDispatcher)
    }

    val attemptRepository: AttemptRepository by lazy {
        AttemptRepository(database, ioDispatcher)
    }

    val statsRepository: StatsRepository by lazy {
        StatsRepository(database, ioDispatcher)
    }

    /** Bundled question bank, parsed/seeded once. */
    val questions: List<Question> by lazy {
        if (isRobolectricEnvironment()) {
            QuestionParser.loadFromAssets(appContext)
        } else {
            runBlocking(ioDispatcher) {
                questionRepository.ensureSeeded()
                questionRepository.all()
            }
        }
    }
}
```

Robolectric changes two things: the IO dispatcher becomes `Dispatchers.Unconfined` and Room allows
main-thread queries. This is decided in `RonanSatApp.container`.

## ViewModel factory

`RonanSatViewModelFactory` implements `ViewModelProvider.Factory` and reads `AppContainer`. It
creates every ViewModel except `TestViewModel` and `ResultViewModel`, which are built inline in their
fragments because they need `SavedStateHandle` from navigation arguments.

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt:16-42
class RonanSatViewModelFactory(
    private val container: com.ronansat.mobile.AppContainer,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val app = container
        return when (modelClass) {
            com.ronansat.mobile.ui.home.HomeViewModel::class.java ->
                com.ronansat.mobile.ui.home.HomeViewModel(app) as T
            com.ronansat.mobile.ui.practice.PracticeSetupViewModel::class.java ->
                com.ronansat.mobile.ui.practice.PracticeSetupViewModel(app) as T
            com.ronansat.mobile.ui.history.HistoryViewModel::class.java ->
                com.ronansat.mobile.ui.history.HistoryViewModel(app) as T
            com.ronansat.mobile.ui.errorlog.ErrorLogViewModel::class.java ->
                com.ronansat.mobile.ui.errorlog.ErrorLogViewModel(app) as T
            com.ronansat.mobile.ui.questionbank.QuestionBankViewModel::class.java ->
                com.ronansat.mobile.ui.questionbank.QuestionBankViewModel(app) as T
            com.ronansat.mobile.ui.settings.SettingsViewModel::class.java ->
                com.ronansat.mobile.ui.settings.SettingsViewModel(app) as T
            com.ronansat.mobile.ui.login.LoginViewModel::class.java ->
                com.ronansat.mobile.ui.login.LoginViewModel(app) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
```

## Sequence diagram: app start

```mermaid
sequenceDiagram
    participant User
    participant Splash as SplashActivity
    participant Store as DataStore (SessionStore)
    participant Main as MainActivity
    participant Login as LoginActivity
    User->>Splash: launch
    Splash->>Store: displayName.first()
    alt profile present
        Splash->>Main: startActivity (MainActivity)
    else no profile
        Splash->>Login: startActivity (LoginActivity)
    end
    Splash->>Splash: finish()
```

Steps:

1. `SplashActivity.onCreate` installs the splash screen and reads `session.displayName`.
2. If a name exists, it starts `MainActivity`; otherwise `LoginActivity`.
3. `LoginActivity` validates the form with `LoginValidator`, writes the profile through
   `SessionStore.save`, then starts `MainActivity` with `FLAG_ACTIVITY_NEW_TASK | CLEAR_TASK`.

## Sequence diagram: starting and finishing a test

```mermaid
sequenceDiagram
    participant Setup as PracticeSetupFragment
    participant Nav as NavController (Safe Args)
    participant Test as TestFragment / TestViewModel
    participant Repo as AttemptRepository
    participant Room as Room (transaction)
    participant Result as ResultFragment
    Setup->>Nav: action_practice_setup_to_test (args)
    Nav->>Test: create TestViewModel with SavedStateHandle
    Test->>Test: filter questions, show first
    Test->>Test: record answers in LiveData + SavedStateHandle
    Test->>Repo: finish() -> saveAttempt(...)
    Repo->>Room: withTransaction { insert attempt + answer_records }
    Repo-->>Test: attemptId
    Test->>Nav: action_test_result(attemptId)
    Nav->>Result: load attempt, score, render
```

Steps:

1. `PracticeSetupFragment` collects section, domains, difficulty, count and timed into Safe Args.
2. `TestFragment` builds `TestViewModel` from `SavedStateHandle`; questions are filtered by
   `PracticeFilter` or restored from `questionIds`.
3. Answers are stored in `MutableLiveData` and mirrored into `SavedStateHandle` so rotation and
   process death survive. The remaining countdown seconds live in the same handle as a
   `getLiveData(KEY_REMAINING_SECONDS, ...)`; `TestFragment` constructs the `TestTimer` with
   `initialSeconds = viewModel.remainingSeconds.value ?: total` and forwards every tick to
   `viewModel.onTimerTick`, so the countdown resumes instead of restarting.
4. `TestViewModel.finish` calls `AttemptRepository.saveAttempt`, which computes the report, inserts
   the attempt and all answer records in one `withTransaction`, and returns the new id.
5. `TestViewModel` emits `Event<Long>`; `TestFragment` navigates to `ResultFragment` with the id.
6. `ResultFragment`/`ResultViewModel` load the attempt, recompute the report and build the list.

## Sequence diagram: first-launch question seeding

```mermaid
sequenceDiagram
    participant App as RonanSatApp
    participant Repo as QuestionRepository
    participant Parser as QuestionParser
    participant Assets as assets/questions_*.json
    participant Room as Room
    App->>Repo: ensureSeeded()
    Repo->>Room: count()
    alt empty
        Repo->>Parser: loadFromAssets(context)
        Parser->>Assets: read + parse JSON
        Parser-->>Repo: List<Question>
        Repo->>Room: insertAll(entities)
    end
```

## Sequence diagram: network sync

```mermaid
sequenceDiagram
    participant UI as QuestionBankFragment
    participant Repo as QuestionRepository
    participant API as Retrofit QuestionApi
    participant Room as Room
    UI->>Repo: refreshFromNetwork()
    Repo->>API: questionsRw() + questionsMath() (async)
    alt success
        API-->>Repo: DTO lists
        Repo->>Repo: validate each DTO
        Repo->>Room: insertAll (upsert)
        Repo-->>UI: Result.Success(count)
    else failure
        Repo-->>UI: Result.Failure(SyncException)
        UI->>UI: Snackbar with friendly message
    end
```

## Sequence diagram: live room message flow

```mermaid
sequenceDiagram
    participant UI as LiveRoomFragment
    participant Client as LiveRoomClient
    participant Broker as HiveMQ broker
    UI->>Client: connect(code)
    Client->>Broker: connect + subscribe ronansat/live/<code>
    Broker-->>Client: messageArrived
    Client->>Client: LiveMessage.parse
    Client-->>UI: SharedFlow<LiveMessage>
    UI->>Client: publish(text)
    Client->>Broker: publish chat message
```

## Sequence diagram: native benchmark

```mermaid
sequenceDiagram
    participant UI as NativeLabFragment
    participant Native as NativeScore (JNI)
    participant C as native-lib.c
    participant Kotlin as NativeScore (Kotlin ref)
    UI->>Native: scaleSection(correct, total)
    Native->>C: JNI call
    C-->>Native: int
    UI->>Kotlin: scaleSectionKotlin(correct, total)
    UI->>UI: show both results
```

## Threading model

- Main thread: UI rendering, LiveData observation, click handlers.
- IO work: database, DataStore, network and MQTT calls run on `ioDispatcher` (`Dispatchers.IO` in
  production, `Dispatchers.Unconfined` under Robolectric). Repositories wrap their suspend work in
  `withContext(ioDispatcher)`.
- `viewModelScope` cancels work when the ViewModel is cleared.
- `lifecycleScope` and `repeatOnLifecycle` drive collection in activities (for example the offline
  banner in `MainActivity`).
- `StatsRepository` uses `async` inside `coroutineScope` to compute tests taken, best score and
  question count in parallel.
- `QuestionRepository.refreshFromNetwork` fetches both feeds with `async` and awaits both.

## Error handling strategy

- `Result<T>` (sealed class) carries either `Success` or `Failure`. `resultOf` captures exceptions.
- `UiState<T>` (sealed interface) models `Loading`, `Empty`, `Success`, `Error` for screens.
- `SyncException` wraps a user-friendly message for network failures.
- Repositories never throw to the UI; they return `Result.Failure`.
- ViewModels expose `LiveData`/`Event` and let fragments show Snackbars or empty states.

## How state survives rotation and process death

- `TestViewModel` stores index, answers and flags in `SavedStateHandle`, which survives both
  rotation and process death (`saveState`, `restoreIndex`, `restoreAnswers`, `restoreFlags`).
- The timed countdown also survives. `remainingSeconds` is a `LiveData` obtained from
  `savedStateHandle.getLiveData(KEY_REMAINING_SECONDS, ...)`, defaulting to
  `PracticeFilter.timeLimitSeconds(questions)` for a timed test and `0` otherwise. `TestTimer`
  accepts `initialSeconds` and no longer resets the time in `onStart` — only `cancel()` resets it to
  `initialSeconds`. `TestFragment` builds the timer with `viewModel.remainingSeconds.value ?: total`
  and forwards each tick to `viewModel.onTimerTick`, which writes the remaining seconds back into
  the handle. A recreated screen therefore continues the same countdown instead of starting over,
  while `finishOnce()` stops a double submission when both the timer and the LiveData observer
  reach zero.
- `LoginActivity` and `SettingsFragment` read DataStore, which persists to disk.
- Room persists attempts and questions to disk.
- `PracticeSetupViewModel` keeps its selections in `MutableLiveData`; rotation recreates the
  fragment but the ViewModel survives configuration changes.
- `ResultViewModel` reloads the attempt from Room by id, so it does not depend on in-memory state.

## Where to read next

- Kotlin fundamentals: `docs/05-kotlin-basics.md`
- App structure: `docs/06-android-app-structure.md`
- Data and scoring detail: `docs/19-data-and-scoring.md`
