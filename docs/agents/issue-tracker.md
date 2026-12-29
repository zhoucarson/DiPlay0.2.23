# Local Markdown issue tracker

Use one directory per feature under `.scratch/<feature-slug>/`.

- Publish the spec as `spec.md` and each ticket as `issues/NN-<slug>.md`.
  Start numbering at `01`. Create directories as needed.
- Fetch a ticket by path or by number within its feature.
- Record `Status:` near the top using `triage-labels.md`.
- Append discussion under `## Comments`.

## Wayfinder

- Keep Notes, Decisions so far and Fog in `map.md` in the feature directory.
- Use one numbered issue per question. Record `Type:` as `research`,
  `prototype`, `grilling` or `task`. Wayfinder uses `Status: claimed`
  and `Status: resolved` for its own ticket lifecycle.
- List dependencies near the top as `Blocked by: NN, NN`.
  All listed tickets must be resolved before work begins.
- Pick the first open, unblocked, unclaimed ticket by number.
  Save `Status: claimed` before starting.
- Append the answer under `## Answer`, set `Status: resolved` and add
  a summary and link under `## Decisions so far` in `map.md`.
