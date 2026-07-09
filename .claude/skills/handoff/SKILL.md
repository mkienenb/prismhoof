---
name: handoff
description: Compact the current conversation into a handoff document for another agent to pick up.
argument-hint: "[timestamp=YYYY-MM-DD--HH-MM-SS] What will the next session be used for?"
---

Write a handoff document summarizing the current conversation so a fresh agent can continue the work. Save it to agent-session-retrospectives/handoff/handoff-<timestamp>.md (read the file before you write to it).

For `<timestamp>`: if the argument contains a `timestamp=<value>` token, use that value verbatim — this lets the token-guard hook align the handoff with sibling retrospective files it just wrote. Otherwise generate one with `%Y-%m-%d--%H-%M-%S`.

Output path to the file for easy copy/pasting

Suggest the skills to be used, if any, by the next session.

Do not duplicate content already captured in other artifacts (PRDs, plans, ADRs, issues, commits, diffs). Reference them by path or URL instead.

If the user passed arguments beyond the optional `timestamp=` token, treat the remainder as a description of what the next session will focus on and tailor the doc accordingly.