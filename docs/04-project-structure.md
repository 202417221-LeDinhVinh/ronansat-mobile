# Project structure

This document inventories the whole repository, lists every file under the Android module
`app/src/main`, and explains the folders that hold documentation, design tokens, prompts and build
helpers instead of app code.

## Repository tree

```text
C:/Users/MHC/Desktop/ronansat-mobile
  app/
  design/
  docs/
  gradle/
  prompts/
  tools/
  build/
  .gradle/
  .kotlin/
  AGENTS.md
  DESIGN.md
  PLAN.md
  README.md
  local.properties
  gradlew
  gradlew.bat
```

## Source tree under app/src/main

```text
app/src/main/java/com/ronansat/mobile/
  RonanSatApp.kt
  data/
  domain/
  mqtt/
  nativelib/
  ui/
  util/
app/src/main/res/
  anim/
  color/
  drawable/
  font/
  layout/
  menu/
  mipmap-anydpi-v26/
  navigation/
  values/
  values-night/
  values-sw600dp/
app/src/main/assets/
app/src/main/cpp/
app/src/main/AndroidManifest.xml
```

## File inventory of app/src/main

The table below lists every file under `app/src/main` and the root build files. The checker
requires every single file name to appear in this document, so the full list is kept explicitly.

| File name | Path | One-sentence purpose | Syllabus chapters |
|---|---|---|---|
| AndroidManifest.xml | `app/src/main/AndroidManifest.xml` | Declares the launcher, login, main and about activities plus the permission set. | Ch4 |
| questions_math.json | `app/src/main/assets/questions_math.json` | Original math questions served to Room and to the remote feed. | Ch11 |
| questions_rw.json | `app/src/main/assets/questions_rw.json` | Original reading and writing questions served to Room and to the remote feed. | Ch11 |
| native-lib.c | `app/src/main/cpp/native-lib.c` | C implementation of the score scaling and statistics behind the JNI lab. | Ch12 |
| CMakeLists.txt | `app/src/main/cpp/CMakeLists.txt` |CMake build script that compiles the native library. | Ch12 |
| AnswerRecordDao.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordDao.kt` |DAO for answer records with a wrong-answer join query. | Ch9 |
| AnswerRecordEntity.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/AnswerRecordEntity.kt` |Room entity for one answered question of an attempt. | Ch9 |
| AttemptDao.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/AttemptDao.kt` |DAO for attempts, best score, relations and transactions. | Ch9 |
| AttemptEntity.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/AttemptEntity.kt` |Room entity for a completed practice attempt. | Ch9 |
| AttemptWithAnswers.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/AttemptWithAnswers.kt` |Embedded relation that loads an attempt with its answers. | Ch9 |
| Converters.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/Converters.kt` |Room type converters for enums and JSON choice arrays. | Ch9 |
| QuestionDao.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/QuestionDao.kt` |DAO for the question bank with filters and flows. | Ch9 |
| QuestionEntity.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/QuestionEntity.kt` |Room entity that mirrors the domain Question. | Ch9 |
| RonanSatDatabase.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt` |Room database class with schema export and singleton access. | Ch9 |
| WrongAnswerRow.kt | `app/src/main/java/com/ronansat/mobile/data/local/db/WrongAnswerRow.kt` |Row type of the wrong-answer join query. | Ch9 |
| UserPreferences.kt | `app/src/main/java/com/ronansat/mobile/data/local/prefs/UserPreferences.kt` |DataStore-backed preferences delegate. | Ch9 |
| QuestionParser.kt | `app/src/main/java/com/ronansat/mobile/data/local/QuestionParser.kt` |Loads and validates the bundled question JSON assets. | Ch9 |
| SessionStore.kt | `app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt` |Interface and DataStore implementation for session and settings. | Ch9 |
| NetworkModule.kt | `app/src/main/java/com/ronansat/mobile/data/remote/NetworkModule.kt` |Retrofit, OkHttp and Moshi setup with logging and timeouts. | Ch11 |
| NetworkMonitor.kt | `app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt` |ConnectivityManager callback flow for online state. | Ch11 |
| QuestionApi.kt | `app/src/main/java/com/ronansat/mobile/data/remote/QuestionApi.kt` |Retrofit declarations for the two question feeds. | Ch11 |
| QuestionDto.kt | `app/src/main/java/com/ronansat/mobile/data/remote/QuestionDto.kt` |Wire DTOs, adapter generation and validation for remote questions. | Ch11 |
| SyncException.kt | `app/src/main/java/com/ronansat/mobile/data/remote/SyncException.kt` |Friendly exception that carries a user-facing sync message. | Ch11 |
| AttemptRepository.kt | `app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt` |Saves attempts and answers inside one Room transaction. | Ch9 |
| QuestionRepository.kt | `app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt` |Offline-first question cache plus parallel network refresh. | Ch9, Ch11 |
| StatsRepository.kt | `app/src/main/java/com/ronansat/mobile/data/repository/StatsRepository.kt` |Aggregates test count, best score and question count. | Ch9 |
| LoginValidator.kt | `app/src/main/java/com/ronansat/mobile/domain/LoginValidator.kt` |Pure login form validation. | Ch1, Ch3 |
| Attempt.kt | `app/src/main/java/com/ronansat/mobile/domain/model/Attempt.kt` |Domain model of a practice attempt. | Ch3 |
| Difficulty.kt | `app/src/main/java/com/ronansat/mobile/domain/model/Difficulty.kt` |Enum with the SAT difficulty weights. | Ch3 |
| Domain.kt | `app/src/main/java/com/ronansat/mobile/domain/model/Domain.kt` |Enum of the eight public SAT content domains. | Ch3 |
| Question.kt | `app/src/main/java/com/ronansat/mobile/domain/model/Question.kt` |Domain model, answer checking and numeric parsing. | Ch2, Ch3 |
| QuestionType.kt | `app/src/main/java/com/ronansat/mobile/domain/model/QuestionType.kt` |Enum of multiple choice and student response. | Ch3 |
| Result.kt | `app/src/main/java/com/ronansat/mobile/domain/model/Result.kt` |Sealed success/failure result with functional helpers. | Ch3 |
| ScoreReport.kt | `app/src/main/java/com/ronansat/mobile/domain/model/ScoreReport.kt` |Score report and per-domain score. | Ch3 |
| Section.kt | `app/src/main/java/com/ronansat/mobile/domain/model/Section.kt` |Enum of the two scored sections. | Ch3 |
| UiState.kt | `app/src/main/java/com/ronansat/mobile/domain/model/UiState.kt` |Generic loading/empty/success/error state. | Ch3 |
| PracticeFilter.kt | `app/src/main/java/com/ronansat/mobile/domain/PracticeFilter.kt` |Pure filtering and time limit rules. | Ch2, Ch9 |
| ScoreCalculator.kt | `app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt` |Weighted section-aware scoring. | Ch3 |
| LiveMessage.kt | `app/src/main/java/com/ronansat/mobile/mqtt/LiveMessage.kt` |MQTT message model and JSON codec. | Ch13 |
| LiveRoomClient.kt | `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt` |Eclipse Paho async client wrapper with coroutine flows. | Ch13 |
| LiveRoomNotifier.kt | `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomNotifier.kt` |Background countdown notification. | Ch13 |
| NativeScore.kt | `app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt` |JNI bridge with Kotlin fallback scoring. | Ch12 |
| RonanSatApp.kt | `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt` |Application class and manual dependency container. | Ch4, Ch9 |
| AboutActivity.kt | `app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt` |About screen with version, device info and Kotlin concept demos. | Ch1, Ch6 |
| ConceptAdapter.kt | `app/src/main/java/com/ronansat/mobile/ui/about/ConceptAdapter.kt` |RecyclerView adapter for the Kotlin concept demos. | Ch10 |
| BindingAdapters.kt | `app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt` |Data binding adapters for visibility, tags, scores, answers and images. | Ch8 |
| BorderItemDecoration.kt | `app/src/main/java/com/ronansat/mobile/ui/common/BorderItemDecoration.kt` |Divider decoration for lists. | Ch10 |
| Event.kt | `app/src/main/java/com/ronansat/mobile/ui/common/Event.kt` |One-shot event wrapper for LiveData. | Ch8 |
| FullscreenImageDialog.kt | `app/src/main/java/com/ronansat/mobile/ui/common/FullscreenImageDialog.kt` |Full screen question image dialog. | Ch6, Ch11 |
| LifecycleEventLog.kt | `app/src/main/java/com/ronansat/mobile/ui/common/LifecycleEventLog.kt` |In-memory ring buffer of lifecycle events. | Ch7 |
| LifecycleLoggingActivity.kt | `app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingActivity.kt` |Base activity that logs lifecycle callbacks. | Ch7 |
| LifecycleLoggingFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingFragment.kt` |Base fragment that logs lifecycle callbacks. | Ch7 |
| RonanSatViewModelFactory.kt | `app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt` |Shared ViewModel factory over the manual container. | Ch8 |
| ScoreRingView.kt | `app/src/main/java/com/ronansat/mobile/ui/common/ScoreRingView.kt` |Custom view that draws the 270 degree score arc. | Ch5 |
| ErrorLogFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/errorlog/ErrorLogFragment.kt` |Wrong-answer review grouped by domain. | Ch10 |
| ErrorLogViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/errorlog/ErrorLogViewModel.kt` |Streams wrong answers as LiveData. | Ch8 |
| HistoryFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/history/HistoryFragment.kt` |Past attempts list with swipe delete. | Ch10 |
| HistoryViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/history/HistoryViewModel.kt` |Streams attempts as LiveData. | Ch8 |
| HomeFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/home/HomeFragment.kt` |Greeting, stat tiles and quick start. | Ch5, Ch6 |
| HomeViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/home/HomeViewModel.kt` |Home statistics and greeting LiveData. | Ch8 |
| LiveMessageAdapter.kt | `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveMessageAdapter.kt` |Three view types for live messages. | Ch10, Ch13 |
| LiveRoomFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomFragment.kt` |Live room join, chat and countdown UI. | Ch6, Ch13 |
| LiveRoomViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomViewModel.kt` |Owns the MQTT client and message buffer. | Ch8, Ch13 |
| LoginActivity.kt | `app/src/main/java/com/ronansat/mobile/ui/login/LoginActivity.kt` |Local sign in form with live validation. | Ch5, Ch6 |
| LoginViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/login/LoginViewModel.kt` |Holds login fields and navigation event. | Ch8 |
| MainActivity.kt | `app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt` |NavHost shell with drawer, bottom bar and offline banner. | Ch6, Ch11 |
| NativeLabFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabFragment.kt` |Benchmarks JNI scoring against the Kotlin reference. | Ch12, Ch5 |
| PracticeSetupFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupFragment.kt` |Practice configuration screen. | Ch5, Ch6 |
| PracticeSetupViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupViewModel.kt` |Holds filter state for practice setup. | Ch8 |
| QuestionBankFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt` |Offline-first question browser with sync and grid toggle. | Ch10, Ch11 |
| QuestionBankViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankViewModel.kt` |Streams the cached question list and sync state. | Ch8, Ch11 |
| ResultAdapter.kt | `app/src/main/java/com/ronansat/mobile/ui/result/ResultAdapter.kt` |Multi view type result adapter. | Ch10, Ch5 |
| ResultFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/result/ResultFragment.kt` |Result screen with score ring and review list. | Ch5, Ch10 |
| ResultListItem.kt | `app/src/main/java/com/ronansat/mobile/ui/result/ResultListItem.kt` |Sealed items of the result list. | Ch10 |
| ResultViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/result/ResultViewModel.kt` |Builds the result items from an attempt. | Ch8 |
| SettingsFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt` |Dark mode, timer, daily goal, clear data, lifecycle log, notification permission. | Ch5, Ch7, Ch11 |
| SettingsViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/settings/SettingsViewModel.kt` |Exposes session preferences as functions. | Ch8 |
| SplashActivity.kt | `app/src/main/java/com/ronansat/mobile/ui/splash/SplashActivity.kt` |Launcher screen that routes to login or main. | Ch6, Ch7 |
| TestFragment.kt | `app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt` |Timed practice test screen. | Ch5, Ch6, Ch7 |
| TestTimer.kt | `app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt` |Lifecycle aware countdown timer that pauses on stop and resumes from initialSeconds. | Ch7 |
| TestViewModel.kt | `app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt` |Test state, answers, flags, navigation and remaining timer seconds. | Ch8 |
| AppForegroundTracker.kt | `app/src/main/java/com/ronansat/mobile/util/AppForegroundTracker.kt` |Foreground state for background notifications. | Ch13 |
| AppLogger.kt | `app/src/main/java/com/ronansat/mobile/util/AppLogger.kt` |Logcat wrapper with stable tag. | Ch4 |
| Extensions.kt | `app/src/main/java/com/ronansat/mobile/util/Extensions.kt` |Extension functions for percentages, timers and email validation. | Ch2 |
| KotlinBasics.kt | `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt` |In-app Kotlin concept demonstrations. | Ch1, Ch2, Ch3 |
| fade_in.xml | `app/src/main/res/anim/fade_in.xml` |200 ms fade in animation. | Ch6 |
| fade_out.xml | `app/src/main/res/anim/fade_out.xml` |200 ms fade out animation. | Ch6 |
| bg_badge.xml | `app/src/main/res/drawable/bg_badge.xml` |Oval gold badge background for answer choices. | Ch5, Ch17 |
| bg_code.xml | `app/src/main/res/drawable/bg_code.xml` |Inset panel for code blocks. | Ch5 |
| bg_dot_flag.xml | `app/src/main/res/drawable/bg_dot_flag.xml` |Gold dot flag marker. | Ch10 |
| bg_stat_tile.xml | `app/src/main/res/drawable/bg_stat_tile.xml` |Background of the home stat tiles. | Ch17 |
| bg_tag_brand.xml | `app/src/main/res/drawable/bg_tag_brand.xml` |Brand tinted tag background. | Ch17 |
| bg_tag_peach.xml | `app/src/main/res/drawable/bg_tag_peach.xml` |Peach pastel tag background. | Ch17 |
| bg_tag_sky.xml | `app/src/main/res/drawable/bg_tag_sky.xml` |Sky pastel tag background. | Ch17 |
| bg_toggle.xml | `app/src/main/res/drawable/bg_toggle.xml` |Toggle background selector. | Ch17 |
| chip_bg_selector.xml | `app/src/main/res/color/chip_bg_selector.xml` |Color state list that switches the chip background with the checked state. | Ch17 |
| chip_stroke_selector.xml | `app/src/main/res/color/chip_stroke_selector.xml` |Color state list that switches the chip stroke with the checked state. | Ch17 |
| choice_badge_bg.xml | `app/src/main/res/color/choice_badge_bg.xml` |Background color of the answer choice badge. | Ch17 |
| choice_badge_text.xml | `app/src/main/res/color/choice_badge_text.xml` |Text color of the answer choice badge. | Ch17 |
| choice_card_bg.xml | `app/src/main/res/color/choice_card_bg.xml` |Background color of the answer choice card. | Ch17 |
| choice_card_stroke.xml | `app/src/main/res/color/choice_card_stroke.xml` |Stroke color of the answer choice card. | Ch17 |
| control_button_tint.xml | `app/src/main/res/color/control_button_tint.xml` |Tint that switches the control button colors with the pressed or disabled state. | Ch17 |
| nav_bottom_item_color.xml | `app/src/main/res/color/nav_bottom_item_color.xml` |Color state list for the bottom navigation item selected state. | Ch17 |
| nav_drawer_item_color.xml | `app/src/main/res/color/nav_drawer_item_color.xml` |Color state list for the drawer navigation item selected state. | Ch17 |
| toggle_text_color.xml | `app/src/main/res/color/toggle_text_color.xml` |Text color of the settings toggle while it is on. | Ch17 |
| ic_about.xml | `app/src/main/res/drawable/ic_about.xml` |About icon. | Ch5 |
| ic_arrow_back.xml | `app/src/main/res/drawable/ic_arrow_back.xml` |Back arrow icon. | Ch6 |
| ic_arrow_forward.xml | `app/src/main/res/drawable/ic_arrow_forward.xml` |Forward arrow icon. | Ch6 |
| ic_check.xml | `app/src/main/res/drawable/ic_check.xml` |Check icon. | Ch5 |
| ic_close.xml | `app/src/main/res/drawable/ic_close.xml` |Close icon. | Ch6 |
| ic_error_log.xml | `app/src/main/res/drawable/ic_error_log.xml` |Error log icon. | Ch5 |
| ic_flag.xml | `app/src/main/res/drawable/ic_flag.xml` |Flag icon. | Ch10 |
| ic_grid.xml | `app/src/main/res/drawable/ic_grid.xml` |Grid icon. | Ch10 |
| ic_history.xml | `app/src/main/res/drawable/ic_history.xml` |History icon. | Ch6 |
| ic_home.xml | `app/src/main/res/drawable/ic_home.xml` |Home icon. | Ch6 |
| ic_image_error.xml | `app/src/main/res/drawable/ic_image_error.xml` |Error drawable for failed question images. | Ch11 |
| ic_image_placeholder.xml | `app/src/main/res/drawable/ic_image_placeholder.xml` |Placeholder drawable for question images. | Ch11 |
| ic_launcher_foreground.xml | `app/src/main/res/drawable/ic_launcher_foreground.xml` |Launcher icon foreground vector. | Ch4 |
| ic_live.xml | `app/src/main/res/drawable/ic_live.xml` |Live room icon. | Ch13 |
| ic_logo.xml | `app/src/main/res/drawable/ic_logo.xml` |RonanSAT logo vector. | Ch4 |
| ic_logout.xml | `app/src/main/res/drawable/ic_logout.xml` |Log out icon. | Ch6 |
| ic_menu.xml | `app/src/main/res/drawable/ic_menu.xml` |Menu icon. | Ch6 |
| ic_native_lab.xml | `app/src/main/res/drawable/ic_native_lab.xml` |Native lab icon. | Ch12 |
| ic_practice.xml | `app/src/main/res/drawable/ic_practice.xml` |Practice icon. | Ch6 |
| ic_question_bank.xml | `app/src/main/res/drawable/ic_question_bank.xml` |Question bank icon. | Ch10 |
| ic_review_correct.xml | `app/src/main/res/drawable/ic_review_correct.xml` |Review correct indicator. | Ch10 |
| ic_review_wrong.xml | `app/src/main/res/drawable/ic_review_wrong.xml` |Review wrong indicator. | Ch10 |
| ic_settings.xml | `app/src/main/res/drawable/ic_settings.xml` |Settings icon. | Ch6 |
| ic_share.xml | `app/src/main/res/drawable/ic_share.xml` |Share icon. | Ch6 |
| ic_sync.xml | `app/src/main/res/drawable/ic_sync.xml` |Sync icon. | Ch11 |
| ic_timer.xml | `app/src/main/res/drawable/ic_timer.xml` |Timer icon. | Ch7 |
| bricolage_grotesque.xml | `app/src/main/res/font/bricolage_grotesque.xml` |Font family for the display font. | Ch17 |
| dm_sans.xml | `app/src/main/res/font/dm_sans.xml` |Font family for the UI font. | Ch17 |
| activity_about.xml | `app/src/main/res/layout/activity_about.xml` |About screen layout. | Ch5 |
| activity_login.xml | `app/src/main/res/layout/activity_login.xml` |Login screen layout with data binding. | Ch5, Ch8 |
| activity_main.xml | `app/src/main/res/layout/activity_main.xml` |Main shell layout with drawer, bottom bar, nav host. | Ch6 |
| activity_splash.xml | `app/src/main/res/layout/activity_splash.xml` |Splash layout. | Ch6 |
| dialog_fullscreen_image.xml | `app/src/main/res/layout/dialog_fullscreen_image.xml` |Full screen image dialog layout. | Ch6 |
| fragment_error_log.xml | `app/src/main/res/layout/fragment_error_log.xml` |Error log layout with chips and list. | Ch5, Ch10 |
| fragment_history.xml | `app/src/main/res/layout/fragment_history.xml` |History layout with list and swipe refresh. | Ch10 |
| fragment_home.xml | `app/src/main/res/layout/fragment_home.xml` |Home layout with stats grid and domains list. | Ch5, Ch8 |
| fragment_live_room.xml | `app/src/main/res/layout/fragment_live_room.xml` |Live room layout with input, list, buttons. | Ch13 |
| fragment_native_lab.xml | `app/src/main/res/layout/fragment_native_lab.xml` |Native lab layout with benchmark table. | Ch12, Ch5 |
| fragment_practice_setup.xml | `app/src/main/res/layout/fragment_practice_setup.xml` |Practice setup layout with sections, domains, chips, seekbar. | Ch5, Ch6 |
| fragment_question_bank.xml | `app/src/main/res/layout/fragment_question_bank.xml` |Question bank layout with list, grid and refresh. | Ch10 |
| fragment_result.xml | `app/src/main/res/layout/fragment_result.xml` |Result layout with ring, table, list and footer. | Ch5, Ch10 |
| fragment_settings.xml | `app/src/main/res/layout/fragment_settings.xml` |Settings layout with switches and lifecycle log list. | Ch5, Ch7 |
| fragment_test.xml | `app/src/main/res/layout/fragment_test.xml` |Test layout with question, choices, timer, navigator button. | Ch5, Ch7 |
| item_choice.xml | `app/src/main/res/layout/item_choice.xml` |Answer choice row layout. | Ch5, Ch17 |
| item_concept.xml | `app/src/main/res/layout/item_concept.xml` |Kotlin concept demo row layout. | Ch4 |
| item_domain_row.xml | `app/src/main/res/layout/item_domain_row.xml` |Home domain row layout. | Ch5 |
| item_error_row.xml | `app/src/main/res/layout/item_error_row.xml` |Error log row layout. | Ch10 |
| item_history_row.xml | `app/src/main/res/layout/item_history_row.xml` |History row layout. | Ch10 |
| item_live_announcement.xml | `app/src/main/res/layout/item_live_announcement.xml` |Live announcement row. | Ch13, Ch10 |
| item_live_chat.xml | `app/src/main/res/layout/item_live_chat.xml` |Live chat bubble row. | Ch13, Ch10 |
| item_live_countdown.xml | `app/src/main/res/layout/item_live_countdown.xml` |Live countdown row. | Ch13, Ch10 |
| item_navigator_cell.xml | `app/src/main/res/layout/item_navigator_cell.xml` |Question navigator grid cell. | Ch10 |
| item_question_bank.xml | `app/src/main/res/layout/item_question_bank.xml` |Question bank card row. | Ch10 |
| item_result_domain_table.xml | `app/src/main/res/layout/item_result_domain_table.xml` |Result domain table row. | Ch5, Ch10 |
| item_result_footer.xml | `app/src/main/res/layout/item_result_footer.xml` |Result action footer row. | Ch10 |
| item_result_score_header.xml | `app/src/main/res/layout/item_result_score_header.xml` |Result score header row. | Ch5, Ch10 |
| item_review_row.xml | `app/src/main/res/layout/item_review_row.xml` |Result question review row. | Ch10 |
| item_section_header.xml | `app/src/main/res/layout/item_section_header.xml` |Reusable section header row. | Ch10 |
| item_stat_tile.xml | `app/src/main/res/layout/item_stat_tile.xml` |Home stat tile row. | Ch5, Ch17 |
| nav_header_main.xml | `app/src/main/res/layout/nav_header_main.xml` |Navigation drawer header layout. | Ch6 |
| bottom_nav_menu.xml | `app/src/main/res/menu/bottom_nav_menu.xml` |Bottom navigation menu. | Ch6 |
| drawer_menu.xml | `app/src/main/res/menu/drawer_menu.xml` |Navigation drawer menu groups. | Ch6 |
| main_overflow.xml | `app/src/main/res/menu/main_overflow.xml` |Options overflow menu. | Ch6 |
| menu_question_bank.xml | `app/src/main/res/menu/menu_question_bank.xml` |Question bank toolbar menu. | Ch11 |
| question_item.xml | `app/src/main/res/menu/question_item.xml` |Question bank overflow menu. | Ch10 |
| ic_launcher.xml | `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` |Adaptive launcher icon. | Ch4 |
| ic_launcher_round.xml | `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` |Adaptive round launcher icon. | Ch4 |
| nav_graph.xml | `app/src/main/res/navigation/nav_graph.xml` |Navigation graph with destinations and actions. | Ch6 |
| arrays.xml | `app/src/main/res/values/arrays.xml` |Section and difficulty string arrays. | Ch4 |
| attrs.xml | `app/src/main/res/values/attrs.xml` |Custom styleable for the score ring. | Ch5 |
| colors.xml | `app/src/main/res/values/colors.xml` |Light color tokens of the Warm Studio. | Ch17 |
| dimens.xml | `app/src/main/res/values/dimens.xml` |Spacing, radius and control dimensions. | Ch17 |
| ic_launcher_background.xml | `app/src/main/res/values/ic_launcher_background.xml` |Launcher background color. | Ch4 |
| plurals.xml | `app/src/main/res/values/plurals.xml` |Plural forms for counts. | Ch4 |
| strings.xml | `app/src/main/res/values/strings.xml` |All user facing strings. | Ch4 |
| styles.xml | `app/src/main/res/values/styles.xml` |Widget styles of the Warm Studio. | Ch17 |
| themes.xml | `app/src/main/res/values/themes.xml` |Light theme and overlays. | Ch17 |
| type.xml | `app/src/main/res/values/type.xml` |Text appearances of the Warm Studio. | Ch17 |
| colors.xml | `app/src/main/res/values-night/colors.xml` |Dark color tokens of the Warm Studio. | Ch17 |
| themes.xml | `app/src/main/res/values-night/themes.xml` |Dark theme of the Warm Studio. | Ch17 |
| dimens.xml | `app/src/main/res/values-sw600dp/dimens.xml` |Wide screen gutter override. | Ch17 |

## Root build files

| File name | Path | One-sentence purpose |
|---|---|---|
| build.gradle.kts | `build.gradle.kts` |Root Gradle build with the Android and Kotlin plugin aliases. |
| settings.gradle.kts | `settings.gradle.kts` |Gradle settings with repositories and the app module include. |
| libs.versions.toml | `gradle/libs.versions.toml` |Central version catalog for every dependency version. |
| build.gradle.kts | `app/build.gradle.kts` |Android module build with Room KSP, Kapt, Safe Args, data binding. |

## Non-app folders

- `design/`: fonts, SVG logo and brand assets that feed the design system resources.
- `prompts/`: phase prompts that assign documentation work to the agents.
- `tools/`: `build.ps1` wraps Gradle, `check-docs.ps1` validates the documentation.
- `docs/`: the learning documents themselves plus the captured screenshot folder.
- `app/schemas/`: Room export schema files, for example the RonanSatDatabase version one JSON.
- `gradle/`: version catalog and Gradle wrapper scripts.

## How the pieces fit

```mermaid
flowchart LR
    UI[Activities and Fragments] --> VM[ViewModels]
    VM --> REPO[Repositories]
    REPO --> ROOM[(Room)]
    REPO --> DS[(DataStore)]
    REPO --> NET[Retrofit]
    REPO --> MQTT[Eclipse Paho]
    REPO --> JNI[NativeScore]
```

The Android module is the only module of the project. The layers run UI, then ViewModel, then
repository, then backend. The full sequence diagrams live in `docs/03-architecture.md`.

## How to demo this

Start a practice test, finish it, then open the History and Error log tabs to see persisted data.

## Questions the lecturer may ask

1. Why is there only one module? The course project is small enough that a feature split would add
   Gradle complexity without teaching value.
2. What is the database name? `ronansat.db`, version one, with schema export enabled.

## Key takeaways

- One Android module, three data sources, one design system.
- Every source file carries a syllabus chapter tag.
- The structure is documentation driven, not generated.
