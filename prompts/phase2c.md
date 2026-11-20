# Phase 2c: reviewer fixes + screenshot tests (design quality)

Read `AGENTS.md`, `DESIGN.md` first. The app builds (`powershell -File tools\build.ps1`, bash timeout
1500000). A reviewer found the defects below. Fix every one; do not change unrelated code.

## A. Screenshot tests (do this FIRST, then use them to check your visual fixes)

Create `app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt`:
- `@RunWith(RobolectricTestRunner::class)`, `@GraphicsMode(GraphicsMode.Mode.NATIVE)`,
  `@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")` (and a `-night` variant via
  `RuntimeEnvironment.setQualifiers("+night")` in a second test per screen).
- For each screen: Login, Main/Home, Practice setup, Test (one MC question and one student-response
  question), Result (after a scored attempt is put in the store), History, Error log, Question bank,
  Settings, About, Live room, Native lab: launch it (ActivityScenario for activities;
  `launchFragmentInContainer(themeResId = R.style.Theme_RonanSat)` from `androidx.fragment:fragment-testing`
  for fragments, with a `TestNavHostController` where the fragment needs navigation and Safe Args
  bundles built from the generated `*Args` classes), call `ShadowLooper.idleMainLooper()`, take
  `view.drawToBitmap()` of the root and write PNGs to `app/build/screenshots/<screen>-<light|dark>.png`.
- Each test also asserts something real about the screen (e.g. Home shows 48 questions available;
  Result shows the computed total; Test shows "1 of N").
- Add `fragment-testing` (`debugImplementation` of fragment-testing-manifest + `testImplementation` of
  fragment-testing) and `androidx.navigation:navigation-testing` to the catalog.
After running the build, open the PNGs with your read tool and check them against DESIGN.md.

## B. Fixes

1. **Timer display is dead.** `TestTimer` ticks but `timerText` is never updated. Pass an `onTick`
   that sets `timerText` to `remaining.toLong().formatAsTimer()` (use the existing extension), turn
   the text `danger` colour under 60 seconds, and render the initial value immediately.
2. **Choice rows are plain RadioButtons.** Build them per DESIGN.md "Choice row": an
   `item_choice.xml` layout (MaterialCardView `radius_sm`, 1dp `border` stroke, circular letter
   badge `bg_badge`, choice text in Body style, a `RadioButton` with `buttonTint=brand` aligned end or
   the whole card acting as the radio). Selected = `brand_tint` fill + `brand` stroke + gold badge with
   ink letter (use `color/` state-list selectors, not code colours). Keep the RadioGroup single-choice
   semantics (syllabus Ch5). Choices must be at least 48dp tall with `space_3` padding.
3. **Navigator grid uses hardcoded hex.** Replace with `item_navigator_cell.xml` (square cell,
   `radius_sm`, 1dp border) using resources: current = `brand` fill + ink number, answered =
   `brand_tint`, unanswered = `surface`, flagged = small `brand_strong` dot (`bg_dot_flag`) top-end.
   Title "Questions" + legend row in the sheet. No `Color.parseColor` anywhere in the app.
4. **Settings dark mode must be a `MaterialSwitch`** (syllabus Ch5 Switch) laid out in the existing
   RelativeLayout row; keep "Show timer" as the `ToggleButton`.
5. **Home must match PLAN.md**: greeting by time of day, muted line, a 2-column `GridLayout` of 4 stat
   tiles (`Widget.RonanSat.StatTile`: number in Stat style + caption with unit: "48 questions",
   "24 Reading and Writing", "24 Math", "8 domains"), the Quick start card (primary + secondary
   button), and the Domains list of 8 rows (domain name, section tag chip peach/sky, question count),
   all inside the NestedScrollView with `page_gutter` padding and `space_6` between sections.
6. **Result**: verify the ScoreRingView, two section stat tiles, TableLayout breakdown and answer
   list all render; fix anything the screenshots show broken.
7. Replace the hardcoded `160dp` in `activity_about.xml` with a dimen.
8. Anything else the screenshots reveal that breaks DESIGN.md §5 (purple, white on gold, all caps,
   default Material look, clipped text, wrong font).

Done when the build passes, every screenshot PNG exists and you have looked at them. Then
`## Phase report` listing each fix and the screenshot file names.
