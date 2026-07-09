---
name: prd-to-multi-file-plan
description: Turn a PRD into a multi-phase implementation plan using tracer-bullet vertical slices, saved as a feature subdirectory under ./plans/<feature>/ where each phase is its own file referenced from a <feature>.md index via progressive disclosure. Use when user wants to break down a PRD into a multi-file plan, create a phased plan with per-phase files, or mentions "tracer bullets" alongside a multi-file or progressive-disclosure layout.
---

# PRD to Multi-File Plan

Break a PRD into a phased implementation plan using vertical slices (tracer bullets). Output is a feature subdirectory in `./plans/<feature>/` containing an index `<feature>.md` (named after the feature so the filename carries context when agents see it out of directory context) plus one file per phase.

## Process

### 1. Confirm the PRD is in context

The PRD should already be in the conversation. If it isn't, ask the user to paste it or point you to the file.

### 2. Explore the codebase

If you have not already explored the codebase, do so to understand the current architecture, existing patterns, and integration layers.

### 3. Identify durable architectural decisions

Before slicing, identify high-level decisions that are unlikely to change throughout implementation:

- Route structures / URL patterns
- Database schema shape
- Key data models
- Authentication / authorization approach
- Third-party service boundaries

These go in the index `<feature>.md` so every phase file can reference them.

### 4. Draft vertical slices

Break the PRD into **tracer bullet** phases. Each phase is a thin vertical slice that cuts through ALL integration layers end-to-end, NOT a horizontal slice of one layer.

<vertical-slice-rules>
- Each slice delivers a narrow but COMPLETE path through every layer (schema, API, UI, tests)
- A completed slice is demoable or verifiable on its own
- Prefer many thin slices over few thick ones
- Do NOT include specific file names, function names, or implementation details that are likely to change as later phases are built
- DO include durable decisions: route paths, schema shapes, data model names
</vertical-slice-rules>

### 5. Quiz the user

Present the proposed breakdown as a numbered list. For each phase show:

- **Title**: short descriptive name
- **User stories covered**: which user stories from the PRD this addresses

Ask the user:

- Does the granularity feel right? (too coarse / too fine)
- Should any phases be merged or split further?

Iterate until the user approves the breakdown.

### 6. Write the plan files

Create `./plans/<feature>/` (e.g. `./plans/user-onboarding/`). Use a short kebab-case feature slug for the directory name. Inside it write:

- `<feature>.md` — the index (architectural decisions + phase summaries with links). Name it after the feature (e.g. `user-onboarding.md`), NOT `plan.md` or `README.md`, so the filename stays meaningful when agents see it in tool results, summaries, or git output divorced from its parent directory.
- `phase-1-<slug>.md`, `phase-2-<slug>.md`, ... — one file per phase
- `learnings.md` — append-only log for cross-cutting knowledge a later phase would otherwise have to re-derive (current code-state facts, gotchas spanning multiple phases). The test is forward-looking: record something only if the next agent in this area would re-learn it otherwise — it is not a retrospective of what changed or why the plan moved. Create the file empty at plan time; entries are added by do-work / do-refactor-work as work progresses

Number phase files with zero-padded prefixes only if you expect more than 9 phases (`phase-01-...`). The phase slug should mirror the phase title in kebab-case.

**Slug is the canonical identifier; number is display order only.** When phases reference each other ("blocked by", "extends"), reference by slug (`email-capture`), never by number (`Phase 2`). If phases are reordered or a new one is inserted later, the numeric prefix on filenames may shift but slugs stay stable, so existing cross-references, git history, and PR descriptions keep working.

Use the templates below.

<index-template>
# Plan: <Feature Name>

> Source PRD: <brief identifier or link>

## Architectural decisions

Durable decisions that apply across all phases:

- **Routes**: ...
- **Schema**: ...
- **Key models**: ...
- (add/remove sections as appropriate)

## Implementation learnings

Cross-cutting discoveries are tracked in [`./learnings.md`](./learnings.md). Phase-scoped discoveries live in each phase file's Learnings section. See the do-work / do-refactor-work skills for when and how to write entries.

## Phases

Each phase is a self-contained tracer-bullet slice. Open the linked file for the full phase spec.

1. [Phase 1: <Title>](./phase-1-<slug>.md) — <one-line summary> _(stories: <list>)_
2. [Phase 2: <Title>](./phase-2-<slug>.md) — <one-line summary> _(stories: <list>)_
<!-- Repeat for each phase -->
</index-template>

<phase-template>
# Phase <N>: <Title>

> Part of [<Feature Name> plan](./<feature>.md)

**User stories**: <list from PRD>

## What to build

A concise description of this vertical slice. Describe the end-to-end behavior, not layer-by-layer implementation.

## Acceptance criteria

Write each criterion concretely enough that checking it off requires no guessing — name the route, the field, the table, the user-visible state. Do NOT include generic criteria like "all tests pass" or "existing tests still pass"; those are implicit in the run-tests workflow and add noise.

- [ ] Criterion 1
- [ ] Criterion 2
- [ ] Criterion 3

## Out of scope for this phase

Explicitly list adjacent work that belongs to other phases (reference by slug) or is deferred entirely. This prevents agents from over-delivering when the obvious next step is technically easy but breaks the slice boundary.

- <Thing deferred> (see `<other-slug>`)
- <Thing not in this feature at all>

## Learnings

Phase-scoped discoveries written *during* implementation, not upfront. Leave this section empty when authoring the plan. Cross-cutting discoveries go in [`./learnings.md`](./learnings.md) instead. See do-work / do-refactor-work for capture rules.
</phase-template>

### 7. Confirm

After writing, list the created files so the user can open them. Do not inline phase bodies in the index — the whole point is progressive disclosure: the index stays scannable, phase detail loads only when needed.
