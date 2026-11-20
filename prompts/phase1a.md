# Phase 1a: Gradle skeleton, manifest, design-system resources

Read `AGENTS.md`, `PLAN.md`, `DESIGN.md` first. Work in small steps: write one file, move on.
Do not draft whole files in your reasoning; write them with the file tools.

Scope: ONLY build files, manifest and resources. No domain Kotlin (phase 1b), no question data.

1. `settings.gradle.kts` (rootProject.name = "RonanSAT Mobile", include ":app", google/mavenCentral repos).
   Then generate the wrapper: `C:\Users\MHC\android-toolchain\gradle-8.11.1\bin\gradle.bat wrapper --gradle-version 8.11.1`.
2. `gradle/libs.versions.toml` with every library/version listed in `prompts/phase1.md` section 1
   (read that file only for the version list).
3. Root `build.gradle.kts` (plugins `apply false`). `app/build.gradle.kts` exactly per
   `prompts/phase1.md` section 1, with ALL dependencies declared now. `gradle.properties` per same.
   `app/proguard-rules.pro` (empty with a comment).
4. Resources per `DESIGN.md` Â§1â€“Â§3: `values/colors.xml`, `values-night/colors.xml`, `values/dimens.xml`,
   `values-sw600dp/dimens.xml`, `values/type.xml`, `values/themes.xml`, `values-night/themes.xml`,
   `values/styles.xml` (every widget style named in DESIGN Â§3), fonts: copy
   `design/fonts/*.ttf` into `app/src/main/res/font/` and create `font/dm_sans.xml` and
   `font/bricolage_grotesque.xml` font-family XML (use both `android:` and `app:` attributes).
5. `res/drawable/ic_logo.xml`: vector drawable converted from `design/logo.svg` (copy path data
   verbatim, keep fills, viewport = svg viewBox size). Adaptive launcher icon
   (`mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, `drawable/ic_launcher_foreground.xml`
   that insets the logo, `values/ic_launcher_background.xml` = paper_bg).
6. 24dp rounded-style vector icons: `ic_home, ic_practice, ic_history, ic_error_log, ic_question_bank,
   ic_live, ic_native_lab, ic_settings, ic_about, ic_logout, ic_flag, ic_timer, ic_share, ic_check,
   ic_close, ic_arrow_back, ic_arrow_forward, ic_menu, ic_sync` (use Material Symbols path data,
   `android:tint="?attr/colorOnSurface"`).
7. `strings.xml` (all user-facing labels for the screens in PLAN.md, sentence case), `plurals.xml`
   (questions, tests, minutes), `arrays.xml` (sections, difficulties).
8. `AndroidManifest.xml`: application `android:name=".RonanSatApp"` (create a minimal
   `RonanSatApp.kt : Application()` with an empty `AppContainer` class inside the package so it
   compiles), theme `@style/Theme.RonanSat`, icon/roundIcon, permissions INTERNET,
   ACCESS_NETWORK_STATE, POST_NOTIFICATIONS. Launcher `MainActivity` (create a minimal
   `MainActivity.kt` + `activity_main.xml` that shows the logo, the app name in Display style, a
   muted supporting line, a primary and a secondary button using the shared styles, on paper_bg).
   XML comments on every manifest element explaining it (syllabus Ch4).

Done when `.\gradlew.bat assembleDebug --console=plain` prints BUILD SUCCESSFUL. Fix all resource
errors (AAPT) yourself. Then write the `## Phase report`.

