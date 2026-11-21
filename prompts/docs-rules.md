# Documentation rules (read fully before writing)

You are writing part of the learning documentation for RonanSAT Mobile. The reader is the student
who must **learn this whole app end to end and present it to the lecturer** of IT4785E Mobile
Programming (syllabus summary: `PLAN.md` "Syllabus mapping"). Write for a smart student who knows
basic programming but is new to Android. Explain WHAT the code does, HOW it works step by step, and
WHY it was designed that way. Never just list names.

## Accuracy is the top rule

- Every fact must come from reading the actual code in this repo. Open the file before describing it.
  If the topic list asks for something the code does not have, write "Not implemented in this app"
  and explain briefly what it would be. **Never invent classes, functions, libraries or behaviour.**
- Cite code as inline references with real line numbers: `app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:20-45`.
  Use the read tool (it prints line numbers) to get them right.
- Code excerpts must be **verbatim** copies of the source lines, and the first line of every excerpt
  block must be a source marker so it can be machine-checked:
  - Kotlin/C/Gradle: first line `// Source: app/src/main/.../File.kt:10-25`
  - XML: first line `<!-- Source: app/src/main/res/layout/x.xml:3-20 -->`
  - TOML/properties/shell: first line `# Source: gradle/libs.versions.toml:1-9`
  You may skip lines inside the range with a line containing only `// ...` (or `<!-- ... -->`, `# ...`).
  Keep excerpts short (5-40 lines) and explain them right after.
- Version numbers come from `gradle/libs.versions.toml` and `app/build.gradle.kts`, never from memory.
- After writing, run `powershell -File tools\check-docs.ps1` and fix every problem reported for YOUR
  files (problems in other agents' files are not yours; ignore them; coverage errors for files you do not own are expected until all agents finish).

## Format

- Markdown, English, sentence-case headings, plain clear language. Short paragraphs. Tables where
  they help. Mermaid diagrams (```mermaid) for flows and architecture.
- Screenshots exist in `docs/images/` (`home-light.png`, `test-mc-dark.png`, …; list the folder).
  Embed relevant ones as `![Home screen](images/home-light.png)`.
- Every chapter document (05-15) ends with these sections:
  1. `## How to demo this` — exact taps in the running app and what the lecturer will see, plus
     what Logcat/code to show.
  2. `## Questions the lecturer may ask` — at least 8 question/answer pairs, answers 2-5 sentences,
     grounded in this code.
  3. `## Key takeaways` — 5-8 bullets.
- Minimum length per assigned document: 200 lines (index files excepted). Depth beats padding:
  no filler, no repeating the same sentence.
- Only create/edit the files you are assigned. Do not edit code, tests, README.md, PLAN.md, DESIGN.md,
  AGENTS.md or other agents' docs. Do not run git commands. Do not run Gradle.

## Finish

End your final message with `## Phase report`: files written, line counts, and the final output of
`tools\check-docs.ps1` filtered to your files (should show no problems for them).

## Encoding

All docs are UTF-8 without BOM. When you edit a file, use your edit/write file tools only. Never pipe docs through PowerShell `Get-Content`/`Set-Content`/`Out-File` (they re-encode and corrupt Vietnamese text and dashes).
