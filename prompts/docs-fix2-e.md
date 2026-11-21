# Docs fix round 2: apply verified audit findings

Read `prompts/docs-rules.md` (including the new Encoding section). You own: `docs/04-project-structure.md`, `docs/16-testing.md`, `docs/17-design-system.md`, `docs/18-screens.md`. Edit only those.

An independent auditor checked your documents against the code. Findings: `build/audit/e.md`.

For EACH finding:
1. Open the cited code yourself and confirm the auditor is right. Auditors can be wrong.
2. If right, apply the fix in the document (rewrite the sentence or add the missing content, with
   correct `file:line` references). If wrong, leave the doc and note why in your report.

**18-screens.md: rewrite the "User actions" and "States" of EVERY screen from the code**: open each Fragment/Activity and its layout, list only the click listeners, menu items, gestures and observers that really exist, and the empty/loading/error views that really exist. Do not guess.

Then re-read each of your documents one more time looking for the same KIND of mistake the auditor
found (for example, invented user actions, a widget attributed to the wrong screen, a wrong file
name) and fix those too.

Run `powershell -File tools\check-docs.ps1`; no problems may remain for your files.
Finish with `## Phase report`: each finding → applied / rejected (reason).
