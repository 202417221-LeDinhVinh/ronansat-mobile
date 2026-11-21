# Docs fix round 2: apply verified audit findings

Read `prompts/docs-rules.md` (including the new Encoding section). You own: `docs/01-overview.md`, `docs/02-setup-and-build.md`, `docs/03-architecture.md`, `docs/19-data-and-scoring.md`. Edit only those.

An independent auditor checked your documents against the code. Findings: `build/audit/a.md`.

For EACH finding:
1. Open the cited code yourself and confirm the auditor is right. Auditors can be wrong.
2. If right, apply the fix in the document (rewrite the sentence or add the missing content, with
   correct `file:line` references). If wrong, leave the doc and note why in your report.



Then re-read each of your documents one more time looking for the same KIND of mistake the auditor
found (for example, invented user actions, a widget attributed to the wrong screen, a wrong file
name) and fix those too.

Run `powershell -File tools\check-docs.ps1`; no problems may remain for your files.
Finish with `## Phase report`: each finding → applied / rejected (reason).
