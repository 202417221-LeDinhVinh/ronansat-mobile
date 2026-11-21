# Docs correction round

Read `prompts/docs-rules.md` again. You own these files: `docs/21-presentation-guide.md`, `docs/22-qa-bank.md`, `docs/23-glossary.md`, `docs/vi/HUONG-DAN-HOC.md`, `docs/README.md`. Edit only them.

## 1. Fix every checker problem in your files
Run `powershell -File tools\check-docs.ps1`. Every line about your files must be fixed:
- "does not contain X (they are elsewhere in the file)": the line range is wrong. Open the file with
  the read tool and cite the lines where X really is.
- "bad range": the range is past the end of the file. Re-read and cite the right lines.
- "unknown file" / "ambiguous": use the full path from the repo root (`app/src/main/res/values/themes.xml`).
- "link to missing doc": link only to docs that exist: run `Get-ChildItem docs -Recurse -Filter *.md`.
- missing sections / too few questions: add them with real content.
Re-run until no problem remains for your files.

## 2. Code changed after you wrote the docs (commit 9dd81f1)
The timed-test countdown now survives rotation and process death: `TestViewModel` stores the
remaining seconds in `SavedStateHandle` (`KEY_REMAINING_SECONDS`, `remainingSeconds` LiveData,
`onTimerTick`), `TestTimer` takes `initialSeconds` and no longer resets in `onStart`, and
`TestFragment` forwards ticks to the ViewModel and finishes once (`finishOnce`). Line numbers in
`ui/test/*` moved. Re-read those three files and update every reference and explanation in your docs.
There are now 117 unit tests (re-count per class from `app/build/test-results/testDebugUnitTest/*.xml`
if your docs give counts).

## 3. Fact-check pass (most important)
Go through your documents section by section. For every factual claim, open the code it is about and
confirm it. Correct or delete anything not supported by the code. Known errors found by the reviewer:
- 22-qa-bank Q7 says the 48 questions are in QuestionParser.kt: wrong, they are in `app/src/main/assets/questions_rw.json` and `app/src/main/assets/questions_math.json`; QuestionParser only parses them.

Finish with `## Phase report`: what you corrected (list), and the checker output for your files.

