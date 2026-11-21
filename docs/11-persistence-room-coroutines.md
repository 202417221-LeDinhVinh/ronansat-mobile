# Persistence: Room, DataStore and coroutines

This chapter covers how RonanSAT Mobile stores data and how it keeps the main thread responsive.
Two storage technologies are used: **Room** for structured data (questions, attempts, answer
records) and **DataStore Preferences** for small key/value state (profile and settings). All
database and DataStore work happens inside coroutines. The syllabus chapter 9 asks for entities,
DAOs with `Flow`/`suspend`, type converters, relations, transactions, schema export, DataStore,
repositories and coroutines; all of them are implemented and used by the running app.

## Storage options on Android, and the choice made here

| Option | What it is | Used? |
|---|---|---|
| `SharedPreferences` | Synchronous key/value XML file | No, replaced by DataStore |
| DataStore Preferences | Asynchronous, Flow-based key/value store | Yes, `ronansat_session` |
| Room | SQLite object-mapping layer with compile-time query checks | Yes, `ronansat.db` |
| Raw files / assets | Bundled JSON read at seed time | Yes, `assets/questions_rw.json` and `assets/questions_math.json` |
| External storage | Shared user-visible files | No |

Room is the source of truth for everything structured. DataStore holds only small preferences and
the local profile. Assets are the seed source for Room, not a runtime store. The remote question
feed is a cache-refresh mechanism, never the only copy (see Ch11).

## Room entities

Three entities are declared in `app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt:14-18`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt:14-18
@Database(
    entities = [QuestionEntity::class, AttemptEntity::class, AnswerRecordEntity::class],
    version = 1,
    exportSchema = true,
)
```

### `QuestionEntity` (table `questions`)

`app/src/main/java/com/ronansat/mobile/data/local/db/QuestionEntity.kt:17-32`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/QuestionEntity.kt:17-31
@Entity(tableName = "questions")
@TypeConverters(Converters::class)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val section: Section,
    val domain: Domain,
    val skill: String,
    val difficulty: Difficulty,
    val type: QuestionType,
    val prompt: String,
    val correctAnswer: String,
    val explanation: String,
    val passage: String? = null,
    val choices: List<AnswerChoice>? = null,
    val imageUrl: String? = null,
```

- Primary key: `id` (a `String`, not auto-generated).
- `section`, `domain`, `difficulty`, `type` are enums stored through `Converters`.
- `choices` is a `List<AnswerChoice>` stored as a JSON string through `Converters`.
- `passage`, `choices` and `imageUrl` are nullable; the rest are `NOT NULL` (confirmed by the
  generated schema at `app/schemas/com.ronansat.mobile.data.local.db.RonanSatDatabase/1.json:9`).
- No indices and no foreign keys: questions are a flat, read-only bank addressed by `id`.

### `AttemptEntity` (table `attempts`)

`app/src/main/java/com/ronansat/mobile/data/local/db/AttemptEntity.kt:13-27`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/AttemptEntity.kt:13-27
@Entity(tableName = "attempts")
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val sectionName: String? = null,
    val rwScaled: Int = 0,
    val mathScaled: Int = 0,
    val total: Int = 0,
    val correctCount: Int = 0,
    val totalCount: Int = 0,
    val durationMs: Long = 0,
) {
    val section: Section? get() = sectionName?.let { Section.valueOf(it) }
}
```

- Primary key: `id`, `autoGenerate = true`, so Room fills it in on insert.
- `sectionName` is stored as a nullable `String` (the section name or `null` for a mixed test),
  and the computed `section` property converts it back to the enum.
- The score columns (`rwScaled`, `mathScaled`, `total`, `correctCount`, `totalCount`) are denormalised
  so the History list can show a score without joining the answer rows every time.

### `AnswerRecordEntity` (table `answer_records`)

`app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordEntity.kt:12-31`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordEntity.kt:12-31
@Entity(
    tableName = "answer_records",
    foreignKeys = [
        ForeignKey(
            entity = AttemptEntity::class,
            parentColumns = ["id"],
            childColumns = ["attemptId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("attemptId")],
)
data class AnswerRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val attemptId: Long,
    val questionId: String,
    val answer: String? = null,
    val correct: Boolean = false,
    val flagged: Boolean = false,
)
```

- One row per answered question, linked to its attempt by `attemptId`.
- **Foreign key** `attemptId → attempts.id` with `onDelete = CASCADE`: deleting an attempt deletes
  its answer records automatically. The generated schema shows the same at
  `app/schemas/com.ronansat.mobile.data.local.db.RonanSatDatabase/1.json:169` and the cascade test
  is `AttemptDaoTest.kt:92-101`.
- **Index** on `attemptId` (`index_answer_records_attemptId`, schema lines 214-223) because every
  relation lookup and every wrong-answer join filters by it.
- `correct` and `flagged` are `Boolean` columns; Room stores them as `INTEGER` 0/1.

## Schema export

`exportSchema = true` plus the KSP argument in `app/build.gradle.kts:62-64` writes the schema to
`app/schemas/com.ronansat.mobile.data.local.db.RonanSatDatabase/1.json`. That JSON is the exact DDL
Room generates, including the `room_master_table` identity hash (schema lines 241-244). It is
committed so a future migration can be written against a known version 1.

## Type converters

Room only knows primitives, `String` and `ByteArray`, so enums and the choice list are converted in
`app/src/main/java/com/ronansat/mobile/data/local/db/Converters.kt`. Each enum has a pair of
functions; `Section` is the example at `Converters.kt:17-21`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/Converters.kt:17-21
    @TypeConverter
    fun sectionToString(value: Section?): String? = value?.name

    @TypeConverter
    fun stringToSection(value: String?): Section? = value?.let { Section.valueOf(it) }
```

`Domain` (lines 23-27), `Difficulty` (lines 29-33) and `QuestionType` (lines 35-39) follow the same
pattern. The choice list is serialised to a JSON array of `{"label": ..., "text": ...}` objects at
`Converters.kt:41-52` and parsed back at `Converters.kt:54-67`. The converters are registered on
the database class (`RonanSatDatabase.kt:14-19`) and on `QuestionEntity` (line 15), so Room applies
them to every query touching those columns.

## DAOs

A DAO is an interface annotated with `@Dao`; Room generates the implementation at compile time and
verifies every SQL string. Three DAOs exist.

### `QuestionDao`

`app/src/main/java/com/ronansat/mobile/data/local/db/QuestionDao.kt:14-46`:

| Function | Returns | Suspends? | SQL / purpose |
|---|---|---|---|
| `insertAll(questions)` | `Unit` | yes | `INSERT ... ON CONFLICT REPLACE`; upserts the bank |
| `count()` | `Int` | yes | `SELECT COUNT(*) FROM questions`; used by `ensureSeeded` |
| `observeAll()` | `Flow<List<QuestionEntity>>` | no | `SELECT * FROM questions`; emits on every change |
| `getByIds(ids)` | `List<QuestionEntity>` | yes | `SELECT * FROM questions WHERE id IN (:ids)` |
| `filter(...)` | `List<QuestionEntity>` | yes | section/difficulty/domain predicate |
| `observeById(id)` | `Flow<QuestionEntity?>` | no | `SELECT * FROM questions WHERE id = :id` |

The interesting query is `filter`, `QuestionDao.kt:29-42`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/QuestionDao.kt:29-42
    @Query(
        """
        SELECT * FROM questions
        WHERE (:section IS NULL OR section = :section)
        AND (:difficulty IS NULL OR difficulty = :difficulty)
        AND (CASE WHEN :domainsEmpty = 1 THEN 1 ELSE domain IN (:domains) END)
        """
    )
    suspend fun filter(
        section: String?,
        domains: List<String>,
        domainsEmpty: Int,
        difficulty: String?,
    ): List<QuestionEntity>
```

`:section IS NULL OR section = :section` is the standard "optional filter" trick: passing `null`
disables that clause. `domainsEmpty` is an `Int` flag because Room cannot easily test "list is
empty" inside SQL; when no domain is selected the predicate is `1` (always true), otherwise it
becomes `domain IN (:domains)`. The repository builds those arguments in
`QuestionRepository.kt:96-103`.

### `AttemptDao`

`app/src/main/java/com/ronansat/mobile/data/local/db/AttemptDao.kt:14-42`:

| Function | Returns | Suspends? | Purpose |
|---|---|---|---|
| `insert(attempt)` | `Long` | yes | returns the generated attempt id |
| `observeAll()` | `Flow<List<AttemptEntity>>` | no | History list, newest first (`ORDER BY finishedAt DESC`) |
| `observeWithAnswers(id)` | `Flow<AttemptWithAnswers?>` | no | `@Transaction` relation query, emits on change |
| `getWithAnswers(id)` | `AttemptWithAnswers?` | yes | `@Transaction` relation query, one shot |
| `delete(attempt)` | `Unit` | yes | `@Delete`; cascades to answer records |
| `deleteAll()` | `Unit` | yes | `DELETE FROM attempts` |
| `bestTotal()` | `Int?` | yes | `SELECT MAX(total) FROM attempts` |
| `count()` | `Int` | yes | `SELECT COUNT(*) FROM attempts` |

### `AnswerRecordDao`

`app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordDao.kt:13-42`:

| Function | Returns | Suspends? | Purpose |
|---|---|---|---|
| `insertAll(records)` | `Unit` | yes | bulk insert inside the save transaction |
| `observeWrongAnswers()` | `Flow<List<WrongAnswerRow>>` | no | join `answer_records` to `questions` where `correct = 0` |

The wrong-answer query is a hand-written join that returns a projection (`WrongAnswerRow`), not an
entity. `AnswerRecordDao.kt:18-41`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordDao.kt:18-41
    @Query(
        """
        SELECT ar.attemptId AS attemptId,
               ar.questionId AS questionId,
               ar.answer AS answer,
               ar.correct AS correct,
               ar.flagged AS flagged,
               q.section AS section,
               q.domain AS domain,
               q.skill AS skill,
               q.difficulty AS difficulty,
               q.type AS type,
               q.prompt AS prompt,
               q.correctAnswer AS correctAnswer,
               q.explanation AS explanation,
               q.passage AS passage,
               q.choices AS choices,
               q.imageUrl AS imageUrl
        FROM answer_records ar
        INNER JOIN questions q ON q.id = ar.questionId
        WHERE ar.correct = 0
        """
    )
    fun observeWrongAnswers(): Flow<List<WrongAnswerRow>>
```

`WrongAnswerRow` (`WrongAnswerRow.kt:9-26`) maps each column with `@ColumnInfo` and its
`toQuestion()` (lines 27-47) rebuilds a domain `Question`, parsing the JSON `choices` with
`org.json.JSONArray` by hand. The error log uses this Flow directly
(`ErrorLogViewModel.kt:14-15`).

## The database class

`RonanSatDatabase.kt:20-49` is an abstract `RoomDatabase` with three abstract DAO accessors and a
thread-safe singleton:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt:26-35
    companion object {
        @Volatile
        private var instance: RonanSatDatabase? = null

        fun getInstance(context: Context, allowMainThreadQueries: Boolean = false): RonanSatDatabase {
            if (allowMainThreadQueries) return build(context, true)
            return instance ?: synchronized(this) {
                instance ?: build(context, false).also { instance = it }
            }
        }
```

`@Volatile` plus `synchronized` is the classic double-checked locking idiom: the first call builds
`ronansat.db`, later calls return the same instance. When `allowMainThreadQueries` is true (the
Robolectric path chosen in `RonanSatApp.kt:39-41`), a fresh database is built on a single-thread
executor so tests are deterministic. Production never calls `allowMainThreadQueries`; Room would
otherwise crash on a main-thread query.

## Relations: `AttemptWithAnswers`

Room can load a parent with its children using `@Embedded` + `@Relation`, without a foreign key.
`app/src/main/java/com/ronansat/mobile/data/local/db/AttemptWithAnswers.kt:10-14`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/db/AttemptWithAnswers.kt:10-14
data class AttemptWithAnswers(
    @Embedded val attempt: AttemptEntity,
    @Relation(parentColumn = "id", entityColumn = "attemptId")
    val answers: List<AnswerRecordEntity>,
)
```

`parentColumn = "id"` is the primary key of `attempts`; `entityColumn = "attemptId"` is the foreign
key in `answer_records`. The DAO methods that return this type are annotated `@Transaction`
(`AttemptDao.kt:23-29`) so Room reads the parent and the children in one consistent snapshot.
`AttemptRepository.getById` converts it to the domain `Attempt` (`AttemptRepository.kt:93-100`).

## Transactions

A transaction guarantees "all or nothing". Two places use it:

1. **Saving an attempt.** `AttemptRepository.saveAttempt` writes the attempt row and all answer
   rows in one `database.withTransaction { ... }` block
   (`app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt:36-60`). The
   `attemptId` returned by `attemptDao.insert` is used for every `AnswerRecordEntity`. If the
   process dies halfway, the whole block rolls back and there is no orphan attempt without answers.
2. **Restoring a deleted attempt (undo).** `AttemptRepository.restore` re-inserts the attempt with
   `id = 0` and re-inserts its records with new ids in a transaction
   (`AttemptRepository.kt:82-87`). This is the undo path behind the History swipe Snackbar.

The relation queries also use `@Transaction` at the DAO level so the parent and children are read
atomically.

## DataStore Preferences

`SessionStore` (`app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt:23-38`) is the
interface; `DataStoreSessionStore` (lines 44-99) is the DataStore implementation, and
`UserPreferences` (`UserPreferences.kt:12-15`) delegates to it. The store is created once with the
`preferencesDataStore` delegate at `SessionStore.kt:17`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt:17-17
private val Context.ronanSatDataStore: DataStore<Preferences> by preferencesDataStore(name = "ronansat_session")
```

### Keys

All keys are declared in the companion object, `SessionStore.kt:89-98`:

| Key | Type | Default |
|---|---|---|
| `display_name` | `String?` | none |
| `email` | `String?` | none |
| `remember_me` | `Boolean` | `false` |
| `dark_mode` | `Boolean` | `false` |
| `show_timer` | `Boolean` | `true` |
| `daily_goal_minutes` | `Int` | `30` |
| `live_notifications` | `Boolean` | `true` |

### Flows

Every property is a `Flow` derived from `store.data` with a `map` operator. `SessionStore.kt:51-57`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt:51-57
    override val displayName: Flow<String?> = store.data.map { it[KEY_NAME] }
    override val email: Flow<String?> = store.data.map { it[KEY_EMAIL] }
    override val rememberMe: Flow<Boolean> = store.data.map { it[KEY_REMEMBER] ?: false }
    override val darkMode: Flow<Boolean> = store.data.map { it[KEY_DARK_MODE] ?: false }
    override val showTimer: Flow<Boolean> = store.data.map { it[KEY_SHOW_TIMER] ?: true }
    override val dailyGoalMinutes: Flow<Int> = store.data.map { it[KEY_DAILY_GOAL] ?: DEFAULT_DAILY_GOAL_MINUTES }
    override val liveNotifications: Flow<Boolean> = store.data.map { it[KEY_LIVE_NOTIFICATIONS] ?: true }
```

Because they are `Flow`s, a collector (the Home greeting, the Settings switches, the splash routing)
receives every change without polling. The `?: default` handles the case where the key has never
been written.

### Setters

Each setter is a `suspend` function that switches to the injected `ioDispatcher` and calls
`store.edit`. `SessionStore.kt:59-67`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt:59-67
    override suspend fun save(displayName: String, email: String, rememberMe: Boolean) {
        withContext(ioDispatcher) {
            store.edit { prefs ->
                prefs[KEY_NAME] = displayName
                prefs[KEY_EMAIL] = email
                prefs[KEY_REMEMBER] = rememberMe
            }
        }
    }
```

`edit` is atomic: DataStore serialises the read-modify-write so two rapid settings changes cannot
lose one. `setDarkMode`, `setShowTimer`, `setDailyGoalMinutes`, `setLiveNotifications` (lines
69-83) are one-line variants, and `clear` (lines 85-87) calls `it.clear()` for logout.

### Why DataStore replaced SharedPreferences

`SharedPreferences` is synchronous on first load, returns no change stream, and its `apply()` is
asynchronous with no error signal. DataStore returns a `Flow`, writes on a coroutine dispatcher,
and reports corruption instead of silently losing data. The app never touches `SharedPreferences`;
the only key/value store is `ronansat_session`.

## Repositories

Repositories hide the DAOs and DataStore from ViewModels and own the `Dispatchers.IO` switch.

- `QuestionRepository` (`QuestionRepository.kt:31-111`) owns the question bank. `questions` is a
  `Flow` mapped from entities to domain objects (lines 38-40). `ensureSeeded` (lines 48-53) checks
  `count() == 0` and inserts the parsed assets. `pickForPractice` (lines 89-105) calls `ensureSeeded`,
  then `filter`, then `shuffled().take(count)`. `all` (lines 107-110) returns `questions.first()`.
  `refreshFromNetwork` (lines 60-79) is Ch11.
- `AttemptRepository` (`AttemptRepository.kt:19-101`) owns attempts: `saveAttempt`,
  `getWithAnswers`, `getById`, `delete`, `deleteAll`, `restore`, `observeAll`, `observeWithAnswers`.
  `delete(id)` first loads the entity (`AttemptRepository.kt:73-76`) because `@Delete` needs an
  entity, not an id.
- `StatsRepository` (`StatsRepository.kt:22-41`) combines the attempt and question Flows into
  `HomeStats(testsTaken, bestScore, questionCount)`.

## Asynchronous programming

### Threads versus coroutines

A thread is an OS scheduling unit; blocking one (for disk or network) wastes memory and requires
manual hand-off back to the main thread. A coroutine is a suspending computation: `suspend`
functions can pause without blocking a thread, and the dispatcher decides which thread resumes
them. The app uses coroutines for every database, DataStore and network call.

### `suspend`

A `suspend` function can only be called from a coroutine or another `suspend` function. Every DAO
write and every repository operation is `suspend` (`insertAll`, `saveAttempt`, `setDarkMode`, ...).
Room and DataStore generate the threading for `suspend` DAO calls, so the caller never sees a
callback.

### `Dispatchers.Main` / `Dispatchers.IO`

`Dispatchers.IO` is a thread pool sized for disk and network. Repositories default to it:
`QuestionRepository.kt:35`, `AttemptRepository.kt:21`, `StatsRepository.kt:24`,
`SessionStore.kt:46`. `Dispatchers.Main` is the Android main thread; `viewModelScope` and
`lifecycleScope` run there by default, which is why `LiveData.setValue` is safe inside them.
`LiveRoomViewModel` uses its own `SupervisorJob() + Dispatchers.IO` scope (`LiveRoomViewModel.kt:27`)
and `postValue` because Paho calls back on its own threads.

### `withContext`

`withContext(ioDispatcher)` temporarily switches a coroutine to the IO dispatcher and switches back
when the block ends. It is used for every DataStore write (`SessionStore.kt:60,70,74,78,82,86`)
and in every repository method that touches Room. `QuestionRepository.kt:48-53`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:48-53
    suspend fun ensureSeeded() = withContext(ioDispatcher) {
        if (questionDao.count() == 0) {
            val parsed = QuestionParser.loadFromAssets(appContext)
            questionDao.insertAll(parsed.map { QuestionEntity.fromDomain(it) })
        }
    }
```

### `viewModelScope` and `lifecycleScope`

`viewModelScope` is cancelled in `onCleared`, so a ViewModel launch cannot leak. It is used in
`HomeViewModel.kt:32`, `PracticeSetupViewModel.kt:29`, `TestViewModel.kt:136`,
`ResultViewModel.kt:28`, `HistoryViewModel.kt:19`, `QuestionBankViewModel.kt:33,56`,
`SettingsViewModel.kt:15-18`, `LoginViewModel.kt:22`. `lifecycleScope` is cancelled with the
lifecycle and is used in fragments for one-off reads and SwipeRefresh undo
(`HistoryFragment.kt:68,75`, `TestFragment.kt:252`, `SettingsFragment.kt`). `LiveRoomViewModel`
uses a manual scope because it outlives repeated `onStart`/`onStop` and is cancelled in `onCleared`.

### `async` / `await`

`async` starts a child coroutine and returns a `Deferred`; `await` suspends until it completes.
`StatsRepository.kt:26-40` combines two Room Flows and computes three numbers in parallel:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/repository/StatsRepository.kt:26-40
    val stats: Flow<HomeStats> = combine(
        database.attemptDao().observeAll(),
        database.questionDao().observeAll(),
    ) { attempts, questions ->
        coroutineScope {
            val testsDeferred = async(ioDispatcher) { attempts.size }
            val bestDeferred = async(ioDispatcher) { attempts.maxOfOrNull { it.total } ?: 0 }
            val countDeferred = async(ioDispatcher) { questions.size }
            HomeStats(
                testsTaken = testsDeferred.await(),
                bestScore = bestDeferred.await(),
                questionCount = countDeferred.await(),
            )
        }
    }
```

`combine` waits for both source Flows, then the transform runs. The three `async` blocks are tiny
here (they are a teaching example of the operator); in production they would be simple map
operations. `QuestionRepository.refreshFromNetwork` uses `async`/`await` for real parallelism: it
fetches the RW and Math feeds at the same time (`QuestionRepository.kt:62-65`).

### Flow operators

- `map`: `QuestionRepository.kt:38-40` maps entities to domain objects; `SessionStore.kt:51-57`
  maps `Preferences` to values.
- `combine`: `StatsRepository.kt:26-29` merges the attempt and question Flows.
- `first`: `QuestionRepository.kt:109` (`questions.first()`), `TestFragment.kt:253`
  (`session.showTimer.first()`), `HomeFragment.kt:53` (`displayName.first()`),
  `LiveRoomViewModel.kt:45`.
- `debounce` / `delay` for search: **not implemented in this app.** The question-bank
  `SearchView` calls `viewModel.search(newText)` on every keystroke
  (`QuestionBankFragment.kt:88-94`) and `applyFilter()` filters the in-memory list immediately
  (`QuestionBankViewModel.kt:42-50`). A `debounce(300)` before filtering would be the usual
  improvement for a remote query; it is unnecessary here because the filter is a local string
  comparison.

## Seeding on first launch

The bank ships as two asset files, `questions_rw.json` and `questions_math.json`, read by
`QuestionParser.loadFromAssets` (`QuestionParser.kt:26-30`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/local/QuestionParser.kt:26-30
    fun loadFromAssets(context: Context): List<Question> =
        listOf(READING_ASSET, MATH_ASSET).flatMap { assetName ->
            val json = context.assets.open(assetName).bufferedReader().use { it.readText() }
            parse(json)
        }
```

`QuestionParser.parse` (lines 36-43) walks the JSON array and `parseQuestion` (lines 45-80) maps
each object to a `Question`, throwing `IllegalArgumentException` with the question id on malformed
data. Seeding is idempotent: `ensureSeeded` only inserts when `count() == 0`, so it never
duplicates rows. It is called from `AppContainer.questions` (eager, `RonanSatApp.kt:79-88`), from
`HomeViewModel.init` and from `QuestionBankViewModel.init`. Under Robolectric the container skips
Room and parses the assets directly, which keeps tests fast.

## Database testing with in-memory Room

The DAO tests use Robolectric plus `Room.inMemoryDatabaseBuilder`, so no file is written and each
test starts empty. `QuestionDaoTest.kt:28-37`:

```kotlin
// Source: app/src/test/java/com/ronansat/mobile/data/local/db/QuestionDaoTest.kt:28-37
    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RonanSatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.questionDao()
    }

    @After
    fun tearDown() = db.close()
```

`QuestionDaoTest` has five tests: insert increases `count` and `observeAll` emits every row
(`QuestionDaoTest.kt:62-70`); section+difficulty filter (lines 72-79); domain+difficulty filter
(lines 81-89); `getByIds` returns only requested rows (lines 91-98); `observeById` emits the
inserted row then the replacement (lines 100-110). `AttemptDaoTest` has five tests: insert with
answers loads the relation (lines 63-77); `observeWithAnswers` emits the updated relation (lines
79-89); deleting an attempt cascades to its answer records (lines 91-101); `bestTotal` returns the
highest score (lines 103-110); the wrong-answer join returns question details (lines 112-130). The
ViewModel-level persistence test is `TestViewModelTest`, which uses a fake repository and a real
in-memory database (`TestViewModelTest.kt:56-69`). Full test inventory and commands live in
`docs/16-testing.md`.

## How to demo this

- Open the app, sign in, take a short test and finish it. Then open the History tab: the attempt is
  there. Show `AttemptRepository.kt:36-60` and explain that the attempt and its answer rows were
  written in one transaction.
- Swipe a History row away, then tap the Snackbar "Undo" action. Show `HistoryFragment.kt:68-79` and
  `AttemptRepository.restore` (`AttemptRepository.kt:82-87`).
- Open the Error log tab after a wrong answer. Show the join query at
  `AnswerRecordDao.kt:18-41` and the `WHERE ar.correct = 0` clause.
- Open Settings, toggle Dark mode, then force-stop and reopen the app: the switch is still on. Show
  `SessionStore.kt:51-57` and `SettingsFragment.kt:62-72`.
- Run the DAO tests: `powershell -File tools\build.ps1` (or the `testDebugUnitTest` task it wraps)
  and point at `QuestionDaoTest` / `AttemptDaoTest`.
- Open `app/schemas/com.ronansat.mobile.data.local.db.RonanSatDatabase/1.json` and show the three
  `CREATE TABLE` statements and the cascade clause.

## Questions the lecturer may ask

1. **Why Room and not SQLite directly?**
   Room generates the SQLite code, checks every query at compile time, and maps rows to Kotlin
   data classes. The DAOs are interfaces; the implementation is generated, and the schema is
   exported for migrations.

2. **What is the relationship between `attempts` and `answer_records`?**
   One attempt has many answer records. `AnswerRecordEntity` declares a foreign key on `attemptId`
   with `ON DELETE CASCADE` and an index on that column, so deleting an attempt removes its records
   and the join is fast.

3. **Why is `AttemptWithAnswers` needed when there is a foreign key?**
   The foreign key enforces integrity; `@Relation` is a read convenience. It lets one query return
   the attempt plus all its answers, and `@Transaction` makes that read consistent.

4. **What guarantees that an attempt and its answers are saved together?**
   `database.withTransaction { ... }` in `AttemptRepository.saveAttempt`. Room runs the block in a
   single SQLite transaction, so a failure rolls back both inserts.

5. **Why are DAO methods a mix of `suspend` and `Flow`?**
   `suspend` is for one-shot reads and writes; `Flow` is for data the UI must update when the
   table changes. `observeAll`, `observeWithAnswers`, `observeById` and `observeWrongAnswers` are
   `Flow`; everything that writes is `suspend`.

6. **Why DataStore instead of SharedPreferences?**
   DataStore exposes a `Flow` of changes, writes on a background dispatcher, and is coroutine-first.
   The app reads preferences with `first()` or collects them, and writes with `edit` inside
   `withContext(ioDispatcher)`.

7. **Where does the question bank come from on first launch?**
   From the bundled assets. `QuestionParser.loadFromAssets` reads `questions_rw.json` and
   `questions_math.json`, and `ensureSeeded` inserts them only when `questions` is empty.

8. **How do coroutines avoid blocking the UI?**
   `viewModelScope.launch` starts on Main, then `withContext(Dispatchers.IO)` moves the Room or
   DataStore call to an IO thread and resumes on Main. The Fragment only observes `LiveData`.

9. **What is the difference between `async/await` and `withContext`?**
   `withContext` switches the whole block to another dispatcher; `async` starts independent child
   coroutines that can run in parallel. `StatsRepository` uses `async` for three values and
   `QuestionRepository` fetches two feeds with `async`/`await`.

10. **Is the search debounced?**
    No. The `SearchView` filters the cached list on every keystroke. A `debounce` operator would be
    the next step if the filter hit the network.

## Key takeaways

- Room is the source of truth for questions, attempts and answer records; DataStore holds the
  profile and settings.
- Three entities, one foreign key with `ON DELETE CASCADE`, one index on the foreign key column.
- `@Relation` + `@Transaction` loads an attempt with its answers; `withTransaction` saves them
  atomically.
- DAOs expose `suspend` for writes and `Flow` for observable reads; Room verifies the SQL at build
  time.
- DataStore exposes `Flow`s and atomic `edit` blocks, and replaced `SharedPreferences` entirely.
- Coroutines keep the main thread free: `viewModelScope`/`lifecycleScope` for launch,
  `withContext(Dispatchers.IO)` for I/O, `async`/`await` for parallel work, `combine`/`map`/`first`
  for Flows.
- The bank is seeded from assets only when the `questions` table is empty, and the DAO tests prove
  the schema, the cascade and the Flow behaviour against an in-memory database.
