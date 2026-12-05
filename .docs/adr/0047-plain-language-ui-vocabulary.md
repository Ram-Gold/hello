# ADR-0047: Plain-Language UI Vocabulary and Stable Internal Symbols

**Status:** Accepted  
**Date:** 2026-12-02  
**Amends:** [ADR-0035](0035-opt-in-notionist-avatar-playground-and-default-user-icon.md), [ADR-0036](0036-weighted-random-serendipity-and-cadence-removal.md), [ADR-0040](0040-single-surface-quick-capture-and-fab-morph.md), [ADR-0045](0045-m3-rounded-fab-speed-dial-circle-morph-and-scrim-backdrop.md), [ADR-0046](0046-settings-revamp-six-row-ia-backup-restore-and-schedule-controls.md)

## Context

Over successive feature iterations, internal engineering and domain terms leaked directly into user-facing screens (`Relationship Taxonomy`, `Active Labels`, `Capture Flow`, `Capture Components`, `Serendipity Prompts`, `Check-in Digest`, `Local SQLite Truth`, `Export Bundle via WorkManager`, `Doze-safe`, `Notionist`, `Avatar Playground`, `Onboarding`), and three competing phrases (`Encounter`, `Met Again`, `Catching up?`) described the same core action across Home, Timeline, Quick Add, and Contact Profile.

## Decision

Standardize all user-facing UI copy and [GLOSSARY.md](../../GLOSSARY.md) on warm, everyday language while keeping existing Kotlin class, Room table, and route symbol names stable to avoid risky schema and refactor churn:

- **Core actions**: Standardize on **Memory** (`Add Memory` / `Recent Memories`) everywhere — replacing `Encounter`, `Met Again`, and `+ Catching up?` across the **Add Menu**, **Profile Memory Pill**, Home, Timeline, Birthday card, and Backup & Data stats. Keep the 2-option **Add Menu** (`Add Memory` and `Add [Tab Name]`) above the **Add Button** (preserving ADR-0045's circle morph and scrim).
- **Settings hub (six rows)**: `Your Name`, `People & Tags` (`Tab Name`, `About Tags`, `Your Tags`), `Quick Add` (`Active Preset`, `Fields`, `Preset Actions`), `Reminders & Notifications` (`Say Hi Suggestions`, `Check-in Summary`, `Standard delivery`), `Appearance` (`Theme`, `Motion & Haptics`), `Backup & Data` (`Stored on This Device`, `Export All Data (.zip)`, `Save Backup (.json)`, `Restore Backup (.json)`), and `About Hello` (`Replay Intro` and plain privacy principles).
- **Avatars**: Present opt-in illustrations as **Illustrated** / **Avatar Editor** rather than `Notionist` / `Avatar Playground` (retaining license attribution under Open-Source Licenses).

## Considered Options

- **Refactor Kotlin types and Room tables alongside UI copy**: Rejected because renaming `EncounterEntity`, `FollowUpEntity`, `HomeFloatingBottomDock`, and `FlowPreset` introduces migration and regression risk without user-facing benefit; a clean presentation boundary keeps storage and export formats backward-compatible (ADR-0006).
- **Replace the 2-option Add Menu with direct single-tap Quick Add**: Rejected in favor of keeping ADR-0045's explicit 2-choice **Add Menu** with unified `Add Memory` / `Add [Tab Name]` labels so users never guess which mode `+` opens.

## Consequences

- User-facing copy across Android and Hello-Website shares one consistent, warm vocabulary (`Memory`, `Add Memory`, `Tags`, `Quick Add`, `Backup`).
- Internal Kotlin symbols (`Encounter`, `FollowUp`, `ExportDataWorker`, `NotionistAvatarClient`) remain unchanged; `GLOSSARY.md` and `CODING_STANDARDS.md` enforce plain-language UI copy on all future changes.
