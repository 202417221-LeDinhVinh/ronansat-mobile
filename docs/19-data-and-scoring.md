# Data and scoring

This chapter describes the question data, the SAT taxonomy, how answers are compared, how scores are
computed, and the Room database schema.

## Question JSON schema

Each question is one object in `app/src/main/assets/questions_rw.json` or `questions_math.json`. The
remote sync uses the same schema.

| Field | Type | Required | Meaning |
|---|---|---|---|
| `id` | string | yes | Unique id, e.g. `RW-001`, `M-015` |
| `section` | string | yes | `READING_WRITING` or `MATH` |
| `domain` | string | yes | One of the eight SAT domains |
| `skill` | string | yes | Finer-grained skill label |
| `difficulty` | string | yes | `EASY`, `MEDIUM` or `HARD` |
| `type` | string | yes | `MULTIPLE_CHOICE` or `STUDENT_RESPONSE` |
| `passage` | string or null | no | Reading passage or context |
| `prompt` | string | yes | The question stem |
| `choices` | array or null | no | MC options: `{label, text}`; null for student response |
| `correctAnswer` | string | yes | Label (`B`) for MC, numeric text for SR |
| `explanation` | string | yes | Why the answer is correct |
| `imageUrl` | string or null | no | Diagram URL (placehold.co) |

Real example copied from the assets:

```json
// Source: app/src/main/assets/questions_rw.json:2-20
  {
    "id": "RW-001",
    "section": "READING_WRITING",
    "domain": "INFORMATION_AND_IDEAS",
    "skill": "Central Ideas and Details",
    "difficulty": "EASY",
    "type": "MULTIPLE_CHOICE",
    "passage": "Lichens are not single organisms. Each lichen is a partnership between a fungus and a photosynthetic partner, usually algae or cyanobacteria. The fungus builds a protective structure and draws minerals from the surface it grows on, while the partner supplies food made from sunlight. Because this partnership tolerates drought and cold, lichens colonize bare rock, tree bark, and arctic tundra. Some species grow only where the air is clean, so scientists use them to monitor pollution.",
    "prompt": "Which choice best states the main idea of the passage?",
    "choices": [
      {"label": "A", "text": "Lichens are single fungi that have adapted to survive in cold and dry places."},
      {"label": "B", "text": "Lichens are partnerships in which a fungus and a photosynthetic partner each contribute resources."},
      {"label": "C", "text": "Lichens grow only on bare rock and are the main source of food for arctic animals."},
      {"label": "D", "text": "Lichens are useful to scientists because they cannot survive in polluted air."}
    ],
    "correctAnswer": "B",
    "explanation": "The passage opens by rejecting the idea that a lichen is one organism and then explains what each partner contributes. Choice B captures that central claim. A contradicts the opening, while C and D exaggerate supporting details.",
    "imageUrl": null
  },
```

## SAT taxonomy

Sections:

- Reading and Writing
- Math

Eight domains, four per section:

- Reading and Writing: Information and Ideas; Craft and Structure; Expression of Ideas; Standard
  English Conventions.
- Math: Algebra; Advanced Math; Problem-Solving and Data Analysis; Geometry and Trigonometry.

Difficulties: `EASY`, `MEDIUM`, `HARD`. Question types: `MULTIPLE_CHOICE` (4 options A-D) and
`STUDENT_RESPONSE` (numeric text answer).

## Counts in the bundled bank

Computed from `questions_rw.json` and `questions_math.json`:

- Total: 48 questions.
- Reading and Writing: 24; Math: 24.
- Per domain: 6 questions each (8 domains x 6 = 48).
- Per difficulty: 16 EASY, 16 MEDIUM, 16 HARD.
- Per type: 38 multiple choice, 10 student response.
- Per domain per difficulty: 2 questions (8 domains x 3 difficulties x 2 = 48).
- Distinct skills: 26.
- Questions with a passage: 26.
- Questions with a diagram URL: 5 (all Math).

Student response questions are concentrated in Math: Algebra 3, Problem-Solving and Data Analysis 3,
Advanced Math 2, Geometry and Trigonometry 2.

## How `QuestionParser` validates

`QuestionParser` is an `object` singleton in `data/local/QuestionParser.kt`. It reads the two asset
files, parses each JSON array and maps fields. Validation happens through:

- `JSONObject.getString` throws if a required field is missing.
- `Section.valueOf`, `Domain.valueOf`, `Difficulty.valueOf`, `QuestionType.valueOf` throw
  `IllegalArgumentException` for unknown enum names.
- `parseQuestion` wraps any exception and rethrows as
  `IllegalArgumentException("Invalid question '$id': ...")`.
- Choices are only read when the `choices` field is not null.
- `passage` and `imageUrl` use `optNullableString`, so a missing or null field becomes `null`.

Remote DTOs are validated separately by `QuestionDto.validate()`, which calls `require` on id and
prompt and `valueOf` on the four enums before upsert.

## How student-response answers are compared

`Question.isCorrect` handles both types:

- Multiple choice: case-insensitive label comparison (`candidate.equals(correctAnswer, ignoreCase = true)`).
- Student response: both answers are parsed by `String.toNumericValue()`, which accepts a plain
  number or a simple `a/b` fraction, and compares with tolerance `1e-3`. A blank answer is wrong.

So `1/2`, `0.5` and `.5` are all accepted for a correct answer of `1/2`.

## Scoring algorithm (`ScoreCalculator`)

`ScoreCalculator` implements `Scorer` and exposes:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:28-76
override fun score(questions: List<Question>, answers: Map<String, String>): ScoreReport =
    score(
        questions = questions,
        answers = answers,
        weightOf = { it.difficulty.weight },
    )

fun score(
    questions: List<Question>,
    answers: Map<String, String>,
    weightOf: (Question) -> Double = { it.difficulty.weight },
): ScoreReport {
    val rwScaled = scaledFor(
        section = Section.READING_WRITING,
        questions = questions,
        answers = answers,
        weightOf = weightOf,
    )
    val mathScaled = scaledFor(
        section = Section.MATH,
        questions = questions,
        answers = answers,
        weightOf = weightOf,
    )
    val domainScores = Domain.entries.mapNotNull { domain ->
        val inDomain = questions.filter { it.domain == domain }
        if (inDomain.isEmpty()) {
            null
        } else {
            DomainScore(
                domain = domain,
                correct = inDomain.count { it.isCorrect(answers[it.id]) },
                total = inDomain.size,
            )
        }
    }
    return ScoreReport(
        rwScaled = rwScaled,
        mathScaled = mathScaled,
        total = rwScaled + mathScaled,
        correctCount = questions.count { it.isCorrect(answers[it.id]) },
        totalCount = questions.size,
        domainScores = domainScores,
    )
}
```

Per-section scaling (`scaledFor`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:82-105
private inline fun scaledFor(
    section: Section,
    questions: List<Question>,
    answers: Map<String, String>,
    weightOf: (Question) -> Double,
): Int {
    val sectionQuestions = questions.filter { it.section == section }
    if (sectionQuestions.isEmpty()) return MIN_SECTION_SCORE

    var totalWeight = 0.0
    var correctWeight = 0.0
    for (question in sectionQuestions) {
        val weight = weightOf(question)
        totalWeight += weight
        if (question.isCorrect(answers[question.id])) {
            correctWeight += weight
        }
    }
    if (totalWeight <= 0.0) return MIN_SECTION_SCORE

    val fraction = correctWeight / totalWeight
    val steps = (SCALED_RANGE * fraction / SCORE_STEP).roundToInt()
    return MIN_SECTION_SCORE + steps * SCORE_STEP
}
```

Constants: `MIN_SECTION_SCORE = 200`, `SCALED_RANGE = 600`, `SCORE_STEP = 10`. Difficulty weights:
`EASY = 1.0`, `MEDIUM = 1.3`, `HARD = 1.6`.

Formula in words: for each section, compute the weighted fraction of correct answers, multiply by
60, round to the nearest integer, multiply by 10 and add 200. The result is always a multiple of 10
between 200 and 800. `total = rwScaled + mathScaled`, so the overall score ranges from 400 to 1600.

## Worked example 1: all correct, mixed difficulty

Questions (4): two Reading and Writing (one EASY weight 1.0, one HARD weight 1.6) and two Math
(one EASY 1.0, one MEDIUM 1.3). All answers correct.

- Reading and Writing: totalWeight = 1.0 + 1.6 = 2.6; correctWeight = 2.6; fraction = 1.0;
  steps = round(600 * 1.0 / 10) = 60; score = 200 + 60 * 10 = 800.
- Math: totalWeight = 1.0 + 1.3 = 2.3; fraction = 1.0; score = 800.
- Total = 1600, correctCount = 4, totalCount = 4.

This matches `ScoreCalculatorTest.allCorrectScores1600`.

## Worked example 2: mixed correctness, mixed difficulty

Questions (2), both Reading and Writing: `easy` (EASY, weight 1.0) answered correctly and `hard`
(HARD, weight 1.6) answered wrongly.

- totalWeight = 1.0 + 1.6 = 2.6.
- correctWeight = 1.0.
- fraction = 1.0 / 2.6 = 0.384615...
- steps = round(600 * 0.384615 / 10) = round(23.0769) = 23.
- rwScaled = 200 + 23 * 10 = 430.
- Math section is empty, so mathScaled = 200 (minimum).
- total = 630, correctCount = 1, totalCount = 2.

This matches `ScoreCalculatorTest.difficultyWeightingChangesTheScaledScore`, which asserts 430 for the
weighted case and 500 for the uniform-weight case.

## Domain accuracy

`DomainScore` holds `correct` and `total` for one domain and computes

```
accuracy = if (total == 0) 0.0 else correct.toDouble() / total
```

Only domains that actually appear in the attempt are included (`mapNotNull` skips empty domains).
`ResultViewModel` computes the overall percentage as `correctCount * 100 / totalCount` (zero when
`totalCount == 0`) and `ResultFragment` shows the domain rows in a `TableLayout` through the
multi-type `ResultAdapter`.

## How the C version matches the unweighted Kotlin version

`native-lib.c` implements `scaleSection(correct, total)` as

```c
// Source: app/src/main/cpp/native-lib.c:41-52
JNIEXPORT jint JNICALL
Java_com_ronansat_mobile_nativelib_NativeScore_scaleSection(JNIEnv *env, jclass clazz,
                                                            jint correct, jint total) {
    if (total <= 0) {
        return 200;
    }
    double fraction = (double) correct / (double) total;
    double steps = floor(60.0 * fraction + 0.5);
    jint score = 200 + (jint) (steps * 10.0);
    LOGI("scaleSection(%d, %d) = %d", correct, total, score);
    return score;
}
```

The Kotlin reference is:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:31-34
fun scaleSectionKotlin(correct: Int, total: Int): Int {
    if (total <= 0) return 200
    return 200 + (60.0 * correct / total).roundToInt() * 10
}
```

Both compute `200 + round(60 * correct / total) * 10`, which is the unweighted special case of the
Kotlin `scaledFor` with all weights equal to 1.0. `floor(x + 0.5)` and `roundToInt()` agree for the
non-negative values here. The native lab screen calls both and displays them side by side.

`meanAndStdDev` in C and `meanAndStdDevKotlin` both compute the population mean and standard
deviation (divide variance by N, not N-1).

## Room schema

Database: `RonanSatDatabase`, version 1, `exportSchema = true`, name `ronansat.db`.

Entities:

- `questions` (`QuestionEntity`): `id` (PK), `section`, `domain`, `skill`, `difficulty`, `type`,
  `prompt`, `correctAnswer`, `explanation`, `passage`, `choices` (JSON), `imageUrl`. Enums stored as
  their names via `Converters`; choices as a JSON array.
- `attempts` (`AttemptEntity`): `id` (PK, autoGenerate), `startedAt`, `finishedAt`, `sectionName`,
  `rwScaled`, `mathScaled`, `total`, `correctCount`, `totalCount`, `durationMs`.
- `answer_records` (`AnswerRecordEntity`): `id` (PK, autoGenerate), `attemptId` (FK to attempts.id,
  CASCADE on delete), `questionId`, `answer`, `correct`, `flagged`. Index on `attemptId`.

Relations:

- `AttemptWithAnswers`: `@Embedded AttemptEntity` plus `@Relation` to `AnswerRecordEntity` on
  `attemptId`.
- `WrongAnswerRow`: a join of `answer_records` and `questions` where `correct = 0`, used by the
  error log.

DAOs:

- `QuestionDao`: `insertAll` (REPLACE), `count`, `observeAll` (Flow), `getByIds`, `filter`
  (section/domain/difficulty), `observeById`.
- `AttemptDao`: `insert`, `observeAll` (Flow), `observeWithAnswers`, `getWithAnswers`, `delete`,
  `deleteAll`, `bestTotal`, `count`.
- `AnswerRecordDao`: `insertAll`, `observeWrongAnswers` (Flow of `WrongAnswerRow`).

`AttemptRepository.saveAttempt` wraps insert + records in `database.withTransaction`.

## ER diagram

```mermaid
erDiagram
    QUESTIONS {
        string id PK
        string section
        string domain
        string skill
        string difficulty
        string type
        string prompt
        string correctAnswer
        string explanation
        string passage
        string choices
        string imageUrl
    }
    ATTEMPTS {
        long id PK
        long startedAt
        long finishedAt
        string sectionName
        int rwScaled
        int mathScaled
        int total
        int correctCount
        int totalCount
        long durationMs
    }
    ANSWER_RECORDS {
        long id PK
        long attemptId FK
        string questionId
        string answer
        boolean correct
        boolean flagged
    }
    ATTEMPTS ||--o{ ANSWER_RECORDS : "has"
```

## Data flow summary

1. First launch seeds questions from assets into Room (`ensureSeeded`).
2. UI observes `QuestionDao.observeAll()` as Flow, mapped to domain models.
3. Practice picks questions with `QuestionDao.filter` plus shuffling and `take(count)`.
4. Finishing a test writes one attempt and N answer records in a transaction.
5. History observes attempts; error log observes the wrong-answer join.
6. Sync upserts remote rows; the UI updates through the same Flow.
