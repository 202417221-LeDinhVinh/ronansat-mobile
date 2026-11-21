# Fix: timed test resets its countdown on rotation / process death

Read `AGENTS.md`. Code task, small and focused. Do not touch `docs/`.

## Bug
`ui/test/TestFragment.kt` creates `TestTimer` in `onViewCreated` with the full time limit and keeps
it in a fragment field. On rotation the fragment is recreated, so the countdown restarts at the full
limit. `TestTimer.onStart` also resets `remainingSeconds` to `totalSeconds` the first time it starts.
`TestViewModel` already persists index/answers/flags in `SavedStateHandle` but not the remaining time.

## Required fix
1. `TestViewModel` owns the remaining seconds: a `KEY_REMAINING_SECONDS` entry in `SavedStateHandle`
   (initialised to the time limit when the test is timed), exposed as `LiveData<Int>`, plus
   `fun onTimerTick(remaining: Int)` that writes it back.
2. `TestTimer` takes an `initialSeconds` constructor parameter (default `totalSeconds`) and starts
   from it; `onStart` must not reset to `totalSeconds` when resuming. Keep it a
   `DefaultLifecycleObserver` that pauses in `onStop` and resumes in `onStart` (syllabus Ch7).
3. `TestFragment` builds the timer with the ViewModel's remaining value and forwards every tick to
   `viewModel.onTimerTick`. When remaining reaches 0 it finishes once (no double finish).
4. Tests: extend `TestViewModelTest` (remaining seconds restored from a `SavedStateHandle` that
   already contains a value; tick updates it) and `TestTimerTest` (a timer created with
   `initialSeconds = 30` starts at 30 and `onStart` after `onStop` does not reset it). Keep all
   existing tests passing.
5. Build with `powershell -File tools\build.ps1` (bash timeout 1500000) until BUILD SUCCESSFUL.

Finish with `## Phase report` (files changed, tests added, final build line).
