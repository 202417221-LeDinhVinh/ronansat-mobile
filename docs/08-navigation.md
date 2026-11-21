# Navigation (syllabus chapter 6)

RonanSAT Mobile uses two navigation mechanisms side by side: **intents** to move between activities
(and to talk to other apps), and the **Jetpack Navigation component** to move between fragments inside
`MainActivity`. This document lists every intent in the app, explains the app bar and menus, draws the
navigation graph, covers Safe Args and the deep link, and shows the custom back behaviour.

![Main screen, light theme](images/home-light.png)

## Activities and explicit vs implicit intents

An `Intent` is a message describing work to do. An **explicit** intent names the target class; an
**implicit** intent names an action/data and lets the system find a handler.

### Explicit intents inside the app

| From → to | Code | Extras / flags |
|---|---|---|
| Splash → Login or Main | `SplashActivity.kt:30-36` | none; `finish()` removes splash |
| Login → Main | `LoginActivity.kt:100-105` | `EXTRA_DISPLAY_NAME`; flags `NEW_TASK or CLEAR_TASK` |
| Main → Login (logout) | `MainActivity.kt:123-133` | no extras; `NEW_TASK or CLEAR_TASK`, then `finish()` |
| Main → About (drawer and options menu) | `MainActivity.kt:111-113`, `:145-148` | none |
| Notification → Main | `LiveRoomNotifier.kt:37-42` | wrapped in `PendingIntent`; `NEW_TASK or CLEAR_TOP` |

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/splash/SplashActivity.kt:30-36
        val session = (application as RonanSatApp).container.session
        lifecycleScope.launch {
            val signedIn = !session.displayName.first().isNullOrBlank()
            val target = if (signedIn) MainActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this@SplashActivity, target))
            finish()
        }
```

The class literal (`MainActivity::class.java`) makes this explicit. `finish()` means Back cannot return
to the splash. Login and logout use flags to reset the task so Back never returns to a signed-in or
signed-out screen:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/login/LoginActivity.kt:100-105
            val intent = Intent(this@LoginActivity, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_DISPLAY_NAME, name.trim())
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
```

`EXTRA_DISPLAY_NAME` is read by `MainActivity.setupDrawerHeader()` (`MainActivity.kt:95`), with the
saved session as fallback. `FLAG_ACTIVITY_CLEAR_TASK` removes every older activity in the task;
`NEW_TASK` starts a fresh one. The notification's `CLEAR_TOP` (`LiveRoomNotifier.kt:38`) instead brings
the single existing MainActivity forward rather than creating a second copy.

### Implicit intents to other apps

The About screen demonstrates two. Both go through `launchGuarded`, which catches
`ActivityNotFoundException` and shows a Snackbar (`AboutActivity.kt:80-91`). The third implicit-intent
pattern, `ACTION_SEND` with a chooser, lives in MainActivity and ResultFragment and is shown next.

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:66-78
    private fun openWebsite() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WEBSITE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchGuarded(intent)
    }

    private fun sendEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$FEEDBACK_EMAIL")).apply {
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.about_email_subject))
        }
        launchGuarded(intent)
    }
```

`ACTION_VIEW` with an `https:` URI opens a browser; `ACTION_SENDTO` with a `mailto:` URI opens an email
client. `WEBSITE_URL` and `FEEDBACK_EMAIL` are private companion constants (`AboutActivity.kt:93-96`).

Two places share text with `ACTION_SEND` plus a chooser:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:161-166
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.common_share_chooser)))
```

The same pattern builds the score text in `shareScore()` (`ResultFragment.kt:78-91`).
`createChooser` always shows a picker, even if the user has a default app.

### The activity result API: picking a photo

Instead of `startActivityForResult`, modern Android uses a registered contract:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/about/AboutActivity.kt:29-34
    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            binding.aboutPhoto.setImageURI(uri)
            binding.aboutPhoto.isVisible = true
        }
    }
```

Tapping the button calls `pickImage.launch(PickVisualMediaRequest(
ActivityResultContracts.PickVisualMedia.ImageOnly))` (`AboutActivity.kt:61-63`). The system photo
picker returns a `Uri`, and the callback sets it on the `ImageView`. A second contract,
`RequestPermission()`, asks for `POST_NOTIFICATIONS` in `SettingsFragment.kt:36-44`. Both are
lifecycle-aware: the result is only delivered while the registering component is alive.

## App bar, menus, drawer and bottom navigation

### Toolbar and options menu

`MainActivity` calls `setSupportActionBar(binding.toolbar)` (`MainActivity.kt:49`). The toolbar is a
`MaterialToolbar` inside an `AppBarLayout` (`activity_main.xml:19-24`). `AboutActivity` does the same and
enables the up arrow (`AboutActivity.kt:41-43`).

The **options menu** is inflated in `MainActivity.kt:135-138` from `res/menu/main_overflow.xml:1-11`
(Share progress, About) and handled in `onOptionsItemSelected` (`MainActivity.kt:140-150`). The
question bank adds a second options menu through a `MenuProvider` scoped to `viewLifecycleOwner` at
`Lifecycle.State.RESUMED` (`QuestionBankFragment.kt:83-111`); that menu holds Search, Grid toggle and
Sync (`res/menu/menu_question_bank.xml`).

### Context menu and popup menu

**Context menu: not implemented in this app.** Android would call
`registerForContextMenu(view)`, override `onCreateContextMenu` and `onContextItemSelected`; none
appear in the source. The nearest equivalent is a **popup menu** anchored to the question card's
overflow `ImageButton`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt:141-155
    private fun showOverflow(q: Question, anchor: View) {
        val popup = android.widget.PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.question_item, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_copy_prompt -> {
                    val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("prompt", q.prompt))
                    true
                }
                else -> false
            }
        }
        popup.show()
    }
```

`res/menu/question_item.xml:1-9` declares "Practice this question" and "Copy prompt".

### Drawer and bottom navigation wiring

`AppBarConfiguration` tells Navigation UI which destinations are "top level" (so they show the drawer
icon instead of an up arrow):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:55-64
        appBarConfiguration = AppBarConfiguration.Builder(
            setOf(
                R.id.homeFragment,
                R.id.practiceSetupFragment,
                R.id.historyFragment,
                R.id.errorLogFragment,
            )
        ).setDrawerLayout(binding.drawerLayout).build()
        binding.toolbar.setupWithNavController(navController, appBarConfiguration)
        binding.bottomNav.setupWithNavController(navController)
```

Line-by-line: the four top-level destinations match the four bottom-nav items; `setDrawerLayout`
links the hamburger icon to the drawer; the two `setupWithNavController` calls keep the toolbar title,
up button, drawer selection and bottom-nav selection in sync with the `NavController`. Drawer items
are dispatched through `NavigationUI.onNavDestinationSelected` with two manual exceptions (About and
Log out) in `MainActivity.kt:104-121`. Bottom-nav items come from `res/menu/bottom_nav_menu.xml`; the
drawer items from `res/menu/drawer_menu.xml`, grouped into Study, Labs and More.

`MainActivity` also hides the bottom bar on the test screen so it cannot be left accidentally:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:71-74
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val onTestScreen = destination.id == R.id.testFragment
            binding.bottomNav.visibility = if (onTestScreen) View.GONE else View.VISIBLE
        }
```

## Fragments and the navigation graph

Fragments are reusable screen controllers hosted by `NavHostFragment` in `activity_main.xml:40-47`. The
graph is `app/src/main/res/navigation/nav_graph.xml:1-116`; its `startDestination` is `homeFragment`
(line 5). Ten destinations are declared.

```mermaid
flowchart LR
    HOME[homeFragment] -->|action_home_to_practice_setup| SETUP[practiceSetupFragment]
    HOME -->|action_home_to_test| TEST[testFragment]
    SETUP -->|action_practice_setup_to_test| TEST
    TEST -->|action_test_result - popUpTo setup| RESULT[resultFragment]
    DEEP[ronansat://practice] -.deepLink.-> SETUP
    HOME --- HISTORY[historyFragment]
    HOME --- ERRORLOG[errorLogFragment]
    HOME --- BANK[questionBankFragment]
    HOME --- LIVE[liveRoomFragment]
    HOME --- NATIVE[nativeLabFragment]
    HOME --- SETTINGS[settingsFragment]
    HISTORY -->|putLong attemptId| RESULT
    RESULT -->|practice again| SETUP
    RESULT -->|review mistakes| ERRORLOG
```

The four **actions** are the arrows declared with `<action>` in the graph:

| Action id | From → to | Notes |
|---|---|---|
| `action_home_to_practice_setup` | Home → Practice setup | fade animations |
| `action_home_to_test` | Home → Test | declared in graph; quick start passes its bundle via destination id |
| `action_practice_setup_to_test` | Setup → Test | fade animations |
| `action_test_result` | Test → Result | `popUpTo="@id/practiceSetupFragment"`, `popUpToInclusive="false"` |

```xml
<!-- Source: app/src/main/res/navigation/nav_graph.xml:66-74 -->
<action
    android:id="@+id/action_test_result"
    app:destination="@id/resultFragment"
    app:popUpTo="@id/practiceSetupFragment"
    app:popUpToInclusive="false"
    app:enterAnim="@anim/fade_in"
    app:exitAnim="@anim/fade_out"
    app:popEnterAnim="@anim/fade_in"
    app:popExitAnim="@anim/fade_out" />
```

`popUpTo` removes the test screen (and anything above setup) when the test was reached from Practice
setup, so Back on Result returns to setup rather than the finished test. The Home quick-start button,
however, navigates straight to `testFragment` without putting setup on the back stack
(`HomeFragment.kt:81-92`), so there is no setup entry to pop up to in that flow. The animations are the
200 ms fades in `res/anim/fade_in.xml` and `fade_out.xml`.

## Safe Args

The Safe Args plugin is applied at `app/build.gradle.kts:6` (alias in
`gradle/libs.versions.toml:80`) and generates two classes per fragment that declares arguments:
`XxxFragmentArgs` (read) and `XxxFragmentDirections` (navigate).

`testFragment` declares five arguments at `nav_graph.xml:45-65`: `sectionName` (string, required),
`domainNames` (nullable string array), `difficultyName` (nullable string), `questionCount` (integer,
default 10) and `timed` (boolean, default false). `resultFragment` declares `attemptId` (long,
default 0L) at lines 81–84.

Reading them is type-safe:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:80-80
        val args = TestFragmentArgs.fromBundle(requireArguments())
```

and `ResultFragment.kt:60` uses `ResultFragmentArgs.fromBundle(requireArguments()).attemptId`.

Some call sites still pass a `Bundle` by destination id (for example `PracticeSetupFragment.kt:112-121`
and `HomeFragment.kt:82-91`); Safe Args reads those same keys correctly. The generated Directions are
used when a typed action exists:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:119-124
        viewModel.navigateToResult.observe(viewLifecycleOwner) { event ->
            event.getContentIfNotHandled()?.let { id ->
                timer?.cancel()
                findNavController().navigate(TestFragmentDirections.actionTestResult(id))
            }
        }
```

`actionTestResult(id)` produces a bundle with `attemptId` and applies the graph's `popUpTo`. Other
navigations use the id overload: `findNavController().navigate(R.id.practiceSetupFragment)` in
`HomeFragment.kt:94` and `ResultFragment.kt:63`, `R.id.errorLogFragment` in `ResultFragment.kt:64`, and
a `putLong("attemptId", attempt.id)` bundle in `HistoryFragment.kt:50-53`.

## The deep link `ronansat://practice`

Two declarations make it work:

1. The manifest `<intent-filter>` on MainActivity with `<data android:scheme="ronansat"
   android:host="practice" />` (`AndroidManifest.xml:45-50`).
2. `<deepLink app:uri="ronansat://practice" />` on `practiceSetupFragment`
   (`nav_graph.xml:31`), plus `<nav-graph android:value="@navigation/nav_graph" />` in the manifest
   (line 44).

When the OS receives that URI, it starts the exported MainActivity, and Navigation routes to the
setup destination. Trigger it from a terminal with `adb`:

```
adb shell am start -a android.intent.action.VIEW -d "ronansat://practice" com.ronansat.mobile
```

Omitting the package lets any matching app handle it, which is a good way to demonstrate an implicit
intent:

```
adb shell am start -a android.intent.action.VIEW -d "ronansat://practice"
```

## Custom back behaviour

`TestFragment` intercepts the system Back button so the student confirms before losing answers:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:126-130
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                confirmLeave()
            }
        })
```

`OnBackPressedDispatcher` lets owners register callbacks in priority order. Passing
`viewLifecycleOwner` automatically removes the callback when the fragment view is destroyed. The
`true` enables the callback; `confirmLeave()` shows a `MaterialAlertDialogBuilder` whose positive
button calls `findNavController().popBackStack()` (`TestFragment.kt:229-236`). Finishing also confirms
unanswered questions (`TestFragment.kt:238-247`). `MainActivity` adds another layer through
`onSupportNavigateUp()` → `navController.navigateUp(appBarConfiguration)` (`MainActivity.kt:173-174`).

## How to demo this

1. Launch from the launcher icon: Splash → Login. Enter name/email and tap Continue to see
   `NEW_TASK | CLEAR_TASK`; Back should not return to Login.
2. Open the drawer: tap **About** (explicit intent), then **Open website** and **Send email** (implicit
   intents). Tap **Pick a study photo** to show the activity-result photo picker.
3. On MainActivity open the options menu and tap **Share progress** to see the chooser.
4. In the question bank tap the overflow `ImageButton` on a card to show the popup menu and copy a
   prompt; point out that no long-press/context menu exists.
5. Walk the graph two ways: Home → **Custom practice** → Setup → Test → finish → Result, then press
   Back; `popUpTo` returns you to Practice setup. Repeat with Home → **Quick start** → Test → Result
   to show that setup is not on that stack, so Back returns to the test screen.
6. During a test press Back to trigger the confirm dialog.
7. Run the adb deep-link command above and show that Practice setup opens directly.

## Questions the lecturer may ask

**1. What is the difference between the two navigation systems here?**
Activities are reached with `Intent` and `startActivity`, possibly crossing app boundaries. Fragments
inside MainActivity are reached with a `NavController` and the graph in `nav_graph.xml`.

**2. Why do Login and Logout use `CLEAR_TASK`?**
They change the auth state, so leaving the old activity on the stack would let Back return to a stale
screen. Both also call `finish()` (`LoginActivity.kt:100-105`, `MainActivity.kt:123-133`).

**3. How does the app handle an implicit intent that no app can serve?**
`AboutActivity.launchGuarded` catches `ActivityNotFoundException` and displays the `about_no_handler`
Snackbar (`AboutActivity.kt:80-91`).

**4. What does `registerForActivityResult` replace and why is it better?**
It replaces `startActivityForResult`/`onActivityResult`. The contract declares input and output types
(`PickVisualMedia`, `RequestPermission`) and delivers results only while the owner is alive
(`AboutActivity.kt:29-34`, `SettingsFragment.kt:36-44`).

**5. What does `AppBarConfiguration` control?**
It lists top-level destinations so the toolbar shows the drawer icon rather than Up, and connects the
drawer layout. `setupWithNavController` then syncs toolbar, drawer and bottom nav
(`MainActivity.kt:55-64`).

**6. Is there a context menu in the app?**
No. `registerForContextMenu`/`onCreateContextMenu` are absent. The question bank uses a `PopupMenu`
anchored to an `ImageButton` (`QuestionBankFragment.kt:141-155`).

**7. What are Safe Args and what do they generate?**
The Navigation Safe Args plugin generates `TestFragmentArgs.fromBundle(...)` and
`TestFragmentDirections.actionTestResult(id)` from the argument/action declarations in the graph
(`nav_graph.xml:45-84`). They prevent key typos and preserve types.

**8. Why is MainActivity exported?**
Because it handles the `ronansat://practice` deep link with a `VIEW`/`BROWSABLE` filter
(`AndroidManifest.xml:39-51`). An unexported activity cannot receive intents from outside the app.

**9. What happens on Back from Result?**
When the test came from Practice setup, `popUpTo="@id/practiceSetupFragment"` with `inclusive=false`
popped the test screen, so Back lands on setup, not the finished test (`nav_graph.xml:66-74`). The Home
quick-start flow skips setup entirely (`HomeFragment.kt:81-92`), so the setup entry is absent and Back
returns to the test screen.

**10. How is leaving a test guarded?**
`TestFragment` registers an `OnBackPressedCallback` scoped to `viewLifecycleOwner`; its
`handleOnBackPressed()` opens a confirm dialog and only `popBackStack()` on OK
(`TestFragment.kt:126-130`, `229-236`).

## Key takeaways

- Explicit intents name a class; implicit intents describe an action and let the system choose.
- Extras carry data (`EXTRA_DISPLAY_NAME`, `EXTRA_TEXT`); flags reshape the task (`CLEAR_TASK`, `CLEAR_TOP`).
- `ACTION_VIEW`, `ACTION_SENDTO`, `ACTION_SEND` and a chooser cover web, email and sharing.
- `ActivityResultContracts` handles the photo picker and runtime permission without `onActivityResult`.
- Toolbar, drawer and bottom nav are wired by `AppBarConfiguration` + `setupWithNavController`.
- The nav graph has ten destinations, four actions and one deep link; Safe Args generates typed helpers.
- `ronansat://practice` is declared in both the manifest and the graph and can be fired with adb.
- `OnBackPressedDispatcher` and `popUpTo` give deliberate, safe back behaviour.
