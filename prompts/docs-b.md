# Docs task B: syllabus chapters 1-7

Read `prompts/docs-rules.md` first and follow it exactly. Each file maps one syllabus chapter
(`PLAN.md` "Syllabus mapping") to the real code. For every topic: concept explanation in your own
words → where it is in this app (file:line) → verbatim excerpt → line-by-line explanation.

## `docs/05-kotlin-basics.md` (syllabus Ch1-3)
Ch1: what Android/Kotlin is in this project, SDK levels (minSdk/targetSdk/compileSdk and why),
`Build.VERSION` on the About screen. Every concept in `util/KotlinBasics.kt` (go through all of
them). Ch2 functions: default/named args, extension functions in `util/Extensions.kt`, higher-order
functions and lambdas and `inline` in `domain/scoring/ScoreCalculator.kt`, `resultOf`. Ch3 classes:
data classes, enums with properties, sealed `UiState`/`Result`/`ConnectionState`, objects,
companion objects, interfaces (`Scorer`), inheritance (`LifecycleLoggingActivity`), generics.

## `docs/06-android-app-structure.md` (syllabus Ch4)
Hello-world view of this app's entry point, the `AndroidManifest.xml` explained element by element
(application, every activity, exported, launchMode, parentActivityName, intent filters, deep link,
permissions normal vs runtime), resources folder by folder (`values`, `values-night`,
`values-sw600dp`, `drawable`, `mipmap-anydpi-v26`, `font`, `color` state lists, `anim`, `menu`,
`navigation`, `layout`), qualifiers, how `R` / `nonTransitiveRClass` work, `BuildConfig` fields,
Gradle build files and version catalog, `AppLogger` and Logcat (how to filter tags), debugging tips
(breakpoints, Logcat, lifecycle log screen in Settings), Git usage and the commit history
(`git log --oneline` output is fine to include).

## `docs/07-ui-layouts-widgets.md` (syllabus Ch5)
Every layout type used (LinearLayout, RelativeLayout, ConstraintLayout, TableLayout, GridLayout,
FrameLayout, CoordinatorLayout, DrawerLayout, NestedScrollView) with the exact layout file and
excerpt. Every widget (TextView, EditText/TextInputLayout, Button/MaterialButton, ImageView,
ImageButton, ToggleButton, CheckBox, RadioButton/RadioGroup, MaterialSwitch, SeekBar, ChipGroup) with
where it is and how its events are handled (click, long click, text change, checked change, seekbar
change). The custom view `ScoreRingView` (onMeasure/onDraw, Paint, custom attrs in `attrs.xml`)
explained in detail. Styles vs themes vs text appearances.

## `docs/08-navigation.md` (syllabus Ch6)
Multiple activities and explicit vs implicit intents (with every intent in the app: extras, flags,
share, view, sendto, activity result API for picking a photo), App bar/Toolbar, options menu,
context menu, popup menu, navigation drawer and bottom navigation wiring (`AppBarConfiguration`,
`setupWithNavController`), fragments, the navigation graph (`res/navigation/nav_graph.xml`) as a Mermaid diagram of
all destinations and actions, Safe Args (arguments and generated Directions), the deep link
`ronansat://practice` and how to trigger it with adb, custom back behaviour with
`OnBackPressedDispatcher`, `popUpTo` on test → result.

## `docs/09-lifecycle.md` (syllabus Ch7)
Activity lifecycle and fragment lifecycle (Mermaid state diagrams), the logging base classes and
`LifecycleEventLog`, what the log shows for common scenarios (open app, rotate, press Home, return,
open a fragment, press back) — derive the order from Android rules and say it is the expected order;
lifecycle-aware components (`TestTimer` as `DefaultLifecycleObserver`, `viewLifecycleOwner`,
`repeatOnLifecycle`/`lifecycleScope` if used), saving state (`onSaveInstanceState`, `SavedStateHandle`),
tasks and back stack (launchMode singleTop, CLEAR_TASK flags on login/logout, `popUpTo`).
