# Phase 2: activities, navigation, fragments, layouts, lifecycle (syllabus Ch4-7)

Read `AGENTS.md`, `PLAN.md`, `DESIGN.md` first. Phases 1a/1b exist and build: design-system
> **Current state:** a previous agent already wrote much of this phase (uncommitted: ui/MainActivity, About, Login, Splash, ScoreRingView, lifecycle bases, layouts, nav graph, menus). It does NOT compile: run `powershell -File tools\build.ps1` (bash timeout 1500000) to see the errors (missing layouts like activity_about.xml / item_concept.xml, wrong AppBarConfiguration constructor, missing navigation-ui import, ScoreRingView uninitialized vals). Fix them, then implement every remaining item below (all fragments, nav graph destinations, TestTimer, tests).

resources, domain models, `ScoreCalculator`, `QuestionParser`, `KotlinBasics`, `AppLogger`. Reuse them.
Write files one at a time with the file tools.

This phase builds the full navigable UI shell with real, designed layouts. Data in this phase comes
from `QuestionParser.loadFromAssets()` held in memory (Room arrives in phase 3), so every screen
already shows real content. Visual quality matters as much as compiling: follow DESIGN.md exactly
and reuse the shared styles; add any missing shared styles to `styles.xml`
(`Widget.RonanSat.Toolbar`, `Widget.RonanSat.NavigationView`, `Widget.RonanSat.BottomNavigation`,
`Widget.RonanSat.ChoiceRow`, `Widget.RonanSat.GridCell`, `Widget.RonanSat.StatTile`, chip checked
state via `color/chip_bg_selector.xml` + `color/chip_stroke_selector.xml`, nav item selectors).

## Activities (Ch6.1 multiple activities + Intent)

1. `ui/splash/SplashActivity` â€” launcher. `androidx.core:core-splashscreen` `installSplashScreen()`,
   logo on paper_bg. Reads `SessionStore` (simple `SharedPreferences` wrapper for now: name, email,
   remember flag; phase 3 swaps it for DataStore behind the same interface) and starts
   `MainActivity` or `LoginActivity` with an explicit Intent, then `finish()`.
2. `ui/login/LoginActivity` â€” **ConstraintLayout** form: logo, Headline "Welcome to RonanSAT",
   muted line, `TextInputLayout` name + email (`EditText` with `inputType`), "Remember me"
   `CheckBox`, primary `Button` "Continue". Text-change listeners validate live (email via
   `isValidEmail()`), button enabled only when valid, error text in the TextInputLayout. On submit
   save to `SessionStore`, start `MainActivity` with `putExtra(EXTRA_DISPLAY_NAME, ...)` and
   `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK`.
3. `MainActivity` â€” replaces the phase 1 placeholder. `DrawerLayout` > (CoordinatorLayout with
   `MaterialToolbar` app bar + `FragmentContainerView` NavHostFragment + `BottomNavigationView`) +
   `NavigationView`. `AppBarConfiguration` with top-level destinations home/practice/history/error log
   and the drawer; `setupWithNavController` for toolbar, bottom nav and drawer. Drawer header:
   logo, display name (from Intent extra or SessionStore), email. Drawer menu groups: "Study"
   (Home, Practice, History, Error log, Question bank), "Labs" (Live room, Native lab), and a bottom
   group (Settings, About, Log out). Log out clears session and returns to Login (clear task).
   Bottom nav hidden on the Test screen (`addOnDestinationChangedListener`).
   Options menu (`menu/main_overflow.xml`): "Share progress" (implicit `ACTION_SEND` chooser),
   "About" (explicit Intent to AboutActivity).
4. `ui/about/AboutActivity` â€” own toolbar with up navigation. Sections: app version from
   `BuildConfig.VERSION_NAME`, device `Build.VERSION.SDK_INT` + `Build.VERSION.RELEASE` + `Build.MODEL`
   (Ch1 Android versions), a RecyclerView or LinearLayout list of `KotlinBasics.describe()` concepts
   (chapter tag chip, title, monospace code line, computed output), and buttons using implicit Intents:
   open website `ACTION_VIEW https://learn.ronansat.com`, email feedback `ACTION_SENDTO mailto:`,
   each guarded with `resolveActivity`/try-catch for no handler. Also a "Pick a study photo" button
   that uses `registerForActivityResult(ActivityResultContracts.PickVisualMedia())` (or GetContent)
   and shows the picked image in an ImageView (Ch6 activity result API).
5. Manifest: declare all activities with correct `exported`, `parentActivityName` for About,
   `launchMode="singleTop"` for MainActivity, `android:windowSoftInputMode` for Login, and an intent
   filter deep link `ronansat://practice` on MainActivity handled by the nav graph `<deepLink>`.
   Comment each element.

## Navigation graph `res/navigation/nav_graph.xml` (Ch6.3-6.5)

Destinations: homeFragment (start), practiceSetupFragment, testFragment (args: `sectionName: String`,
`domainNames: string[]` nullable, `difficultyName: String?`, `questionCount: Int`, `timed: Boolean`),
resultFragment (args: `attemptId: Long`), historyFragment, errorLogFragment, questionBankFragment,
liveRoomFragment, nativeLabFragment, settingsFragment. Use **Safe Args** directions everywhere.
Actions use `MaterialFadeThrough`-equivalent anim resources (`res/anim/fade_in.xml`, `fade_out.xml`,
200ms). testâ†’result action uses `popUpTo="@id/practiceSetupFragment" popUpToInclusive="false"` so Back
from results does not return into a finished test (Ch7.4 back stack).

## Fragments and layouts (Ch5 + Ch6.3)

Each fragment uses ViewBinding in this phase (data binding conversion happens in phase 3 for
Home, Test, Result). All screens follow DESIGN.md: page_gutter padding, Headline + one muted line,
cards via `Widget.RonanSat.Card`.

- **HomeFragment** â€” `NestedScrollView` > LinearLayout. Greeting "Good evening, <name>" (time-of-day
  aware), muted line. A **GridLayout** (2 columns) of stat tiles: questions available, RW count, Math
  count, domains. A "Quick start" card with primary button (10 mixed questions, timed) and secondary
  button ("Custom practice" â†’ setup). A "Domains" list of 8 compact rows showing domain name,
  section tag chip (peach for RW, sky for Math) and question count.
- **PracticeSetupFragment** â€” `RadioGroup` of `RadioButton`s for section (Reading and Writing / Math /
  Both); domain `CheckBox`es that update when the section changes; difficulty `ChipGroup`
  (single-selection, "Any"/Easy/Medium/Hard) using `Widget.RonanSat.Chip`; question count `SeekBar`
  (5-24) with a live label; "Timed" `ToggleButton` (or `MaterialSwitch`) that shows the computed time
  limit (RW 71s/question, Math 95s/question); primary "Start practice" button disabled when no
  question matches; muted "N questions match" line updated live. Navigates via Safe Args.
- **TestFragment** â€” top bar area inside the fragment: question "3 of 10", timer text (`ic_timer`),
  `ImageButton` flag for mark-for-review (toggles `ic_flag` tint brand_strong), `ImageButton` grid icon
  opening a `BottomSheetDialog` with a **RecyclerView + GridLayoutManager(5)** navigator (cells per
  DESIGN: answered tint, current gold, flagged dot). Passage in a muted card with
  `TextAppearance.RonanSat.Reading` (serif), prompt below, then answers: for MULTIPLE_CHOICE a
  `RadioGroup` of choice rows styled per DESIGN "Choice row" (letter badge + text; selected = brand_tint
  + brand stroke); for STUDENT_RESPONSE an outlined `EditText` (`inputType="numberSigned|numberDecimal"`
  plus allowing "/" via a digits filter) with helper text "Enter a number or a fraction like 2/3".
  Optional `ImageView` for `imageUrl` (placeholder drawable now; Coil in phase 4). Bottom row:
  secondary "Back", primary "Next" / "Finish" buttons. Finish shows a confirm `MaterialAlertDialog`
  listing unanswered count.
  **Back handling (Ch6.5):** `requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner)`
  shows "Leave this test? Your answers will be lost." dialog.
  **State:** current index, answers and flags survive rotation via `onSaveInstanceState` (Bundle).
  **Timer (Ch7.3):** `ui/test/TestTimer : DefaultLifecycleObserver` registered on
  `viewLifecycleOwner.lifecycle`, using a `Handler`/`CountDownTimer`; pauses in `onStop`, resumes in
  `onStart`, logs via AppLogger; when time runs out it auto-finishes.
  On finish compute `ScoreCalculator.score(...)`, store the attempt in an in-memory
  `AttemptStore` singleton (id auto-increment) and navigate to result with the attempt id.
- **ResultFragment** â€” custom `ui/common/ScoreRingView` (extends `View`, draws track `border` and
  progress `brand` arcs with `Paint`, total score in Stat style text centered, "out of 1600" caption;
  custom attrs in `values/attrs.xml`). Below: two stat tiles (Reading and Writing, Math scaled),
  accuracy line, a **TableLayout** per-domain breakdown (domain | correct | total | accuracy) styled per
  DESIGN "Table", then a list of answered questions (simple LinearLayout rows for now) with
  correct/wrong icon. Buttons: primary "Practice again", secondary "Review mistakes" (error log),
  text button "Share score" (implicit ACTION_SEND).
- **HistoryFragment**, **ErrorLogFragment**, **QuestionBankFragment** â€” basic RecyclerView lists over
  in-memory data with designed item layouts (phase 3 upgrades them). Empty state per DESIGN.
  Question bank item: section chip, domain, difficulty, prompt (`maxLines=2`); a **long-press
  context menu** (`registerForContextMenu` / `onCreateContextMenu`: "Practice this question",
  "Copy prompt") and an overflow `PopupMenu` on an `ImageButton` (Ch6.2 menus).
- **SettingsFragment** â€” `MaterialSwitch` dark mode (applies `AppCompatDelegate.setDefaultNightMode`
  and persists in SessionStore), daily goal `SeekBar`, "Show timer" `ToggleButton`, `RelativeLayout`
  used for at least one row (label left, control aligned parent end) (Ch5 RelativeLayout), destructive
  "Clear history" button with confirm dialog.
- **LiveRoomFragment**, **NativeLabFragment** â€” real designed layouts with a muted "Available in the
  next update" line is NOT allowed. Instead build their layouts now and leave the logic hooks for
  phase 4, but show an honest Empty state text "Connect to a room to receive updates" / a working
  Kotlin-only computation for Native lab (mean/std dev of your past scores in Kotlin; phase 4 adds
  the C version side by side). No Toast-only stubs.
- Use at least one **TableLayout**, one **GridLayout**, one **RelativeLayout**, one **FrameLayout**
  (e.g. ScoreRingView overlay), many **ConstraintLayout** and **LinearLayout** across the screens.
  Widgets used somewhere: TextView, EditText, Button, ImageView, ImageButton, ToggleButton, CheckBox,
  RadioButton, Switch, SeekBar. Events: click, long-click, text change, checked change, seekbar change.

## Lifecycle (Ch7)

- `ui/common/LifecycleLoggingActivity : AppCompatActivity` and `LifecycleLoggingFragment : Fragment`
  base classes logging every callback (`onCreate`â€¦`onDestroy`, plus `onCreateView`, `onViewCreated`,
  `onDestroyView`, `onSaveInstanceState`) via `AppLogger` with the class name. All activities and
  fragments extend them.
- `ui/common/LifecycleEventLog` singleton keeps the last 100 entries in memory; the Settings screen has
  a "Lifecycle log" card listing the last 15 entries (so the demo can show it without Logcat).

## Tests

- `TestTimerTest` (Robolectric, `TestLifecycleOwner` from `androidx.lifecycle:lifecycle-runtime-testing`
  â€” add it to the catalog): pause on stop, resume on start, finishes when time runs out (use
  `ShadowLooper.idleFor`).
- `NavGraphTest` is not required. `LoginValidationTest` for the validation logic (extract to a
  pure `LoginValidator` object).
- `PracticeFilterTest` for the filtering logic used by setup (extract to `domain/PracticeFilter`).
- Keep all phase 1 tests passing.

Done when `powershell -File tools\build.ps1` (bash timeout 1500000) prints BUILD
SUCCESSFUL. Then `## Phase report`, including a table "Syllabus item | file".



