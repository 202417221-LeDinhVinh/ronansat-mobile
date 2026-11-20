# Phase 1: project skeleton, resources, design system, Kotlin domain

Read `AGENTS.md`, `PLAN.md`, `DESIGN.md` first.

## Deliverables

1. **Gradle**
   - Generate the wrapper with `C:\Users\MHC\android-toolchain\gradle-8.11.1\bin\gradle.bat wrapper --gradle-version 8.11.1`
     (create `settings.gradle.kts` first). Commit-ready `gradlew`, `gradlew.bat`, `gradle/wrapper/*`.
   - `gradle/libs.versions.toml` with every version used in all phases: AGP 8.7.3, Kotlin 2.0.21,
     KSP 2.0.21-1.0.28, core-ktx 1.15.0, appcompat 1.7.0, material 1.12.0, constraintlayout 2.2.0,
     activity-ktx 1.9.3, fragment-ktx 1.8.5, lifecycle 2.8.7 (viewmodel-ktx, livedata-ktx, runtime-ktx,
     common-java8), navigation 2.8.5 (fragment-ktx, ui-ktx, safe-args plugin), room 2.6.1 (runtime, ktx,
     compiler, testing), datastore-preferences 1.1.1, coroutines 1.9.0 (android, test), recyclerview 1.3.2,
     swiperefreshlayout 1.1.0, retrofit 2.11.0 + converter-moshi, moshi 1.15.1 (kotlin + codegen via KSP),
     okhttp 4.12.0 (logging-interceptor, mockwebserver), coil 2.7.0, paho mqttv3 1.2.5, splashscreen 1.0.1,
     junit 4.13.2, robolectric 4.14.1, androidx test core 1.6.1, arch core-testing 2.2.0, truth 1.4.4.
   - Root `build.gradle.kts` with `apply false` plugins; `app/build.gradle.kts` with namespace
     `com.ronansat.mobile`, compileSdk 35, minSdk 24, targetSdk 35, versionName "1.0", JVM target 17,
     `buildFeatures { dataBinding = true; viewBinding = true; buildConfig = true }`, plugins
     android application, kotlin android, kotlin-kapt, ksp, navigation safe args (kotlin),
     `buildConfigField("String", "QUESTIONS_BASE_URL", ...)` per PLAN.md,
     `testOptions.unitTests.isIncludeAndroidResources = true`, lint `abortOnError = true`.
     Add ALL dependencies now (later phases use them).
   - `gradle.properties`: `android.useAndroidX=true`, `kotlin.code.style=official`,
     `org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8`, `android.nonTransitiveRClass=true`.

2. **Design system resources** exactly per `DESIGN.md` Â§1â€“Â§3:
   `values/colors.xml`, `values-night/colors.xml`, `values/dimens.xml`, `values-sw600dp/dimens.xml`,
   `values/type.xml` (text appearances), `values/themes.xml` + `values-night/themes.xml`
   (`Theme.RonanSat`, `Theme.RonanSat.Splash`, dialog overlay), `values/styles.xml` (all widget styles
   listed in DESIGN Â§3), `res/font/dm_sans.xml` + `res/font/bricolage_grotesque.xml` font families
   using the TTFs copied from `design/fonts/` into `res/font/` (rename to lowercase resource names).
   Convert `design/logo.svg` to `res/drawable/ic_logo.xml` vector drawable (keep paths; viewport from
   the svg viewBox). Adaptive launcher icon (`mipmap-anydpi-v26/ic_launcher.xml` + round) using the
   logo foreground on `paper_bg` background. Material-style rounded vector icons for: home, practice,
   history, error log, question bank, live, native lab, settings, about, logout, flag, timer, share,
   check, close, arrow back/forward, menu, sync.

3. **Other resources**: `strings.xml` (app name "RonanSAT", every screen title and label in PLAN.md,
   sentence case), `plurals.xml` (questions, tests, minutes), `arrays.xml` (sections, difficulties).

4. **Manifest**: application class `.RonanSatApp`, `android:theme="@style/Theme.RonanSat"`,
   permissions INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS. For now declare only a
   `MainActivity` launcher activity that shows a simple placeholder layout built from the design
   styles (phase 2 replaces it). Comment every manifest element with what it does (syllabus Ch4).

5. **Kotlin domain** (package layout from PLAN.md):
   - `domain/model`: `enum class Section(displayName)` READING_WRITING/MATH; `enum class Domain`
     (8 domains, each with its Section); `enum class Difficulty`; `enum class QuestionType`;
     `data class Question`; `data class AnswerChoice`; `data class Attempt`; `data class ScoreReport`
     (+ `DomainScore`); `sealed interface UiState<out T>` (Loading, Success, Empty, Error);
     `sealed class Result<out T>` with `map`, `onSuccess`, `onFailure`, `getOrNull`.
   - `domain/scoring/ScoreCalculator`: interface `Scorer` + `object` implementation. Raw score per
     section, scaled score 200â€“800 per section using a documented linear-with-difficulty-weight
     formula (easy 1.0, medium 1.3, hard 1.6), total 400â€“1600, per-domain accuracy, accuracy %.
     Uses default + named params, higher-order function for weighting, `inline` helper, extension
     functions (Ch2).
   - `util/Extensions.kt` (e.g. `Int.toPercent()`, `Long.formatAsTimer()` -> "mm:ss",
     `List<T>.chunkedForGrid()`, `String.isValidEmail()`), `util/AppLogger.kt` (object wrapping
     `android.util.Log` with tag "RonanSAT", debug-only via BuildConfig.DEBUG).
   - `util/KotlinBasics.kt`: a documented showcase (Ch1â€“3) used by the About screen later:
     val/var, null safety (`?.`, `?:`, `!!` avoided), `when`, ranges, loops, collections
     (`filter/map/groupBy/fold`), string templates, `data class copy`, destructuring, `object`,
     `companion object` factory, interface + abstract class + inheritance (`open`/`override`),
     generics with a bound, `lateinit`, `by lazy`, scope functions (`let/apply/also/run/with`).
     Expose `fun describe(): List<String>` returning each demonstrated concept with its computed
     output so it can be displayed.
   - `RonanSatApp : Application` with a simple `AppContainer` (lazy properties, filled in later phases).

6. **Data**: `app/src/main/assets/questions.json`, at least **40 original SAT-style questions**
   (20 Reading and Writing across its 4 domains, 20 Math across its 4 domains, mixed difficulty,
   at least 8 STUDENT_RESPONSE math questions, at least 4 math questions with an `imageUrl` from
   `https://placehold.co/600x300/png?text=<url-encoded figure label>`). Each has a real explanation.
   Answers must be correct; double-check every math answer. Reading questions need a short original
   passage. Plus `domain/model/QuestionParser` (org.json based, no extra libs) that parses it.

7. **Unit tests** (`app/src/test/...`): `ScoreCalculatorTest` (at least 8 meaningful cases:
   all correct â†’ 1600, all wrong â†’ 400, weighting, per-domain accuracy, empty input), `ExtensionsTest`,
   `KotlinBasicsTest`, `QuestionParserTest` (Robolectric, reads the real asset: count â‰¥ 40, every
   domain present, every MULTIPLE_CHOICE has 4 choices and its correctAnswer is one of them,
   every STUDENT_RESPONSE answer parses as a number or fraction).

## Done when

`powershell -File tools\build.ps1` (bash timeout 1500000) prints BUILD SUCCESSFUL. Then write
the `## Phase report`.

