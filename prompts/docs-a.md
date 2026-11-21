# Docs task A: foundations

Read `prompts/docs-rules.md` first and follow it exactly. Write these files:

## `docs/01-overview.md`
What RonanSAT Mobile is (relationship to the web platform learn.ronansat.com, but a separate app),
who it is for, every feature/screen in one table, the main user journeys (first launch → login →
home → practice setup → test → result → history/error log; question bank sync; live room; native
lab), the full tech stack table with versions (from the version catalog), the design decisions and
their reasons (XML Views not Compose because of the syllabus; manual DI; offline-first; synthetic
questions and why — no copyrighted or production data), limitations (no backend auth, no device
testing, MQTT public broker), and a "where to read next" list.

## `docs/02-setup-and-build.md`
Exact toolchain (JDK 17 path, Android SDK packages, NDK + CMake versions, Gradle wrapper version),
`local.properties`, how to build (`tools/build.ps1` explained line by line, plus plain
`gradlew assembleDebug` / `testDebugUnitTest` / `lintDebug`), where outputs land (APK path, test
reports, lint report, screenshots), how to install and run on a phone (enable developer options,
USB debugging, `adb install -r app\build\outputs\apk\debug\app-debug.apk`, `adb logcat -s RonanSAT RonanSAT-Native`)
and on an emulator (Android Studio AVD steps), opening the project in Android Studio, every Gradle
build feature and plugin in `app/build.gradle.kts` explained, and a troubleshooting section
(wrong JDK, SDK not found, NDK missing, daemon hangs, AAPT resource errors, Robolectric first-run
download, out of memory).

## `docs/03-architecture.md`
Layered architecture with a Mermaid diagram (UI → ViewModel → Repository → Room / DataStore /
Retrofit / MQTT / JNI). Package-by-package responsibilities. `RonanSatApp` + `AppContainer` manual
dependency injection (show the code) and the ViewModel factory. Then **sequence diagrams (Mermaid)
with step-by-step text** for: app start (Splash → session check → Login or Main), starting and
finishing a test (setup → nav args → TestViewModel → AttemptRepository.saveAttempt → Room
transaction → navigate to result), first-launch question seeding, network sync, live room message
flow, native benchmark. Threading model: which work runs on Main vs IO and how (dispatchers,
viewModelScope, lifecycleScope). Error handling strategy (Result/UiState). How state survives
rotation and process death.

## `docs/19-data-and-scoring.md`
The question JSON schema field by field with a real example copied from the assets, the SAT
taxonomy (sections, 8 domains, skills, difficulties, question types), counts per domain/difficulty/
type (compute them from the JSON files), how `QuestionParser` validates, how student-response
answers are compared (fractions/decimals, tolerance), the full scoring algorithm in
`ScoreCalculator` with the formula and **two fully worked numeric examples** (one mixed difficulty),
domain accuracy, how the C version in `native-lib.c` matches the unweighted Kotlin version, and the
Room schema (entities, columns, relations, foreign keys) with an ER diagram in Mermaid.
