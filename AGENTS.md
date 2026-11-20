# Agent instructions (RonanSAT Mobile)

You are implementing one phase of `PLAN.md`. Read `PLAN.md` and `DESIGN.md` fully before writing code.
Your work will be reviewed line by line and rebuilt by an independent reviewer. Faked work is rejected.

## Environment (Windows, PowerShell)

- JDK 17: `C:\Users\MHC\android-toolchain\jdk17` (JAVA_HOME is already set for you).
- Android SDK: `C:\Users\MHC\android-toolchain\sdk` (ANDROID_HOME set; `local.properties` has `sdk.dir`).
  Installed: platforms;android-35, build-tools;35.0.0, ndk;27.0.12077973, cmake;3.22.1.
- Gradle distribution for bootstrapping the wrapper: `C:\Users\MHC\android-toolchain\gradle-8.11.1\bin\gradle.bat`.
- Build and test: run `powershell -File tools\build.ps1` from the project root (add `-Lint` for lint).
  **Always call your bash tool with `timeout: 1500000`** for builds, otherwise your shell kills the
  build after 2 minutes. Do not call `gradlew` directly, do not pass `--no-daemon`, do not run
  `gradlew --stop` or `clean`; a warm daemon is already running for you. Run the build ONCE, wait for
  it, read its output, fix, and run again.
- No emulator/device is available. Use JVM unit tests (JUnit4, Robolectric 4.14.x, kotlinx-coroutines-test,
  androidx.arch.core:core-testing, MockWebServer) for verification.

## Rules

1. Stay inside this project directory. Never touch `C:\Users\MHC\Desktop\ronansat-platform`.
2. Follow `PLAN.md` hard constraints and `DESIGN.md` non-negotiables exactly.
3. Only do the phase you are given. Do not rewrite or delete earlier phases' working code unless the
   phase prompt says so; extend it.
4. No cheating: no `@Ignore`, no empty/trivial tests, no `TODO()`, no fake features that only show a
   Toast, no disabling lint/abortOnError, no deleting code to make the build pass, no blanket `@Suppress`.
5. Every syllabus item the phase lists must be implemented for real and used by the running app.
   Add a short KDoc line `Syllabus: Ch<N> <topic>` on the class/function that demonstrates it.
6. English only. Sentence-case UI copy. All strings in `strings.xml`.
7. Before finishing, run the build + tests and fix failures. Do not run `git commit`, `git reset`,
   `git stash` or `git checkout`; the reviewer commits.
8. End your final message with a section `## Phase report` listing: files created/changed, syllabus
   items covered with file paths, the exact final Gradle result line (BUILD SUCCESSFUL / FAILED),
   test count, and anything you could not finish. Be honest; incomplete work reported honestly is
   accepted, hidden incomplete work is not.
