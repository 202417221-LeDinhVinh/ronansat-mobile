# Documentation audit (read-only)

You are an independent auditor. Do NOT edit any file except your findings file
`build/audit/b.md`. Do not run Gradle.

Audit these documents: docs/05-kotlin-basics.md, docs/06-android-app-structure.md, docs/07-ui-layouts-widgets.md, docs/08-navigation.md, docs/09-lifecycle.md

For each document, read it fully, and for every factual claim about this app (what a class does,
which screen has which widget, what a function returns, numbers, versions, behaviour, flows,
commands) open the cited or relevant code and check it. Also check completeness against the task
file the author was given: prompts/docs-b.md (every required topic present and explained, not just named).

Write `build/audit/b.md` with one entry per problem:

```
### <doc file>:<line>
Claim: <quote the sentence>
Problem: <false | misleading | missing topic | unclear for a beginner>
Evidence: <file:line and what the code really does>
Fix: <the corrected sentence or what to add>
```

Only report real problems you verified in the code. Do not report style preferences. If a
document has no problems, write "No problems found" under its name. End your final message with
`## Phase report` and the number of problems per document.

