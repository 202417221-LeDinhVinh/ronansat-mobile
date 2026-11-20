# Phase 1c: original SAT question content (Math)

Read `PLAN.md` (sections "Hard constraints", "SAT taxonomy", "Data source"). You only create ONE file:
`app/src/main/assets/questions_math.json`. Do not touch anything else.

Write questions **one at a time directly into the file** (create the file with the first few
questions, then append/edit). Do not plan all questions in your reasoning first.

## Format

A JSON array. Each object:

```json
{
  "id": "M-001",
  "section": "MATH",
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

- Exactly 24 questions. passage null except for data questions that need a short table written as text.
- 6 per domain: ALGEBRA (Linear equations in one/two variables, Linear functions, Systems of two linear equations, Linear inequalities), ADVANCED_MATH (Nonlinear functions, Equivalent expressions, Nonlinear equations), PROBLEM_SOLVING_AND_DATA_ANALYSIS (Ratios, rates, proportions; Percentages; One-variable data; Probability), GEOMETRY_AND_TRIGONOMETRY (Area and volume; Lines, angles, triangles; Right triangles and trigonometry; Circles).
- In each domain: 2 EASY, 2 MEDIUM, 2 HARD.
- At least 9 STUDENT_RESPONSE (spread across domains); the rest MULTIPLE_CHOICE.
- 5 geometry/data questions have imageUrl = https://placehold.co/600x300/png?text=<URL-encoded short figure description, e.g. Right+triangle+ABC+with+legs+6+and+8>; the prompt must still contain every number needed to solve it without the image.
- Write math in plain text (x^2, sqrt(x), pi, fractions as a/b).

## Rules

- 100% original writing. Never copy College Board, Bluebook, Khan Academy, or any published test.
- Every answer must be correct. After writing the file, re-read every question and re-check every
  answer and explanation; fix mistakes.
- Validate the file parses: run `Get-Content app/src/main/assets/questions_math.json -Raw | ConvertFrom-Json | Measure-Object`
  and confirm the count.
- English only. Finish with a `## Phase report`: count per domain, per difficulty, per type, and the
  validation command output.


