# ADR-0046: Settings Revamp — Six-Row Hub IA, Real Backup/Restore, Schedule Controls, and Tactile Feedback

**Status:** Accepted  
**Date:** 2026-12-02  
**Supersedes in part:** [ADR-0007](0007-modular-multi-screen-settings-and-motion-reduction.md)  

## Context

[ADR-0007](0007-modular-multi-screen-settings-and-motion-reduction.md) originally specified six Settings sub-screens (`Terminology`, `Tags`, `Data`, `Appearance`, `Preferences`, `About`) including Dynamic Color, proactive reconnection cadence defaults, and default location capture. Subsequent ADRs superseded several of those features (`ADR-0031` removed Dynamic Color / multi-theme switching, `ADR-0036` retired reconnection cadences, and `ADR-0040` replaced wizard Capture Flows with Quick Add Flow Presets), leaving `SettingsTerminologyScreen` as orphaned dead code, `Preferences` promising an unimplemented Location control, `SettingsFlowsScreen` leaking the retired `"Cadence"` label and no-op rows, and `Data` shipping stubbed/no-op actions alongside missing import/wipe controls.

## Decision

1. **Six-Row Top-Level Settings Hub (`Directory & Tags`, `Capture Flow`, `Notifications & Schedule`, `Appearance & Feel`, `Data & Portability`, `About Hello`, plus inline `Your Name`)**:
   - Retire the orphaned `SettingsTerminologyScreen` route (`settings/terminology`) and consolidate Relationship Terminology with Tag management under **Directory & Tags** (`settings/directory`).
   - Rename `Preferences` to **Notifications & Schedule** (`settings/notifications`) and `Appearance` to **Appearance & Feel** (`settings/appearance`), keeping **Capture Flow** (`settings/flows`), **Data & Portability** (`settings/data`), and **About Hello** (`settings/about`) as clear, single-purpose destinations.
2. **Full Local-First Data & Portability Suite (Preserving ADR-0006)**:
   - Remove the 3-field JSON export stub, raw plain-text Markdown share, and fabricated `Rebuild Cache from Markdown` no-op.
   - Keep `Export Bundle` (`WorkManager` `.zip` containing JSON, Obsidian Markdown + YAML frontmatter, and CSV) and observe `WorkInfo` for real completion/progress/error feedback.
   - Ship a real full-fidelity **Backup Snapshot** (`.json` containing all Contacts, Encounters, FollowUps, Tags, and metadata) and **Restore Backup** via SAF (`ACTION_OPEN_DOCUMENT`) offering **Merge** (upsert by ID, preserve existing) or **Replace All** (wipe and restore behind a destructive confirmation).
   - Add **Clear Sample Data** (deletes only seeded/sample contacts and marks sample seeding complete so they never resurrect) and **Delete All Data** (wipes all contacts/encounters/reminders, prevents auto-reseed, and preserves app preferences such as `Your Name`, theme, and schedule), alongside live on-device database counts.
3. **Full Notifications & Schedule Controls**:
   - Replace the 4 fixed hour chips with a Material 3 `TimePicker` honoring the device's 12h/24h setting (persisting both `notificationHour` and `notificationMinute`, and syncing widget cold starts).
   - Expose **Default Snooze** (`1d` / `3d` / `1w`), **Check-in Digest** weekday selection, dual notification channel health checks (reminders + `checkin_digest`), and a **Serendipity Prompts** toggle.
4. **Appearance & Feel + Capture Flow Alignment**:
   - Add a **Tactile Feedback** (`HelloHaptics.isEnabled`) toggle to **Appearance & Feel**, alongside existing theme mode and Reduced Motion controls, while cleaning up dead `ThemeStyle` / `DynamicColor` leftovers.
   - Align **Capture Flow** with `ADR-0040`: rename `"Steps"` to `"Capture Components"`, remove no-op `Name`/`Note` rows, fix the `"Cadence"` label leak to `"Reminder"`, and allow pinning/unpinning `Reminder` in Settings.
   - Surface accurate dynamic version info and `ADR-0035` DiceBear disclosure on **About Hello**.

## Considered Options

- **Keep 7-row hub with separate Terminology screen**: Rejected because Relationship Terminology is a single segmented selector that pairs naturally with Tag organization under **Directory & Tags**.
- **Defer Restore Backup or Wipe controls**: Rejected because local-first SQLite canonical truth (`ADR-0006`) requires real backup, restore, and sample/full data cleanup to be trustworthy.
- **Full factory reset on Delete All Data**: Rejected in favor of preserving `Your Name`, theme, and schedule preferences while clearing all CRM records cleanly.

## Consequences

- Every item in the Settings hub maps to a real, working, non-stubbed capability aligned with `ADR-0006`, `ADR-0031`, `ADR-0035`, `ADR-0036`, and `ADR-0040`.
- `Export Bundle` and `Backup Snapshot` / `Restore Backup` remain 100% local-first via Android Storage Access Framework (SAF) with zero network/cloud dependencies.
