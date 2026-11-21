# Docs task E: inventory, screens, testing, design system

Read `prompts/docs-rules.md` first and follow it exactly.

## `docs/04-project-structure.md`
A complete annotated tree of the repository. Then a table for **every single file** under
`app/src/main` (Kotlin, C, CMake, JSON, every XML in res, the manifest) and the root build files:
file name, path, one-sentence purpose, syllabus chapter(s). The checker requires every file name
under `app/src/main` to appear in this document, so list them all (use
`Get-ChildItem app\src\main -Recurse -File` to enumerate). Also explain the non-app folders
(`design/`, `prompts/`, `tools/`, `docs/`, `app/schemas/`, `gradle/`).

## `docs/16-testing.md`
Testing strategy (unit vs Robolectric vs instrumented, why no instrumented tests). Libraries used
(JUnit4, Robolectric, Truth if used, coroutines-test, arch core-testing, MockWebServer, Room testing,
fragment-testing). **Every test class** under `app/src/test` (the checker requires each class name):
what it tests, how (fakes, in-memory DB, MockWebServer, TestLifecycleOwner, ShadowLooper,
StandardTestDispatcher), and a list of its test methods with one line each. Read each test file.
How the screenshot tests work and where PNGs go. How to run all tests, one class, one method, and
read the HTML report (`app/build/reports/tests/testDebugUnitTest/index.html`). Total count.

## `docs/17-design-system.md`
The "Warm Studio" design system ported from the web platform (`DESIGN.md`): principles, every color
token light/dark (read `values/colors.xml` and `values-night/colors.xml`), dimens, typography (fonts
and every TextAppearance in `type.xml`), every widget style in `styles.xml` and where it is used,
themes and how Material roles map to tokens, color state lists in `res/color`, shape drawables, dark
mode (DayNight + Settings switch with `AppCompatDelegate`), accessibility (touch targets, content
descriptions, contrast), and side-by-side light/dark screenshots.

## `docs/18-screens.md`
One section **per Activity and Fragment** (the checker requires every `*Activity`/`*Fragment` class
name): purpose, screenshot(s), layout file and its structure, ViewModel and data source, every user
action and what happens (including navigation targets), states (loading/empty/error), and which
syllabus chapters it demonstrates. Also the bottom sheets and dialogs.
