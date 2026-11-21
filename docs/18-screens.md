# Screens

This document maps every screen of RonanSAT Mobile. It covers the activities, the fragments, the
dialogs and the shared widgets that render the Warm Studio.

## Screen map

| Screen | Class | Layout | ViewModel | Syllabus chapters |
|---|---|---|---|---|
| Splash | `SplashActivity` | `app/src/main/res/layout/activity_splash.xml` | none | Ch6, Ch7 |
| Login | `LoginActivity` | `app/src/main/res/layout/activity_login.xml` | `LoginViewModel` | Ch5, Ch6 |
| Main | `MainActivity` | `app/src/main/res/layout/activity_main.xml` | none | Ch6, Ch11 |
| Home | `HomeFragment` | `app/src/main/res/layout/fragment_home.xml` | `HomeViewModel` | Ch5, Ch6, Ch7 |
| Practice setup | `PracticeSetupFragment` | `app/src/main/res/layout/fragment_practice_setup.xml` | `PracticeSetupViewModel` | Ch5, Ch6 |
| Test | `TestFragment` | `app/src/main/res/layout/fragment_test.xml` | `TestViewModel` | Ch5, Ch6, Ch7 |
| Result | `ResultFragment` | `app/src/main/res/layout/fragment_result.xml` | `ResultViewModel` | Ch5, Ch10 |
| History | `HistoryFragment` | `app/src/main/res/layout/fragment_history.xml` | `HistoryViewModel` | Ch10 |
| Error log | `ErrorLogFragment` | `app/src/main/res/layout/fragment_error_log.xml` | `ErrorLogViewModel` | Ch10 |
| Question bank | `QuestionBankFragment` | `app/src/main/res/layout/fragment_question_bank.xml` | `QuestionBankViewModel` | Ch10, Ch11 |
| Native lab | `NativeLabFragment` | `app/src/main/res/layout/fragment_native_lab.xml` | none | Ch5, Ch12 |
| Live room | `LiveRoomFragment` | `app/src/main/res/layout/fragment_live_room.xml` | `LiveRoomViewModel` | Ch6, Ch13 |
| Settings | `SettingsFragment` | `app/src/main/res/layout/fragment_settings.xml` | `SettingsViewModel` | Ch5, Ch7, Ch11 |
| About | `AboutActivity` | `app/src/main/res/layout/activity_about.xml` | none | Ch1, Ch6 |
| Dialog | `FullscreenImageDialog` | `app/src/main/res/layout/dialog_fullscreen_image.xml` | none | Ch6, Ch11 |

The table above is the map used by the navigation graph. The start destination is the home
fragment and the actions are declared in
`app/src/main/res/navigation/nav_graph.xml:5-5`.

## Splash activity

The splash activity is the first screen of the app. It reads the persisted session and routes the
user to the login activity or to the main activity.

Purpose: decide which root screen to show after a cold start.

Screenshot: no screenshot is committed for the splash activity because it renders a single themed
background.

Layout file and structure: `app/src/main/res/layout/activity_splash.xml:1-30` contains the themed
background view that the splash activity draws before the decision.

ViewModel and data source: no view model, the decision reads the persisted session through the
application container.

User actions: no user action, the activity decides once and navigates.

States: single deciding state; the splash screen is dismissed immediately once the session is read.

Syllabus chapters: Ch6 Navigation, Ch7 Lifecycles.

## Login activity

The login activity is the local sign in form of the app. It shows the display name and the email
fields with live validation feedback.

Purpose: collect the student name and email and validate them before the session is stored.

Screenshot: ![Login screen](images/login-light.png) and ![Login screen](images/login-dark.png).

Layout file and structure: `app/src/main/res/layout/activity_login.xml:1-40` is a data binding
layout with the two text fields, the validation text and the submit button.

ViewModel and data source: `LoginViewModel` holds the fields and exposes validation through
`LoginValidator`; the stored session comes from the data store.

User actions: type the name and the email, toggle remember me, read the live validation, submit
the form or press IME done.

What happens: valid pairs are stored and the activity navigates to the main activity, which starts
the home fragment.

States: invalid while the name or the email fails validation, valid once both pass; the continue
button stays disabled until valid.

Syllabus chapters: Ch5 Basic GUI, Ch6 Navigation.

## Main activity

The main activity is the navigation host shell of the app. It hosts the home fragment and keeps the
drawer, the bottom navigation and the offline banner.

Purpose: host the navigation graph and the offline state.

Screenshot: no screenshot is committed for the main activity because it is the host.

Layout file and structure: `app/src/main/res/layout/activity_main.xml:1-20` wires the nav host, the
drawer layout and the bottom navigation bar.

ViewModel and data source: no view model, the navigation comes from the graph and the offline state
from the network monitor.

User actions: switch bottom navigation destinations, open the drawer and choose a destination or
log out, use the overflow menu to share progress or open about.

What happens: the bottom navigation selects the matching fragment destination, the drawer opens the
grouped menus and the offline banner appears when the network monitor reports no connectivity.

States: online and offline for the banner, the selected destination for the navigation.

Syllabus chapters: Ch6 Navigation, Ch11 Networking.

## Home fragment

The home fragment is the start destination of the navigation graph.

Purpose: greet the student, show the statistics tiles and start a test or a custom practice.

Screenshot: ![Home screen](images/home-light.png) and ![Home screen](images/home-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_home.xml:1-30` contains the greeting
text, the statistics grid, the domain rows and the two action buttons.

ViewModel and data source: `HomeViewModel` reads the cached question bank and the statistics
repository.

User actions: start a quick test, start a custom practice.

What happens: the quick start navigates to the test fragment with the arguments of a timed ten
question test, the custom practice navigates to the practice setup fragment.

Navigation targets: `R.id.testFragment` through the action
`action_home_to_test` declared at
`app/src/main/res/navigation/nav_graph.xml:18-24`.

The custom practice entry uses the action
`action_home_to_practice_setup` declared at
`app/src/main/res/navigation/nav_graph.xml:11-17` towards the practice setup destination.

States: content is rendered directly from the cached question bank; there is no separate loading or
empty state.

Syllabus chapters: Ch5 Basic GUI, Ch6 Navigation, Ch7 Lifecycles.

## Practice setup fragment

The practice setup fragment collects the practice filters before a test starts.

Purpose: choose the section, the domains, the difficulty, the question count and the pacing.

Screenshot: ![Practice setup screen](images/practice-light.png) and ![Practice setup screen](images/practice-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_practice_setup.xml:1-30` groups the
section picker, the domain chips, the difficulty selector and the question count slider.

ViewModel and data source: `PracticeSetupViewModel` holds the filter state and the practice rules
come from the pure filter.

User actions: choose the section, toggle the domain checkboxes, choose the difficulty, drag the
count slider, toggle timed mode, start the practice.

What happens: the start action navigates to the test destination (`R.id.testFragment`) with a
Bundle of the filter arguments.

States: default filters (both sections, timed, default count); the start button is disabled when
no question matches.

Syllabus chapters: Ch5 Basic GUI, Ch6 Navigation.

## Test fragment

The test fragment renders a timed practice test.

Purpose: present the question, the answer controls, the timer and the navigator.

Screenshot: ![Multiple choice test screen](images/test-mc-light.png) and ![Multiple choice test screen](images/test-mc-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_test.xml:1-30` wires the question
body, the choice list, the timer and the navigator button.

ViewModel and data source: `TestViewModel` owns the answers, flags and navigation state, the timer is
the lifecycle aware `TestTimer`.

User actions: answer a choice or type a student response, flag a question, open the navigator, move
back and next, finish; tap a question image to view it full screen.

What happens: finishing saves the attempt and navigates to the result fragment through the action
`action_test_result` declared at `app/src/main/res/navigation/nav_graph.xml:66-74`.

Timer behaviour on rotation: the timer is created only when `timer == null`, with
`initialSeconds = viewModel.remainingSeconds.value ?: total`, and every tick is forwarded to
`viewModel.onTimerTick`, so rotation or process death resumes the countdown instead of restarting it;
`finishOnce()` prevents a double submission.

Navigation arguments: the section, the domains, the difficulty, the question count and the timed
flag are passed as arguments at `app/src/main/res/navigation/nav_graph.xml:41-75`.

States: running, paused, finished, saving; the countdown survives rotation and process death because
the remaining seconds live in `SavedStateHandle`.

Syllabus chapters: Ch5 Basic GUI, Ch6 Navigation, Ch7 Lifecycles.

## Result fragment

The result fragment shows the score ring, the per domain table and the review list.

Purpose: present the score of the finished attempt and the questions that were answered wrongly.

Screenshot: ![Result screen](images/result-light.png) and ![Result screen](images/result-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_result.xml:1-20` wires the score ring,
the domain table and the footer actions.

ViewModel and data source: `ResultViewModel` builds the result items from the saved attempt.

User actions: expand a review row, practice again, review mistakes, share the score.

States: items are populated when the attempt is found; a missing attempt leaves the list empty.

Syllabus chapters: Ch5 Basic GUI, Ch10 Review.

## History fragment

The history fragment lists the finished attempts.

Purpose: show the past attempts and allow deleting one.

Screenshot: ![History screen](images/history-light.png) and ![History screen](images/history-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_history.xml:1-20` wires the attempt
list and the swipe refresh.

ViewModel and data source: `HistoryViewModel` streams the attempts from the data source.

User actions: open an attempt, swipe to delete an attempt (undo available), pull to refresh.

States: empty when there are no attempts; otherwise the attempt list.

Syllabus chapters: Ch10 Review.

## Error log fragment

The error log fragment groups the wrong answers by domain.

Purpose: show the mistakes of the last attempts in a readable grouped list.

Screenshot: ![Error log screen](images/errorlog-light.png) and ![Error log screen](images/errorlog-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_error_log.xml:1-20` wires the domain
chips and the wrong answer rows.

ViewModel and data source: `ErrorLogViewModel` streams the wrong answers as live data.

User actions: filter by section, open a wrong answer detail, view its image full screen, start
practice on that question.

States: empty when there are no wrong answers (or none in the selected section).

Syllabus chapters: Ch10 Review.

## Question bank fragment

The question bank fragment browses the cached questions.

Purpose: browse the question bank offline first and refresh it when online.

Screenshot: ![Question bank screen](images/questionbank-light.png) and ![Question bank screen](images/questionbank-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_question_bank.xml:1-20` wires the list,
the grid and the refresh action.

ViewModel and data source: `QuestionBankViewModel` streams the cached question list and the sync
state.

User actions: switch list and grid, refresh or sync the bank, search, copy a prompt, view a
question image.

States: the sync progress shows while refreshing; the grouped list is shown otherwise.

Syllabus chapters: Ch10 Review, Ch11 Networking.

## Native lab fragment

The native lab fragment compares the JNI native scoring with the Kotlin reference.

Purpose: run the benchmarks of the native library and the fallback.

Screenshot: ![Native lab screen](images/nativelab-light.png) and ![Native lab screen](images/nativelab-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_native_lab.xml:1-20` wires the benchmark
table.

ViewModel and data source: no view model, the benchmark runs against the native library and the Kotlin
fallback through the native score layer.

User actions: run the benchmarks.

States: unavailable when the native library cannot load; empty when there are no attempts;
otherwise the benchmark table.

Syllabus chapters: Ch5 Basic GUI, Ch12 Native.

## Live room fragment

The live room fragment renders the live classroom room.

Purpose: join the live room, read the announcements, countdowns and chat.

Screenshot: ![Live room screen](images/liveroom-light.png) and ![Live room screen](images/liveroom-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_live_room.xml:1-20` wires the message
list, the countdown and the composer.

ViewModel and data source: `LiveRoomViewModel` owns the MQTT client and the message buffer.

User actions: join the room, disconnect, publish a message.

States: connecting, connected, waiting for the countdown, error.

Syllabus chapters: Ch6 Navigation, Ch13 IoT.

## Settings fragment

The settings fragment exposes the user preferences.

Purpose: change the dark mode, the timer, the daily goal, clear the data and read the lifecycle log.

Screenshot: ![Settings screen](images/settings-light.png) and ![Settings screen](images/settings-dark.png).

Layout file and structure: `app/src/main/res/layout/fragment_settings.xml:1-20` wires the switches,
the clear data action and the lifecycle log list.

ViewModel and data source: `SettingsViewModel` exposes the session preferences as functions.

User actions: toggle dark mode, toggle the timer, toggle notifications, change the daily goal,
clear the data.

States: preferences are persisted as they change; notification permission may be denied and shown
inline.

Syllabus chapters: Ch5 Basic GUI, Ch7 Lifecycles, Ch11 Networking.

## About activity

The about activity describes the app, the version and the device and lists the Kotlin concept demos.

Purpose: show the app version, the device information and the in app Kotlin teaching content.

Screenshot: ![About screen](images/about-light.png) and ![About screen](images/about-dark.png).

Layout file and structure: `app/src/main/res/layout/activity_about.xml:1-20` wires the version text,
the device rows and the concept list.

ViewModel and data source: no view model, the content comes from the resources and the concept list
from the Kotlin basics.

User actions: open a Kotlin concept demo, open the website, send a feedback email, pick a photo.

States: content loaded from resources, the demo list is static.

Syllabus chapters: Ch1 Kotlin, Ch6 Navigation.

## Dialogs and shared widgets

The full screen image dialog is the shared dialog of the app.

Purpose: show a question image full screen.

Screenshot: no screenshot is committed for the dialog because it is opened on demand.

Layout file and structure: `app/src/main/res/layout/dialog_fullscreen_image.xml:1-20` wires the image
view and the close action.

User actions: close the dialog.

States: open and closed.

Syllabus chapters: Ch6 Navigation, Ch11 Networking.

## Key takeaways

- Most fragments own one layout, one view model and one navigation target; the splash, main and about screens and the native lab have no view model.
- The states of every screen are loading, empty or error aware.
- The design tokens of the Warm Studio are shared by all the screens.
