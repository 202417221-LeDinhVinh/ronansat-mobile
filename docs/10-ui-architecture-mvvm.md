# UI architecture: MVVM, ViewModels and data binding

This chapter explains how the screens of RonanSAT Mobile are wired together. The app follows the
**MVVM** (Model-View-ViewModel) pattern: an Activity or Fragment only inflates layout and forwards
taps, a ViewModel holds the screen state and talks to repositories, and the data layer (Room,
DataStore, Retrofit) never knows that a UI exists. The syllabus chapter 8 asks for ViewModels per
screen, LiveData, `MediatorLiveData`/`map`, data binding with `<layout>`/`<data>`/two-way `@={}` and
`@BindingAdapter`s, and a `ViewModelProvider.Factory`. Every one of those is present in this app.
`SettingsViewModel` is registered in `RonanSatViewModelFactory` but no screen uses it, and
`LoginViewModel`'s `Event<Unit>` is declared but not consumed in the current login flow (the
activity writes the session and starts `MainActivity` directly); the remaining pieces are used by
the running screens.

## The layers

```mermaid
graph TD
    A["Activity / Fragment (View)"] -->|"observes LiveData"| B["ViewModel"]
    A -->|"taps call functions"| B
    B -->|"calls suspend / Flow functions"| C["Repository"]
    C --> D["Room DAO"]
    C --> E["DataStore SessionStore"]
    C --> F["Retrofit QuestionApi"]
    B -->|"SavedStateHandle"| G["process-death state"]
    A -->|"data binding"| B
```

The View never reads a database. The ViewModel never touches a `View` reference. That separation is
what makes the ViewModels unit-testable: `TestViewModelTest` constructs a `TestViewModel` with a
`SavedStateHandle`, a question list and a fake repository, and never inflates a single layout.

## Manual dependency injection

There is no DI framework. `RonanSatApp` exposes an `AppContainer` that lazily creates the database,
repositories, session store and network monitor. `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:38-42` builds the container once and picks `Dispatchers.Unconfined` under Robolectric so unit tests run synchronously.

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:50-61
class AppContainer(
    val appContext: Context,
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    allowMainThreadQueries: Boolean = false,
) {
    val database: RonanSatDatabase by lazy { RonanSatDatabase.getInstance(appContext, allowMainThreadQueries) }

    val userPreferences: UserPreferences by lazy { UserPreferences(appContext, ioDispatcher) }

    val session: SessionStore by lazy { userPreferences }

    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }
```

Fragments reach it with `(requireActivity().application as RonanSatApp).container`. This is the
single source of truth for the graph, and the factory below reads from it.

## The ViewModel factory

`RonanSatViewModelFactory` is the shared `ViewModelProvider.Factory`. It maps each ViewModel class
to a constructor call that takes the container. `app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt:16-42`:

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
            // ResultViewModel created directly in ResultFragment with attempt id.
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

Read it top to bottom: the factory receives the container, then a `when` on the requested class
returns a new instance. The `@Suppress("UNCHECKED_CAST")` is required because the `when` branch
returns a concrete ViewModel and the function must return the generic `T`. The comment on the
`ResultViewModel` branch is honest: that screen needs an `attemptId`, so it is built by an inline
factory in `ResultFragment` instead. `TestViewModel` and `LiveRoomViewModel` also use small inline
factories because they need `SavedStateHandle` / a per-ViewModel MQTT client. The factory is used by `HomeFragment`, `PracticeSetupFragment` and `LoginActivity`; the other
screens use small inline factories.

## SavedStateHandle

`SavedStateHandle` is a `Bundle`-like map that survives process death. Two ViewModels use it.

The class reads its navigation arguments in the constructor (`TestViewModel.kt:19-29`, the Safe Args
reads) and writes progress back to the handle on every change: `saveState` writes the current index,
answer keys/values and flags (`TestViewModel.kt:163-168`).

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt:163-168
    private fun saveState() {
        savedStateHandle[KEY_INDEX] = _currentIndex.value ?: 0
        savedStateHandle[KEY_ANSWER_KEYS] = ArrayList((_answers.value ?: emptyMap()).keys)
        savedStateHandle[KEY_ANSWER_VALUES] = ArrayList((_answers.value ?: emptyMap()).values)
        savedStateHandle[KEY_FLAGS] = ArrayList(_flags.value ?: emptySet())
    }
```

`ResultViewModel` receives a `SavedStateHandle` seeded with `attemptId` (`ResultFragment.kt:37-39`).
The keys live in the `companion object` at `TestViewModel.kt:181-187`; `KEY_REMAINING_SECONDS`
(`TestViewModel.kt:186`) is the key that stores the remaining timed-test countdown. Because the
handle is written on every answer and every tick, a student who is killed by the system mid-test
comes back to the same question with the same answers and the same seconds left.

## LiveData, MutableLiveData, asLiveData, map, MediatorLiveData

`MutableLiveData` is the writable box; `LiveData` is the read-only handle exposed to the UI. Every
ViewModel follows the same rule: a private `MutableLiveData` field, a public `LiveData` alias.
`app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt:44-65` is the clearest example:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt:44-65
    private val _currentIndex = MutableLiveData(restoreIndex())
    val currentIndex: LiveData<Int> = _currentIndex
    private val _answers = MutableLiveData(restoreAnswers())
    val answers: LiveData<Map<String, String>> = _answers
    private val _flags = MutableLiveData(restoreFlags())
    val flags: LiveData<Set<String>> = _flags
    val remainingSeconds: LiveData<Int> = savedStateHandle.getLiveData(
        KEY_REMAINING_SECONDS,
        if (timed) PracticeFilter.timeLimitSeconds(questions) else 0,
    )
    val studentResponse = MutableLiveData<String>("")
    private val _navigateToResult = MutableLiveData<Event<Long>>()
    val navigateToResult: LiveData<Event<Long>> = _navigateToResult
```

`remainingSeconds` is the timed-test countdown as a `LiveData` (`TestViewModel.kt:57-60`): it is
read from the handle with `getLiveData`, so a restored value is delivered immediately after
construction, and `onTimerTick` (`TestViewModel.kt:121-123`) writes the latest reading back into the
handle on every tick. `studentResponse` is the exception: it is public and mutable because the layout
binds to it two-way (`TestViewModel.kt:62`). The UI writes into it, the ViewModel reads it.

`asLiveData()` converts a `Flow` into `LiveData`. `HomeViewModel` uses it twice and then `map` once.
`app/src/main/java/com/ronansat/mobile/ui/home/HomeViewModel.kt:21-29`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/home/HomeViewModel.kt:21-29
    val stats: LiveData<HomeStats> = statsRepository.stats.asLiveData()

    val statsSummary: LiveData<String> = stats.map { s ->
        "$s.testsTaken tests · best ${s.bestScore}"
    }

    val displayName: LiveData<String?> = container.session.displayName.asLiveData()

    val greeting: MediatorLiveData<String> = MediatorLiveData()
```

- `statsRepository.stats` is a `Flow<HomeStats>`; `asLiveData()` makes it observable by the
  fragment and stops emitting when the lifecycle stops.
- `stats.map { ... }` is the `LiveData` version of `map`: it derives a String from the stats
  without the ViewModel storing a second mutable field.
- `greeting` is a `MediatorLiveData`: it has no value of its own, it *observes* another source.
  `HomeViewModel.kt:35-42` calls `addSource(displayName)` and computes "Good morning/afternoon/
  evening" whenever the name changes. A mediator is the right tool when the output depends on more
  than one input; here it depends on the name and on the current hour.

`switchMap` is **not implemented in this app**. It would be the operator to use when a value (for
example a search query) must trigger a brand-new `LiveData` and cancel the previous one. The
question-bank search instead filters a cached list synchronously (see below), so `switchMap` is not
needed.

### The one-off Event wrapper

LiveData is stateful: a configuration change or a process-death restore re-delivers the last value.
That is correct for "current index" but wrong for "navigate now" — the navigation would fire again.
`Event` wraps a value that may be consumed only once. `app/src/main/java/com/ronansat/mobile/ui/common/Event.kt:7-13`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/Event.kt:7-13
open class Event<out T>(private val content: T) {
    private var hasBeenHandled = false
    fun getContentIfNotHandled(): T? =
        if (hasBeenHandled) null else {
            hasBeenHandled = true
            content
        }
```

The observer calls `getContentIfNotHandled()`. The first call returns the content and flips the
flag; every later call returns `null`, so a re-delivered LiveData value cannot navigate twice.
`peekContent()` reads without consuming and is used by `TestViewModelTest` to assert the saved
attempt id. The test→result navigation uses an `Event<Long>`: `TestViewModel` declares
`navigateToResult` (`TestViewModel.kt:64-65`) and `TestFragment` observes `navigateToResult`
(`TestFragment.kt:119-124`). Login→main declares `Event<Unit>` (`LoginViewModel.kt:18-19`) but it is
unused in the current login flow. The question-bank sync message uses `Event<String>`
(`QuestionBankViewModel.kt:27-28`).

## Every ViewModel in `ui/**`

| ViewModel | File | Inputs | Exposed LiveData | User actions |
|---|---|---|---|---|
| `HomeViewModel` | `ui/home/HomeViewModel.kt` | `AppContainer` | `stats`, `statsSummary`, `displayName`, `greeting` | none (seed in `init`) |
| `PracticeSetupViewModel` | `ui/practice/PracticeSetupViewModel.kt` | `AppContainer` | `questions`, `selectedSection`, `selectedDomains`, `selectedDifficulty`, `questionCount`, `timed`, `matches` | `refresh()` |
| `TestViewModel` | `ui/test/TestViewModel.kt` | `SavedStateHandle`, `List<Question>`, `AttemptRepository` | `questions`, `currentIndex`, `answers`, `flags`, `studentResponse`, `navigateToResult` | `setCurrentIndex`, `next`, `previous`, `toggleFlag`, `setStudentResponse`, `selectChoice`, `finish` |
| `ResultViewModel` | `ui/result/ResultViewModel.kt` | `AppContainer`, `SavedStateHandle` | `items` | none (loads in `init`) |
| `HistoryViewModel` | `ui/history/HistoryViewModel.kt` | `AppContainer` | `attempts` | `delete(id)` |
| `ErrorLogViewModel` | `ui/errorlog/ErrorLogViewModel.kt` | `AppContainer` | `wrongAnswers` | none |
| `QuestionBankViewModel` | `ui/questionbank/QuestionBankViewModel.kt` | `AppContainer` | `items`, `syncing`, `syncMessage` | `search(text)`, `sync()` |
| `SettingsViewModel` | `ui/settings/SettingsViewModel.kt` | `AppContainer` | `session` | `setDarkMode`, `setShowTimer`, `setDailyGoal`, `clearData` |
| `LoginViewModel` | `ui/login/LoginViewModel.kt` | `AppContainer` | `name`, `email`, `navigate` | `submit(rememberMe)` |
| `LiveRoomViewModel` | `ui/liveroom/LiveRoomViewModel.kt` | `AppContainer` | `items`, `status` | `connect`, `disconnect`, `publish` |

A few of these deserve a closer look.

**PracticeSetupViewModel** holds the form state as `MutableLiveData`. `app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupViewModel.kt:18-33`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupViewModel.kt:18-34
class PracticeSetupViewModel(private val container: AppContainer) : ViewModel() {
    val questions = container.questions
    val selectedSection = MutableLiveData<Section?>(null)
    val selectedDomains = MutableLiveData<MutableSet<Domain>>(mutableSetOf())
    val selectedDifficulty = MutableLiveData<Difficulty?>(null)
    val questionCount = MutableLiveData(PracticeFilter.DEFAULT_QUESTION_COUNT)
    val timed = MutableLiveData(true)

    val matches: LiveData<Int> = MutableLiveData(0)

    fun refresh() {
        viewModelScope.launch {
            (matches as MutableLiveData).value =
                PracticeFilter.countMatches(questions, selectedSection.value, selectedDomains.value.orEmpty(), selectedDifficulty.value)
        }
    }
}
```

The fragment actually keeps its own copies of these fields and calls `PracticeFilter` directly
(`PracticeSetupFragment.kt:143-162`), so the LiveData fields are available but the screen's live
"matches" label is computed in the fragment. This is a known overlap; the ViewModel still owns the
question list and the default count.

**QuestionBankViewModel** shows the offline-first rule: the list always comes from Room, the network
only refreshes the cache. `app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankViewModel.kt:42-50` filters synchronously:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankViewModel.kt:42-50
    fun search(text: String) {
        query = text.trim().lowercase()
        applyFilter()
    }

    private fun applyFilter() {
        val source = allQuestions.value.orEmpty()
        _items.value = if (query.isEmpty()) source else source.filter { it.prompt.lowercase().contains(query) }
    }
```

`init` (lines 32-40) collects `questionRepository.questions`, stores the latest list in
`allQuestions` and reapplies the filter on every Room emission. `sync()` (lines 53-63) guards
against re-entry with `_syncing`, launches a coroutine, maps the `Result` to an `Event` message and
clears the flag.

**LoginViewModel** is deliberately tiny: two `MutableLiveData<String>` fields for two-way binding
and one `submit`. `app/src/main/java/com/ronansat/mobile/ui/login/LoginViewModel.kt:15-27`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/login/LoginViewModel.kt:15-27
class LoginViewModel(private val container: AppContainer) : ViewModel() {
    val name = MutableLiveData<String>("")
    val email = MutableLiveData<String>("")
    private val _navigate = MutableLiveData<Event<Unit>>()
    val navigate: LiveData<Event<Unit>> = _navigate

    fun submit(rememberMe: Boolean) {
        viewModelScope.launch {
            container.session.save(name.value.orEmpty().trim(), email.value.orEmpty().trim(), rememberMe)
            _navigate.value = Event(Unit)
        }
    }
}
```

Note that `LoginActivity` does not call `submit()`; it validates the fields itself and writes the
session directly (`LoginActivity.kt:62-107`). The ViewModel exists and is bound to the layout, but
the Activity bypasses it for the write. Be honest about that if asked.

**ResultViewModel** builds the multi-type list once in `init`. `app/src/main/java/com/ronansat/mobile/ui/result/ResultViewModel.kt:27-36`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/result/ResultViewModel.kt:27-36
    init {
        viewModelScope.launch {
            val attempt = container.attemptRepository.getById(attemptId)
            if (attempt != null) {
                val questions = container.questions.filter { it.id in attempt.questionIds }
                val report = ScoreCalculator.score(questions, attempt.answers)
                _items.value = buildItems(report, questions, attempt.answers)
            }
        }
    }
```

`buildItems` (lines 39-64) is a pure function in the companion object so it can be unit-tested
without Android. It emits exactly one `ScoreHeader`, one `DomainTable`, one `SectionHeader` per
section that has questions, one `QuestionReview` per question, and one `Footer`.

**LiveRoomViewModel** owns the MQTT client and a `CoroutineScope` of its own (`LiveRoomViewModel.kt:27`). `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomViewModel.kt:27-50`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomViewModel.kt:36-50
    init {
        clientScope.launch {
            client.state.collect { state -> _status.postValue(state) }
        }
        clientScope.launch {
            client.messages.collect { message ->
                messageBuffer += message
                while (messageBuffer.size > MAX_MESSAGES) messageBuffer.removeAt(0)
                _items.postValue(messageBuffer.toList())
                if (message.type == LiveMessageType.COUNTDOWN && container.session.liveNotifications.first()) {
                    LiveRoomNotifier.post(container.appContext, message)
                }
            }
        }
    }
```

The MQTT callbacks arrive on Paho threads, so the ViewModel uses `postValue` (thread-safe) instead
of `setValue` (main thread only). `onCleared` (lines 64-68) disconnects and cancels the scope.

**SettingsViewModel** is a thin wrapper over `SessionStore`; every setter launches a coroutine
(`SettingsViewModel.kt:15-18`). **HistoryViewModel** exposes `attempts` as `asLiveData()` and a
`delete(id)` action (`HistoryViewModel.kt:16-19`). **ErrorLogViewModel** is one line:
`observeWrongAnswers().asLiveData()` (`ErrorLogViewModel.kt:14-15`).

## Data binding

Data binding is enabled in `app/build.gradle.kts:52-56` together with view binding and BuildConfig.
When a layout's root is `<layout>`, the compiler generates a binding class with a field for every
`<data>` variable and evaluates `@{}` expressions. Eighteen layouts use `<layout>`:

`activity_login.xml`, `fragment_home.xml`, `fragment_practice_setup.xml`, `fragment_result.xml`,
`fragment_test.xml`, `item_choice.xml`, `item_concept.xml`, `item_domain_row.xml`,
`item_error_row.xml`, `item_history_row.xml`, `item_navigator_cell.xml`, `item_question_bank.xml`,
`item_result_domain_table.xml`, `item_result_footer.xml`, `item_result_score_header.xml`,
`item_review_row.xml`, `item_section_header.xml`, `item_stat_tile.xml`.

The `<data>` block declares the variable name and type. `app/src/main/res/layout/fragment_test.xml:5-9`:

```xml
<!-- Source: app/src/main/res/layout/fragment_test.xml:5-9 -->
    <data>
        <variable
            name="viewModel"
            type="com.ronansat.mobile.ui.test.TestViewModel" />
    </data>
```

The fragment then assigns it and sets the lifecycle owner. `app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:70-74`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:70-74
        val b = FragmentTestBinding.inflate(inflater, container, false)
        binding = b
        b.lifecycleOwner = viewLifecycleOwner
        b.viewModel = viewModel
        return b.root
```

`lifecycleOwner` matters: without it, a `@{}` expression that reads `LiveData` would update the
layout but never be told when to stop, and `executePendingBindings()` would not know the lifecycle.
The same three lines appear in `HomeFragment.kt:39-43`, `PracticeSetupFragment.kt:45-49`,
`ResultFragment.kt:49-53` and `LoginActivity.kt:35-38`.

### Binding expressions

One-way expressions use `@{...}`. The greeting on Home is a direct LiveData read.
`app/src/main/res/layout/fragment_home.xml:22-27`:

```xml
<!-- Source: app/src/main/res/layout/fragment_home.xml:22-27 -->
            <TextView
                android:id="@+id/homeGreeting"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@{viewModel.greeting}"
                android:textAppearance="@style/TextAppearance.RonanSat.Headline" />
```

### Two-way binding `@={}`

Two-way binding is used in exactly two places.

1. The login form. `app/src/main/res/layout/activity_login.xml:66-73` binds the name field to
   `viewModel.name`:

```xml
<!-- Source: app/src/main/res/layout/activity_login.xml:66-73 -->
                    <com.google.android.material.textfield.TextInputEditText
                        android:id="@+id/inputName"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:imeOptions="actionNext"
                        android:inputType="textPersonName"
                        android:text="@={viewModel.name}" />
```

The email field uses the same pattern at `activity_login.xml:83-90` with `@={viewModel.email}`.
How it updates the ViewModel: when the student types, data binding generates a inverse listener
that writes the new text into `viewModel.name` (the `MutableLiveData`). The ViewModel does not need
a `TextWatcher`. The layout observes the field too, so a value set in code would also appear in the
box.

2. The student-response input on the test screen. `app/src/main/res/layout/fragment_test.xml:124-130`:

```xml
<!-- Source: app/src/main/res/layout/fragment_test.xml:124-130 -->
                    <com.google.android.material.textfield.TextInputEditText
                        android:id="@+id/responseInput"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:inputType="numberSigned|numberDecimal"
                        android:text="@={viewModel.studentResponse}" />
```

`studentResponse` is a `MutableLiveData<String>` (`TestViewModel.kt:62`). Typing writes into it;
`setStudentResponse` (lines 109-118) copies it into the `answers` map for student-response
questions. When the student moves to another question, `syncStudentResponse()` (lines 158-161)
writes the saved answer back into `studentResponse`, and the two-way binding pushes it into the
EditText. That is why the same field can both receive typing and be refreshed programmatically.

### Binding adapters

`@BindingAdapter` lets a layout call a static function through an `app:` attribute. All adapters
live in `ui/common/BindingAdapters.kt`. There are six:

| Attribute | Function | Where it is used |
|---|---|---|
| `visibleIf` | `setVisibleIf` (`BindingAdapters.kt:20-24`) | not referenced by any layout |
| `sectionTag` | `setSectionTag` (`BindingAdapters.kt:26-38`) | not referenced by any layout |
| `scoreText` | `setScoreText` (`BindingAdapters.kt:40-44`) | `item_history_row.xml:22` |
| `answerState` | `setAnswerState` (`BindingAdapters.kt:46-69`) | not referenced by any layout |
| `imageUrl` | `setImageUrl` (`BindingAdapters.kt:76-92`) | `item_question_bank.xml:68` |
| `formattedTimer` | `setFormattedTimer` (`BindingAdapters.kt:94-98`) | not referenced by any layout |

The two that layouts really use:

```xml
<!-- Source: app/src/main/res/layout/item_history_row.xml:17-23 -->
        <TextView
            android:id="@+id/historyScore"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            app:scoreText="@{item.total}"
            android:textAppearance="@style/TextAppearance.RonanSat.Title" />
```

```xml
<!-- Source: app/src/main/res/layout/item_question_bank.xml:60-68 -->
            <ImageView
                android:id="@+id/qbImage"
                android:layout_width="match_parent"
                android:layout_height="@dimen/about_photo_height"
                android:layout_marginTop="@dimen/space_2"
                android:contentDescription="@string/test_image_description"
                android:scaleType="centerCrop"
                android:visibility="gone"
                app:imageUrl="@{item.imageUrl}" />
```

`setImageUrl` is also called directly from Kotlin in `TestFragment.kt:151`,
`ErrorLogFragment.kt:118` and `FullscreenImageDialog.kt:33` when the URL is only known at runtime.
`setScoreText` is a one-liner that
writes `score.toString()`; it exists so the layout does not need a `String.valueOf` expression.

`visibleIf`, `sectionTag`, `answerState` and `formattedTimer` are defined but no layout references
them. They are not dead code in the compiler's eyes, but be accurate: only `scoreText` and
`imageUrl` are exercised through XML. `formattedTimer` in particular duplicates
`Long.formatAsTimer()` from `util/Extensions.kt:26-36`, which the timer actually calls in
`TestFragment.kt:59`.

## ViewBinding versus DataBinding

Both are enabled, and the compiler generates a `*Binding` class for every layout.

- **DataBinding** layouts have a `<layout>` root and a `<data>` block. The binding class exposes
  `viewModel`, `item`, `lifecycleOwner`, and evaluates `@{}`. Used by the login form, the home
  greeting, the test screen, the result screen, the practice setup screen and the list items listed
  above.
- **ViewBinding** is used where there is no `<layout>` wrapper and no expression: `activity_main.xml`
  (drawer, toolbar, bottom nav), `activity_about.xml`, `activity_splash.xml`,
  `dialog_fullscreen_image.xml`, `fragment_history.xml`, `fragment_error_log.xml`,
  `fragment_question_bank.xml`, `fragment_live_room.xml`, `fragment_native_lab.xml`,
  `fragment_settings.xml`, `item_live_announcement.xml`, `item_live_countdown.xml`,
  `item_live_chat.xml`, `nav_header_main.xml`.

In practice many screens mix both: `HistoryFragment` inflates `FragmentHistoryBinding`
(ViewBinding-style, no `<layout>`) and inside `onBindViewHolder` inflates
`ItemHistoryRowBinding` (a DataBinding layout) and sets `binding.item`. `QuestionBankFragment` does
the same with `ItemQuestionBankBinding`. `MainActivity` uses `ActivityMainBinding` purely as
ViewBinding: `binding.toolbar`, `binding.bottomNav`, `binding.drawerLayout` are plain view
references, no `@{}`.

## Walkthrough: the Test screen from XML to ViewModel

1. **Navigation.** `PracticeSetupFragment` builds the bundle and calls
   `findNavController().navigate(R.id.testFragment, bundle)` (`PracticeSetupFragment.kt:108-123`).
   Safe Args generates `TestFragmentArgs` from the `<argument>` declarations in
   `nav_graph.xml:45-65`.
2. **ViewModel creation.** `TestFragment.kt:34-46` uses an inline factory. It copies the arguments
   into a map, wraps them in a `SavedStateHandle`, and constructs
   `TestViewModel(savedStateHandle, container.questions, container.attemptRepository)`
   (`TestFragment.kt:41-43`).
3. **ViewModel init.** The class reads the arguments (`TestViewModel.kt:19-29`), filters the bank
   with `PracticeFilter.filter` and falls back to `allQuestions.take(count)` when nothing matches
   (`TestViewModel.kt:31-42`). It restores the index, answers and flags from the handle
   (`TestViewModel.kt:44-51`).
4. **Inflation.** `onCreateView` inflates `FragmentTestBinding`, sets `lifecycleOwner` and
   `viewModel` and returns the root (`TestFragment.kt:65-75`).
5. **Static XML.** The layout shows the counter, timer, flag and grid buttons, the passage card,
   the prompt, the question image, a `RadioGroup` for choices and a `TextInputLayout` for numeric
   answers (`fragment_test.xml:11-157`). The two-way `@={viewModel.studentResponse}` is on the
   `TextInputEditText` at line 129 (`fragment_test.xml:124-130`).
6. **Dynamic render.** `onViewCreated` calls `render()` (`TestFragment.kt:132,138-202`). `render`
   reads `viewModel.currentQuestion`, sets the counter with `R.string.test_question_of`, hides or
   shows the passage card and image, and for multiple-choice questions inflates `item_choice` once
   per option (`TestFragment.kt:162-192`). Each choice card has a badge, text and `RadioButton`;
   the listener calls `viewModel.selectChoice(choice.label)` (`TestFragment.kt:177`) and unchecks
   the siblings (`TestFragment.kt:178-188`).
7. **Timer.** If `timed` is true, `TestFragment.kt:83-94` creates a `TestTimer` with
   `PracticeFilter.timeLimitSeconds(questions)`, passes `initialSeconds` from
   `viewModel.remainingSeconds`, forwards every tick to `viewModel.onTimerTick`, and calls
   `viewModel.finish()` through `finishOnce` when the time runs out. `TestFragment.kt:96-101` also
   observes `viewModel.remainingSeconds` and calls `finishOnce()` when it reaches zero.
   `TestTimer.kt:14-19` takes the full time limit as `totalSeconds` and the resumed seconds as
   `initialSeconds` (`TestTimer.kt:18`), and `TestTimer.onStart` (`TestTimer.kt:35-41`) no longer
   resets the countdown. `renderTimer` shows the countdown with `remaining.toLong().formatAsTimer()`
   (`TestFragment.kt:59`).
8. **User actions.** Back/Next call `viewModel.previous()` / `viewModel.next()` then `render()`;
   the flag button calls `viewModel.toggleFlag()`; the grid button opens the question navigator
   (`TestFragment.kt:204-225`); the sheet's `GridLayoutManager` (`TestFragment.kt:218`) adapter
   calls `viewModel.setCurrentIndex(index)` (`TestFragment.kt:219-221`).
9. **Observing.** `viewModel.navigateToResult` is observed at `TestFragment.kt:119-124`; the first
   `Event` content cancels the timer and navigates with `TestFragmentDirections.actionTestResult(id)`.
10. **Finish.** `finish()` (`TestViewModel.kt:134-146`) persists the current response, launches a
    coroutine, calls `attemptRepository.saveAttempt`, and posts `Event(id)`. The result screen then
    loads that attempt.

## How to demo this

- Open the app and sign in. On Home, point at `fragment_home.xml:26` and show that the greeting
  changes with the time of day; open `HomeViewModel.kt:29-43` to show the `MediatorLiveData` and
  `addSource`.
- Go to Practice setup, change the section/difficulty, and show the "N questions match" label. Open
  `PracticeSetupFragment.kt:143-162` and `PracticeFilter.kt:38-43`.
- Start a test. Type a numeric answer and open `fragment_test.xml:129` to show `@={}`; then open
  `TestViewModel.kt:109-118` to show where the value goes. Tap the grid button and show the
  `GridLayoutManager` at `TestFragment.kt:218`.
- Rotate the device mid-test (or use the emulator's "Destroy activity" / process-death simulation)
  and show that the same question and answers come back, including the seconds left. Open
  `TestViewModel.kt:44-65` and the tests `savedStateHandleRestoresIndexAnswersAndFlags`,
  `remainingSecondsAreRestoredFromSavedStateHandle` and
  `onTimerTickUpdatesRemainingSecondsInSavedStateHandle` in
  `app/src/test/java/com/ronansat/mobile/ui/test/TestViewModelTest.kt:136-188`.
- Finish the test and show the `Event<Long>` navigation: `TestFragment.kt:119-124`. Open Logcat and
  filter the `TestTimer.onStart`/`TestTimer.onStop` messages (AppLogger tag `RonanSAT`) while
  backgrounding the app.
- Show `RonanSatViewModelFactory.kt` and explain why `TestFragment` needs its own inline factory.

## Questions the lecturer may ask

1. **Why MVVM and not a single Activity with everything?**
   The ViewModels survive configuration changes and can be unit-tested without a device.
   `TestViewModelTest` constructs `TestViewModel` with a `SavedStateHandle` and a fake repository
   and asserts answers, flags and saved state, which would be impossible if the logic lived in the
   Fragment.

2. **What is the difference between `LiveData` and `MutableLiveData` here?**
   `MutableLiveData` is the private writable field; the public `LiveData` alias prevents the View
   from writing. `TestViewModel.kt:44-65` is the pattern, and `studentResponse` (`TestViewModel.kt:62`)
   is the single exception because the layout binds to it two-way.

3. **Why does `HomeViewModel` use `MediatorLiveData` for the greeting?**
   The greeting depends on two inputs: the display name from DataStore and the current hour. A
   mediator observes the name source and recomputes the string, so the Fragment only observes one
   `LiveData`.

4. **Why is `Event` needed for navigation?**
   LiveData redelivers its last value after a configuration change. Without `Event`, navigating to
   the result screen would fire again and push a second copy. `getContentIfNotHandled()` flips a
   flag so only the first observer acts.

5. **Where is `switchMap`?**
   Not implemented in this app. The question-bank search filters an already-loaded list in memory,
   so there is no "new LiveData per query" to switch to.

6. **How does two-way binding actually update the ViewModel?**
   The generated binding class registers a text-change listener that writes the new value into the
   `MutableLiveData` (`viewModel.name`, `viewModel.studentResponse`). The ViewModel never sees the
   `EditText`; it only sees the LiveData change.

7. **What is the role of `lifecycleOwner` on a binding?**
   It tells the generated binding which lifecycle to observe so LiveData updates stop when the
   view is destroyed. It is set in `TestFragment.kt:72` and the other data-bound screens.

8. **Which BindingAdapters are actually used?**
   Only `scoreText` (`item_history_row.xml:22`) and `imageUrl` (`item_question_bank.xml:68`) are
   referenced from XML. `visibleIf`, `sectionTag`, `answerState` and `formattedTimer` exist in
   `BindingAdapters.kt` but no layout uses them; `setImageUrl` is additionally called directly from
   Kotlin.

9. **Why does `LoginActivity` not use `LoginViewModel.submit()`?**
   The Activity validates the fields with `LoginValidator` and writes the session itself
   (`LoginActivity.kt:82-107`). The ViewModel's `name`/`email` fields are still bound to the layout,
   so the two-way binding is real, but the submit path bypasses the ViewModel.

10. **How does `SavedStateHandle` differ from `onSaveInstanceState`?**
    `SavedStateHandle` is available immediately in the ViewModel constructor and survives process
    death as well as configuration changes. `TestViewModel` reads it at construction
    (`TestViewModel.kt:19-29`).
    `saveState` writes the state on every change (`TestViewModel.kt:163-168`).
    `onTimerTick` writes the remaining countdown on every timer tick
    (`TestViewModel.kt:121-123`).

## Key takeaways

- One ViewModel per screen, all created through `RonanSatViewModelFactory` or a small inline
  factory when extra constructor arguments are needed.
- Private `MutableLiveData`, public `LiveData`; `asLiveData()` bridges `Flow`, `map` derives
  values, `MediatorLiveData` combines sources.
- `Event` makes one-shot navigation and messages safe against LiveData redelivery.
- `SavedStateHandle` keeps test progress across process death and is written on every answer and
  on every timer tick.
- DataBinding is used where it earns its keep: two-way text binding and a handful of
  `@BindingAdapter`s; the rest of the screens use ViewBinding.
- `lifecycleOwner` must be set on every data-bound binding or LiveData updates are not lifecycle
  aware.
