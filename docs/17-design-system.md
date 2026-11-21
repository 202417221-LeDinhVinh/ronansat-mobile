# Design system

This document describes the Warm Studio design system of RonanSAT Mobile, the Android port of the
design used by the web platform. `DESIGN.md` is the design authority; the XML under
`app/src/main/res/` is the shipping authority. This document connects the two: every value, family,
weight and screen name below was read back out of the real files, so a student can check each claim
with the read tool before presenting it.

## Design principles

The product must look like the same product as learn.ronansat.com: warm, calm, modern SaaS. The
canvas is an off-white tone, the cards are clean white surfaces, the borders are one pixel hairlines
and the accent is one pastel gold that does the work. The result must feel grown up and quiet. It must
never look toy like, never like the default purple Material baseline and never brutalist.

If a screen and this document disagree, the screen is wrong and the screen is fixed. Every value used
by a screen comes from the token layer described below, never from a local constant. The only
exceptions allowed by `DESIGN.md` are `0dp` for match-constraint widths and `1dp` expressed through
`@dimen/hairline`.

The system is deliberately small. There is one canvas, two surface levels, one text colour plus one
muted text colour, one accent and three semantic colours (info, danger, success). A student can
reproduce any screen from memory once those roles are understood, which is exactly why the app uses
them everywhere instead of per-screen styling.

## Color tokens

The single source of truth is `app/src/main/res/values/colors.xml:3-28` for the light theme and
`app/src/main/res/values-night/colors.xml:3-28` for the dark theme. Both files declare the same 26
names in the same order; only the values change. That symmetry is what makes the night theme a real
theme rather than a filter.

| Token | Light value | Dark value | Role |
|---|---|---|---|
| `paper_bg` | `#FAF9F7` | `#141210` | Window and page background |
| `surface` | `#FFFFFF` | `#1C1917` | Cards, sheets, inputs, app bar |
| `surface_raised` | `#FFFFFF` | `#24201D` | Dialogs and menus |
| `surface_inset` | `#FAF9F7` | `#181513` | Nested muted panels |
| `ink` | `#1C1917` | `#ECE7E1` | Headings, body text, icons |
| `ink_muted` | `#78716C` | `#A8A29E` | Secondary text, captions, table headers |
| `border` | `#E7E3DD` | `#322D28` | Default one pixel hairline |
| `border_strong` | `#D8D2C8` | `#463F38` | Input outlines, emphasis dividers |
| `brand` | `#E0B354` | `#E0B354` | Primary button fill, selected control, focus |
| `brand_strong` | `#C99B3F` | `#D6A94A` | Pressed brand, gold text on surface |
| `brand_tint` | `#FAF1DE` | `#2D2517` | Selected rows, active nav item, active chip |
| `on_brand` | `#1C1917` | `#1C1917` | Text and icons on gold, never white on gold |
| `info` | `#2F6FEB` | `#6F9CFF` | Math section tag, links |
| `danger` | `#E0592F` | `#F2835E` | Wrong answers, destructive |
| `success` | `#1F9D6B` | `#43C590` | Correct answers, positive delta |
| `scrim` | `#731C1917` | `#99000000` | Dialog dim, flat without blur |
| `pastel_sky` | `#DCEBFA` | `#1E2A36` | Calm ground for the math domain tag |
| `pastel_mint` | `#DDF3E6` | `#1D2C24` | Calm ground for the science domain tag |
| `pastel_lavender` | `#E9E2F8` | `#29243A` | Calm ground for the humanities domain tag |
| `pastel_peach` | `#FCE4D6` | `#36261D` | Calm ground for the writing domain tag |
| `pastel_butter` | `#FBF0C9` | `#332C16` | Calm ground for the language domain tag |
| `pastel_rose` | `#F9DDE5` | `#36222A` | Calm ground for the arts domain tag |
| `bg_inverse` | `#1C1917` | `#ECE7E1` | Inverse background for snackbars and emphasis |
| `inverse_text` | `#ECE7E1` | `#1C1917` | Text on the inverse background |
| `transparent` | `#00000000` | `#00000000` | Transparent fill for text buttons and overlays |
| `stat_tile_bg` | `#F3F0EA` | `#241F1B` | Home statistics tile background |

Color discipline: a screen is mostly paper, white and ink. Gold appears on the single primary action
of a region and on the selected state. Blue, red and green appear only as small tags, icons or answer
state, never as large fills. One gold emphasis per region.

Two pairs deserve special attention. `on_brand` stays `#1C1917` in both themes because the gold fill
stays `#E0B354` in both; the rule "never white on gold" is enforced by the token, not by a code
review comment. `bg_inverse` and `inverse_text` swap values in night mode so a Snackbar always inverts
whatever the page is doing, rather than being permanently dark.

## Shape and spacing

Every dimension used by the app is declared in `app/src/main/res/values/dimens.xml:3-23`. There are
21 values. The wide-screen resource `app/src/main/res/values-sw600dp/dimens.xml:3-3` overrides exactly
one of them, `page_gutter`, from 16dp to 24dp. No layout declares a raw dp for padding, radius or
control height.

### Base scale

| Dimen | Value | Use |
|---|---|---|
| `radius` | `10dp` | Cards, buttons, inputs and panels; the medium Material shape |
| `radius_sm` | `7dp` | Chips, choice rows, navigator cells and the small Material shape |
| `radius_lg` | `14dp` | Dialogs and bottom sheets only; the large Material shape |
| `hairline` | `1dp` | Every border and stroke; there are no 2dp or 4dp borders |

### Spacing scale

| Dimen | Value | Typical use |
|---|---|---|
| `space_1` | `4dp` | Tight vertical gaps under captions and between a badge and its label |
| `space_2` | `8dp` | Horizontal padding inside tags and top margins on small rows |
| `space_3` | `12dp` | Form field gaps, choice-row padding, navigator sheet padding |
| `space_4` | `16dp` | Default card content padding and stat-tile padding |
| `space_5` | `20dp` | Gap before a primary action button |
| `space_6` | `24dp` | Gap before a form block or between major sections |
| `space_7` | `32dp` | Logo size on the login screen |
| `space_8` | `40dp` | Largest rhythm step, available for section separation |

The eight steps are geometric in intent rather than a free choice: a layout is expected to pick the
closest step instead of inventing `13dp` or `18dp`. This is visible in `activity_login.xml`, where the
logo uses `space_7`, the title `space_4`, the subtitle `space_2`, the fields `space_6` and `space_3`,
and the button `space_5`.

### Structural dimensions

| Dimen | Value | Use |
|---|---|---|
| `page_gutter` | `16dp` (phone) / `24dp` (sw600dp) | Horizontal padding of every screen root |
| `control_height` | `40dp` | Visual height of buttons, chips and the toggle |
| `control_height_compact` | `32dp` | Compact variant available for dense toolbars; the shipped layouts use `control_height` |
| `app_bar_height` | `56dp` | Toolbar height through `Widget.RonanSat.Toolbar` |
| `icon_size` | `24dp` | Standard icon width and height in rows and lists |
| `touch_target` | `48dp` | Minimum touch box, set as `minHeight` on the remember-me checkbox |
| `about_photo_height` | `160dp` | About-screen portrait and the diagram preview in the error-log detail sheet |
| `chat_bubble_max_width` | `260dp` | Maximum width of a live chat bubble |
| `native_col_c_width` | `120dp` | Width of the Kotlin column in the native benchmark table |

`control_height_compact` is a real declared resource even though the current layouts choose the
40dp control everywhere. It is documented here because the rule is to use a token, not to omit a
token from the inventory. The 48dp `touch_target` is not in conflict with the 40dp control: the
visual control is 40dp and the clickable area is enlarged with `minHeight`, which preserves the look
while satisfying accessibility guidance.

## Depth

Elevation is soft. Cards use a zero elevation plus a one pixel `@color/border` stroke at rest, or one
dp elevation with a warm shadow where lift is needed. Dialogs use eight dp. There are no hard offset
shadows, no thick borders and no blur behind dialogs, the scrim is flat.

In code this is a single style: `Widget.RonanSat.Card` sets `cardElevation` to `0dp` and
`strokeWidth` to `@dimen/hairline` (`app/src/main/res/values/styles.xml:63-70`). The muted card then
removes the stroke and switches to `@color/surface_inset`
(`app/src/main/res/values/styles.xml:72-75`). No layout declares its own elevation value.

## Typography

Fonts are bundled, not fetched. DM Sans is a `font-family` resource at `@font/dm_sans` with four
weights in `design/fonts/`; Bricolage Grotesque is `@font/bricolage_grotesque` with three weights.
The reading surface uses the platform `serif` family and the code appearance uses `monospace`. All
ten text appearances live in `app/src/main/res/values/type.xml:3-86`. Each is a Material3 text
appearance child, so unspecified properties such as line spacing fall through to the Material3
parent rather than being reset.

The table below lists every appearance by its full resource name. "Weight" reports what the file
actually declares: `textFontWeight="800"`/`"700"` on the display faces and `textStyle="bold"` on
the DM Sans faces. "Line spacing" is explicit only where the XML sets a multiplier.

| Full name | Font family | Weight | Size | Colour | Line spacing | Screens that use it |
|---|---|---|---|---|---|---|
| `TextAppearance.RonanSat.Display` | `@font/bricolage_grotesque` | 800 (`textFontWeight`) | 28sp | `@color/ink` | Inherited from Material3 parent | Splash |
| `TextAppearance.RonanSat.Headline` | `@font/bricolage_grotesque` | 700 (`textFontWeight`) | 22sp | `@color/ink` | Inherited from Material3 parent | Login, home, practice setup, live room, native lab, settings |
| `TextAppearance.RonanSat.Title` | `@font/dm_sans` | bold (`textStyle`) | 17sp | `@color/ink` | Inherited from Material3 parent | About, drawer header, home, practice setup, native lab, settings, result table, live countdown, section headers, history rows, test navigator sheet, toolbar titles |
| `TextAppearance.RonanSat.Body` | `@font/dm_sans` | normal | 15sp | `@color/ink` | Inherited from Material3 parent | Login checkbox, live announcements, concepts, review rows, choice rows, practice setup, error rows, settings, live chat, navigator cells, question bank, test, domain rows, result header, radio and checkboxes, drawer items |
| `TextAppearance.RonanSat.BodyMuted` | `@font/dm_sans` | normal | 14sp | `@color/ink_muted` | Inherited from Material3 parent | Login subtitle, announcements, about, drawer header, concepts, review rows, error log, home, splash, history, practice setup, live room, native lab, question bank, settings, text buttons, inactive bottom-nav item |
| `TextAppearance.RonanSat.Label` | `@font/dm_sans` | bold (`textStyle`) | 14sp | `@color/ink` | Inherited from Material3 parent | Choice badges; also primary, secondary and toggle buttons and the active bottom-nav item through styles |
| `TextAppearance.RonanSat.Caption` | `@font/dm_sans` | bold (`textStyle`) | 12sp | `@color/ink_muted` | Inherited from Material3 parent | Concepts, stat tiles, native lab, error rows, live chat, live countdown, domain rows, result header, history rows, tags, offline banner, dynamically built lifecycle and error-log TextViews |
| `TextAppearance.RonanSat.Stat` | `@font/bricolage_grotesque` | 800 (`textFontWeight`) | 32sp | `@color/ink` | Inherited from Material3 parent | Home stat tiles, result score header |
| `TextAppearance.RonanSat.Code` | `monospace` | normal | 12sp | `@color/ink` | `lineSpacingMultiplier="1.3"` | Declared but not referenced by any layout in the current build; reserved for monospace snippets |
| `TextAppearance.RonanSat.Reading` | `serif` | normal | 17sp | `@color/ink` | `lineSpacingMultiplier="1.5"` | Question passages on the test screen |

A few concrete citations make the table checkable. The splash title is the only Display use, at
`app/src/main/res/layout/activity_splash.xml:21`. The test passage is the only Reading use, at
`app/src/main/res/layout/fragment_test.xml:91`; the 1.5 line spacing is what makes long passages
comfortable without changing the 17sp size. The score numbers are Stat at
`app/src/main/res/layout/item_result_score_header.xml:32` and
`app/src/main/res/layout/item_stat_tile.xml:21`. The choice badge is Label at
`app/src/main/res/layout/item_choice.xml:36`, while its option text is Body at
`app/src/main/res/layout/item_choice.xml:44`.

The Code appearance is the one honest gap between the design and the build. It is fully declared in
`app/src/main/res/values/type.xml:70-77` with the monospace family and a 1.3 multiplier, but a grep of
the layout folder finds no `@style/TextAppearance.RonanSat.Code` reference. The native lab currently
uses BodyMuted and Caption for its labels, so no shipped screen renders monospace text. This is
recorded rather than hidden: adding it to a code-preview row would be a one-line layout change.

Every appearance sets `android:letterSpacing` to `0`, which keeps the quiet, untracked look. Titles
and captions are bold while body copy is normal, so hierarchy comes from the family and weight
before it comes from size. Sentence case is a copy rule enforced in strings, not by `textAllCaps`,
which is false on every button style.

## Theme and Material role mapping

`Theme.RonanSat` extends `Theme.Material3.DayNight.NoActionBar` and maps every Material role to the
tokens. The mapping lives in `app/src/main/res/values/themes.xml:3-38` and the dark copy in
`app/src/main/res/values-night/themes.xml:3-38`. The two blocks are identical except for
`windowLightStatusBar` and `windowLightNavigationBar`, which flip from true to false so the icons stay
legible on the dark system bars.

The mapping covers the primary, on primary, primary container, on primary container, secondary,
on secondary, secondary container, on secondary container, tertiary, on tertiary, error, on error,
surface, on surface, surface variant, on surface variant, outline, outline variant, background,
on background, error, status bar, navigation bar, font family and the three shape appearances. The
splash theme and the dialog overlay are declared at `app/src/main/res/values/themes.xml:53-61` and the
night copies of the same at `app/src/main/res/values-night/themes.xml:40-48`.

The Material component styles are pointed at the Warm Studio widgets through the theme: the material
button style is `Widget.RonanSat.Button`, the material card view style is `Widget.RonanSat.Card`,
the text input style is `Widget.RonanSat.TextInput`, the radio button style is `Widget.RonanSat.RadioButton`
and the checkbox style is `Widget.RonanSat.CheckBox`. These five assignments are the reason a plain
`MaterialButton` or `MaterialCardView` added later already looks correct.

### Worked example: one token, four hops

Follow the `brand` token from a hex literal to a gold button the user can tap.

**Hop 1 — the token.** The light palette declares the gold and its two supporting colours:

```xml
<!-- Source: app/src/main/res/values/colors.xml:11-14 -->
<color name="brand">#E0B354</color>
<color name="brand_strong">#C99B3F</color>
<color name="brand_tint">#FAF1DE</color>
<color name="on_brand">#1C1917</color>
```

`brand` is the fill, `brand_strong` is the ripple and the pressed text colour, `brand_tint` is the
selected-state wash and `on_brand` is the only legal label colour on the fill. The night file repeats
the same four names with `brand` unchanged and a slightly lighter `brand_strong`
(`app/src/main/res/values-night/colors.xml:11-14`).

**Hop 2 — the Material role.** The theme turns the token into the role that Material components ask
for:

```xml
<!-- Source: app/src/main/res/values/themes.xml:3-8 -->
<style name="Theme.RonanSat" parent="Theme.Material3.DayNight.NoActionBar">
    <item name="colorPrimary">@color/brand</item>
    <item name="colorOnPrimary">@color/on_brand</item>
    <item name="colorPrimaryContainer">@color/brand_tint</item>
    <item name="colorOnPrimaryContainer">@color/ink</item>
    <item name="colorSecondary">@color/ink</item>
```

Because the parent is `Theme.Material3.DayNight.NoActionBar`, Material's own button styling reads
`colorPrimary` for its default brand tint. Mapping that role to the token means even a button that
forgets its style would be gold rather than Material purple. `colorPrimaryContainer` likewise gives
chips and selected containers the pale gold wash, and `colorOnPrimaryContainer` keeps the text ink.

**Hop 3 — the widget style.** The shared style pins the same tokens directly and adds the Warm Studio
shape and motion rules:

```xml
<!-- Source: app/src/main/res/values/styles.xml:3-12 -->
<style name="Widget.RonanSat.Button" parent="Widget.Material3.Button">
    <item name="android:layout_height">@dimen/control_height</item>
    <item name="android:textAppearance">@style/TextAppearance.RonanSat.Label</item>
    <item name="android:textAllCaps">false</item>
    <item name="android:backgroundTint">@color/brand</item>
    <item name="android:textColor">@color/on_brand</item>
    <item name="cornerRadius">@dimen/radius</item>
    <item name="elevation">0dp</item>
    <item name="rippleColor">@color/brand_strong</item>
</style>
```

Notice the explicit `backgroundTint` at line 7. The style does not rely on `colorPrimary` alone; it
restates `@color/brand` so the fill is unambiguous even if the button is used under a different theme
overlay. The 40dp height, 10dp radius, 14sp bold label and zero elevation all come from tokens. The
ripple is the one motion colour, and there is no uppercase transformation.

**Hop 4 — the real view.** The login screen's continue button is a concrete instance:

```xml
<!-- Source: app/src/main/res/layout/activity_login.xml:103-110 -->
<com.google.android.material.button.MaterialButton
    android:id="@+id/buttonContinue"
    style="@style/Widget.RonanSat.Button"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginTop="@dimen/space_5"
    android:enabled="false"
    android:text="@string/login_submit" />
```

The layout contains no colour, radius or text-size literal. It supplies the id, width, top margin
and string; everything visual arrives through `style`. The button starts disabled because login
validation enables it only when both fields are valid (`app/src/main/java/com/ronansat/mobile/ui/login/LoginActivity.kt:79`).

There is also a fifth, invisible hop: `materialButtonStyle` at
`app/src/main/res/values/themes.xml:33` makes the same style the default for every `MaterialButton`
in the app, so a view that omits `style` entirely still resolves to `Widget.RonanSat.Button`. This is
why `Widget.RonanSat.Button` appears explicitly in only a handful of layouts — the rest inherit it.

The same chain repeats for the other components. `cardBackgroundColor` and `strokeColor` in the card
style come from `@color/surface` and `@color/border`; the text input's `boxStrokeColor` comes from
`@color/border_strong` and its corners from `@dimen/radius`; the toolbar title uses Title and the
navigation active state uses `brand_tint`. Once the reader understands the button, the rest of the
system is the same pattern with different roles.

## Widget styles

The widget styles live in `app/src/main/res/values/styles.xml:3-12` for the primary button, `:14-19`
for the secondary button, `:21-30` for the text button, `:32-34` for the danger button, `:36-47` for
the toggle button, `:49-54` for the radio button, `:56-61` for the checkbox, `:63-70` for the card,
`:72-75` for the muted card, `:77-85` for the text input, `:87-94` for the chip, `:96-103` for the
toolbar, `:105-113` for the navigation view, `:115-121` for the bottom navigation, `:123-126` for the
choice row, `:128-131` for the stat tile, `:133-136` for the grid cell, `:138-146` for the tag, `:148-156`
for the offline banner and `:158-164` for the peach and sky tags.

Where each style is used: `Widget.RonanSat.Button` is the theme default for every material button and is also set explicitly in `activity_login.xml`, `fragment_home.xml`, `fragment_live_room.xml`, `fragment_native_lab.xml`, `fragment_practice_setup.xml` and `item_result_footer.xml`; `Widget.RonanSat.Button.Secondary` in `activity_about.xml`, `fragment_home.xml`, `fragment_live_room.xml`, `fragment_test.xml` and `item_result_footer.xml`; `Widget.RonanSat.Button.Text` in `item_result_footer.xml`; `Widget.RonanSat.Button.Danger` in `fragment_settings.xml`; `Widget.RonanSat.ToggleButton` in `fragment_practice_setup.xml` and `fragment_settings.xml`; `Widget.RonanSat.RadioButton` in `fragment_practice_setup.xml` and `item_choice.xml`; `Widget.RonanSat.CheckBox` in `activity_login.xml`; `Widget.RonanSat.Card` in `fragment_home.xml`, `fragment_native_lab.xml`, `item_live_chat.xml`, `item_live_countdown.xml` and `item_question_bank.xml`; `Widget.RonanSat.Card.Muted` in `fragment_test.xml` and `item_live_announcement.xml`; `Widget.RonanSat.TextInput` in `activity_login.xml`, `fragment_live_room.xml` and `fragment_test.xml`; `Widget.RonanSat.Chip` in `fragment_error_log.xml`, `fragment_live_room.xml` and `fragment_practice_setup.xml`; `Widget.RonanSat.Toolbar` in `activity_about.xml` and `activity_main.xml`; `Widget.RonanSat.NavigationView` and `Widget.RonanSat.BottomNavigation` in `activity_main.xml`; `Widget.RonanSat.ChoiceRow` in `item_choice.xml`; `Widget.RonanSat.StatTile` in `item_stat_tile.xml` and `item_result_score_header.xml`; `Widget.RonanSat.GridCell` in `item_navigator_cell.xml`; `Widget.RonanSat.Tag` in `item_domain_row.xml` and `item_question_bank.xml`; `Widget.RonanSat.OfflineBanner` in `activity_main.xml`; `Widget.RonanSat.Tag.Peach` and `Widget.RonanSat.Tag.Sky` are defined for the peach and sky tag backgrounds but are not inflated by any layout directly. The home screen instead assigns `@drawable/bg_tag_peach` or `@drawable/bg_tag_sky` programmatically to its domain tags (`app/src/main/java/com/ronansat/mobile/ui/home/HomeFragment.kt:75-77`).

The primary button is the gold fill with the ink label, the radius, the forty dp height, the label text
appearance, no all caps, no elevation and a brand strong ripple. The secondary button uses the surface
fill and the strong border stroke. The text button uses the muted label and a transparent fill. The
danger button keeps the secondary shape and only swaps the label to the danger color, which is why a
destructive action never becomes a large red block.

The card uses the material card view with the surface color, the border stroke, the radius, the zero
elevation and the space four padding. The muted card uses the inset surface without a stroke. The text
input is the outlined text input layout with the strong border stroke, the brand focused stroke, the
radius and helper text under the field for explanations.

Selected states are colour-state lists rather than code branches. A chip flips between
`@color/chip_bg_selector` and `@color/chip_stroke_selector`; the choice card, its badge and the badge
label use four paired selectors so a selected or correct answer changes as one unit. The navigator
grid is the one place where a solid gold fill is allowed: `NavigatorAdapter` paints the current cell
with `@color/brand`, answered cells with `@color/brand_tint` and the flag dot with `brand_strong`
(`app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:282-292`).

## Color state lists

Selected and checked states do not hardcode colors. They use the selectors in
`app/src/main/res/color/`, for example `chip_bg_selector.xml:1-5` for the chip background and
`chip_stroke_selector.xml:1-5` for the chip stroke.

The choice controls use `choice_card_bg.xml:1-5`, `choice_card_stroke.xml:1-5`,
`choice_badge_bg.xml:1-5` and `choice_badge_text.xml:1-5` so that the selected answer card, the badge
and the badge label all follow the same state. The toggle, radio, checkbox and navigation states use
`toggle_text_color.xml:1-5`, `control_button_tint.xml:1-5`, `nav_bottom_item_color.xml:1-5` and
`nav_drawer_item_color.xml:1-5`.

Each selector is only five lines because it reuses the same three tokens: the rest state, the
selected or checked state and a disabled state. Adding a new selected component means writing another
five-line selector, not editing a Kotlin `when` statement. This is the state equivalent of the token
rule for colours: the state machine lives in resources so it can be reviewed in one folder.

## Shape drawables

The shape resources stay token driven. `bg_badge.xml:1-5`, `bg_dot_flag.xml:1-5`, `bg_tag_brand.xml:1-6`,
`bg_tag_peach.xml:1-6`, `bg_tag_sky.xml:1-6`, `bg_code.xml:1-9`, `bg_stat_tile.xml:1-11` and
`bg_toggle.xml:1-21` are the shape drawables behind the badges, flags, tags, code panel, stat tiles
and the toggle switch.

`bg_code.xml` is worth noting because it is the background intended for the Code text appearance
described above: together they would form the monospace code panel from the web design. The panel
background exists in resources; only the matching TextView use is absent from the shipped layouts.

## Dark mode

Dark mode is a real theme and not a separate palette bolted on. All tokens exist in
`app/src/main/res/values-night/` and the theme parent stays `Theme.Material3.DayNight.NoActionBar`.

The user can switch the night mode from the settings screen. The switch writes the preference and
calls `AppCompatDelegate.setDefaultNightMode` with `MODE_NIGHT_YES` or `MODE_NIGHT_NO`, as seen in
`app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt:65-72`. The theme follows the
system by default and the preference overrides it for the session.

Because both theme files map the same roles to the same token names, a widget style never needs a
`-night` copy. Only colours change; `@dimen/radius`, `@style/TextAppearance.RonanSat.Body` and the
widget styles are shared by both variants. The screen captures in the next section are the proof:
they were taken with the same layouts and only the night qualifier changed.

## Light and dark

Every main screen was captured twice by `ScreenshotTest` with the same layout and only the `+night`
qualifier toggled (`app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt:58-64`). The
committed copies live in `docs/images/`. Read each row left to right to check that paper becomes
near-black, surfaces lift by a few levels, ink becomes warm off-white and gold stays gold.

| Screen | Light | Dark |
|---|---|---|
| Home | ![Home light](images/home-light.png) | ![Home dark](images/home-dark.png) |
| Login | ![Login light](images/login-light.png) | ![Login dark](images/login-dark.png) |
| Practice setup | ![Practice light](images/practice-light.png) | ![Practice dark](images/practice-dark.png) |
| Test (multiple choice) | ![Test MC light](images/test-mc-light.png) | ![Test MC dark](images/test-mc-dark.png) |
| Test (student response) | ![Test SR light](images/test-sr-light.png) | ![Test SR dark](images/test-sr-dark.png) |
| Result | ![Result light](images/result-light.png) | ![Result dark](images/result-dark.png) |
| History | ![History light](images/history-light.png) | ![History dark](images/history-dark.png) |
| Error log | ![Error log light](images/errorlog-light.png) | ![Error log dark](images/errorlog-dark.png) |
| Question bank | ![Question bank light](images/questionbank-light.png) | ![Question bank dark](images/questionbank-dark.png) |
| Native lab | ![Native lab light](images/nativelab-light.png) | ![Native lab dark](images/nativelab-dark.png) |
| Live room | ![Live room light](images/liveroom-light.png) | ![Live room dark](images/liveroom-dark.png) |
| Settings | ![Settings light](images/settings-light.png) | ![Settings dark](images/settings-dark.png) |
| About | ![About light](images/about-light.png) | ![About dark](images/about-dark.png) |

What to look for in the pairs: the active bottom-navigation item is a pale gold wash in light mode
and a deep brown wash in night mode, the chosen answer card keeps the same warm hue, and the
offline banner uses the inset surface in both. The score ring and stat tiles remain readable because
their track and number colours come from tokens rather than fixed white or black.

## Porting the web design system to Android

`DESIGN.md` states that it is the Android port of the web design document. The token names were kept
wherever possible, so a web designer and an Android student can point at the same concept. The table
below maps each design-system token to the concrete Android resource that implements it.

| Web token (from `DESIGN.md`) | Android resource |
|---|---|
| `paper_bg` | `@color/paper_bg` in values and values-night |
| `surface`, `surface_raised`, `surface_inset` | `@color/surface`, `@color/surface_raised`, `@color/surface_inset` |
| `ink`, `ink_muted` | `@color/ink`, `@color/ink_muted` |
| `border`, `border_strong` | `@color/border`, `@color/border_strong`, consumed as `strokeWidth` of `@dimen/hairline` |
| `brand`, `brand_strong`, `brand_tint`, `on_brand` | `@color/brand` family, mapped to `colorPrimary` in `themes.xml` and used by `Widget.RonanSat.Button` |
| `info`, `danger`, `success` | `@color/info`, `@color/danger`, `@color/success` |
| `scrim` | `@color/scrim` on `ThemeOverlay.RonanSat.Dialog` |
| `pastel_sky` … `pastel_rose` | `@color/pastel_*` and the `@drawable/bg_tag_*` shapes |
| `bg_inverse`, `inverse_text` | `@color/bg_inverse`, `@color/inverse_text` used by Snackbars |
| `radius`, `radius_sm`, `radius_lg` | `@dimen/radius`, `@dimen/radius_sm`, `@dimen/radius_lg` and the three `ShapeAppearance.RonanSat.*` styles |
| `hairline` | `@dimen/hairline` |
| `space_1..space_8` | `@dimen/space_1` through `@dimen/space_8` |
| `page_gutter` | `@dimen/page_gutter` plus its `values-sw600dp` override |
| `control_height` | `@dimen/control_height` and `@dimen/control_height_compact` |
| `app_bar_height` | `@dimen/app_bar_height` |
| DM Sans body/UI | `@font/dm_sans` and the Body, BodyMuted, Label and Caption appearances |
| Bricolage Grotesque display | `@font/bricolage_grotesque` and the Display, Headline and Stat appearances |
| Serif reading surface | `TextAppearance.RonanSat.Reading` with `fontFamily=serif` |
| Primary button | `Widget.RonanSat.Button` |
| Card and muted panel | `Widget.RonanSat.Card` and `Widget.RonanSat.Card.Muted` |
| Chip and tag | `Widget.RonanSat.Chip`, `Widget.RonanSat.Tag` and the colour selectors |
| Toolbar, drawer, bottom navigation | `Widget.RonanSat.Toolbar`, `Widget.RonanSat.NavigationView`, `Widget.RonanSat.BottomNavigation` |
| Score ring | `com.ronansat.mobile.ui.common.ScoreRingView`, a custom view drawing a 270 degree arc |
| Empty state | One muted line plus one secondary action in each fragment's layout |

The port is not a literal copy. Material 3 supplies the parent theme and component base styles, so
the Android side expresses a web token as a resource plus a role mapping rather than as a CSS custom
property. Motion also differs in mechanism: the web system uses CSS transitions, while this app uses
an `android:alpha` animation on fragment navigation. The visual intent is the same.

## Accessibility

The design system requires AA text contrast, touch targets of at least forty eight dp, content
descriptions on every image button and no text that is too small to read. The buttons use the token
control height so the visual control is forty dp while the touch target is forty eight dp. The dialogs
and the snackbars use the token colors so the contrast holds in both themes.

The smallest shipped text is the 12sp Caption, used for metadata rather than instructions; the body
copy is 15sp and the reading surface is 17sp with generous line spacing. The muted colour is chosen
to stay above the contrast floor on both paper and surface, and it is never used for a primary
action label.

## Motion and layout copy

Motion changes color and elevation only on press, the ripple carries the brand strong color. Fragment
transitions are a two hundred millisecond cross fade: the navigation actions reference `@anim/fade_in`
and `@anim/fade_out`, both of which declare `android:duration="200"` (`app/src/main/res/anim/fade_in.xml:3`
and `app/src/main/res/anim/fade_out.xml:3`). There is no shared axis transition in this app. There is
no bouncy scale and no rotation, and the animator duration scale of the system is respected.

One headline per screen plus at most one short muted supporting line. Sentence case everywhere, the
text all caps flag is false on every button, tab and menu, only SAT, PDF, AI and A-D stay uppercase.

## Screenshots

The screenshot tests capture every screen in light and dark mode and write the PNG files under
`build/screenshots/`, with the committed copies used by this documentation in `docs/images/`. The
`capture` helper builds the file name from a screen name and a `light`/`dark` suffix
(`app/src/test/java/com/ronansat/mobile/screenshots/ScreenshotTest.kt:50-56`). The home screen is captured as `images/home-light.png` and `images/home-dark.png`, the login screen as
`images/login-light.png` and `images/login-dark.png`, the practice setup as
`images/practice-light.png` and `images/practice-dark.png`, the test screens as
`images/test-mc-light.png` and `images/test-mc-dark.png` or `images/test-sr-light.png` and
`images/test-sr-dark.png`, the result as `images/result-light.png` and `images/result-dark.png`,
the history as `images/history-light.png` and `images/history-dark.png`, the error log as
`images/errorlog-light.png` and `images/errorlog-dark.png`, the question bank as
`images/questionbank-light.png` and `images/questionbank-dark.png`, the native lab as
`images/nativelab-light.png` and `images/nativelab-dark.png`, the live room as
`images/liveroom-light.png` and `images/liveroom-dark.png`, the settings as `images/settings-light.png`
and `images/settings-dark.png`, and the about screen as `images/about-light.png` and
`images/about-dark.png`.

There is no splash capture because the splash is the logo alone on paper background; its appearance
is fully described by `Theme.RonanSat.Splash` and the two TextViews in `activity_splash.xml`.

## Empty states and feedback

Every screen has an empty state that is a single muted line plus one secondary action. The empty
state never shows an illustration of nothing. The loading state uses a thin brand progress bar at the
top of the content or a shimmer free skeleton card. The splash shows the logo alone on the paper
background.

Feedback is immediate: the primary button carries the brand strong ripple, the destructive action
uses the danger label on the secondary shape and the snackbar uses the inverse background with the
brand action. Wrong answers use the danger stroke and correct answers the success stroke on the
review cards, so the answer state reads before the explanation text.

## How to verify the system in code

A student can audit a screen in four passes. First, search its layout for a raw `#` colour or a raw
`dp` padding; there should be none outside match-constraint zeros. Second, check that every TextView
either declares a `TextAppearance.RonanSat.*` or inherits one from a widget style. Third, find the
style used by each component and follow its item names back to `colors.xml`, `dimens.xml` or
`type.xml`. Fourth, open the matching light and dark screenshots and confirm that only token values
changed.

This is also the review rule used by the project: a new screen that introduces a local constant is
sent back, while a new screen built entirely from tokens is accepted even if it looks slightly
different at first. Consistency of source is valued over pixel-perfect imitation.

## Key takeaways

- Tokens are the single source of truth and never hardcode values in layouts or Kotlin.
- Gold is the primary action color and never white on gold.
- One pixel hairlines, radii from tokens, soft elevation, flat scrim.
- DM Sans for UI, Bricolage Grotesque for display, serif for reading, monospace for the reserved Code style.
- Material roles map to Warm Studio tokens and the shared widget styles replace per screen restyling.
- A token reaches a view through four hops: colour resource, theme role, widget style, layout attribute.
- Dark mode is complete and the user can override it from settings.
- The Code appearance and the peach/sky tag styles are declared resources not yet used by a shipped screen.
