# Documentation audit (read-only)

You are an independent auditor. Do NOT edit any file except your findings file
`build/audit/d.md`. Do not run Gradle.

Audit these documents: docs/13-networking.md, docs/14-ndk-jni.md, docs/15-mqtt-iot.md, docs/20-multiplatform.md

For each document, read it fully, and for every factual claim about this app (what a class does,
which screen has which widget, what a function returns, numbers, versions, behaviour, flows,
commands) open the cited or relevant code and check it. Also check completeness against the task
file the author was given: prompts/docs-d.md (every required topic present and explained, not just named).

Write `build/audit/d.md` with one entry per problem:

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

