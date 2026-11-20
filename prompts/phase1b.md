# Phase 1b: Kotlin domain model, scoring, Kotlin showcase, question parser, unit tests

Read `AGENTS.md`, `PLAN.md`, `DESIGN.md` first. The Gradle project and resources already exist and
build. Question content lives in `app/src/main/assets/questions_rw.json` and `questions_math.json`
(read a few entries to learn the exact JSON format; do not edit those files). Write files with the
file tools one at a time; do not draft whole files in reasoning.

Implement in package `com.ronansat.mobile` (see PLAN.md "Package layout"):

1. `domain/model`:
   - `enum class Section(@StringRes val labelRes: Int)` READING_WRITING, MATH.
   - `enum class Domain(val section: Section, @StringRes val labelRes: Int)` with the 8 domain enum
     names used in the JSON.
   - `enum class Difficulty(val weight: Double)` EASY 1.0, MEDIUM 1.3, HARD 1.6.
   - `enum class QuestionType` MULTIPLE_CHOICE, STUDENT_RESPONSE.
   - `data class AnswerChoice(label: String, text: String)`.
   - `data class Question(...)` mirroring the JSON, with `fun isCorrect(answer: String?): Boolean`
     (MC: case-insensitive label match; SR: numeric equality where "2/3", "0.6666", ".6667" style
     equivalents within 1e-3 count as correct, trimmed input, empty = false).
   - `data class Attempt(id: Long = 0, startedAt: Long, finishedAt: Long?, section: Section?, questionIds: List<String>, answers: Map<String, String>)`.
   - `data class DomainScore(domain, correct, total)` with computed `accuracy`.
   - `data class ScoreReport(rwScaled, mathScaled, total, correctCount, totalCount, domainScores)`.
   - `sealed interface UiState<out T>`: Loading, Empty, `Success<T>(data)`, `Error(message, cause?)`.
   - `sealed class Result<out T>`: Success, Failure; extension `map`, `onSuccess`, `onFailure`,
     `getOrNull`, `getOrDefault`; top-level `inline fun <T> resultOf(block: () -> T): Result<T>`.
2. `domain/scoring/ScoreCalculator.kt`: `interface Scorer { fun score(questions: List<Question>, answers: Map<String,String>): ScoreReport }`
   and `object ScoreCalculator : Scorer`. Per section: weighted fraction = sum(weight of correct)/sum(weight of all)
   in that section; scaled = 200 + round(600 * fraction / 10) * 10 (so it lands on multiples of 10).
   A section with no questions reports 200 for its scaled value, BUT `total` must be the sum of the
   two scaled values. Use a higher-order `weightOf: (Question) -> Double = { it.difficulty.weight }`
   default parameter, named args at call sites, and an `inline` private helper.
3. `util/Extensions.kt`: `Int.toPercentOf(total: Int): Int`, `Double.toPercentString(): String`,
   `Long.formatAsTimer(): String` ("mm:ss", hours as "h:mm:ss"), `String.isValidEmail(): Boolean`
   (no android.util.Patterns, so it is JVM-testable), `fun <T> List<T>.second(): T`.
4. `util/AppLogger.kt`: `object AppLogger` with `d/i/w/e(message, throwable?)`, tag "RonanSAT",
   debug/info suppressed when `!BuildConfig.DEBUG`. Syllabus Ch4 Logcat.
5. `util/KotlinBasics.kt`: `object KotlinBasics { fun describe(): List<Concept> }` where
   `data class Concept(chapter: Int, title: String, code: String, output: String)`. Each concept is
   computed at runtime (not hardcoded output strings): val/var, null safety (`?.`, `?:`, `let`),
   `when` with ranges, for/while loops, collections (`filter/map/groupBy/fold/sortedByDescending`),
   string templates, default + named arguments, extension function, higher-order function + lambda,
   `inline` function, data class `copy` + destructuring, enum with properties, sealed class + exhaustive
   `when`, `object` singleton, `companion object` factory, interface + abstract class + `open/override`,
   generics with an upper bound, `lateinit`, `by lazy`, scope functions (`apply/also/run/with`).
   At least 20 concepts covering chapters 1, 2 and 3. Shown on the About screen later.
6. `data/local/QuestionParser.kt`: parses the JSON (use `org.json` from the Android SDK; tests run
   with Robolectric so it is available) into `List<Question>`; throws `IllegalArgumentException`
   with the question id on bad data. `fun loadFromAssets(context: Context): List<Question>` reads both files.
7. Tests in `app/src/test/java/com/ronansat/mobile/...`:
   - `ScoreCalculatorTest` â‰¥ 8 cases: all correct â†’ 1600; all wrong â†’ 400; only math answered;
     hard-weighted vs easy-weighted outcome differs; per-domain accuracy; empty list â†’ 400;
     multiples of 10; unanswered counts as wrong.
   - `QuestionTest`: MC case-insensitivity, SR fraction/decimal equivalence, blank answer.
   - `ExtensionsTest`, `KotlinBasicsTest` (â‰¥ 20 concepts, covers chapters 1-3, every output non-blank).
   - `QuestionParserTest` (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [34])`): loads
     real assets via `ApplicationProvider.getApplicationContext()`; asserts â‰¥ 48 questions, all 8
     domains present, unique ids, every MC has exactly 4 choices A-D and correctAnswer among them,
     every SR answer parses as a number or a/b fraction, each section has every difficulty.
     If this test finds a real data error, report it in your phase report; do NOT edit the JSON and
     do NOT weaken the assertion.

Done when `powershell -File tools\build.ps1` (bash timeout 1500000) prints BUILD SUCCESSFUL.
Then write the `## Phase report` with the test count from `app/build/test-results`.

