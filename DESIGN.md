# RonanSAT Mobile Design System: "The Warm Studio" for Android

This is the Android port of `ronansat-platform/docs/DESIGN.md`. The product must look like the same
product as learn.ronansat.com: **warm, calm, modern SaaS**. An off-white canvas, clean white cards,
1dp hairline borders, low soft shadows, and one pastel-gold accent that does the work. Grown-up and
quiet. Never toy-like, never the default purple Material look, never brutalist.

If a screen and this file disagree, fix the screen.

## 1. Tokens (single source of truth)

All values live in resources. **Never hardcode a hex, dp size or text size in a layout or in Kotlin.**
Reference `@color/…`, `@dimen/…`, `?attr/…`, `@style/…` only.

### Color (`res/values/colors.xml` light, `res/values-night/colors.xml` dark)

| Name | Light | Dark | Role |
|---|---|---|---|
| `paper_bg` | `#FAF9F7` | `#141210` | Window/page background |
| `surface` | `#FFFFFF` | `#1C1917` | Cards, sheets, inputs, app bar |
| `surface_raised` | `#FFFFFF` | `#24201D` | Dialogs, menus |
| `surface_inset` | `#FAF9F7` | `#181513` | Nested/muted panels |
| `ink` | `#1C1917` | `#ECE7E1` | Headings, body text, icons |
| `ink_muted` | `#78716C` | `#A8A29E` | Secondary text, captions, table headers |
| `border` | `#E7E3DD` | `#322D28` | Default 1dp hairline |
| `border_strong` | `#D8D2C8` | `#463F38` | Input outlines, emphasis dividers |
| `brand` | `#E0B354` | `#E0B354` | Primary button fill, selected control, focus |
| `brand_strong` | `#C99B3F` | `#D6A94A` | Pressed brand, gold text on surface |
| `brand_tint` | `#FAF1DE` | `#2D2517` | Selected rows, active nav item, active chip |
| `on_brand` | `#1C1917` | `#1C1917` | Text/icons ON gold. **Never white on gold** |
| `info` | `#2F6FEB` | `#6F9CFF` | Math section tag, links |
| `danger` | `#E0592F` | `#F2835E` | Wrong answers, destructive |
| `success` | `#1F9D6B` | `#43C590` | Correct answers, positive delta |
| `scrim` | `#731C1917` | `#99000000` | Dialog dim (flat, no blur) |
| `pastel_sky/mint/lavender/peach/butter/rose` | `#DCEBFA` `#DDF3E6` `#E9E2F8` `#FCE4D6` `#FBF0C9` `#F9DDE5` | darker variants (`#1E2A36` `#1D2C24` `#29243A` `#36261D` `#332C16` `#36222A`) | Calm card cover grounds / domain coding only |

**Color discipline:** a screen is mostly paper + white + ink. Gold appears on the ONE primary action
per region and on selected state. Blue/red/green appear only as small tags, icons, or answer state,
never as large fills. One gold emphasis per region.

### Shape and size (`res/values/dimens.xml`)

| Name | Value | Use |
|---|---|---|
| `radius` | `10dp` | Cards, buttons, inputs, panels |
| `radius_sm` | `7dp` | Chips, list rows, small controls |
| `radius_lg` | `14dp` | Dialogs and bottom sheets only |
| `hairline` | `1dp` | Every border. No 2dp/4dp borders |
| `space_1..space_8` | `4 8 12 16 20 24 32 40dp` | Spacing scale; use only these |
| `page_gutter` | `16dp` (`24dp` in `values-sw600dp`) | Screen horizontal padding |
| `control_height` | `40dp` (`32dp` compact) | Buttons, inputs, chips. Min touch target stays 48dp via insets |
| `app_bar_height` | `56dp` | Toolbar |

### Depth

Elevation is soft. Cards use `app:cardElevation="0dp"` + 1dp `@color/border` stroke at rest
(`MaterialCardView`), or `1dp` elevation with a warm shadow where lift is needed. Dialogs use `8dp`.
No hard offset shadows, no thick borders, no blur behind dialogs (flat `scrim`).

### Typography (`res/font/`, fonts in `design/fonts/`, OFL licensed)

- Body/UI: **DM Sans** (`dm_sans_400/500/600/700.ttf`) as a `font-family` XML `@font/dm_sans`.
- Display/headings: **Bricolage Grotesque** (`bricolage_grotesque_600/700/800.ttf`) as `@font/bricolage_grotesque`.
- Question/passage reading text: serif (`serif` system family), 17sp, line spacing 1.5. Reading surface stays serif.

Text appearances (`res/values/type.xml`), all sentence case, normal letter spacing (`0`):

| Style | Font | Size/weight | Color |
|---|---|---|---|
| `TextAppearance.RonanSat.Display` | Bricolage | 28sp / 800 | ink |
| `TextAppearance.RonanSat.Headline` | Bricolage | 22sp / 700 | ink |
| `TextAppearance.RonanSat.Title` | DM Sans | 17sp / 600 | ink |
| `TextAppearance.RonanSat.Body` | DM Sans | 15sp / 400 | ink |
| `TextAppearance.RonanSat.BodyMuted` | DM Sans | 14sp / 400 | ink_muted |
| `TextAppearance.RonanSat.Label` | DM Sans | 14sp / 600 | ink (buttons) |
| `TextAppearance.RonanSat.Caption` | DM Sans | 12sp / 500 | ink_muted |
| `TextAppearance.RonanSat.Stat` | Bricolage | 32sp / 800 | ink (score numbers) |
| `TextAppearance.RonanSat.Reading` | serif | 17sp / 400, lineSpacingMultiplier 1.5 | ink |

## 2. Theme

`Theme.RonanSat` extends `Theme.Material3.DayNight.NoActionBar` and maps every Material role to the
tokens above (`colorPrimary=brand`, `colorOnPrimary=on_brand`, `colorPrimaryContainer=brand_tint`,
`colorOnPrimaryContainer=ink`, `colorSurface=surface`, `colorOnSurface=ink`,
`colorOnSurfaceVariant=ink_muted`, `colorOutline=border_strong`, `colorOutlineVariant=border`,
`android:colorBackground=paper_bg`, `colorError=danger`, `colorSecondary=ink`, `colorTertiary=info`).
Also set `fontFamily`, `android:fontFamily` to DM Sans, `shapeAppearanceSmallComponent`/`Medium`/`Large`
to `radius_sm`/`radius`/`radius_lg`, status bar = `paper_bg` with light/dark icons, navigation bar
= `surface`. Material default component styles are overridden in `themes.xml` so that a plain
`MaterialButton` already looks right. **No purple anywhere.**

Dark mode is real: all of `values-night` exists and every screen must be checked in both.

## 3. Components (styles in `res/values/styles.xml`; reuse, do not restyle per screen)

- **Primary button** `Widget.RonanSat.Button`: gold fill, `on_brand` label, `radius`, 40dp height,
  `TextAppearance.RonanSat.Label`, no all caps (`android:textAllCaps=false`), no elevation, ripple
  `brand_strong`. One per region.
- **Secondary button** `Widget.RonanSat.Button.Secondary`: `surface` fill, 1dp `border_strong` stroke, ink label.
- **Text button** `Widget.RonanSat.Button.Text`: ink_muted label, used for tertiary actions.
- **Destructive** `Widget.RonanSat.Button.Danger`: secondary shape with `danger` label (not a red fill).
- **Card** `Widget.RonanSat.Card`: `MaterialCardView`, `surface`, 1dp `border` stroke, `radius`, 0dp elevation, `space_4` padding.
- **Muted panel** `Widget.RonanSat.Card.Muted`: `surface_inset`, no stroke.
- **Input** `Widget.RonanSat.TextInput`: `TextInputLayout` outlined, `border_strong` stroke,
  `brand` focused stroke, `radius`, helper text under field for explanations (no tooltips).
- **Choice row** (answer options A-D): a full-width card row `radius_sm`, 1dp `border`; a circular
  letter badge (A/B/C/D) on the left; **selected** = `brand_tint` fill + `brand` stroke + gold
  badge with ink letter; **correct (review)** = `success` stroke + small success check; **wrong (review)**
  = `danger` stroke + small cross. The underlying control is still a `RadioButton` in a `RadioGroup`
  (syllabus Ch5), styled with `buttonTint=brand`.
- **Chip/tag** `Widget.RonanSat.Chip`: `radius_sm` (not full pill), 1dp `border`, `ink_muted` text,
  checked = `brand_tint` + `brand` stroke + ink text. Section tags: Reading & Writing = pastel_peach
  ground, Math = pastel_sky ground, both with ink text.
- **Selected state** (nav item, tab, filter, grid cell): `brand_tint` + ink. Solid gold fill is for
  the primary button and the current question cell only.
- **Toolbar**: `surface` background, 1dp bottom `border` divider, title in `TextAppearance.RonanSat.Title`,
  ink icons. No colored app bar.
- **Navigation drawer**: `surface`, header with the Ronan SAT logo (vector drawable from
  `design/logo.svg`) + display name + email in ink_muted; item active = `brand_tint` shape
  (`itemShapeFillColor`), `itemShapeAppearance` radius_sm, item text DM Sans 15sp 500, icons ink.
  Grouped sections with small muted sentence-case headings. Settings and Log out pinned at bottom.
- **Bottom navigation**: `surface`, 1dp top divider, active indicator = `brand_tint`, icons ink,
  labels sentence case. Max 4 items (Home, Practice, History, Error log).
- **Question navigator grid**: square cells `radius_sm`, 1dp `border`; answered = `brand_tint`;
  current = `brand` fill with ink number; marked for review = small `brand_strong` flag dot.
- **Stat tile**: muted panel, big number in `TextAppearance.RonanSat.Stat`, caption under it with unit
  ("12 tests", "1340 best score"). Numbers always carry units.
- **Score ring** (result screen): a custom `View` drawing a 270° arc, track `border`, progress
  `brand`, score in Stat style in the centre, "out of 1600" caption.
- **Table** (per-domain breakdown, `TableLayout`): header row `surface_inset` with ink_muted 12sp
  labels, rows separated by 1dp `border`, no zebra.
- **Empty state**: one line of ink_muted text + one secondary button. No illustrations of nothing.
- **Dialogs**: `MaterialAlertDialogBuilder` with `ThemeOverlay.RonanSat.Dialog` (`radius_lg`,
  surface_raised, gold positive button label in brand_strong, neutral in ink_muted).
- **Snackbar**: `bg_inverse` (`ink` light / `#ECE7E1` dark) with inverse text; action in `brand`.
- **Loading**: thin `LinearProgressIndicator` (`brand` on `border` track) at top of content, or a
  shimmer-free skeleton card. Splash is the logo alone on paper_bg.
- **Icons**: Material Symbols Rounded style vector drawables, 24dp, tinted ink / ink_muted. Never
  multicolor. App launcher icon: the Ronan SAT mark on `paper_bg` (adaptive icon).

## 4. Layout and copy

- One headline per screen plus at most one short muted supporting line. No stickers above titles,
  no marketing subtitles.
- **Sentence case everywhere** ("Start practice", "Error log"). `textAllCaps=false` on every button,
  tab and menu. Only SAT, PDF, AI, A-D stay uppercase.
- Content padded by `page_gutter`; vertical rhythm from the spacing scale; sections separated by
  `space_6`.
- Card text clamps: titles `maxLines=2` + `ellipsize=end`, descriptions `maxLines=3`.
- Motion: color/elevation changes only on press (ripple). Fragment transitions are a 200ms
  cross-fade (`MaterialFadeThrough`) or shared axis; no bouncy scale, no rotation.
  Respect `Settings.Global.ANIMATOR_DURATION_SCALE == 0`.
- Accessibility: every ImageButton has `contentDescription`; text contrast AA; touch targets ≥ 48dp.
- English only. Product copy is plain language a student or parent can parse.

## 5. Non-negotiables (reviewer will reject a phase that breaks these)

1. No hardcoded hex/dp/sp in layouts or Kotlin (except `0dp` match-constraint and `1dp` via `@dimen/hairline`).
2. No purple/default Material baseline colors; gold + paper + ink only.
3. No white text on gold.
4. No `textAllCaps=true`, no all-caps copy.
5. Borders are 1dp hairlines; radii only from tokens.
6. Both light and dark themes complete.
7. Every screen uses the shared styles above instead of restyling locally.
