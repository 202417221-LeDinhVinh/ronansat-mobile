# Phase 1c: original SAT question content ({SECTION})

Read `PLAN.md` (sections "Hard constraints", "SAT taxonomy", "Data source"). You only create ONE file:
`app/src/main/assets/{FILE}`. Do not touch anything else.

Write questions **one at a time directly into the file** (create the file with the first few
questions, then append/edit). Do not plan all questions in your reasoning first.

## Format

A JSON array. Each object:

```json
{
  "id": "{PREFIX}-001",
  "section": "{SECTION_ENUM}",
  "domain": "<DOMAIN_ENUM>",
  "skill": "<skill name>",
  "difficulty": "EASY" | "MEDIUM" | "HARD",
  "type": "MULTIPLE_CHOICE" | "STUDENT_RESPONSE",
  "passage": "<string or null>",
  "prompt": "<question stem>",
  "choices": [{"label":"A","text":"..."},{"label":"B","text":"..."},{"label":"C","text":"..."},{"label":"D","text":"..."}] or null,
  "correctAnswer": "A".."D" for multiple choice, or the numeric answer as a string ("12", "3.5", "2/3") for student response,
  "explanation": "<2-4 sentences, why the answer is right and the main trap is wrong>",
  "imageUrl": "<string or null>"
}
```

## Content requirements

{REQUIREMENTS}

## Rules

- 100% original writing. Never copy College Board, Bluebook, Khan Academy, or any published test.
- Every answer must be correct. After writing the file, re-read every question and re-check every
  answer and explanation; fix mistakes.
- Validate the file parses: run `Get-Content app/src/main/assets/{FILE} -Raw | ConvertFrom-Json | Measure-Object`
  and confirm the count.
- English only. Finish with a `## Phase report`: count per domain, per difficulty, per type, and the
  validation command output.

