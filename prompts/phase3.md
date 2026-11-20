# Phase 3: MVVM, data binding, LiveData, Room, DataStore, coroutines, advanced RecyclerView (Ch8-10)

Read `AGENTS.md`, `PLAN.md`, `DESIGN.md` first. Phases 1-2 exist and build: all activities,
fragments, navigation, in-memory `AttemptStore`, `SessionStore` (SharedPreferences). Run `git status`
and read the existing `ui/` code before changing anything. Replace in-memory data with real
persistence and move logic out of fragments into ViewModels. Keep the visual design identical or
better. Write files one at a time.

## Persistence (Ch9)

- `data/local/db/`: `@Entity QuestionEntity` (all fields; choices stored via `TypeConverters` as JSON
  string with org.json; enums via converters), `@Entity AttemptEntity` (id autoGenerate, startedAt,
  finishedAt, sectionName nullable, rwScaled, mathScaled, total, correctCount, totalCount, durationMs),
  `@Entity AnswerRecordEntity` (id, attemptId FK with `onDelete = CASCADE` + index, questionId,
  answer nullable, correct Boolean, flagged Boolean). `data class AttemptWithAnswers` with `@Relation`.
- DAOs with `suspend` writes and `Flow` reads: `QuestionDao` (insertAll REPLACE, count, observeAll,
  getByIds, filter query by section/domain list/difficulty, observeById), `AttemptDao` (insert returns id,
  observeAll ordered by finishedAt desc, observeWithAnswers(id), delete, deleteAll, best total, count),
  `AnswerRecordDao` (insertAll, observeWrongAnswers joined with questions â†’ `WrongAnswerRow`).
- `RonanSatDatabase : RoomDatabase` version 1, `exportSchema = true` with
  `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`, singleton via `Room.databaseBuilder`.
- `data/local/prefs/UserPreferences` using **DataStore Preferences**: displayName, email, rememberMe,
  darkMode, dailyGoal, showTimer as `Flow`s + suspend setters. `SessionStore` becomes an interface
  implemented by the DataStore version (Splash reads it with `lifecycleScope` + `first()`).
- `data/repository/QuestionRepository` (seeds Room from `QuestionParser.loadFromAssets` on first run in
  `withContext(Dispatchers.IO)`, exposes `Flow<List<Question>>`, `suspend fun pickForPractice(filter)`),
  `AttemptRepository` (`suspend fun saveAttempt(questions, answers, flags, startedAt, finishedAt): Long`
  computing the score with `ScoreCalculator`; uses `db.withTransaction`), `StatsRepository` (combines flows
  with `combine`, uses `async`/`await` to compute two aggregates in parallel for the Home screen).
- `AppContainer` in `RonanSatApp` wires DB, DataStore, repositories (manual DI). Inject an
  `CoroutineDispatcher` for IO so tests can pass `StandardTestDispatcher`.
- Delete the in-memory `AttemptStore` and update all callers.

## UI architecture (Ch8)

- A ViewModel per screen: `HomeViewModel`, `PracticeSetupViewModel`, `TestViewModel`, `ResultViewModel`,
  `HistoryViewModel`, `ErrorLogViewModel`, `QuestionBankViewModel`, `SettingsViewModel`, `LoginViewModel`.
  Each exposes `LiveData` (use `asLiveData()` from flows, `MutableLiveData` for UI events, `MediatorLiveData`
  or `map`/`switchMap` at least once each). One shared `ViewModelFactory` (or `viewModelFactory { initializer {} }`)
  reading from `AppContainer`. `TestViewModel` uses `SavedStateHandle` for index/answers/flags so state
  survives process death, and Safe Args via `SavedStateHandle`.
- One-off events (navigate to result, show snackbar) through a small `Event<T>` wrapper LiveData.
- **Data binding**: convert `fragment_home.xml`, `fragment_test.xml`, `fragment_result.xml`,
  `fragment_practice_setup.xml`, `activity_login.xml` and all RecyclerView item layouts to `<layout>` with
  `<data>` variables (`viewModel`, `item`). Use `binding.lifecycleOwner = viewLifecycleOwner`. Use
  **two-way binding** `@={viewModel.studentResponse}` for the student-response EditText and
  `@={viewModel.name}`/`email` on Login. `ui/common/BindingAdapters.kt` with at least:
  `app:visibleIf`, `app:sectionTag` (sets tag background/text from Section), `app:scoreText`,
  `app:answerState` (choice row state), `app:imageUrl` (placeholder for now; Coil in phase 4),
  `app:formattedTimer`.

## Advanced RecyclerView (Ch10)

- All lists use `ListAdapter` + `DiffUtil.ItemCallback` and data-bound ViewHolders.
- **ResultFragment** answered-question list: one `ResultAdapter` with **multiple view types**:
  `ScoreHeader` (ring + section tiles), `DomainRow`, `SectionHeader` ("Reading and Writing", "Math"),
  `QuestionReview` (status icon, prompt, your answer vs correct, expandable explanation on click).
  Model this as `sealed interface ResultListItem` with stable ids.
- **ErrorLogFragment**: grouped by domain with sticky-looking section headers (multi-type adapter),
  filter chips (All/RW/Math), click opens a `BottomSheetDialogFragment` with full question +
  explanation; "Practice these" button starts a test from the wrong question ids.
- **HistoryFragment**: attempts list from Room, `ItemTouchHelper` swipe-to-delete with Snackbar undo
  (re-insert), click â†’ ResultFragment via Safe Args. Pull to refresh (`SwipeRefreshLayout`) re-reads.
- **QuestionBankFragment**: toggle in toolbar menu between `LinearLayoutManager` and
  `GridLayoutManager(2)` (grid of compact cards); in grid mode use a `SpanSizeLookup` so section header
  items span both columns. Search via `SearchView` in the menu filtering by prompt text (debounced with
  a coroutine `delay(300)` in the ViewModel).
- Test navigator grid: `GridLayoutManager(5)` with data-bound cells.
- Item decorations: a 1dp `border` divider `ItemDecoration` class in `ui/common`.

## Tests

- `QuestionDaoTest`, `AttemptDaoTest` (Robolectric + `Room.inMemoryDatabaseBuilder` +
  `allowMainThreadQueries`, `runTest`, Flow `first()`): insert/query/filter, relation load, cascade delete,
  best score, wrong-answer join.
- `AttemptRepositoryTest`: saving an attempt computes and stores the right score.
- `TestViewModelTest` with `InstantTaskExecutorRule`, `Dispatchers.setMain(StandardTestDispatcher())`,
  fake repositories: answering, navigating, flagging, finishing emits navigate event with id,
  SavedStateHandle restore.
- `ResultListItemTest` / adapter mapping test: building the multi-type list from a report produces
  headers in the right order.
- Keep every earlier test passing.

Done when `powershell -File tools\build.ps1` (bash timeout 1500000) prints BUILD
SUCCESSFUL. Then `## Phase report` with a "Syllabus item | file" table.


## Design fixes from screenshot review (also do these)

1. In every layout replace `<Button` with `<com.google.android.material.button.MaterialButton` so the shared button styles always apply (fragment screenshots currently show Home/Result/Test buttons with no fill or border).
2. `Widget.RonanSat.StatTile` must be a muted panel (surface_inset background, radius, space_4 padding); apply it on Home and Result tiles.
3. Headline/Display text must render in Bricolage Grotesque (check `type.xml` font family usage; set `android:fontFamily` on the text appearances and on the views if needed). Login title uses Headline.
4. Result: table header row uses a surface_inset band with ink_muted caption labels and 1dp border rows; ScoreRingView caption uses DM Sans via `ResourcesCompat.getFont`.
5. Passage card in Test must be visibly a muted panel (surface_inset + radius) with the serif Reading style.
6. Keep the screenshot tests and update them for the new ViewModels; re-run and look at the PNGs before finishing.
