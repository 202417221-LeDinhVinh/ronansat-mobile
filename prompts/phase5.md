# Phase 5: final design polish from the reviewer's screenshot audit

Read `AGENTS.md`, `DESIGN.md`. The app builds and 112 tests pass. Fix ONLY these defects, then re-run
`powershell -File tools\build.ps1` (bash timeout 1500000) and look at the regenerated PNGs in
`app/build/screenshots/` with your read tool to confirm each fix.

1. **Practice setup ToggleButton** renders as a grey default widget with all-caps "TIMED". Create
   `Widget.RonanSat.ToggleButton` (parent `Widget.AppCompat.Button` or a MaterialButton-like look):
   `textAllCaps=false`, `textOn`/`textOff` = "Timed"/"Untimed" from strings.xml, checked = `brand_tint`
   fill + `brand` 1dp stroke + ink text, unchecked = `surface` fill + `border_strong` stroke, `radius_sm`,
   `control_height`. Apply it to every ToggleButton (Practice setup, Settings). Use a `color/` state list
   and a `drawable/` selector, no code colours.
2. **RadioButton / CheckBox tint**: add `Widget.RonanSat.RadioButton` and `Widget.RonanSat.CheckBox`
   (`buttonTint` = state list: checked `brand`, unchecked `border_strong`) and set them as
   `radioButtonStyle` / `checkboxStyle` in both themes. Default the section RadioGroup to "Both sections".
3. **Result**: (a) "Share score" must use `Widget.RonanSat.Button.Text` (it is currently gold — only
   one gold button per region); (b) do not emit a SectionHeader for a section with no answered
   questions (the empty "Math" header); (c) review rows clip the prompt over "Your answer": give the
   prompt `maxLines=3` + `ellipsize=end` and lay the answer line below it with `space_1` margin, no
   overlap; (d) tint the check/cross icons `success` / `danger`.
4. **Login title** must use `TextAppearance.RonanSat.Headline` (Bricolage, 700).
5. Stat tiles on Home and Result must show the muted panel background (`bg_stat_tile`); confirm in PNG.
6. Native lab: keep the honest fallback text, but when the library is unavailable, still fill the C
   versus Kotlin card with the Kotlin rows and show "C: not loaded in this environment" in the C column
   instead of an empty card.

Do not change behaviour or tests except to keep them passing. Finish with `## Phase report`.
