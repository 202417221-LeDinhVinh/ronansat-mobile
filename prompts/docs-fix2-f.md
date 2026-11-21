# Docs fix round 2: apply verified audit findings

Read `prompts/docs-rules.md` (including the new Encoding section). You own: `docs/21-presentation-guide.md`, `docs/22-qa-bank.md`, `docs/23-glossary.md`, `docs/vi/HUONG-DAN-HOC.md`, `docs/README.md`. Edit only those.

An independent auditor checked your documents against the code. Findings: `build/audit/f.md`.

For EACH finding:
1. Open the cited code yourself and confirm the auditor is right. Auditors can be wrong.
2. If right, apply the fix in the document (rewrite the sentence or add the missing content, with
   correct `file:line` references). If wrong, leave the doc and note why in your report.

The encoding finding is already fixed by the reviewer; do not re-encode. In `docs/vi/HUONG-DAN-HOC.md` the teacher questions must number at least 40 and each must start a line with `**Câu N.` (for example `**Câu 1. Activity là gì?**`) followed by the Vietnamese answer; renumber existing questions into that format and add more if needed. Also deepen the Vietnamese chapter explanations: for each chapter 1-13 explain the concept for a beginner (what, why, how this app uses it, step by step with file paths).

Then re-read each of your documents one more time looking for the same KIND of mistake the auditor
found (for example, invented user actions, a widget attributed to the wrong screen, a wrong file
name) and fix those too.

Run `powershell -File tools\check-docs.ps1`; no problems may remain for your files.
Finish with `## Phase report`: each finding → applied / rejected (reason).
