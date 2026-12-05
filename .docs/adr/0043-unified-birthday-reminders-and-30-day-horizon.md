# 0043. Unified Birthday Reminders and 30-Day Reveal Horizon

Date: 2026-11-29
Status: Accepted
Supersedes: ADR-0019 (365-day timeline birthday horizon), ADR-0024 (non-actionable 365-day timeline birthday projection), ADR-0037 (exclusion of recurring reminders)

## Context

Birthdays and Reminders (`FollowUp`) were previously modeled as two completely separate pipelines: `FollowUp` rows lived in Room with actionable Done/Snooze/Edit/Delete flows and local OS notifications, while birthdays were computed ad hoc across three inconsistent horizons (14 days on Home, 30 days on Contact Profile, and 365 days on the Global Timeline), could not be marked Done or snoozed, and never fired local OS notifications. The 365-day projection on the Global Timeline also caused `RAM-137`: the day after a Contact's birthday passed, the timeline immediately displayed `"In 364 days"`.

## Decision

Unify birthdays into the `FollowUp` model as system-managed recurring annual **Birthday Reminders** backed by `Contact.birthday` as the date source of truth:

1. **Materialized `FollowUp` Row Synced 1-to-1 with `Contact.birthday`:**
   - Persist each Contact's active Birthday Reminder as a `FollowUp` row in Room (tagged with a birthday kind / annual recurrence) automatically synchronized when `Contact.birthday` is added, changed, or cleared.
   - Alarms (`FollowUpAlarmScheduler`), Home Upcoming (`UpcomingAlertEngine`), Contact Profile (`LivingTimeline`), and Global Timeline (`TimelineViewModel`) all consume one unified `FollowUp` stream.
   - Local OS notifications fire automatically on the birthday morning at the user's preferred `UserPreferences.notificationHour` (unless customized via `hasExplicitTime`), inheriting ADR-0037's archive/restore cancellation, lock-screen redaction, and reboot rescheduling.

2. **Reveal Horizons and Calendar Navigation (`RAM-137`):**
   - **Global Timeline & Contact Profile default feed:** Reveal a Birthday Reminder only when its due date is within **30 days** (`0..30` days from today).
   - **Home Upcoming feed:** Keep the tighter **14-day** horizon (`0..14` days) for near-term focus.
   - **Manual Calendar Navigation:** When the user manually jumps the `TimelineCalendarHeader` to a future month beyond 30 days, birthdays falling in that navigated month still appear on their calendar dates/dots without polluting the default upcoming feed.

3. **Actionable Lifecycle & Auto-Expiry:**
   - **Auto-expire after birthday passes:** Unlike manual one-time Reminders that stay `"Overdue"`, an unactioned Birthday Reminder auto-rolls to next year the day after the birthday and disappears from Upcoming/Timeline until 30 days before next year.
   - **Mark Done ("Greeted"):** Marking a Birthday Reminder Done records a completed reminder entry in both the Global Timeline and Contact Profile Past Timeline (with 7-second Undo) without inflating `Contact.meetCount` or resetting `lastMetAt`, and advances the active Birthday Reminder to next year (hidden until 30 days before).
   - **Edit & Snooze:** Fully editable (note, custom time, date) and snoozeable in the Reminder Editor sheet. Shifting the date or snoozing moves only *this year's* reminder occurrence without mutating `Contact.birthday`; next year resets to `Contact.birthday`.
   - **Delete & Re-enable:** Deleting a Birthday Reminder disables birthday reminders for that Contact without erasing `Contact.birthday`. Editing `Contact.birthday` to a new date or toggling birthday reminders back on in Edit Contact re-enables it.
   - **Day-of Celebration Card:** Retain the ambient day-of `Birthday Celebration Card` (`daysUntil == 0`) with its one-tap `"Log Encounter"` shortcut for users who actually meet up to celebrate.

## Consequences

- **Positive:** Eliminates `RAM-137`, removes duplicated birthday projection logic across Home/Profile/Timeline, gives birthdays first-class OS notifications and Done/Snooze/Edit/Delete actions, and establishes a single `FollowUp` pipeline.
- **Migration & Portability:** Requires a non-destructive Room migration adding recurrence/kind metadata to `follow_ups` (and per-contact opt-out state for deleted birthday reminders) plus backfill for existing contacts with birthdays. `Contact.birthday` remains untouched in SQLite and `Export Bundle` outputs, with additive fields on exported `FollowUp` entries preserving 100% backward compatibility.
