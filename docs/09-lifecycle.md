# Lifecycles (syllabus chapter 7)

Android creates, pauses, stops and destroys components for us. If we do not respect those callbacks we
leak memory, burn battery or lose the user's work. RonanSAT Mobile makes the lifecycle visible: every
activity and fragment extends a logging base class, the test timer obeys the owner's lifecycle, and
the test screen saves its state through `SavedStateHandle`.

## Activity lifecycle

An activity moves through states as the user navigates. The arrows below are the standard Android
rules; see the overrides in `LifecycleLoggingActivity.kt:17-50` for the callbacks we log.

```mermaid
stateDiagram-v2
    [*] --> onCreate
    onCreate --> onStart
    onStart --> onResume : activity comes foreground
    onResume --> onPause : another activity / Home
    onPause --> onResume : return
    onPause --> onStop : fully covered
    onStop --> onRestart : coming back
    onRestart --> onStart
    onStop --> onDestroy : finishing / rotation
    onDestroy --> [*]
    onSaveInstanceState : before onStop (state to save)
```

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingActivity.kt:12-20
abstract class LifecycleLoggingActivity : AppCompatActivity() {

    protected open val logName: String
        get() = javaClass.simpleName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        log("onCreate")
    }
```

Line-by-line: the class is `abstract` and extends `AppCompatActivity`; `logName` defaults to the simple
class name so the log reads `MainActivity.onCreate`; every override calls `super` first, then logs.
`onCreate` runs once per instance and is where we inflate the binding (`MainActivity.kt:44-47`).
`onStart` makes the activity visible, `onResume` makes it interactive, `onPause` means another
activity is partly in front, `onStop` means it is fully hidden, and `onDestroy` is the final call.
`onSaveInstanceState` (`LifecycleLoggingActivity.kt:47-50`) is called before `onStop` when the system
may kill the process, so transient UI state can be written to the `Bundle`.

## Fragment lifecycle

A fragment has the activity states **plus** view-specific states. That is why our logging base
overrides twelve callbacks (`LifecycleLoggingFragment.kt:21-83`).

```mermaid
stateDiagram-v2
    [*] --> onAttach
    onAttach --> onCreate
    onCreate --> onCreateView
    onCreateView --> onViewCreated
    onViewCreated --> onStart
    onStart --> onResume
    onResume --> onPause
    onPause --> onStop
    onStop --> onDestroyView : view discarded (e.g. Back)
    onDestroyView --> onCreateView : view recreated
    onStop --> onDestroy : fragment removed
    onDestroy --> onDetach
    onDetach --> [*]
```

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingFragment.kt:31-43
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        log("onCreateView")
        return super.onCreateView(inflater, container, savedInstanceState)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        log("onViewCreated")
    }
```

`onCreateView` inflates the view hierarchy — `TestFragment` inflates `FragmentTestBinding` there
(`TestFragment.kt:65-75`).
`onViewCreated` is where listeners are attached
(`TestFragment.kt:77-134`).
`onDestroyView` happens when the view is discarded but the fragment object
survives, for example when it is put on the back stack; that is why `TestFragment` nulls its binding
at `TestFragment.kt:258-261` to avoid holding a destroyed view. `onDetach` is the last callback when
the fragment is removed from the activity.

## The logging base classes and `LifecycleEventLog`

Both base classes log in two places at once:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingActivity.kt:52-56
    private fun log(callback: String) {
        val entry = "$logName.$callback"
        AppLogger.d(entry)
        LifecycleEventLog.record(entry)
    }
```

`AppLogger.d` writes to Logcat with the `RonanSAT` tag in debug builds (`AppLogger.kt:13-15`).
`LifecycleEventLog` is an in-memory ring buffer which keeps the newest 100 entries:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/LifecycleEventLog.kt:8-28
object LifecycleEventLog {

    private const val MAX_ENTRIES = 100

    private val entries = ArrayDeque<String>()

    fun record(entry: String) {
        synchronized(entries) {
            entries.addLast(entry)
            while (entries.size > MAX_ENTRIES) {
                entries.removeFirst()
            }
        }
    }
    // ...
    fun latest(count: Int): List<String> = synchronized(entries) {
        if (count <= 0) emptyList() else entries.takeLast(minOf(count, entries.size)).toList()
    }
```

`synchronized` makes it safe when callbacks arrive on different threads, and trimming keeps memory
bounded. Settings renders the newest 15 entries as TextViews (`SettingsFragment.kt:101-107`), so you
can demonstrate lifecycles without a USB cable. The identical `log()` helper appears in
`LifecycleLoggingFragment.kt:85-89`.

## Expected log order for common scenarios

The sequences below are **derived from Android's documented lifecycle rules and the overrides in these
base classes**; they are the expected order you will see in Logcat / Settings. "Activity" means one of
`SplashActivity`, `LoginActivity`, `MainActivity`, `AboutActivity`; "Fragment" means one hosted by
MainActivity.

### Opening the app

```
SplashActivity.onCreate
SplashActivity.onStart
SplashActivity.onResume
SplashActivity.onPause
SplashActivity.onStop
SplashActivity.onDestroy
MainActivity.onCreate         (or LoginActivity on first launch)
MainActivity.onStart
MainActivity.onResume
HomeFragment.onAttach
HomeFragment.onCreate
HomeFragment.onCreateView
HomeFragment.onViewCreated
HomeFragment.onStart
HomeFragment.onResume
```

`SplashActivity` finishes immediately after starting the target (`SplashActivity.kt:34-35`), and the
fragment callbacks are inserted between the activity's `onStart` and `onResume`/after them depending
on when the `FragmentManager` performs the transaction — the order above is the common case.

### Rotating the screen

Android destroys and recreates the activity (unless configuration changes are handled manually):

```
MainActivity.onPause
MainActivity.onSaveInstanceState
MainActivity.onStop
MainActivity.onDestroy
MainActivity.onCreate
MainActivity.onStart
MainActivity.onResume
```

The fragment's view is also destroyed and rebuilt: `HomeFragment.onPause` → `onSaveInstanceState` →
`onStop` → `onDestroyView` → `onDestroy` → `onAttach` → `onCreate` → `onCreateView` → `onViewCreated`
→ `onStart` → `onResume`. This is why the test answers must be restored from saved state.

### Pressing Home and returning

```
MainActivity.onPause
MainActivity.onStop
... (nothing while in background)
MainActivity.onRestart
MainActivity.onStart
MainActivity.onResume
```

`onRestart` only appears on the return path. If the system kills the app while it is backgrounded, the
next launch starts again at `onCreate` with the saved `Bundle`.

### Opening a fragment and pressing Back

Replacing Home with Practice setup emits (old fragment first, then new):

```
HomeFragment.onPause
HomeFragment.onStop
HomeFragment.onDestroyView
PracticeSetupFragment.onAttach
PracticeSetupFragment.onCreate
PracticeSetupFragment.onCreateView
PracticeSetupFragment.onViewCreated
PracticeSetupFragment.onStart
PracticeSetupFragment.onResume
```

Pressing Back pops the transaction:

```
PracticeSetupFragment.onPause
PracticeSetupFragment.onStop
PracticeSetupFragment.onDestroyView
PracticeSetupFragment.onDestroy
PracticeSetupFragment.onDetach
HomeFragment.onCreateView
HomeFragment.onViewCreated
HomeFragment.onStart
HomeFragment.onResume
```

Note that `HomeFragment.onDestroy` does **not** appear when the fragment is merely on the back stack:
its instance is retained while the view is destroyed.

## Lifecycle-aware components

### `TestTimer` as `DefaultLifecycleObserver`

The countdown does not keep running in the background; it observes the view lifecycle:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:35-46
    override fun onStart(owner: LifecycleOwner) {
        if (!started) {
            started = true
        }
        resume()
        AppLogger.d("TestTimer.onStart remaining=$remainingSeconds")
    }

    override fun onStop(owner: LifecycleOwner) {
        pause()
        AppLogger.d("TestTimer.onStop remaining=$remainingSeconds")
    }
```

`DefaultLifecycleObserver` gives default no-op implementations so only the needed callbacks are
overridden. `onStart` resumes (or starts) the countdown; it no longer resets `remainingSeconds`,
because the value comes from `initialSeconds`. `onStop` pauses it without resetting
`remainingSeconds`. `TestFragment` attaches it to the *view* lifecycle:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:83-94
        if (args.timed && timer == null) {
            val total = PracticeFilter.timeLimitSeconds(questions)
            val initial = viewModel.remainingSeconds.value ?: total
            timer = TestTimer(
                totalSeconds = total,
                onTick = { remaining -> viewModel.onTimerTick(remaining) },
                onFinish = { finishOnce() },
                initialSeconds = initial,
            )
            viewLifecycleOwner.lifecycle.addObserver(timer!!)
            renderTimer(initial)
        }
```

Because the observer is tied to `viewLifecycleOwner`, it is removed when the view is destroyed — no
leak, and no timer ticking into a dead `TextView`. The tick itself uses a `Handler` on the main looper
with a 1000 ms delay (`TestTimer.kt:31`, `:76-93`).

### `viewLifecycleOwner`

A fragment has two lifecycles: the fragment's own and the lifecycle of its view. Observers that touch
views must use the latter. The app does this consistently: `b.lifecycleOwner = viewLifecycleOwner`
for data binding (`TestFragment.kt:72`), `viewModel.navigateToResult.observe(viewLifecycleOwner)`
(`TestFragment.kt:119`), the back callback (`TestFragment.kt:126`), and the question-bank `MenuProvider`
registered with `viewLifecycleOwner` at `Lifecycle.State.RESUMED`
(`QuestionBankFragment.kt:111`).

### `lifecycleScope` and `repeatOnLifecycle`

`lifecycleScope` is a `CoroutineScope` tied to the owner; its jobs are cancelled on destroy.
`MainActivity` uses `repeatOnLifecycle` so a Flow is only collected while at least STARTED:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:80-89
    private fun observeConnectivity() {
        val monitor = (application as RonanSatApp).container.networkMonitor
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                monitor.isOnline.collect { online ->
                    binding.offlineBanner.visibility = if (online) View.GONE else View.VISIBLE
                }
            }
        }
    }
```

Line-by-line: `lifecycleScope.launch` starts a coroutine that dies with the activity; `repeatOnLifecycle`
starts the collection when STARTED and cancels it when STOPPED, restarting on return; `collect`
receives the `Flow<Boolean>` from `NetworkMonitor` and toggles the offline banner. This avoids doing
network-observation work while the app is hidden. Similar scopes appear in `SettingsFragment` and
`LoginActivity` for DataStore reads/writes.

## Saving state

### `onSaveInstanceState`

The logging bases override `onSaveInstanceState` solely to record the callback
(`LifecycleLoggingActivity.kt:47-50`, `LifecycleLoggingFragment.kt:80-83`). They call `super`, so the
framework still gets its chance to save view state. The Android system automatically saves view state
for views with an id (for example a `TextView`'s text) — that is why our custom `ScoreRingView` exposes
setters that the adapter can reapply on recreation (`ResultAdapter.kt:56-57`).

### `SavedStateHandle`

The test screen's ViewModel gets its arguments *and* its in-flight answers from a `SavedStateHandle`,
constructed in the fragment's factory:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:37-45
        object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val args = requireArguments()
                val map = args.keySet().associateWith { key -> args.get(key) }
                val savedStateHandle = androidx.lifecycle.SavedStateHandle(map)
                @Suppress("UNCHECKED_CAST")
                return TestViewModel(savedStateHandle, container.questions, container.attemptRepository) as T
            }
        }
```

`SavedStateHandle` survives process death (it is saved in the framework's `Bundle`) and survives
configuration changes because the ViewModel itself does. `TestViewModel` reads the navigation args
from it (`TestViewModel.kt:25-29`) and writes four keys on every change. It also keeps the countdown
alive through `remainingSeconds`, a `SavedStateHandle`-backed `LiveData` (`TestViewModel.kt:57-60`)
that `TestFragment` observes and that `onTimerTick` updates (`TestViewModel.kt:120-123`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt:163-168
    private fun saveState() {
        savedStateHandle[KEY_INDEX] = _currentIndex.value ?: 0
        savedStateHandle[KEY_ANSWER_KEYS] = ArrayList((_answers.value ?: emptyMap()).keys)
        savedStateHandle[KEY_ANSWER_VALUES] = ArrayList((_answers.value ?: emptyMap()).values)
        savedStateHandle[KEY_FLAGS] = ArrayList(_flags.value ?: emptySet())
    }
```

Answers are split into parallel key/value lists because a `Map<String,String>` is not one of the
Parcelable types `SavedStateHandle` supports directly; `zip` rebuilds it on restore
(`TestViewModel.kt:172-176`). Flags are stored as an `ArrayList` and converted back to a `Set`
(lines 178–179). `saveState()` is called from `setCurrentIndex()`, `next()`, `previous()`,
`toggleFlag()`, `setStudentResponse()` and `selectChoice()` (`TestViewModel.kt:74-131`). The
error-log "Practice these" action also passes a `questionIds` array through the saved handle
(`ErrorLogFragment.kt:125-128`).

## Tasks and the back stack

A **task** is the stack of activities the user sees as one "app" in Recents. Three mechanisms control it
in this project:

| Mechanism | Where | Effect |
|---|---|---|
| `launchMode="singleTop"` | `AndroidManifest.xml:42` | If MainActivity is already at the top, a new intent reuses it (key for the deep link) instead of pushing a duplicate. |
| `NEW_TASK or CLEAR_TASK` on login | `LoginActivity.kt:102` | A fresh task for the signed-in session; Back cannot reveal Login. |
| `NEW_TASK or CLEAR_TASK` on logout | `MainActivity.kt:128` | A fresh task for Login; Back cannot reveal the old session. |
| `popUpTo` on test → result | `nav_graph.xml:69-70` | Removes the test screen from the fragment back stack when setup is on it, so Result's Back goes to setup. |
| `CLEAR_TOP` from notification | `LiveRoomNotifier.kt:38` | Brings the existing MainActivity forward. |

Inside MainActivity, the fragment back stack is managed by `NavController`. `onSupportNavigateUp()`
delegates to `navController.navigateUp(appBarConfiguration)` (`MainActivity.kt:173-174`), and
`TestFragment` intercepts hardware Back with `OnBackPressedCallback`
(`TestFragment.kt:126-130`) to ask for confirmation before popBackStack().

## How to demo this

1. Open **Settings** and look at the **Lifecycle log** card (the list is populated at
   `SettingsFragment.kt:101-107`); keep the app open while you perform the scenarios below.
2. **Open app:** read Splash's `onCreate → onStart → onResume → onPause → onStop → onDestroy` followed
   by MainActivity and HomeFragment callbacks.
3. **Rotate** the device: show `onPause → onSaveInstanceState → onStop → onDestroy` and the recreate.
4. **Press Home**, wait, then return from Recents: show `onStop → onRestart → onStart → onResume`.
5. Start a timed test, note the timer text, press Home for a few seconds, return: the timer did not tick
   while hidden because `TestTimer.onStop` paused it (`TestTimer.kt:43-46`).
6. **Open a fragment** (Practice setup) and press Back: show `onDestroyView` without `onDestroy` for
   Home, and the full destroy chain for the setup fragment.
7. Answer two questions, rotate, and confirm the current index, answers and flags are restored from
   `SavedStateHandle` (`TestViewModel.kt:163-168`).
8. Filter Logcat by `tag:RonanSAT`; you will see the same callback names as `AppLogger.d` writes them.

## Questions the lecturer may ask

**1. What is the difference between `onPause` and `onStop`?**
`onPause` means another activity is partly in front and the app may still be visible; `onStop` means it
is fully hidden. Both are logged by `LifecycleLoggingActivity.kt:32-40`.

**2. Why does rotating destroy the activity?**
The default configuration change handling recreates the instance so new resources (dimensions,
strings) can be loaded. The expected order is `onPause → onSaveInstanceState → onStop → onDestroy`
then a fresh `onCreate` chain.

**3. How do we know the logged order is real?**
The callbacks are overridden in `LifecycleLoggingActivity`/`LifecycleLoggingFragment` and the sequences
above follow Android's documented rules and those overrides; no order is invented. Students can verify
them in Logcat or the Settings lifecycle log.

**4. Why does the timer pause when the app is hidden?**
`TestTimer` implements `DefaultLifecycleObserver`; `onStop` calls `pause()` which removes the Handler
callbacks while keeping `remainingSeconds` (`TestTimer.kt:43-46`, `:56-60`).

**5. What is `viewLifecycleOwner` and why not use `this` in a fragment?**
It is the lifecycle of the fragment's view. Observers that touch views must be scoped to it so they are
removed in `onDestroyView`; using `this` would keep them alive until `onDestroy` and could update a
destroyed view (`TestFragment.kt:72`, `:119`, `:126`).

**6. What does `repeatOnLifecycle(STARTED)` achieve?**
It starts the Flow collection when the activity is STARTED and cancels it when STOPPED, restarting on
return (`MainActivity.kt:82-88`). This saves work and avoids leaking observers.

**7. How are test answers saved across rotation?**
`TestViewModel` writes index, answer keys, answer values and flags into `SavedStateHandle` on each
change (`TestViewModel.kt:163-168`) and restores them through `restoreIndex()`, `restoreAnswers()` and
`restoreFlags()` in its property initializers (`TestViewModel.kt:44-50`, `:170-179`).

**8. Why split answers into two lists in the saved handle?**
`SavedStateHandle` supports Parcelable-friendly types; a generic `Map<String,String>` is not directly
supported, so keys and values are stored as `ArrayList<String>` and rejoined with `zip`
(`TestViewModel.kt:165-166`, `:172-176`).

**9. What do `CLEAR_TASK` flags accomplish on login/logout?**
They remove all previous activities from the task so Back cannot undo the authentication change
(`LoginActivity.kt:102`, `MainActivity.kt:128`).

**10. What does `popUpTo` do on the test → result action?**
It pops the back stack down to Practice setup (inclusive=false), so when the test was reached from
setup, Back on Result returns to setup instead of the completed test (`nav_graph.xml:66-74`). The Home
quick-start path skips setup, so there is no setup entry to stop at in that case
(`HomeFragment.kt:81-92`).

## Key takeaways

- Activities and fragments expose a documented callback order; the logging bases record all of them.
- `LifecycleEventLog` mirrors Logcat on-device with a bounded ring buffer of 100 entries.
- Rotation and Back produce visibly different fragment sequences (`onDestroyView` vs full destruction).
- `TestTimer` is a `DefaultLifecycleObserver` that pauses on STOP and resumes on START.
- `viewLifecycleOwner` scopes view-touching observers; `repeatOnLifecycle` scopes Flow collection.
- `onSaveInstanceState` saves transient view state; `SavedStateHandle` saves ViewModel state.
- Task structure is shaped by `launchMode`, `CLEAR_TASK`, `CLEAR_TOP` and `popUpTo`.
- Every expected log sequence can be checked with `tag:RonanSAT` in Logcat or the Settings lifecycle log.
