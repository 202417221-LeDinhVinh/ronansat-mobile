# Kotlin basics, Android and the language toolbox (syllabus chapters 1–3)

This document explains the language foundation of RonanSAT Mobile. Chapter 1 covers what Kotlin and
Android mean in *this* project, the SDK levels we compile against, and the `Build.VERSION` information
shown on the About screen. It then walks through **every** concept demonstrated in
`app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:9-346`. Chapter 2 covers functions:
default and named arguments, extension functions, higher-order functions, lambdas, `inline`, and the
`resultOf` helper. Chapter 3 covers classes: data classes, enums with properties, sealed hierarchies,
objects, companion objects, interfaces, inheritance and generics.

The teaching trick used by the app is that the language showcase is not a dead list. `KotlinBasics.describe()`
actually *runs* the code and stores the computed output in a `Concept`, and the About screen renders
that list with a RecyclerView. You can point at the phone and say "this line on screen was produced by
the `fold` on line 101".

![About screen, light theme](images/about-light.png)

## Chapter 1: Kotlin and Android in this project

### What Kotlin is here

Kotlin is the primary language for the app; a small C library (`native-lib.c`) is also compiled for
chapter 12. The Gradle plugin
`org.jetbrains.kotlin.android` (alias `kotlin.android` in
`gradle/libs.versions.toml:75-80`) compiles every `.kt` file under `app/src/main/java`. Kotlin runs on
the JVM, is null-safe by default, and interoperates with Java Android libraries such as
`AppCompatActivity`, `RecyclerView` and Eclipse Paho. The project deliberately avoids Jetpack Compose:
the UI is XML layouts plus Kotlin view code (`PLAN.md:12`), so Kotlin is used for view binding,
listeners, coroutines and domain logic.

The build pins Kotlin **2.0.21** (`gradle/libs.versions.toml:3`), with JVM target 17
(`app/build.gradle.kts:48-50`). That matters because Kotlin 2.x enables `enum class .entries` and
`data object`, both of which the app uses.

### What Android is here

Android supplies the runtime: an `Application`, activities, fragments, a `Context`, the lifecycle,
resources and `Logcat`. The single module `:app` is declared in `settings.gradle.kts:17-18` and the
namespace/application id is `com.ronansat.mobile` (`app/build.gradle.kts:10-15`).

### The three SDK numbers

| Setting | Value | Where | Why |
|---|---|---|---|
| `minSdk` | 24 (Android 7.0) | `app/build.gradle.kts:16` | Oldest device we promise to run on; below this the APK will not install. |
| `targetSdk` | 35 | `app/build.gradle.kts:17` | The API behaviour the app opts into; governs permission and background rules. |
| `compileSdk` | 35 | `app/build.gradle.kts:11` | API level the compiler links against; does not change runtime behaviour. |

```kotlin
// Source: app/build.gradle.kts:9-19
android {
    namespace = "com.ronansat.mobile"
    compileSdk = 35
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "com.ronansat.mobile"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
```

Line-by-line: `namespace` is the Kotlin/Java package generated for `R` and `BuildConfig`;
`compileSdk = 35` gives us Android 15 APIs at compile time; `ndkVersion` is needed for chapter 12's C
code; `applicationId` is the install identity on the device; `minSdk = 24` sets the floor;
`targetSdk = 35` declares we follow current platform behaviour; `versionCode` is the integer used for
updates and `versionName` is the human string later read by About.

Why this combination? The app uses `ActivityResultContracts.PickVisualMedia` and
`registerForActivityResult`, which need modern AndroidX but still work back to API 24. Code that needs
a newer API is guarded, for example `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` before
requesting `POST_NOTIFICATIONS` in
`app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt:126-136`.

### `Build.VERSION` on the About screen

The About screen reads the device at runtime and formats it with a string resource:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:45-51
        binding.aboutVersion.text = getString(R.string.about_version, BuildConfig.VERSION_NAME)
        binding.aboutDevice.text = getString(
            R.string.about_device,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT,
            Build.MODEL,
        )
```

`BuildConfig.VERSION_NAME` is generated from `versionName` in Gradle. `Build.VERSION.RELEASE` is the
user-facing Android version ("14"), `Build.VERSION.SDK_INT` is the integer used for checks (34), and
`Build.MODEL` is the device model. The format string is
`Android %1$s (API %2$d) on %3$s` in `app/src/main/res/values/strings.xml:177`. This is the difference
between *compile-time* constants (the SDK numbers above) and *runtime* device facts (`Build.VERSION`).

### The `KotlinBasics` showcase, concept by concept

`KotlinBasics` is an `object` singleton (chapter 3) whose `describe()` function builds a `List<Concept>`.
Each `Concept` is a `data class` with `chapter`, `title`, `code` and `output`
(`app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:11-16`). The `code` field is a literal
string that documents the snippet; the `output` field is computed from real variables on the lines
just above it. The About screen shows both (`AboutActivity.kt:53`).

The full tour is summarised in this table. "Source" is the line where the real code runs; "Output"
is the string stored in the `Concept`.

| # | Concept | Source line | Computed output |
|---|---|---|---|
| 1 | `val` vs `var` | `KotlinBasics.kt:25-33` | `total = 15, base = 10` |
| 2 | Null safety (`?:`, `?.let`) | `KotlinBasics.kt:35-43` | `fallback = guest, length = 0` |
| 3 | `when` with ranges | `KotlinBasics.kt:45-57` | `score 87 -> grade B` |
| 4 | `for` loop over a range | `KotlinBasics.kt:59-68` | `sum 1..5 = 15` |
| 5 | `while` loop | `KotlinBasics.kt:70-81` | `5! = 120` |
| 6 | `filter` + `map` | `KotlinBasics.kt:83-90` | `even squares = [4, 16, 36]` |
| 7 | `groupBy` | `KotlinBasics.kt:92-99` | words keyed by length |
| 8 | `fold` | `KotlinBasics.kt:101-107` | `product = 24` |
| 9 | `sortedByDescending` | `KotlinBasics.kt:109-115` | `[1550, 1340, 1200]` |
| 10 | String templates | `KotlinBasics.kt:117-125` | `RonanSAT v3 has 8 letters` |
| 11 | Ranges and progressions | `KotlinBasics.kt:127-133` | `odds = [1, 3, 5, 7, 9]` |
| 12 | Default and named arguments | `KotlinBasics.kt:135-142` | `Hello, student / Hi, Ada` |
| 13 | Extension function | `KotlinBasics.kt:144-150` | `shouted = RONAN!` |
| 14 | Higher-order function + lambda | `KotlinBasics.kt:152-158` | `doubled twice = 12` |
| 15 | `inline` function | `KotlinBasics.kt:160-166` | `traced value = 42` |
| 16 | `vararg` parameters | `KotlinBasics.kt:168-174` | `vararg sum = 12` |
| 17 | Data class `copy` + destructuring | `KotlinBasics.kt:176-184` | `Ada is 20, copy age 21` |
| 18 | Enum with properties | `KotlinBasics.kt:186-193` | `selected HARD, weights ...` |
| 19 | Sealed class + exhaustive `when` | `KotlinBasics.kt:195-202` | `rectangle area = 12.0` |
| 20 | Object singleton | `KotlinBasics.kt:204-213` | `counter value = 2` |
| 21 | Companion object factory | `KotlinBasics.kt:215-221` | `token = token-7` |
| 22 | Interface, abstract class, override | `KotlinBasics.kt:223-230` | `Hello, Ada (student)` |
| 23 | `open` class and override | `KotlinBasics.kt:232-239` | `dog says Woof!` |
| 24 | Generics with upper bound | `KotlinBasics.kt:241-247` | `larger = 9` |
| 25 | `lateinit` | `KotlinBasics.kt:249-257` | `endpoint = https://ronansat.app` |
| 26 | `by lazy` | `KotlinBasics.kt:259-266` | `banner = RonanSAT` |
| 27 | Scope functions | `KotlinBasics.kt:268-277` | `run = 8, with = 3` |

Let us open the most instructive ones.

**Variables and null safety.** `val` cannot be reassigned, `var` can; this is the default way Kotlin
reduces bugs. Nullable types require `?`, and the Elvis operator supplies a fallback:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:25-42
        val base = 10
        var total = base
        total += 5
        concepts += Concept(
            chapter = 1,
            title = "val and var",
            // ...
        val nickname: String? = null
        val fallback = nickname ?: "guest"
        val nicknameLength = nickname?.let { it.length } ?: 0
```

Line-by-line: `total += 5` changes a `var` (illegal for `val`); `nickname ?: "guest"` returns the right
side because the left is null; `nickname?.let { ... }` only runs the lambda when non-null, and the
second `?: 0` supplies the fallback, so `nicknameLength` is `0`, not a crash.

**Control flow.** `when` works as an expression with ranges (`in 90..100`) at
`KotlinBasics.kt:45-51`.
`for (i in 1..5)` iterates an `IntRange` at `KotlinBasics.kt:59-62`.
`while` multiplies down from 5 at `KotlinBasics.kt:70-75`.
These are the same constructs used elsewhere: the score calculator uses a
`for` loop over section questions (`ScoreCalculator.kt:93-99`) and `when` is the backbone of sealed
class handling (chapter 3).

**Collections.** `filter` keeps even numbers, `map` squares them (lines 83–84); `groupBy` keys words by
length (line 93); `fold(1)` accumulates a product (line 101); `sortedByDescending` orders scores
(line 109). `(1..10 step 2).toList()` (line 127) demonstrates a progression. These are library
extension functions on `Iterable`, which is why they read like a pipeline.

**String templates.** `"$app v$version has ${app.length} letters"` (line 119) shows both a simple
`$name` substitution and an expression in braces. The app's own strings use the Android equivalent,
positional format arguments such as `%1$s` in `strings.xml`.

## Chapter 2: Functions

### Default and named arguments

`greet` has defaults for both parameters:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:338-338
private fun greet(name: String = "student", greeting: String = "Hello"): String = "$greeting, $name"
```

Called as `greet()` it returns "Hello, student"; called as `greet(name = "Ada", greeting = "Hi")`
(lines 135–136) it returns "Hi, Ada". Named arguments make call sites self-documenting and let you skip
earlier parameters. The same idea is used by `ScoreCalculator.score`, whose third argument
`weightOf` has a default lambda (`ScoreCalculator.kt:39-43`), and by `TestTimer`, whose `onTick` and
`onFinish` callbacks default to no-ops (`TestTimer.kt:14-18`).

### Extension functions

An extension adds a function to an existing type without subclassing it. The app's showcase is:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:340-340
private fun String.shout(): String = uppercase() + "!"
```

so `"ronan".shout()` returns `"RONAN!"` (line 144). The production extension file holds the ones the
app really uses:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/Extensions.kt:10-20
fun Int.toPercentOf(total: Int): Int {
    if (total <= 0) return 0
    return (this * 100.0 / total).roundToInt()
}
// ...
fun Double.toPercentString(): String =
    String.format(Locale.US, "%.1f%%", this * 100)
```

Inside an extension, `this` is the receiver. `toPercentOf` guards against dividing by zero or a
negative total; `toPercentString` formats a 0.0–1.0 ratio with one decimal. The same file also defines
`Long.formatAsTimer()` (lines 26–36), used by the test screen to show `mm:ss`, `String.isValidEmail()`
(line 44), used by `LoginValidator`, and a generic `List<T>.second()` (lines 50–53) that throws a
clear `IllegalArgumentException` when the list is too short. Extension functions are compiled as
static methods with the receiver as the first argument, so there is no runtime cost.

### Higher-order functions and lambdas

A higher-order function takes a function as a parameter or returns one. `applyTwice` calls its
`operation` lambda twice:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:342-342
private fun applyTwice(value: Int, operation: (Int) -> Int): Int = operation(operation(value))
```

`(Int) -> Int` is a function type; the trailing lambda `{ it * 2 }` in `applyTwice(3) { it * 2 }` is
passed as that argument. The real scoring code uses the same pattern: `ScoreCalculator.score` accepts
`weightOf: (Question) -> Double` and calls it for each question
(`app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:93-98`). The interface
method `score` delegates with a lambda that reads `it.difficulty.weight` (`ScoreCalculator.kt:28-33`).
Collection functions such as `filter` and `map` (`KotlinBasics.kt:84`), `fold` (`KotlinBasics.kt:101`)
and `count` (`ScoreCalculator.kt:63`) are also higher-order.

### `inline`

`trace` is marked `inline`, which asks the compiler to paste the function body at each call site
instead of creating a function object and invoking it:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:344-344
private inline fun <T> trace(label: String, block: () -> T): T = block()
```

The production `scaledFor` is also `inline`
(`app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:82-87`). Inlining matters for
small functions that take lambdas: it removes the lambda allocation and the virtual call. The
trade-off is code size, so it is used only for these tiny helpers, not for large functions.

### `resultOf` and generic helpers

The app defines its own small `Result<T>` type rather than using `kotlin.Result`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/model/Result.kt:58-62
inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.Success(block())
} catch (throwable: Throwable) {
    Result.Failure(throwable)
}
```

`resultOf` turns a throwing block into a value. The extension functions `map`, `onSuccess`,
`onFailure`, `getOrNull` and `getOrDefault` (`Result.kt:16-52`) let callers chain behaviour without
`if`/`else`. `map` and the two "on" helpers are `inline` for the same reason as `trace`: they accept
lambdas. Note that `Result` itself is generic and `Failure` is `Result<Nothing>` — chapter 3 explains
why `Nothing` is useful.

## Chapter 3: Classes and objects

### Data classes

A `data class` generates `equals`, `hashCode`, `toString`, `copy` and component destructuring from
its primary constructor. `Question` is the central one:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/model/Question.kt:18-31
data class Question(
    val id: String,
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
) {
```

Defaults on the last three parameters let a student-response question omit choices. The KDoc also
marks `Syllabus: Ch3 Classes and objects` (line 16). `AnswerChoice` (lines 9–12), `Attempt`
(`Attempt.kt:7-14`), `DomainScore` and `ScoreReport` (`ScoreReport.kt:7-27`) and the demo `DemoUser`
(`KotlinBasics.kt:328`) follow the same pattern.
Destructuring `val (userName, userAge) = user` and
`user.copy(age = userAge + 1)` are shown at `KotlinBasics.kt:177-178`.

### Enums with properties

An enum can carry state. `Difficulty` attaches a scoring weight:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/model/Difficulty.kt:7-11
enum class Difficulty(val weight: Double) {
    EASY(1.0),
    MEDIUM(1.3),
    HARD(1.6),
}
```

The score calculator reads `question.difficulty.weight` (lambda at `ScoreCalculator.kt:32`), so a hard
question contributes 1.6 times as much as an easy one. `Section` stores a `@StringRes labelRes`
(`Section.kt:10-13`), `Domain` stores both a `Section` and a label (`Domain.kt:10-22`), and
`LiveMessageType` stores a wire value plus a companion lookup (`LiveMessage.kt:9-17`). The demo
`DemoLevel` (`KotlinBasics.kt:283-286`) and `DemoLevel.entries.joinToString` (line 187) show that
Kotlin 2.x `entries` replaces the older `values()`.

### Sealed hierarchies

A sealed class or sealed interface restricts subclasses to the same file/package, which makes `when`
exhaustive — the compiler tells you if a branch is missing. The app has six real sealed types in
production code:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/model/UiState.kt:7-12
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}
```

Because `T` is declared `out`, `UiState` is covariant: `UiState<Nothing>` can be used where
`UiState<String>` is expected, because `Nothing` is a subtype of every type — that is why the
stateless cases use it. `Result<T>` (`Result.kt:7-10`) is a sealed class with `Success` and `Failure`.
`ConnectionState`
(`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:26-31`) has `Disconnected`,
`Connecting`, `Connected` and `Error`, and the live-room screen handles all four in a `when`
(`LiveRoomFragment.kt:73-77`). The three list-item sealed types let an adapter choose a layout per
row: `ResultListItem` (`ResultListItem.kt:11`), `ErrorListItem` (`ErrorLogFragment.kt:142-145`) and
`QbItem` (`QuestionBankFragment.kt:163-166`). The demo `DemoShape` at `KotlinBasics.kt:288-296` shows
the same idea with `Circle` and `Rectangle`.

```mermaid
classDiagram
    class UiState~T~ {
        <<sealed interface>>
    }
    UiState <|-- Loading
    UiState <|-- Empty
    UiState <|-- Success
    UiState <|-- Error
    class Result~T~ {
        <<sealed class>>
    }
    Result <|-- SuccessValue
    Result <|-- Failure
```

### Objects and companion objects

An `object` is a lazily created, thread-safe singleton — useful for stateless helpers so no instance
needs to be passed around. Production examples include `ScoreCalculator` (`ScoreCalculator.kt:22`),
`PracticeFilter` (`PracticeFilter.kt:12`), `LoginValidator` (`LoginValidator.kt:21`), `AppLogger`
(`AppLogger.kt:10`), `LifecycleEventLog` (`LifecycleEventLog.kt:8`) and `BindingAdapters`. The demo
`DemoCounter` (`KotlinBasics.kt:319-322`) proves there is exactly one copy of its mutable `value`.

A `companion object` is the singleton attached to a class; it can access private constructors, which
makes it a natural factory:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:330-334
private class DemoSession private constructor(val token: String) {
    companion object {
        fun create(seed: Int): DemoSession = DemoSession("token-$seed")
    }
}
```

Real uses include `RonanSatDatabase.getInstance` (`RonanSatDatabase.kt:26-30`), `LiveMessage.parse`
(`LiveMessage.kt:37-55`), `FullscreenImageDialog.show`, and the constants in `MainActivity`
(`MainActivity.kt:176-179`) and `Question.companion` (`Question.kt:52-54`).

### Interfaces and inheritance

An interface is a contract. `Scorer` declares one method:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:14-22
interface Scorer {
    fun score(questions: List<Question>, answers: Map<String, String>): ScoreReport
}
// ...
object ScoreCalculator : Scorer {
```

Because `ScoreCalculator` implements `Scorer`, any code that only needs scoring can depend on the
interface. The demo `DemoGreeter`/`DemoPerson`/`DemoStudent` at `KotlinBasics.kt:298-309` shows an
interface implemented by an abstract class and then by a concrete subclass.

Inheritance is used by the lifecycle logging bases: `LifecycleLoggingActivity` extends
`AppCompatActivity` and `LifecycleLoggingFragment` extends `Fragment`
(`app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingActivity.kt:12`,
`LifecycleLoggingFragment.kt:16`). Every screen class then extends these bases and inherits the
logging overrides. Kotlin classes are `final` by default, so the demo `open class DemoAnimal` and
`override fun speak()` (`KotlinBasics.kt:311-317`) show what must be declared to allow subclassing.

### Generics

Generics keep types safe while allowing reuse. `Result<out T>` and `UiState<out T>` are generic; the
helper `largerOf` is generic with an upper bound:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:336-336
private fun <T : Comparable<T>> largerOf(first: T, second: T): T = if (first >= second) first else second
```

`<T : Comparable<T>>` means "any type that can be compared with itself", so `>=` is legal and the
return type is exactly `T`, not `Any`. The same idea appears in `Extensions.kt:50` (`List<T>.second()`),
in `Result.map` (`Result.kt:16`) and in the ViewModel factories where `create(modelClass, extras)` builds a
`SavedStateHandle` and casts to the requested ViewModel type (`TestFragment.kt:37-44`).

### Two final language details

`lateinit` (`KotlinBasics.kt:324-326`) declares a non-null `var` that will be assigned before first
use — the app uses `private lateinit var binding` in activities and fragments (for example
`AboutActivity.kt:27`). `by lazy` (`KotlinBasics.kt:259-266`) defers a `val` computation until it is
first read; `RonanSatApp.container` and every repository inside `AppContainer` use `by lazy`
(`RonanSatApp.kt:38-42`, `RonanSatApp.kt:55-88`). The scope functions `apply`, `also`, `run` and `with`
(`KotlinBasics.kt:268-277`) change what this or `it` refers to in a small block; the app uses them in
intent building (`AboutActivity.kt:67-69`) and when constructing views (`TestFragment.kt:207-211`).

## How to demo this

1. Launch the app, sign in, open the drawer and tap **About**.
2. Show the device line: "Android … (API …) on …" comes from `Build.VERSION` in `AboutActivity.kt:46-51`.
3. Scroll the "Kotlin concepts in this app" list. Point at the `fold` row (`product = 24`) and open
   `KotlinBasics.kt:101-107`; point at the sealed class row and open `KotlinBasics.kt:288-296`.
4. Demonstrate a default/named argument by calling `greet()` and `greet(name = "Ada", greeting = "Hi")`
   in the `KotlinBasicsTest` unit test output, or just read `KotlinBasics.kt:135-142` aloud.
5. Show `ScoreCalculatorTest` output to prove that the `weightOf` lambda changes the score.
6. In Logcat, filter for tag `RonanSAT` (written by `AppLogger`) to see lifecycle rows stamped with the
   class name from the logging base classes.

## Questions the lecturer may ask

**1. Why is Kotlin the language rather than Java?**
Kotlin is the first-class language for Android with Gradle (`kotlin.android` plugin, version 2.0.21 in
`gradle/libs.versions.toml:3`). It gives null safety, data classes and extension functions that keep
the domain layer short. It interoperates with every Java Android API we use, such as `AppCompatActivity`.

**2. What is the difference between `minSdk`, `targetSdk` and `compileSdk` here?**
`compileSdk = 35` is what the compiler sees, `targetSdk = 35` declares the behaviour we opt into, and
`minSdk = 24` is the oldest installable device (`app/build.gradle.kts:11-17`). They are independent
numbers; changing one does not change the others.

**3. How does the app read the Android version at runtime?**
`AboutActivity` reads `Build.VERSION.RELEASE`, `SDK_INT` and `Build.MODEL` and formats them with
`R.string.about_device` (`AboutActivity.kt:46-51`). `Build.VERSION.SDK_INT` is also used for permission
guards in `SettingsFragment.kt:126`.

**4. Why is `KotlinBasics` an `object`?**
It holds no state and is only needed as a namespace for `describe()`. An `object` is a lazy thread-safe
singleton, so the About screen can call `KotlinBasics.describe()` without constructing anything.

**5. What does `inline` actually do in `scaledFor`?**
It asks the compiler to substitute the function body at the call site. Because the function is small
and takes a lambda (`weightOf`), this avoids allocating a function object on every call
(`ScoreCalculator.kt:82-87`).

**6. Why use a sealed `UiState` instead of a plain enum?**
Each state can carry different data: `Success<T>` holds a value, `Error` holds a message and a
`Throwable`, while `Loading` and `Empty` hold nothing (`UiState.kt:7-12`). A `when` over a sealed type is
exhaustive, so a new state forces every screen to handle it.

**7. Give one real extension function and explain the receiver.**
`Int.toPercentOf(total)` in `Extensions.kt:10-13`. Inside it, `this` is the integer being converted;
it returns 0 for a non-positive total and otherwise rounds `this * 100.0 / total`.

**8. What is `resultOf` for?**
It converts an exception thrown by a block into a `Result.Failure` value instead of letting it crash
(`Result.kt:58-62`).
Callers can then use `map`, `getOrNull` or `getOrDefault` (`Result.kt:16-52`) to handle both cases
uniformly.

**9. How are data classes useful in the scoring flow?**
`Question` carries all fields of one item (`Question.kt:18-31`); `ScoreReport` and `DomainScore`
carry the computed result (`ScoreReport.kt:7-27`). `copy` is used in the demo (`KotlinBasics.kt:178`)
and in the result adapter to toggle an expanded row (`ResultAdapter.kt:148`).

**10. Where is inheritance in the running app?**
`MainActivity`, `AboutActivity`, `LoginActivity` and `SplashActivity` all extend
`LifecycleLoggingActivity`, and every fragment extends `LifecycleLoggingFragment`. They inherit the
`onCreate`/`onStart`/… overrides that log each callback (`LifecycleLoggingActivity.kt:17-56`).

## Key takeaways

- Kotlin 2.0.21 with JVM target 17 is the primary app language (a C library is also compiled for
  chapter 12); XML Views, not Compose, hold the UI.
- `compileSdk` and `targetSdk` are 35 and `minSdk` is 24; `Build.VERSION` reads the *device* at runtime.
- `KotlinBasics.describe()` runs real snippets and feeds the About screen, so the demo is verifiable.
- Extensions (`toPercentOf`, `formatAsTimer`, `isValidEmail`) add behaviour without subclassing.
- Higher-order functions and lambdas drive scoring: `weightOf: (Question) -> Double`.
- Sealed types (`UiState`, `Result`, `ConnectionState`) make `when` exhaustive and model "one of".
- `object` singletons hold stateless helpers; `companion object` provides factories and constants.
- Generics with bounds (`<T : Comparable<T>>`, `Result<out T>`) keep call sites type-safe.
