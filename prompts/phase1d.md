# Phase 1d: fix question data quality (JSON only)

You may edit ONLY `app/src/main/assets/questions_rw.json` and `app/src/main/assets/questions_math.json`.
Do not create or touch any other file. Do not run Gradle. Stop as soon as the checks below pass.

Reviewer findings to fix:

1. **RW-019 is broken.** The passage reads "______, the crew inspecting the bridge found..." while
   the choices are "However they found" etc., so no choice fits. Rewrite the passage so the blank
   is the whole boundary decision, e.g. "...most residents stayed home ______ the crew inspecting the
   bridge found several cracks..." with choices testing comma splice vs semicolon vs period
   (exactly one correct). Update the explanation.
2. **RW-013 is ambiguous**: choice A also summarizes the notes. Change the prompt goal to
   "The student wants to persuade the city council to fund more urban trees. Which choice most
   effectively uses relevant information from the notes to accomplish this goal?" so exactly one
   choice is best. Update the explanation.
3. **Predictable answer key.** RW has 16 of 24 answers = B; Math multiple-choice answers lean to A.
   Reorder choices so that in each file the multiple-choice correct answers are spread across
   A, B, C, D (each letter between 3 and 7 times in RW; in Math each letter 2-5 times among MC items),
   and no letter repeats more than 2 times in a row by id order. When you move choices, keep the
   labels A-D in order (relabel the texts), update `correctAnswer`, and update any explanation text
   that names a letter. Math choices that are numbers should be in ascending order where natural.
4. In RW-008 change the prompt to "Which choice completes the text with the most logical and precise word or phrase?".

Checks (run them and paste the output in your report):

```powershell
foreach($f in "questions_rw.json","questions_math.json"){ $q = Get-Content "app/src/main/assets/$f" -Raw | ConvertFrom-Json; "$f count=$($q.Count)"; $q | Where-Object type -eq 'MULTIPLE_CHOICE' | Group-Object correctAnswer | Select-Object Name,Count | Format-Table | Out-String; ($q | ForEach-Object { $_.correctAnswer }) -join ' ' }
```

Re-read every question you changed and confirm the marked answer is correct. Finish with `## Phase report`.

