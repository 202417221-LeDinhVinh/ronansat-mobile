# Testing strategy

This document explains how RonanSAT Mobile is tested, lists every test class under
`app/src/test`, and describes how the screenshot tests capture the Warm Studio screens.

## Test layers

The app uses three test layers and deliberately ships no instrumented tests.

| Layer | What it covers | Runner | Location |
|---|---|---|---|
| Pure JVM unit tests | Scoring, answer comparison, filters, validators, extensions, MQTT JSON, Kotlin demos | JUnit 4 | `app/src/test/java/com/ronansat/mobile/domain/scoring/ScoreCalculatorTest.kt`, `app/src/test/java/com/ronansat/mobile/domain/model/QuestionTest.kt`, `app/src/test/java/com/ronansat/mobile/util/ExtensionsTest.kt`, `app/src/test/java/com/ronansat/mobile/util/KotlinBasicsTest.kt`, `app/src/test/java/com/ronansat/mobile/domain/LoginValidationTest.kt`, `app/src/test/java/com/ronansat/mobile/domain/PracticeFilterTest.kt`, `app/src/test/java/com/ronansat/mobile/ui/result/ResultListItemTest.kt` |
| Robolectric tests | Android framework classes that run on the JVM: Room, LiveData, lifecycle, resources, Retrofit | JUnit 4 plus Robolectric | `app/src/test/java/com/ronansat/mobile/data/local/db/AttemptDaoTest.kt`, `app/src/test/java/com/ronansat/mobile/data/local/db/QuestionDaoTest.kt`, `app/src/test/java/com/ronansat/mobile/data/local/QuestionParserTest.kt`, `app/src/test/java/com/ronansat/mobile/data/remote/QuestionApiTest.kt`, `app/src/test/java/com/ronansat/mobile/data/repository/AttemptRepositoryTest.kt`, `app/src/test/java/com/ronansat/mobile/data/repository/QuestionRepositoryRefreshTest.kt`, `app/src/test/java/com/ronansat/mobile/mqtt/LiveMessageParserTest.kt`, `app/src/test/java/com/ronansat/mobile/nativelib/NativeScoreKotlinTest.kt`, `app/src/test/java/com/ronansat/mobile/ui/test/TestTimerTest.kt`, `app/src/test/java/com/ronansat/mobile/ui/test/TestViewModelTest.kt` |
| Screenshot tests | Real view rendering with native graphics | Robolectric plus `GraphicsMode.NATIVE` | `app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt` |

The split exists because the project normally runs on a developer machine without an emulator, and
because the syllabus wants real Android framework behaviour without a device. Everything that can be
proven without Android runs as a pure JVM test; everything that needs a context, a database, a lifecycle
or a renderer runs on Robolectric.

Why no instrumented tests: the verification workflow of this repository is `assembleDebug` plus
`testDebugUnitTest`, and the course constraints ask for the JVM test stack. An emulator would add a
slow and flaky layer that is not needed for the taught behaviour.

## Libraries in use

| Library | Version | Used for |
|---|---|---|
| JUnit | `4.13.2` |Assertions and the test runner base. |
| Robolectric | `4.14.1` |Android framework classes on the JVM. |
| Truth | `1.4.4` |Declared in the version catalog and on the test classpath, but no test source imports it yet. |
| kotlinx-coroutines-test | `1.9.0` |`StandardTestDispatcher`, `runTest`, `advanceUntilIdle`, `setMain` and `resetMain`. |
| androidx arch core-testing | `2.2.0` |`InstantTaskExecutorRule` for synchronous LiveData tests. |
| androidx test core | `1.6.1` |`ApplicationProvider` for the application context. |
| androidx lifecycle runtime-testing | `2.8.7` |`TestLifecycleOwner` and lifecycle testing utilities. |
| Room testing | `2.6.1` |In-memory Room database builder. |
| MockWebServer | `4.12.0` |Mocked HTTP server for the Retrofit tests. |
| fragment-testing | `1.8.5` |`launchFragmentInContainer` for the screenshot tests. |
| navigation-testing | `2.8.5` |`TestNavHostController` for the screenshot navigation. |

The versions come from `gradle/libs.versions.toml:1-31` and `app/build.gradle.kts:102-113`.

## Test classes

### `app/src/test/java/com/ronansat/mobile/domain/scoring/ScoreCalculatorTest.kt`

What it tests: weighted scoring, the scaled score range, per-domain accuracy and the empty list case.

How: pure JVM tests over `ScoreCalculator` with hand built question lists and answer maps.

| Test method | One line |
|---|---|
| `allCorrectScores1600` | Four correct answers across both sections produce 800 per section and 1600 total. |
| `allWrongScores400` | No answers produce the 200 minimum per section and 400 total. |
| `onlyMathAnsweredLeavesReadingAtMinimum` | Unanswered reading questions keep the reading section at its minimum. |
| `difficultyWeightingChangesTheScaledScore` | Hard questions weigh more than easy ones in the scaled score. |
| `reportsPerDomainAccuracy` | The report carries per-domain correct counts and accuracy. |
| `emptyQuestionListScores400` | An empty question list scores the minimum. |
| `scaledScoresAreMultiplesOfTen` | Scaled scores always land on the 10 point grid. |
| `unansweredQuestionsCountAsWrong` | Blank answers count as incorrect but still count in the total. |
| `missingSectionReportsMinimumButIsIncludedInTotal` | A missing section reports the minimum for that section. |
| `worksThroughTheScorerInterface` | The `Scorer` interface can be used instead of the concrete object. |

### `app/src/test/java/com/ronansat/mobile/domain/model/QuestionTest.kt`

What it tests: multiple choice label comparison and student response numeric comparison, including
fractions and decimals.

How: pure JVM tests over `Question.isCorrect`.

| Test method | One line |
|---|---|
| `multipleChoiceComparesLabelsCaseInsensitively` | Choice labels compare case and padding insensitively. |
| `studentResponseAcceptsFractionAndDecimalEquivalents` | Fractions and decimals that are equal count as correct. |
| `studentResponseMatchesWhenCorrectAnswerIsDecimal` | Decimal correct answers accept their fraction equivalents. |
| `blankAnswersAreIncorrect` | Empty answers are always incorrect. |
| `nonNumericStudentResponseIsIncorrect` | Non numeric student answers are incorrect. |

### `app/src/test/java/com/ronansat/mobile/domain/LoginValidationTest.kt`

What it tests: the login validator accepts valid names and emails and rejects blank names or bad emails.

How: pure JVM tests over the `LoginValidator` object.

| Test method | One line |
|---|---|
| `validNameAndEmail` | A valid pair passes all checks. |
| `blankNameInvalid` | A blank name fails. |
| `malformedEmailInvalid` | A malformed email fails. |
| `isValidEmailHelper` | The email helper accepts and rejects known good and bad values. |

### `app/src/test/java/com/ronansat/mobile/domain/PracticeFilterTest.kt`

What it tests: the pure filter and time limit rules of the practice setup.

How: pure JVM tests over `PracticeFilter`.

| Test method | One line |
|---|---|
| `countMatchesAll` | Counting ignores the limit. |
| `filterBySection` | Filtering by section keeps only that section. |
| `filterByDomains` | Filtering by domains keeps only those domains. |
| `filterByDifficulty` | Filtering by difficulty keeps only that difficulty. |
| `limitApplied` | The limit truncates the filtered list. |
| `timeLimitUsesSectionPace` | Reading and math questions use their own second pace. |
| `constants` | The min and max question counts stay ordered. |

### `app/src/test/java/com/ronansat/mobile/util/ExtensionsTest.kt`

What it tests: percentage helpers, timer formatting and the small extension functions.

How: plain JUnit tests without the Android framework.

| Test method | One line |
|---|---|
| `toPercentOfRoundsToNearestWholePercent` | Percentages round to a whole number. |
| `toPercentOfHandlesInvalidTotals` | Invalid totals produce zero percent. |
| `toPercentStringUsesOneDecimalPlace` | Percentages use one decimal place. |
| `formatAsTimerUsesMinutesAndSecondsBelowAnHour` | Durations under one hour format as `mm:ss`. |
| `formatAsTimerAddsHoursWhenNeeded` | Durations over one hour format as `h:mm:ss`. |
| `formatAsTimerClampsNegativeDurations` | Negative durations clamp to zero. |
| `validEmailsAreAccepted` | Known good email addresses are accepted. |
| `invalidEmailsAreRejected` | Malformed email addresses are rejected. |
| `secondReturnsTheSecondElement` | The second list element is returned. |
| `secondFailsOnEmptyList` | A single element list fails. |
| `secondFailsOnSingleElementList` | An empty list fails. |

### `app/src/test/java/com/ronansat/mobile/util/KotlinBasicsTest.kt`

What it tests: the in app Kotlin concept showcase exposes enough concepts with valid content.

How: plain JUnit tests over `KotlinBasics.describe()`.

| Test method | One line |
|---|---|
| `showcasesAtLeastTwentyConcepts` | The showcase has at least twenty concepts. |
| `coversChaptersOneTwoAndThree` | The showcase covers syllabus chapters one to three. |
| `everyConceptHasComputedNonBlankContent` | Every concept has a title, code and output. |
| `titlesAreUnique` | Concept titles are unique. |
| `expectedTopicsArePresent` | The expected concept topics are present. |

### `app/src/test/java/com/ronansat/mobile/mqtt/LiveMessageParserTest.kt`

What it tests: the MQTT message JSON parsing for announcements, countdowns and chat.

How: Robolectric tests over the production org.json based parser.

| Test method | One line |
|---|---|
| `parsesAnnouncementWithAllFields` | An announcement carries type, text, sender and timestamp. |
| `parsesCountdownAndChatTypes` | Countdown and chat payloads parse with their own type. |
| `invalidJsonReturnsNull` | Malformed JSON returns null. |
| `unknownTypeMissingTextOrMissingTimestampReturnNull` | Unknown types, empty text or missing timestamps return null. |
| `blankSenderIsKeptForTheAdapterToLocaliseAndJsonRoundTrips` | A blank sender survives parsing and JSON round trip. |

### `app/src/test/java/com/ronansat/mobile/nativelib/NativeScoreKotlinTest.kt`

What it tests: the Kotlin reference implementations of the JNI bridge and the fail closed behaviour.

How: Robolectric tests over the Kotlin fallback functions of `NativeScore`.

| Test method | One line |
|---|---|
| `nativeLibraryFailsClosedOnJvm` | The JVM cannot load the native library and reports unavailable. |
| `scaleSectionMatchesThe200To800Rounding` | The scaled score rounds into the 200 to 800 range. |
| `meanAndStdDevUsePopulationStatistics` | Mean and population standard deviation are correct. |
| `meanAndStdDevHandleEmptyAndSingleValues` | Empty and single value inputs are handled. |
| `kotlinGreetingNamesTheRuntimeAbi` | The Kotlin greeting names the runtime ABI. |

## Room and repository tests

### `app/src/test/java/com/ronansat/mobile/data/local/db/AttemptDaoTest.kt`

What it tests: attempt insertion, relation loading, cascade delete, best score and wrong answer joins.

How: Robolectric with an in-memory Room database.

| Test method | One line |
|---|---|
| `insertAttemptWithAnswersLoadsTheRelation` | An attempt loads with its answer records. |
| `observeWithAnswersEmitsUpdatedRelation` | Observing emits the updated relation. |
| `deletingAttemptCascadesToItsAnswerRecords` | Deleting an attempt cascades to its answers. |
| `bestTotalReturnsTheHighestScore` | The best total is the highest stored total. |
| `observeWrongAnswersJoinsQuestionDetails` | Wrong answers join question details. |

### `app/src/test/java/com/ronansat/mobile/data/local/db/QuestionDaoTest.kt`

What it tests: question insert, flow observation, filtering and lookup by ids.

How: Robolectric with an in-memory Room database.

| Test method | One line |
|---|---|
| `insertAllIncreasesCountAndObserveAllEmitsEveryRow` | Inserted rows are counted and observed. |
| `filterBySectionAndDifficultyReturnsOnlyMatchingRows` | Section and difficulty filters combine. |
| `filterByDomainAndDifficultyCombinesPredicates` | Domain and difficulty filters combine. |
| `getByIdsReturnsOnlyRequestedRowsInAnyOrder` | Lookup by ids ignores missing ids. |
| `observeByIdEmitsInsertedRowThenReplacement` | Observing by id emits insert and update. |

### `app/src/test/java/com/ronansat/mobile/data/local/QuestionParserTest.kt`

What it tests: the bundled question bank size, domain coverage, uniqueness, answer shapes and section
coverage.

How: Robolectric with the real asset context.

| Test method | One line |
|---|---|
| `loadsAtLeastFortyEightQuestions` | The asset loads at least 48 questions. |
| `coversAllEightDomains` | All eight domains are covered. |
| `hasUniqueIds` | Question ids are unique. |
| `everyMultipleChoiceHasFourChoicesAndAValidAnswer` | Multiple choice questions have four labelled choices. |
| `everyStudentResponseAnswerIsNumericOrFraction` | Student response answers are numeric or fraction. |
| `eachSectionCoversEveryDifficulty` | Each section covers every difficulty. |
| `everyQuestionHasRequiredText` | Every question has prompt, skill, answer and explanation. |
| `parseReportsTheQuestionIdOnBadData` | Malformed data reports the question id. |

### `app/src/test/java/com/ronansat/mobile/data/remote/QuestionApiTest.kt`

What it tests: the Retrofit endpoint paths and the error mapping.

How: Robolectric with a real `NetworkModule.questionApi` instance against a `MockWebServer`.

| Test method | One line |
|---|---|
| `parsesSamplePayloadAndRequestsTheReadingPath` | The reading feed parses and requests the right path. |
| `mathEndpointRequestsItsOwnPath` | The math feed requests its own path. |
| `http500MapsToFailure` | A server error maps to a failure result. |

### `app/src/test/java/com/ronansat/mobile/data/repository/AttemptRepositoryTest.kt`

What it tests: saving an attempt computes the score and stores answers.

How: Robolectric with an in-memory Room database and a real `AttemptRepository`.

| Test method | One line |
|---|---|
| `savingAttemptComputesAndStoresScore` | The saved attempt stores the computed score and answers. |

### `app/src/test/java/com/ronansat/mobile/data/repository/QuestionRepositoryRefreshTest.kt`

What it tests: the offline-first refresh writes both feeds and rejects malformed payloads.

How: Robolectric with an in-memory Room database and a `MockWebServer`.

| Test method | One line |
|---|---|
| `refreshFetchesBothFeedsInParallelAndInsertsRows` | Both feeds are fetched in parallel and inserted. |
| `refreshMapsServerErrorToFriendlyFailure` | Server errors become friendly failures. |
| `refreshRejectsMalformedPayloadWithoutReplacingCachedRows` | Malformed payloads do not replace cached rows. |

## UI, timer and list tests

### `app/src/test/java/com/ronansat/mobile/ui/test/TestViewModelTest.kt`

What it tests: choice answers, navigation bounds, flags, student response storage, saved state
restoration and timer state.

How: Robolectric with `InstantTaskExecutorRule`, a `StandardTestDispatcher`, a `SavedStateHandle` and
an in-memory Room database with a fake attempt repository.

| Test method | One line |
|---|---|
| `selectingChoiceStoresTheAnswerForTheCurrentQuestion` | Choice selection stores the current answer. |
| `nextAndPreviousRespectBothBounds` | Next and previous clamp to the question list bounds. |
| `toggleFlagAddsThenRemovesTheCurrentQuestion` | Flags toggle the current question. |
| `studentResponseIsStoredForStudentResponseQuestions` | Numeric student answers are stored. |
| `savedStateHandleRestoresIndexAnswersAndFlags` | Saved state restores index, answers and flags. |
| `finishSavesTheAttemptAndEmitsTheSavedId` | Finishing saves the attempt and emits its id. |
| `timedTestStartsWithTheFullTimeLimit` | A timed test starts with the full section time limit. |
| `remainingSecondsAreRestoredFromSavedStateHandle` | A restored saved state keeps the remaining seconds. |
| `onTimerTickUpdatesRemainingSecondsInSavedStateHandle` | Each timer tick persists the remaining seconds. |

### `app/src/test/java/com/ronansat/mobile/ui/test/TestTimerTest.kt`

What it tests: the countdown finishes, pauses while stopped, starts from initialSeconds and survives
stop and start.

How: Robolectric with `TestLifecycleOwner` and `ShadowLooper.idleFor`.

| Test method | One line |
|---|---|
| `finishesWhenTimeRunsOut` | The timer finishes when the countdown reaches zero. |
| `pausesOnStopAndResumesOnStart` | The timer pauses on stop and resumes on start. |
| `startsFromInitialSeconds` | The timer starts from initialSeconds instead of totalSeconds. |
| `onStartAfterStopDoesNotResetTheCountdown` | Restarting after a stop keeps the remaining seconds. |

### `app/src/test/java/com/ronansat/mobile/ui/result/ResultListItemTest.kt`

What it tests: the order and shape of the sealed result list items.

How: plain JUnit tests over `ResultViewModel.buildItems`.

| Test method | One line |
|---|---|
| `buildingItemsProducesOneHeaderOneTableAndSectionsInOrder` | The result list has one header, one table and ordered sections. |

### `app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt`

What it tests: renders every screen in light and dark mode.

How: Robolectric with `@GraphicsMode(GraphicsMode.Mode.NATIVE)` and
`@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")`. It launches activities with
`ActivityScenario` and fragments with `launchFragmentInContainer`, attaches a `TestNavHostController`
and draws the view with `drawToBitmap` into a PNG.

Screenshots are written to `build/screenshots/` as `<name>-light.png` and `<name>-dark.png`. The
committed copies used by the documentation live in `docs/images/` and are embedded as
![Home screen](images/home-light.png).

| Test method | One line |
|---|---|
| `login_light` | Captures the login screen in light mode. |
| `login_dark` | Captures the login screen in dark mode. |
| `home_light` | Captures the home screen in light mode. |
| `home_dark` | Captures the home screen in dark mode. |
| `practice_light` | Captures the practice setup screen in light mode. |
| `practice_dark` | Captures the practice setup screen in dark mode. |
| `test_mc_light` | Captures a multiple choice test screen in light mode. |
| `test_mc_dark` | Captures a multiple choice test screen in dark mode. |
| `test_sr_light` | Captures a student response test screen in light mode. |
| `test_sr_dark` | Captures a student response test screen in dark mode. |
| `result_light` | Captures the result screen in light mode. |
| `result_dark` | Captures the result screen in dark mode. |
| `history_light` | Captures the history screen in light mode. |
| `history_dark` | Captures the history screen in dark mode. |
| `errorlog_light` | Captures the error log screen in light mode. |
| `errorlog_dark` | Captures the error log screen in dark mode. |
| `questionbank_light` | Captures the question bank screen in light mode. |
| `questionbank_dark` | Captures the question bank screen in dark mode. |
| `settings_light` | Captures the settings screen in light mode. |
| `settings_dark` | Captures the settings screen in dark mode. |
| `about_light` | Captures the about screen in light mode. |
| `about_dark` | Captures the about screen in dark mode. |
| `liveroom_light` | Captures the live room screen in light mode. |
| `liveroom_dark` | Captures the live room screen in dark mode. |
| `nativelab_light` | Captures the native lab screen in light mode. |
| `nativelab_dark` | Captures the native lab screen in dark mode. |

The `home_*` tests also assert that the stats grid renders four tiles and that the question count is
`48`.

## How to run the tests

From the project root:

```powershell
powershell -File tools/build.ps1
```

That script runs `assembleDebug` and `testDebugUnitTest` and prints a compact summary.

Single class:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.ronansat.mobile.domain.scoring.ScoreCalculatorTest"
```

Single method:

```powershell
.\gradlew.bat testDebugUnitTest --tests "com.ronansat.mobile.ui.test.TestTimerTest.finishesWhenTimeRunsOut"
```

## Reading the HTML report

The HTML report is written to app/build/reports/tests/testDebugUnitTest/index.html. Open it in a browser after a run; it lists the
classes, the per class results and the failure detail.

## Total count

The full JVM suite contains 117 tests across 18 test classes.

## Key takeaways

- Pure JVM tests cover the domain and scoring logic.
- Robolectric tests cover Room, LiveData, lifecycle and network behaviour.
- The screenshot tests render real views in both themes.
- No instrumented tests are shipped in this repository.
