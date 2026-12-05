---
trigger: always_on
description: Consult the graphify knowledge graph at graphify-out/ for codebase and architecture questions.
---

## graphify

This project has a graphify knowledge graph at `graphify-out/`.

Rules:
- Use `graphify explain "<concept>"`, `graphify path "<A>" "<B>"`, or `graphify section "<heading>"` for focused symbol neighborhoods, cross-module relationships, and Markdown section lookups (or navigate `graphify-out/wiki/index.md` if present).
- For broad cross-cutting symbol or string sweeps across the repo, use `rg --files-with-matches` directly instead of `graphify query` (broad BFS queries truncate past the token budget).
- Read `graphify-out/GRAPH_REPORT.md` only for broad architecture review.
- After modifying code files in a session, run `graphify update .` to keep the graph current (AST-only, zero API cost).
