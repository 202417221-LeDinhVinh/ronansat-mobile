# UI layouts and widgets (syllabus chapter 5)

This chapter is about the visible surface of RonanSAT Mobile: the XML `ViewGroup`s that arrange the
screen, the widgets inside them, the listeners that react to touch, and one custom `View` we wrote
ourselves. The app uses classic Android View/XML (not Compose), so every screen is an inflated layout
file bound to Kotlin code with view binding or data binding.

![Home screen](images/home-light.png)
![Practice setup](images/practice-light.png)

## Layout types used in this app

A layout is a `ViewGroup`: it measures and positions its children. Different groups solve different
problems, and this app deliberately uses a range of them so each pattern can be demonstrated.

### `LinearLayout`

The workhorse: children are stacked in a row or column according to `android:orientation`. It is the
body of the practice screen:

```xml
<!-- Source: app/src/main/res/layout/fragment_practice_setup.xml:17-20 -->
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical">
```

Line-by-line: `match_parent` width fills the available width; `wrap_content` height grows with the
children; `orientation="vertical"` stacks them top to bottom. The same pattern appears in
`fragment_test.xml:11-16` (root of the test screen), `activity_about.xml:2` and `item_choice.xml:22-27`.
`layout_weight` is used in `fragment_test.xml:26-29` to share horizontal space.

### `RelativeLayout`

Children are positioned relative to the parent or each other. Settings uses it for a label on the
left and a switch on the right:

```xml
<!-- Source: app/src/main/res/layout/fragment_settings.xml:19-38 -->
<RelativeLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginTop="@dimen/space_5">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_alignParentStart="true"
        android:layout_centerVertical="true"
        android:text="@string/settings_dark_mode"
        android:textAppearance="@style/TextAppearance.RonanSat.Body" />

    <com.google.android.material.materialswitch.MaterialSwitch
        android:id="@+id/darkModeSwitch"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_alignParentEnd="true"
        android:layout_centerVertical="true" />
</RelativeLayout>
```

`alignParentStart`/`alignParentEnd` pin the two children to opposite edges and `centerVertical`
aligns them on the same line — something a vertical `LinearLayout` could not do. Three such rows
appear at `fragment_settings.xml:19`, `:40` and `:61`.

### `ConstraintLayout`

Children are connected by constraints, which keeps the tree flat. The login screen constrains a
scrolling form to all four edges of the parent:

```xml
<!-- Source: app/src/main/res/layout/activity_login.xml:11-24 -->
<androidx.constraintlayout.widget.ConstraintLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/paper_bg"
    android:padding="@dimen/page_gutter">

    <ScrollView
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:fillViewport="true"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent">
```

`0dp` means "match constraint" in a `ConstraintLayout`; the four `app:layout_constraint…_to…Of`
attributes tie the `ScrollView` to the parent edges. This avoids nested weights and is the modern
recommendation for a root layout.

### `TableLayout`

Rows and columns, like a spreadsheet. The result screen's domain breakdown is a `TableLayout` inside
a RecyclerView item; the adapter builds `TableRow`s in Kotlin:

```xml
<!-- Source: app/src/main/res/layout/item_result_domain_table.xml:16-21 -->
<TableLayout
    android:id="@+id/domainTable"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginTop="@dimen/space_2"
    android:stretchColumns="0" />
```

`stretchColumns="0"` gives the first column (the domain name) any spare width. In
`app/src/main/java/com/ronansat/mobile/ui/result/ResultAdapter.kt:100-137`, `buildTable()` creates a
header row with four `TextView`s and one row per `DomainScore`, then inserts a 1dp divider `View`
between rows. A second `TableLayout` compares C and Kotlin benchmark numbers in
`fragment_native_lab.xml:64`.

### `GridLayout`

Children are placed on a two-dimensional grid. Home uses it for the stat tiles:

```xml
<!-- Source: app/src/main/res/layout/fragment_home.xml:37-43 -->
<GridLayout
    android:id="@+id/homeStatsGrid"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginTop="@dimen/space_6"
    android:columnCount="2"
    android:useDefaultMargins="true" />
```

`columnCount="2"` creates two columns; `useDefaultMargins` spaces the tiles. `HomeFragment` adds
`item_stat_tile.xml` children programmatically. Note this is different from a `RecyclerView` with
`GridLayoutManager` (chapters 10 and 11): `GridLayout` holds a fixed handful of views, while a
RecyclerView recycles an arbitrary list.

### `FrameLayout`

The simplest group: children stack on top of each other, which is ideal for a dialog with a big image
and a close button floating over it:

```xml
<!-- Source: app/src/main/res/layout/dialog_fullscreen_image.xml:2-13 -->
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/paper_bg">

    <ImageView
        android:id="@+id/fullscreenImage"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:adjustViewBounds="true"
        android:contentDescription="@string/image_fullscreen"
        android:scaleType="fitCenter" />
```

The close `ImageButton` at lines 15–23 is drawn last, so it sits above the image; `layout_gravity="top|end"`
puts it in the corner. `fragment_result.xml:10` uses a `FrameLayout` as a single-child container for a
RecyclerView; `fragment_history.xml:2` uses a `FrameLayout` to overlap a `SwipeRefreshLayout` with an
empty-state `TextView`.

### `CoordinatorLayout`

A `FrameLayout` with behaviours for coordinated motion. It is the middle layer of the main screen:

```xml
<!-- Source: app/src/main/res/layout/activity_main.xml:9-17 -->
<androidx.coordinatorlayout.widget.CoordinatorLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <com.google.android.material.appbar.AppBarLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="@color/surface"
        app:elevation="0dp">
```

Line-by-line: the `CoordinatorLayout` hosts the `AppBarLayout` (toolbar plus offline banner), the
`FragmentContainerView` (with `app:layout_behavior="@string/appbar_scrolling_view_behavior"` at line
46, which makes scrolling content react to the app bar) and the bottom navigation.

### `DrawerLayout`

A drawer is a sliding panel over the main content. It must be the root and have exactly two children:
content first, drawer second:

```xml
<!-- Source: app/src/main/res/layout/activity_main.xml:2-7 -->
<androidx.drawerlayout.widget.DrawerLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/drawerLayout"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/paper_bg">
```

The `NavigationView` at lines 59–66 has `layout_gravity="start"`, which marks it as the drawer.
`MainActivity` wires the toolbar toggle with `setDrawerLayout(...)`, which opens the drawer; see
`MainActivity.kt:55-64`. After a drawer item is tapped it closes the drawer with
`DrawerLayout.closeDrawer(GravityCompat.START)` (`MainActivity.kt:104-105`).

### `NestedScrollView`

A `ScrollView` that cooperates with nested scrolling children such as a RecyclerView or a
CoordinatorLayout. Both long forms use it:

```xml
<!-- Source: app/src/main/res/layout/fragment_practice_setup.xml:11-15 -->
<androidx.core.widget.NestedScrollView
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/paper_bg"
    android:padding="@dimen/page_gutter">
```

It wraps the vertical `LinearLayout` of the setup form (lines 17–187) so the screen scrolls on small
phones. `fragment_test.xml:70-74` uses `layout_height="0dp"` plus `layout_weight="1"` to make only the
question body scroll while the navigation buttons stay fixed.

## Widgets and their events

Events are Kotlin lambdas attached to the inflated view IDs. The table gives the shortcut; examples
follow.

| Widget | Where | Event handled in Kotlin |
|---|---|---|
| `TextView` | `fragment_home.xml:22-35`, all item layouts | Text set by data binding (`android:text="@{viewModel.greeting}"`, line 26) or in code (`TestFragment.kt:142`). |
| `TextInputLayout` + `TextInputEditText` | `activity_login.xml:58-90`, `fragment_test.xml:115-130` | `TextWatcher` in `LoginActivity.kt:40-49`; two-way binding `@={viewModel.studentResponse}` in test layout line 129. |
| `MaterialButton` | `fragment_practice_setup.xml:179-186`, `fragment_test.xml:140-155` | `setOnClickListener` in `PracticeSetupFragment.kt:108`, `TestFragment.kt:103-110`. |
| `ImageView` | `fragment_test.xml:37-41` (timer icon), `:101-107` (question image); `dialog_fullscreen_image.xml:7-13` | Click opens a full-screen dialog (`TestFragment.kt:153`); Coil loads a URL via a binding adapter. |
| `ImageButton` | `fragment_test.xml:51-67` (flag, grid); `dialog_fullscreen_image.xml:15-23` (close) | `setOnClickListener` at `TestFragment.kt:109-110`; close button in `FullscreenImageDialog.kt:34`. |
| `ToggleButton` | `fragment_practice_setup.xml:158-161`, `fragment_settings.xml:53-58` | `setOnCheckedChangeListener` at `PracticeSetupFragment.kt:100-103`, `SettingsFragment.kt:77-79`. |
| `CheckBox` | `activity_login.xml:92-101`; created dynamically at `PracticeSetupFragment.kt:132` | `setOnCheckedChangeListener` at `PracticeSetupFragment.kt:135-138`; read with `isChecked` in `LoginActivity.kt:97`. |
| `RadioButton` / `RadioGroup` | `fragment_practice_setup.xml:42-70`; `item_choice.xml:46-51` | `RadioGroup.setOnCheckedChangeListener` at `PracticeSetupFragment.kt:61-70`; per-option listener at `TestFragment.kt:175-189`. |
| `MaterialSwitch` | `fragment_settings.xml:32-37`, `:74-79` | `setOnCheckedChangeListener` at `SettingsFragment.kt:65-72` and `:131-141`. |
| `SeekBar` | `fragment_practice_setup.xml:137-142`, `fragment_settings.xml:98-103` | `OnSeekBarChangeListener` at `PracticeSetupFragment.kt:85-97`, `SettingsFragment.kt:89-99`. |
| `ChipGroup` / `Chip` | `fragment_practice_setup.xml:93-128` | `setOnCheckedStateChangeListener` at `PracticeSetupFragment.kt:72-81`. |
| Long click | **Not implemented in this app** | Android would use `view.setOnLongClickListener { ...; true }`; the question bank instead exposes a popup menu from an `ImageButton` click (`QuestionBankFragment.kt:141-155`). |

### Click

The simplest event. The start button advances to the test screen:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupFragment.kt:108-123
        b.buttonStart.setOnClickListener {
            val filtered = PracticeFilter.filter(
                questions, selectedSection, selectedDomains, selectedDifficulty, questionCount,
            )
            findNavController().navigate(
                R.id.testFragment,
                Bundle().apply {
                    putString("sectionName", selectedSection?.name ?: "BOTH")
                    // ...
                }
            )
        }
```

`setOnClickListener` takes a lambda; the framework calls it on `ACTION_UP`. `TestFragment` wires four
buttons this way at lines 103–110, and `MainActivity` handles menu items through
`onOptionsItemSelected` (`MainActivity.kt:140-150`).

### Text change

The login form validates on every edit using a `TextWatcher`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/login/LoginActivity.kt:40-49
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(text: Editable?) = updateValidation()
        }
        binding.inputName.addTextChangedListener(watcher)
        binding.inputEmail.addTextChangedListener(watcher)
```

Only `afterTextChanged` does work; `updateValidation()` calls `LoginValidator` and toggles field errors
and the button's `isEnabled` (`LoginActivity.kt:62-80`). The test screen uses the same interface for the
student-response field at `TestFragment.kt:111-117`. In data-binding layouts, `@={viewModel.studentResponse}`
(`fragment_test.xml:129`, `activity_login.xml:72`) wires two-way binding without a watcher.

### Checked change

`RadioGroup`, `ChipGroup`, `ToggleButton`, `CheckBox` and `MaterialSwitch` all report changes. The
difficulty chips:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupFragment.kt:72-81
        b.difficultyGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull()
            selectedDifficulty = when (id) {
                R.id.chipEasy -> Difficulty.EASY
                R.id.chipMedium -> Difficulty.MEDIUM
                R.id.chipHard -> Difficulty.HARD
                else -> null
            }
            update(b, questions)
        }
```

`singleSelection="true"` in the XML makes the group behave like radio buttons; the listener maps the
checked id to the enum. `TestFragment.kt:175-189` goes further: when a choice `RadioButton` is checked
it records the answer and unchecks all the other cards manually, because each option is its own
`MaterialCardView`.

### Seekbar change

The question-count slider maps a 0–19 progress to the 5–24 allowed count:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupFragment.kt:85-97
        b.countSeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                questionCount = (progress + PracticeFilter.MIN_QUESTION_COUNT).coerceIn(
                    PracticeFilter.MIN_QUESTION_COUNT,
                    PracticeFilter.MAX_QUESTION_COUNT,
                )
                update(b, questions)
            }
            // ...
        })
```

`onProgressChanged` fires continuously as the thumb moves; `onStartTrackingTouch` and
`onStopTrackingTouch` are no-ops here. `SettingsFragment.kt:89-99` uses the same listener to save the
daily goal in DataStore.

## The custom view: `ScoreRingView`

When no built-in view does the job, we subclass `View` and draw with a `Paint` on a `Canvas`. The score
ring on the result screen is a 270° arc with the score in the middle:

```xml
<!-- Source: app/src/main/res/layout/item_result_score_header.xml:10-13 -->
<com.ronansat.mobile.ui.common.ScoreRingView
    android:id="@+id/resultScoreRing"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content" />
```

### Custom attributes

`res/values/attrs.xml:3-9` declares four attributes:

```xml
<!-- Source: app/src/main/res/values/attrs.xml:3-9 -->
<declare-styleable name="ScoreRingView">
    <attr name="ringStrokeWidth" format="dimension" />
    <attr name="ringTrackColor" format="color" />
    <attr name="ringProgressColor" format="color" />
    <attr name="ringTextColor" format="color" />
</declare-styleable>
```

The view reads them with `withStyledAttributes` and supplies defaults from our colour/dimen tokens:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/ScoreRingView.kt:72-95
        context.withStyledAttributes(attrs, R.styleable.ScoreRingView, defStyleAttr, 0) {
            strokeWidthPx = getDimension(
                R.styleable.ScoreRingView_ringStrokeWidth,
                DEFAULT_STROKE_DP * metrics.density,
            )
            trackColor = getColor(
                R.styleable.ScoreRingView_ringTrackColor,
                ContextCompat.getColor(context, R.color.border),
            )
            // ...
        }
        captionColor = ContextCompat.getColor(context, R.color.ink_muted)
```

This is why the same view adapts to light and dark themes: the defaults come from resources, not from
hardcoded hex values. The `@JvmOverloads constructor` (`ScoreRingView.kt:22-26`) accepts the standard
`Context`, `AttributeSet`, `defStyleAttr` triple that the layout inflater passes.

### `onMeasure`

A custom `View` must decide its own size. `onMeasure` asks for 180dp and uses `resolveSize` to honour
the parent's `AT_MOST`/`EXACTLY` spec:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/ScoreRingView.kt:98-104
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desired = (DEFAULT_SIZE_DP * resources.displayMetrics.density).toInt()
        setMeasuredDimension(
            resolveSize(desired, widthMeasureSpec),
            resolveSize(desired, heightMeasureSpec),
        )
    }
```

Line-by-line: multiply dp by density to get pixels; `resolveSize` applies the parent's constraint;
`setMeasuredDimension` commits the result. Without this override, a `wrap_content` custom view would
default to the full parent size.

### `onDraw` and `Paint`

`arcPaint` is a `STROKE` paint with a `ROUND` cap and antialiasing (`ScoreRingView.kt:55-58`);
`textPaint` and `captionPaint` are centred antialiased paints (lines 59–65). `onDraw` computes the
square that fits inside the padding, draws the track arc, then the progress arc whose sweep is
`270° × fraction`, then centres the two text baselines:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/ScoreRingView.kt:117-135
        arcPaint.color = trackColor
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, arcPaint)

        val fraction = (score.toFloat() / maximum).coerceIn(0f, 1f)
        arcPaint.color = progressColor
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * fraction, false, arcPaint)

        val centerX = arcRect.centerX()
        val centerY = arcRect.centerY()
        // ...
        if (caption.isNotEmpty()) {
            val captionBaseline = scoreBaseline +
                // ...
            canvas.drawText(caption, centerX, captionBaseline, captionPaint)
        }
```

`START_ANGLE = 135f` and `SWEEP_ANGLE = 270f` (line 144–145) leave the gap at the bottom. The setters
for `score`, `maximum` and `caption` call `invalidate()` (`ScoreRingView.kt:29-47`), which asks Android
to redraw. `ResultAdapter.kt:56-57` sets `score` and `caption` when binding the header.

## Styles, themes and text appearances

These three are often confused; here is how this project uses each.

| Concept | Scope | Example | Effect |
|---|---|---|---|
| Theme | A window or context | `Theme.RonanSat` in `app/src/main/res/values/themes.xml:3-38` | Maps Material roles (`colorPrimary`, `colorSurface`) and sets default widget styles for the whole app. |
| Style | One view type | `Widget.RonanSat.Button` in `styles.xml:3-12` | Sets height, text appearance, background tint, corner radius and ripple on every button that references it. |
| Text appearance | Text only | `TextAppearance.RonanSat.Body` in `type.xml:29-36` | Sets font family, size, weight, colour and letter spacing for text. |

A style can inherit from another style with the dot notation: `Widget.RonanSat.Button.Secondary`
(`styles.xml:14-19`) inherits the primary button and overrides tint and stroke. The theme sets
`materialButtonStyle` to `@style/Widget.RonanSat.Button` (`app/src/main/res/values/themes.xml:33`) so even a button with no
explicit style looks right. `DESIGN.md:156-164` lists the non-negotiables that make this discipline
worthwhile: no hardcoded hex/dp/sp, no purple, no all-caps, 1dp hairlines and complete dark mode.

## How to demo this

1. Open the app and go to **Practice**: show the `RadioGroup`, the dynamically added `CheckBox`es, the
   `ChipGroup`, the `SeekBar` and the `ToggleButton`, and drag the slider to see the count label update
   (`PracticeSetupFragment.kt:85-97`).
2. Start a test. Tap a choice card to see the `RadioButton` checked-change handling
   (`TestFragment.kt:175-189`), tap the flag and grid `ImageButton`s, and type in a student-response
   question to see the `TextWatcher`.
3. On **Result**, point at the score ring and open `ScoreRingView.kt:98-136` to show `onMeasure` and
   `onDraw`; open `item_result_domain_table.xml` to show the `TableLayout`.
4. In **Settings**, toggle the `MaterialSwitch`es and drag the daily-goal `SeekBar`; switch dark mode
   to prove that colours come from `values/` and `values-night/`.
5. Open `activity_main.xml` and trace the hierarchy from `DrawerLayout` → `CoordinatorLayout` →
   `AppBarLayout`/`FragmentContainerView`/`BottomNavigationView`.
6. Mention that long-click is not implemented; the question bank uses a popup menu from an
   `ImageButton` instead (`QuestionBankFragment.kt:141-155`).

## Questions the lecturer may ask

**1. Why so many layout types instead of one?**
Each group has a strength: `LinearLayout` for simple stacks, `ConstraintLayout` for a flat root,
`RelativeLayout` for label/control rows, `TableLayout` for tabular data, `GridLayout` for a fixed grid,
`FrameLayout` for overlapping content, `DrawerLayout` and `CoordinatorLayout` for the app shell.

**2. What does `layout_weight` do in `LinearLayout`?**
It divides leftover space. In `fragment_test.xml:26-29` the question counter takes the remaining space
while the timer row keeps its own width; in lines 140–155 the back and next buttons split the row.

**3. Why `0dp` in a `ConstraintLayout` but not in a `LinearLayout`?**
In `ConstraintLayout`, `0dp` means "match the constraints" (`activity_login.xml:11-24`). In a weighted
horizontal `LinearLayout`, `0dp` makes width come purely from the weight.

**4. How is a `ChipGroup` different from a `RadioGroup`?**
Both allow single selection here, but chips are Material components with a checked-state colour list
(`color/chip_bg_selector.xml`) and a `setOnCheckedStateChangeListener`
(`PracticeSetupFragment.kt:72`).
Radio buttons use `setOnCheckedChangeListener`
(`PracticeSetupFragment.kt:61`).

**5. How does the app react to text input without buttons?**
Login uses a `TextWatcher` that validates on `afterTextChanged`
(`LoginActivity.kt:40-49`); the student-response field uses two-way data binding with
`@={viewModel.studentResponse}` (`fragment_test.xml:129`) plus a watcher for question-specific state.

**6. What is the difference between `ImageView` and `ImageButton`?**
Both display a drawable, but `ImageButton` is focusable/clickable and has a ripple by default. The test
screen uses `ImageButton`s for flag and grid actions with `contentDescription` for accessibility
(`fragment_test.xml:51-67`).

**7. How does a custom view get its attributes from XML?**
`declare-styleable` in `attrs.xml:3-9` defines the names; `withStyledAttributes` in
`ScoreRingView.kt:72-89` reads them with defaults from colour resources.

**8. Why call `invalidate()` in the setters?**
Because changing `score` changes what should be drawn; `invalidate()` schedules a new `onDraw` pass on
the next frame (`ScoreRingView.kt:29-47`).

**9. Are long clicks used anywhere?**
No. `setOnLongClickListener` does not appear in the app. The nearest interaction is the popup menu on
the question-bank overflow `ImageButton` (`QuestionBankFragment.kt:141-155`), driven by a normal click.

**10. What is the practical difference between a style and a theme?**
A style is applied to one view (`style="@style/Widget.RonanSat.Button"` in
`fragment_practice_setup.xml:181`); a theme is applied to a context/window in the manifest and sets
defaults for many views (`AndroidManifest.xml:19`, `app/src/main/res/values/themes.xml:3-38`).

## Key takeaways

- XML layouts inflate into `ViewGroup`/`View` trees; Kotlin binds them and attaches listeners.
- The app demonstrates nine group types, from `LinearLayout` to `DrawerLayout` and `NestedScrollView`.
- Widget events are lambdas: click, text change, checked change and seekbar change.
- Long-click is not implemented in this app; a popup menu is triggered by an `ImageButton` click.
- `ScoreRingView` is a real custom view: attributes, `onMeasure`, `Paint`/`Canvas` and `invalidate()`.
- Themes set app-wide Material roles, styles configure widget types, text appearances configure text.
- All sizes and colours come from resources, so light and dark themes share the same layouts.
- Accessible icons carry `contentDescription`, and touch targets use `@dimen/touch_target`.
