# Overview of RonanSAT Mobile

RonanSAT Mobile is a native Android practice application for the SAT. It is a **separate app** from
the web platform at `learn.ronansat.com`: there is no shared backend, no shared login and no shared
database. The app exists to give a student a self-contained, offline-capable SAT practice tool and
to demonstrate every chapter of the IT4785E Mobile Programming syllabus in real, shipping code.

## What the app does

- Stores an original, synthetic question bank of 48 SAT-style questions (24 Reading and Writing,
  24 Math) covering all eight public SAT domains and three difficulties. The two bundled feeds are
  `app/src/main/assets/questions_rw.json` and `app/src/main/assets/questions_math.json`.
- Lets a student configure a practice test by section, domain, difficulty and question count, with
  an optional countdown timer.
- Presents one question at a time, records answers (multiple choice or typed student response),
  supports mark-for-review and a grid navigator.
- Scores the attempt with a weighted, section-aware scale: each section is scaled to the 200-800 range on a 10-point grid (EASY 1.0 / MEDIUM 1.3 / HARD 1.6, Difficulty.kt:7-11); the overall score is the sum of the two sections (400-1600). Per-domain accuracy is shown for each domain with questions.
- Keeps a history of attempts in a local Room database, with swipe-to-delete and an undo Snackbar.
- Collects every wrong answer into an error log grouped by domain.
- Browses the question bank fetched over HTTPS with Retrofit and shows diagrams with Coil.
- Joins a live room over public MQTT to receive announcements, countdowns and chat.
- Computes score scaling and statistics in native C code through JNI.
- Stores the local profile and settings in DataStore Preferences.

## Who it is for

- Students preparing for the SAT who want short, self-paced practice sets.
- Students in IT4785E Mobile Programming who need a complete, readable Android codebase to study
  and present to the lecturer.

## Feature and screen inventory

| Screen | Activity / Fragment | Purpose |
|---|---|---|
| Splash | `SplashActivity` | Branding, then routes to Login or Main based on the saved session |
| Login | `LoginActivity` | Name + email form, validation, remember me; local-only profile |
| Main shell | `MainActivity` | AppBar, navigation drawer, bottom navigation, NavHost, offline banner |
| Home | `HomeFragment` | Greeting, stat tile row, domain list, quick-start buttons |
| Practice setup | `PracticeSetupFragment` | Section, domains, difficulty, count, timed toggle |
| Test | `TestFragment` | One question at a time, timer, options, mark for review, navigator grid |
| Result | `ResultFragment` | Score, per-domain table, review list (multi view type) |
| History | `HistoryFragment` | Past attempts, swipe-to-delete |
| Error log | `ErrorLogFragment` | Wrong answers grouped by domain |
| Question bank | `QuestionBankFragment` | Browse fetched questions, images, grid/list toggle |
| Live room | `LiveRoomFragment` | MQTT join, announcements, countdown, chat |
| Native lab | `NativeLabFragment` | NDK/JNI score scaling and statistics |
| Settings | `SettingsFragment` | Dark mode, daily goal, clear data, permission request |
| About | `AboutActivity` | App/device/Kotlin info, implicit intents |

## Screens at a glance

Each image below is a committed copy of a Robolectric screenshot from `docs/images/`. The screenshot
test renders the same layouts in light and dark mode; the light copies are shown here. There is no
splash capture because the splash is only the logo on the paper background.

| Screen | Screenshot | What you see |
|---|---|---|
| Login | ![Login screen](images/login-light.png) | Logo, welcome headline, two outlined fields, remember-me box, gold continue button |
| Home | ![Home screen](images/home-light.png) | Time-of-day greeting, four stat tiles, eight domain rows with peach/sky tags, two quick-start buttons |
| Practice setup | ![Practice setup screen](images/practice-light.png) | Section radios, difficulty chips, domain checkboxes, count slider, timed toggle, match preview |
| Test (multiple choice) | ![Test multiple choice screen](images/test-mc-light.png) | Question counter, timer, serif passage, four choice cards, flag and navigator buttons |
| Test (student response) | ![Test student response screen](images/test-sr-light.png) | Math prompt with a diagram and an EditText instead of choice cards |
| Result | ![Result screen](images/result-light.png) | Score ring, per-domain table, question review list, footer actions |
| History | ![History screen](images/history-light.png) | Attempt rows with date and score; swipe a row to delete it |
| Error log | ![Error log screen](images/errorlog-light.png) | Filter chips and wrong answers grouped under domain headers |
| Question bank | ![Question bank screen](images/questionbank-light.png) | Searchable, pull-to-refresh list or grid of questions with diagrams |
| Live room | ![Live room screen](images/liveroom-light.png) | Room code field, connect button, connection state and multi-type message list |
| Native lab | ![Native lab screen](images/nativelab-light.png) | JNI greeting, C-versus-Kotlin benchmark table, run button |
| Settings | ![Settings screen](images/settings-light.png) | Dark mode, timer visibility, notifications, daily goal, lifecycle log, clear data |
| About | ![About screen](images/about-light.png) | App, device and Kotlin facts plus share, website and email actions |

## Main user journeys

1. First launch: `SplashActivity` reads DataStore; because no profile exists it opens `LoginActivity`.
   After sign-in, `LoginActivity` writes the profile and starts `MainActivity` with `CLEAR_TASK`.
2. Home shows the greeting, a stat tile row (Questions, Reading and Writing, Math, eight domains) and the quick-start buttons.
3. Practice setup filters the local bank and navigates to `TestFragment` with Safe Args.
4. Test records answers in `TestViewModel`, persists them — including the remaining countdown
   seconds — through `SavedStateHandle`, and on finish calls `AttemptRepository.saveAttempt`, which
   writes `attempts` and `answer_records` in one Room transaction and emits an `Event<Long>` that
   navigates to `ResultFragment`.
5. Result recomputes the report from the saved attempt and lists each question with its verdict.
6. History lists attempts from Room via `Flow`; swipe-to-delete removes the attempt and cascades
   to its answer records.
7. Error log joins `answer_records` to `questions` for rows where `correct = 0`.
8. Question bank syncs the remote JSON into Room and shows diagrams with Coil; on failure it keeps
   the cached rows and shows a Snackbar.
9. Live room connects to `tcp://broker.hivemq.com:1883`, subscribes to `ronansat/live/<room>`,
   and renders announcements, countdowns and chat in a multi-type list.
10. Native lab calls the C library through JNI and compares its output with the Kotlin reference.

## A complete first session, step by step

This walkthrough follows one student from installation to the error log. Each step names the screen,
what is on it, and the classes that run; a lecturer can reproduce it on any debug build.

### 1. Install the app

Build with `powershell -File tools\build.ps1` and install
`app\build\outputs\apk\debug\app-debug.apk`, or press Run in Android Studio with an x86_64 AVD
selected. The package is `com.ronansat.mobile`, version 1.0 (`app/build.gradle.kts:14-19`). Android
installs four activities declared in `app/src/main/AndroidManifest.xml:23-57`, of which
`SplashActivity` is the launcher and `MainActivity` also accepts the `ronansat://practice` deep link.

### 2. Splash

The student sees the logo and app name on the warm paper background. `SplashActivity` installs the
AndroidX splash screen, sets `setKeepOnScreenCondition { false }`, and reads
`session.displayName` from DataStore through the manual container
(`app/src/main/java/com/ronansat/mobile/ui/splash/SplashActivity.kt:24-37`). On a fresh install the
name is blank, so it starts `LoginActivity` and finishes itself. If a profile already exists it goes
straight to `MainActivity`.

### 3. Login

The student sees the welcome headline, the two outlined fields, the remember-me checkbox and a
disabled gold Continue button. `LoginActivity` binds `activity_login.xml` to `LoginViewModel`; two-way
binding keeps `name` and `email` in the ViewModel, and a `TextWatcher` calls `LoginValidator.validate`
on every edit, enabling the button only when both fields are valid
(`app/src/main/java/com/ronansat/mobile/ui/login/LoginActivity.kt:62-80`). Tapping Continue calls
`submit()`, which saves the profile through `SessionStore.save` and starts `MainActivity` with
`FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK` so Back cannot return to the form
(`app/src/main/java/com/ronansat/mobile/ui/login/LoginActivity.kt:82-106`).

### 4. Home shell

The student lands in `MainActivity`: a surface toolbar, a navigation drawer, four bottom-nav items
(Home, Practice, History, Error log) and the home content in a `NavHostFragment`. The navigation
graph's start destination is `homeFragment` (`app/src/main/res/navigation/nav_graph.xml:3-5`).
`MainActivity` connects the toolbar, drawer and bottom nav to the `NavController`, hides bottom nav on
the test screen, and shows the offline banner when `NetworkMonitor` reports no internet
(`app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:51-89`).

`HomeFragment` greets by hour, builds four stat tiles (48 questions, 24 Reading and Writing, 24 Math,
eight domains) and one row per domain with a peach or sky tag
(`app/src/main/java/com/ronansat/mobile/ui/home/HomeFragment.kt:52-79`). "Start practice" jumps
straight to a 10-question timed test; "Custom practice" opens practice setup.

### 5. Practice setup

The student sees section radios, difficulty chips, domain checkboxes, a count slider, a timed toggle
and a live "matches / time limit" preview. `PracticeSetupFragment` defaults to Both, rebuilds the
domain checkboxes when the section changes, and recomputes the preview on every control change
(`app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupFragment.kt:58-106`). The Start button
calls `PracticeFilter.filter` and navigates to the test with five named arguments packed into a
`Bundle` (`app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupFragment.kt:108-123`).

### 6. Test

The student sees question "1 of N", maybe a countdown, the prompt, a serif passage or a diagram, and
either four choice cards or a typed-answer field. `TestFragment` builds `TestViewModel` with a
`SavedStateHandle` made from the arguments, so answers, flags, current index and remaining seconds
survive rotation (`app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:34-46`;
`app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt:53-60`). A `TestTimer` is added as a
lifecycle observer, so it pauses when the screen stops and resumes when it restarts
(`app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:35-46`). The timer text turns danger red
below 60 seconds. The flag button tints gold, and the grid button opens a five-column
`GridLayoutManager` navigator in a bottom sheet.

### 7. Finish

On the last question the Next button reads Finish. `confirmFinish()` shows how many questions are
unanswered and asks for confirmation
(`app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:238-247`). Confirming calls
`finishOnce()`, which runs once, then `TestViewModel.finish()` asks `AttemptRepository.saveAttempt`
to write the attempt row and all answer records inside one `database.withTransaction` block
(`app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt:26-62`). The repository
returns the new id, the ViewModel wraps it in `Event<Long>` and the fragment cancels the timer and
navigates with `action_test_result`.

### 8. Result

The student sees the score ring, the per-domain table and a review list with one row per question.
`ResultFragment` reads the `attemptId` argument with generated Safe Args, and `ResultViewModel`
recomputes the report from the saved answers
(`app/src/main/java/com/ronansat/mobile/ui/result/ResultFragment.kt:32-42`). The multi-type
`ResultAdapter` supplies the score header, the table, the review rows and a footer with "Practice
again", "Review mistakes" and "Share score". The share action is an implicit `ACTION_SEND` intent
(`app/src/main/java/com/ronansat/mobile/ui/result/ResultFragment.kt:78-91`).

### 9. History

The student opens History from the bottom nav and sees one row per finished attempt.
`HistoryViewModel` exposes a Room `Flow`; `HistoryFragment` submits it to a `ListAdapter`
(`app/src/main/java/com/ronansat/mobile/ui/history/HistoryFragment.kt:57-60`). A diff callback computes
which rows changed. Swiping a
row triggers `ItemTouchHelper`: the fragment backs up the attempt and its answers, deletes the row,
and shows a Snackbar whose Undo action calls `repo.restore`
(`app/src/main/java/com/ronansat/mobile/ui/history/HistoryFragment.kt:62-82`). Tapping a row opens that
attempt's Result screen.

### 10. Error log

The student opens Error log and sees wrong answers grouped under domain headers, with section filter
chips at the top. `ErrorLogViewModel` observes `wrongAnswers`, a join of `answer_records` and
`questions`; `ErrorLogFragment` de-duplicates by question id, groups by `Domain` and emits Header and
Row items into a multi-view-type `ListAdapter`
(`app/src/main/java/com/ronansat/mobile/ui/errorlog/ErrorLogFragment.kt:72-85`). Tapping a row opens a
bottom sheet with the prompt, the explanation, an optional diagram and a "Practice these" button that
launches a one-question test (`app/src/main/java/com/ronansat/mobile/ui/errorlog/ErrorLogFragment.kt:87-134`).

The same shell gives access to four more screens after the core session: Question bank pulls the
remote JSON into Room, Live room joins the MQTT topic, Native lab compares C and Kotlin, and Settings
switches night mode. About is reached from the drawer or the overflow menu.

## Tech stack (versions from `gradle/libs.versions.toml` and `app/build.gradle.kts`)

| Layer | Library / tool | Version |
|---|---|---|
| Language | Kotlin | 2.0.21 |
| Build | Android Gradle Plugin | 8.7.3 |
| Build | Gradle wrapper | 8.11.1 |
| JDK | Eclipse Temurin / OpenJDK | 17 |
| SDK | compileSdk / targetSdk | 35 |
| SDK | minSdk | 24 |
| NDK | Android NDK | 27.0.12077973 |
| Native build | CMake | 3.22.1 |
| UI | AndroidX AppCompat | 1.7.0 |
| UI | Material Components | 1.12.0 |
| UI | ConstraintLayout | 2.2.0 |
| UI | RecyclerView | 1.3.2 |
| UI | SwipeRefreshLayout | 1.1.0 |
| Lifecycle | AndroidX Lifecycle | 2.8.7 |
| Navigation | AndroidX Navigation | 2.8.5 |
| Database | Room | 2.6.1 |
| Preferences | DataStore Preferences | 1.1.1 |
| Concurrency | kotlinx.coroutines | 1.9.0 |
| Networking | Retrofit | 2.11.0 |
| Networking | OkHttp | 4.12.0 |
| Serialisation | Moshi | 1.15.1 |
| Images | Coil | 2.7.0 |
| Messaging | Eclipse Paho MQTT v3 | 1.2.5 |
| Splash | AndroidX SplashScreen | 1.0.1 |
| Testing | JUnit4 | 4.13.2 |
| Testing | Robolectric | 4.14.1 |
| Testing | MockWebServer | 4.12.0 (OkHttp) |
| Testing | Truth | 1.4.4 |

## What each syllabus chapter looks like in the app

The chapter documents 05 to 15 are the teaching narrative; this table is the index from a syllabus
topic to something the student can point at on a running phone.

| Chapter | Topic | Where to see it in the app | Read |
|---|---|---|---|
| 1 | Kotlin basics and the Android SDK | About shows `Build.VERSION` facts; `util/KotlinBasics.kt` runs a showcase used by the app | [Kotlin basics](05-kotlin-basics.md) |
| 2 | Kotlin functions | `ScoreCalculator.kt` uses default and named arguments, lambdas and an inline helper; `Extensions.kt` adds extension functions | [Kotlin functions](05-kotlin-basics.md) |
| 3 | Classes and objects | `UiState` sealed class, `Section` and `Difficulty` enums, `Result<T>`, `ScoreCalculator` object singleton and companion objects | [Classes and objects](05-kotlin-basics.md) |
| 4 | App structure and resources | Manifest activities and permissions, `BuildConfig`, colours/dimens/styles/themes, Logcat through `AppLogger` | [Android app structure](06-android-app-structure.md) |
| 5 | Basic GUI | Every XML layout plus the radios, chips, checkboxes, toggle, SeekBar, TableLayout and click listeners on practice setup and native lab | [UI layouts and widgets](07-ui-layouts-widgets.md) |
| 6 | Navigation | Splash/Login/Main/About activities, drawer, bottom nav, `nav_graph.xml`, Safe Args, deep link and custom Back handling in the test | [Navigation](08-navigation.md) |
| 7 | Lifecycles | `LifecycleLoggingActivity`/`Fragment`, `TestTimer : DefaultLifecycleObserver`, `SavedStateHandle` and `onBackPressedDispatcher` | [Lifecycles](09-lifecycle.md) |
| 8 | MVVM | One ViewModel per screen, LiveData, two-way data binding in login/home, `@BindingAdapter`s and `RonanSatViewModelFactory` | [UI architecture](10-ui-architecture-mvvm.md) |
| 9 | Persistence | Room with three entities and DAOs, `withTransaction` in `AttemptRepository`, DataStore session and coroutines/Flow | [Persistence](11-persistence-room-coroutines.md) |
| 10 | Advanced RecyclerView | `ListAdapter` + `DiffUtil`, multi view types in Result and Error log, the five-column navigator grid, swipe-to-delete in History | [Advanced RecyclerView](12-recyclerview.md) |
| 11 | Internet | Retrofit fetches both JSON feeds, Coil loads diagrams, `NetworkMonitor` drives the offline banner, MockWebServer tests the API | [Networking](13-networking.md) |
| 12 | NDK/JNI | Native lab calls `libronansat-native.so` built from `native-lib.c` by CMake and compares it with Kotlin | [NDK and JNI](14-ndk-jni.md) |
| 13 | IoT | Live room uses Eclipse Paho over `tcp://broker.hivemq.com:1883` on `ronansat/live/<room>` | [MQTT and IoT](15-mqtt-iot.md) |
| CLO3 | Multiplatform | README compares native Android with Flutter, React Native and KMP for this app | [Multiplatform](20-multiplatform.md) |

Chapters 16 to 23 are supporting material rather than syllabus chapters: testing, the design system,
a screen catalogue, scoring detail, the presentation guide, the question bank, the glossary and the
Vietnamese study guide.

## Design decisions and their reasons

- **XML Views, not Jetpack Compose.** The course teaches layouts, widgets, fragments, data binding
  and RecyclerView. Using Compose would hide those topics from the lecturer, so every screen is an
  XML layout with ViewBinding/DataBinding. See `app/src/main/res/layout/`.
- **Manual dependency injection.** `RonanSatApp` owns an `AppContainer` that lazily creates the
  database, repositories and clients. There is no Hilt/Dagger because the wiring is small and
  reading it teaches the dependency graph. See `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt`.
- **Offline-first.** Room is the single source of truth for the UI. The network only refreshes
  cached rows; a failed sync leaves the local bank intact and shows a Snackbar. See
  `app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt`.
- **Synthetic questions.** All 48 questions are original. Domain and skill names follow the public
  SAT taxonomy, but no text is copied from College Board, Bluebook or the web platform database.
  This avoids copyright and licensing issues and keeps the app self-contained.
- **Local-only auth.** There is no backend. The profile is a name, email and remember-me flag in
  DataStore. This keeps the app runnable without a server.
- **Public MQTT broker.** The live room uses `broker.hivemq.com` so a demo works without
  infrastructure. Messages are public; do not send personal data.

## Limitations

- No real authentication or user accounts; the profile is device-local.
- No instrumented tests: there is no emulator or device in this environment, so verification uses
  JVM unit tests with Robolectric.
- MQTT uses a public broker with no TLS and QoS 0; messages are not private or guaranteed.
- Native code is limited to score scaling and mean/standard deviation; the rest of the app is
  Kotlin.
- Geometry questions rely on `placehold.co` images, which require a network connection.
- The Code text appearance and the peach/sky tag widget styles are declared in resources but not yet
  used by a shipped screen.

## Where to read next

- Setup and build: `docs/02-setup-and-build.md`
- Architecture and flows: `docs/03-architecture.md`
- Syllabus chapters 1-3 (Kotlin): `docs/05-kotlin-basics.md`
- Syllabus chapters 4-7 (structure, UI, navigation, lifecycle): `docs/06-android-app-structure.md`,
  `docs/07-ui-layouts-widgets.md`, `docs/08-navigation.md`, `docs/09-lifecycle.md`
- Syllabus chapters 8-10 (MVVM, Room, RecyclerView): `docs/10-ui-architecture-mvvm.md`,
  `docs/11-persistence-room-coroutines.md`, `docs/12-recyclerview.md`
- Syllabus chapters 11-13 (network, NDK, MQTT): `docs/13-networking.md`, `docs/14-ndk-jni.md`,
  `docs/15-mqtt-iot.md`
- Data and scoring detail: `docs/19-data-and-scoring.md`
- Multiplatform comparison: `docs/20-multiplatform.md`
- Presentation and Q&A: `docs/21-presentation-guide.md`, `docs/22-qa-bank.md`
- Glossary: `docs/23-glossary.md`
- Vietnamese study guide: `docs/vi/HUONG-DAN-HOC.md`
- Screens and testing: `docs/18-screens.md`, `docs/16-testing.md`
- Design system: `docs/17-design-system.md`
- Project structure: `docs/04-project-structure.md`
- Docs index: `docs/README.md`

## Package layout

The package layout follows PLAN.md:

- com.ronansat.mobile - Application and manual DI container.
- data/local - Room database, entities, DAOs, converters, DataStore.
- data/remote - Retrofit API, DTOs, NetworkMonitor.
- data/repository - QuestionRepository, AttemptRepository, StatsRepository.
- domain/model - Question, Section, Difficulty, Attempt, ScoreReport, UiState, Result.
- domain/scoring - ScoreCalculator.
- nativelib - NativeScore JNI bridge.
- mqtt - LiveRoomClient, LiveMessage, LiveRoomNotifier.
- ui/<screen> - Activity/Fragment, ViewModel, Adapter.
- ui/common - BindingAdapters, lifecycle logging bases, ViewModel factory.
- util - AppLogger, Extensions, KotlinBasics.

## Build and quality gates

- abortOnError = true for lint in app/build.gradle.kts, so a lint error fails the build.
- Room exports its schema to app/schemas/ (exportSchema = true, room.schemaLocation).
- nonTransitiveRClass = true keeps R references unambiguous.
- isIncludeAndroidResources = true lets Robolectric load resources in JVM tests.
- Unit tests run with testDebugUnitTest; reports land in app/build/reports/tests/testDebugUnitTest/index.html.

## Non-goals

- No Compose, no Hilt, no Firebase, no real backend, no instrumented UI tests.
- No cloud sync of attempts; history is device-local.
- No paid or copyrighted question content.

## Data flow at a glance

- UI reads LiveData from ViewModels; ViewModels read repositories.
- Repositories read Room (QuestionRepository also reads the bundled assets and the remote HTTPS API); the session/DataStore is read by SplashActivity, LoginActivity, SettingsFragment and MainActivity through the AppContainer, not by the repositories.
- Network writes into Room; UI updates automatically through Flow.
- Scoring is pure and has no Android dependencies, so it is unit-tested directly.
- Navigation arguments are type-safe through Safe Args generated Directions.

## Accessibility and usability notes

- Touch targets use Material defaults; icons have content descriptions in layouts.
- Dark mode switches themes through AppCompatDelegate and values-night colors.
- The timer turns red under 60 seconds and auto-submits at zero. The countdown resumes after
  rotation or process death because the remaining seconds are held in `SavedStateHandle`
  (`KEY_REMAINING_SECONDS`) and every tick is forwarded to `TestViewModel.onTimerTick`.
- Offline banner appears under the toolbar whenever NetworkMonitor reports no validated internet.

## File size and content scale

- 48 questions across 8 domains and 3 difficulties.
- 24 Reading and Writing, 24 Math.
- 38 multiple choice, 10 student response.
- 26 distinct skills, 26 questions with passages, 5 with diagrams.
- 18 JVM unit test classes (117 tests total across them).

## FAQ for a first-time reader

**Is this the Android version of the website I saw at learn.ronansat.com?**
It is a separate app modelled on the same domain and the same Warm Studio design. It has no shared
backend, login or database; the local Room bank and DataStore profile are the only data sources.

**Do I need the web platform running to demo it?**
No. The 48 questions are bundled as two JSON assets and seeded into Room on first launch. The
remote refresh is optional: if the HTTPS fetch fails, the cached rows stay and a Snackbar explains
what happened.

**Do I need a physical phone or an emulator?**
No for verification, because the 18 JVM test classes run on the desktop with Robolectric. For a live
demo you do need a device or an x86_64 AVD; the setup guide explains both.

**Why is there no login server?**
The syllabus is about Android, not backend development. The form demonstrates layouts, validation,
two-way data binding, coroutines and DataStore, and a local profile is enough to demo the session
routing in `SplashActivity`.

**Where do I start reading the code?**
Start with `RonanSatApp.kt` for the dependency graph, then `MainActivity.kt` and `nav_graph.xml` for
the shell, then follow one feature end to end: `HomeFragment` → `PracticeSetupFragment` →
`TestFragment`/`TestViewModel` → `AttemptRepository` → `ResultFragment`.

**What is the difference between a ViewModel and a repository here?**
A ViewModel holds screen state and survives rotation; it exposes LiveData to the layout. A
repository owns data operations and knows whether data comes from Room, assets or the network. The
ViewModel never writes SQL directly.

**Why are there two JSON files instead of one?**
The remote API has two endpoints, `questions_rw.json` and `questions_math.json`, and
`QuestionRepository.refreshFromNetwork()` fetches both in parallel with `async`, validates them and
upserts the combined rows into Room. The local seeder reads the same two bundled assets.

**How is the score calculated?**
`ScoreCalculator` sums weighted correctness per section, converts each fraction to a 200-800 score
in steps of 10 using the difficulty weights, and adds the two sections for a 400-1600 total. The
native lab computes the same 200-800 scaling in C so the two implementations can be compared.

**Can I see the app in dark mode without changing system settings?**
Yes. Settings has a dark-mode switch that writes the preference and calls
`AppCompatDelegate.setDefaultNightMode`; this doc and `docs/17-design-system.md` show light/dark
screenshot pairs for every main screen.

**What should I show the lecturer in five minutes?**
Install or open the app, sign in, start a short timed practice, answer one question, flag one, open
the grid, finish, show the score ring and domain table, then History and Error log. Finish by opening
Logcat filtered to the `RonanSAT` tag to show the lifecycle and timer events.

**If a screen looks wrong, what is the rule?**
`DESIGN.md` says the screen is wrong, not the design. Fix the screen by replacing local values with
tokens from `colors.xml`, `dimens.xml`, `type.xml` or the shared widget styles, then re-capture the
light and dark screenshots.
