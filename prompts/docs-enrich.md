# Docs enrichment round

Read `prompts/docs-rules.md` (including Encoding). Edit only the files named below. Keep everything
that is already correct; add depth. Every new claim must be checked in the code.

## `docs/17-design-system.md`
The reviewer measured these gaps:
- Typography: **every** text appearance in `app/src/main/res/values/type.xml` must be documented by
  its full name (`TextAppearance.RonanSat.Display`, `.Headline`, `.Title`, `.Body`, `.BodyMuted`,
  `.Label`, `.Caption`, `.Stat`, `.Code`, `.Reading`) in a table: font family, weight, size, colour,
  line spacing, and which screens use it (grep the layouts).
- Dimens: **every** dimen in `app/src/main/res/values/dimens.xml` and `values-sw600dp/dimens.xml`
  (including `space_1`..`space_8`, `control_height_compact`) with value and use.
- Add a "Light and dark" section with side-by-side screenshots for at least 6 screens, as a table:
  `| ![Home light](images/home-light.png) | ![Home dark](images/home-dark.png) |`.
- Explain how a token flows from `colors.xml` → `themes.xml` Material role → widget style → a real
  view, with one complete worked example (the primary button), citing exact lines.
- Explain the porting from the web design system: a table "web token (from `DESIGN.md`) → Android
  resource".
- Target length 400+ lines.

## `docs/01-overview.md`
Add: one screenshot per main screen (embedded, from `docs/images/`), a numbered walkthrough of a
complete first session (install → splash → login → home → practice setup → test → finish → result →
history → error log) describing what the user sees on each screen and which classes run, a "what
each syllabus chapter looks like in the app" table linking to the chapter docs, and a FAQ for a
first-time reader. Target 350+ lines.

## `docs/02-setup-and-build.md`
Add: a step-by-step guide for a fresh Windows machine using Android Studio (download, SDK manager
packages that match this project, opening the project, choosing JDK 17 in Gradle settings,
creating an AVD with a matching ABI (x86_64), running, viewing Logcat with the `RonanSAT` tag); how
to run a single unit test from Android Studio and from the command line; how to view the
screenshots produced by `ScreenshotTest`; how to inspect the Room database with Android Studio App
Inspection on a running debug build; how to verify the native libraries with APK Analyzer.
Target 350+ lines.

Run `powershell -File tools\check-docs.ps1` at the end; no problems for your files.
Finish with `## Phase report`.
