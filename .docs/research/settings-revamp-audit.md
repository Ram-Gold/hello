# Hello Android — Settings Revamp Audit

**Audit Scope:** Complete primary-source inspection of `ui/settings/`, `data/preferences/`, `ui/navigation/`, `platform/notification/`, `platform/portability/`, `platform/location/`, `ui/home/`, `ui/contacts/`, `ui/timeline/`, `ui/quickaction/`, `ui/haptics/`, `ui/theme/`, `GLOSSARY.md`, and `.docs/adr/` (ADR-0001 through ADR-0045).

---

## 1. Executive Summary

Hello's current Settings suite (`app/src/main/java/com/example/hello/ui/settings/`) is visually cohesive (M3 Expressive connected surfaces via `shapeFor` and `SettingsSubsection`), but it suffers from **broken/stubbed data operations, orphaned screens, stale pre-ADR-0040 mental models, misleading subtitles, and high-value platform capabilities that exist in code yet have no Settings surface**.

### Top Findings & Biggest Revamp Wins

1. **Fake / Broken Data & Backup Operations (Critical Trust Bug):**
   - `Export Backup (.json)` (`SettingsDataScreen.kt:163-171` -> `SettingsViewModel.kt:229-238`) is a **stub** that shares a 3-field metadata string (`{"version": 1, "exportedAt": "...", "contactsCount": N}`) with **zero actual contact/encounter data**.
   - `Export Contacts as Markdown (.zip / text)` (`SettingsDataScreen.kt:153-161` -> `SettingsViewModel.kt:208-227`) does **not** produce a ZIP or YAML frontmatter—it shares a raw plain-text list of names and subtitles via `ACTION_SEND`.
   - `Rebuild Cache from Markdown (<2s)` (`SettingsDataScreen.kt:176-186` -> `SettingsViewModel.kt:240-245`) is a **no-op stub** left over from before ADR-0006 (`SQLite Canonical Truth`), fabricating `"Rebuilt cache for N ... in 18ms"` without touching Room or FTS5.
   - `Export Multi-Format Bundle (.zip)` (`SettingsDataScreen.kt:143-151`, `SettingsViewModel.kt:189-206`) *is* real (`ExportDataWorker.kt` + `ExportBundleGenerator.kt`), **but never observes `WorkInfo`** (`isExporting` in `SettingsUiContract.kt:20` is dead), leaving the user with `"Assembling Export Bundle via WorkManager..."` and no completion/failure confirmation.
   - **Zero Import / Restore** and **zero Clear/Reset Data** flows exist anywhere; worse, `ContactRepository.seedDatabaseIfEmpty()` (`ContactRepository.kt:216-250`) re-seeds sample mock contacts whenever `getContactCount() == 0`.
2. **Orphaned & Misplaced Navigation:**
   - `SettingsTerminologyScreen.kt` + `SettingsTerminologyRoute` (`AppNavigation.kt:36-38`, `MainAppShell.kt:1431-1446`) is **completely unreachable dead navigation**—`SettingsScreen.kt:63` accepts `onNavigateToTerminology` and never calls it. Instead, Display Terminology is buried inside `SettingsTagsScreen.kt:164-200` as a bottom sheet under `"Tag Taxonomy"`.
   - `SettingsScreen.kt:183` advertises `"Notifications at ${uiState.notificationHour}:00, Location"`, but `SettingsPreferencesScreen.kt` has **zero Location controls or permission health rows**.
   - `ArchivedContactsScreen` (`ArchivedContactsRoute`) is only discoverable via a hidden pull-down overscroll gesture on the Relationship Tab (`ContactsScreen.kt:264`)—there is no Settings fallback entry for users who forget the gesture.
3. **Capture Flows Screen Out of Sync with ADR-0040:**
   - `SettingsFlowsScreen.kt` still speaks in retired wizard copy (`"Steps"`, `"Add Step"`, `"Reset Steps"`), displays `NAME`/`NOTE` rows that have no effect on ADR-0040 Quick Capture (`QuickActionViewModel.kt:118`), and filters out `CaptureComponentType.CADENCE` (`SettingsFlowsScreen.kt:391`) even though `QuickActionViewModel.kt:113, 1071` maps `QuickCaptureDetailKey.REMINDER` to `CaptureComponentType.CADENCE`—meaning users can't add `Reminder` from Settings, and pinning it from Quick Capture displays the banned label `"Cadence"` (`CaptureFlow.kt:21`) inside Settings.
4. **High-Value Platform Capabilities Missing Settings Controls:**
   - **Haptics toggle:** `DefaultHelloHaptics` and `rememberHelloHaptics(isEnabled)` (`HelloHaptics.kt:66, 75, 196`) already support toggling tactile feedback, but `MainAppShell.kt:585` and `QuickCaptureActivity.kt:150` hardcode `true`.
   - **Location permission & status:** `LocationService.hasLocationPermission()` (`LocationService.kt:62`) is never surfaced in Settings despite the hub subtitle promising `"Location"`.
   - **Notification & Reminder polish:** Delivery time only offers 4 hardcoded hours (`8/9/10/18`, minute hardcoded to `0`, `SettingsPreferencesScreen.kt:90-95, 135`) instead of a native time picker; `CheckInDigestWorker` channel health (`checkin_digest`) isn't checked; `12h` (`h:mm a`) is hardcoded app-wide while the Settings hub prints 24h (`"${uiState.notificationHour}:00"`, `SettingsScreen.kt:183`); default Snooze duration (`3 days`) is hardcoded across 4 files; and `QuickCaptureActivity` forgets to sync `defaultNotificationHour/Minute` to `ContactRepository` on widget cold start.
   - **Dead preference & state remnants:** `themeStyle` and `dynamicColor` remain in `UserPreferences`, `SettingsUiState`, `SettingsUiEvent`, and `HelloTheme(...)` (`Theme.kt:101-105`), where both parameters are **completely ignored** per ADR-0031.

---

## 2. Current Settings Inventory (As-Is)

All Settings routes are registered in `app/src/main/java/com/example/hello/ui/navigation/AppNavigation.kt:32-66` and wired in `app/src/main/java/com/example/hello/ui/MainAppShell.kt:1390-1544` using a shared `SettingsViewModel` (`MainAppShell.kt:1229-1237`).

| Screen / Route | Source File & Lines | Section | Control / Element | Status / Notes |
|---|---|---|---|---|
| **Settings Hub** (`settings`) | `ui/settings/SettingsScreen.kt:59-261` | Personal | **Your Name** (`ExpressiveNavigationItem` -> `HelloAlertDialog`) | Active. Edits `userName` (blocks blank save at `:220`, though `HomeTopBar` supports blank names). |
| | `SettingsScreen.kt:131-140` | Personal | **Capture Flows** -> `settings/flows` | Active. Subtitle: `"$activePresetName, Quick Add buttons"`. |
| | `SettingsScreen.kt:142-163` | Personal | **Tag Taxonomy** -> `settings/tags` | Active. Shows tag count badge (`uiState.tags.size`). Also hides Display Terminology inside. |
| | `SettingsScreen.kt:168-178` | App | **Appearance** -> `settings/appearance` | Active. Subtitle: `"${uiState.themeMode.title}, $motionSubtitle"`. |
| | `SettingsScreen.kt:180-188` | App | **Preferences** -> `settings/preferences` | **Misleading subtitle** (`:183`): `"Notifications at ${uiState.notificationHour}:00, Location"` — no Location UI exists on destination; 24h format lacks leading zero/AM-PM. |
| | `SettingsScreen.kt:193-202` | Data & About | **Data & Storage** -> `settings/data` | Active. Subtitle: `"SQLite canonical truth, export bundles, and backups"`. |
| | `SettingsScreen.kt:204-212` | Data & About | **About Hello** -> `settings/about` | Active. Subtitle: `"On-device only, private by design"`. |
| **Display Terminology** (`settings/terminology`) | `ui/settings/SettingsTerminologyScreen.kt:36-153` | Directory Names (Recommended) / Specialized Labels / Info Card | Radio list for `PEOPLE`, `CONTACTS`, `FRIENDS`, `CONNECTIONS` + explanatory card | **ORPHANED / UNREACHABLE.** Registered in `MainAppShell.kt:1431-1446` and passed as `onNavigateToTerminology` (`:1404`), but `SettingsScreen.kt:63` never invokes it. Duplicated as `DisplayTerminologyModalSheet` inside `SettingsTagsScreen.kt:378-440`. |
| **Capture Flows** (`settings/flows`) | `ui/settings/SettingsFlowsScreen.kt:53-456` | Top Bar | `+` (`New Flow Preset`) -> `AlertDialog` | Active (`:89-103`, `:314-359`). |
| | `SettingsFlowsScreen.kt:121-137` | Active Flow Preset | Radio list of presets (`Default`, `Conference`, `Casual Party`, `Campus / Uni`, custom) | Active, but preset descriptions (`CaptureFlow.kt:69, 84, 99, 113`) still describe retired sequential wizard flows (`"Name -> Role -> ..."`). |
| | `SettingsFlowsScreen.kt:140-256` | `${editingPreset.name} Steps` | Ordered rows with Up/Down arrows and `ExpressiveSettingsSwitch` | **Stale UX / Bug:** Shows `NAME`/`NOTE` rows (ignored by ADR-0040 composer, `QuickActionViewModel.kt:118`); shows legacy `"Cadence"` label if Reminder was pinned in Quick Capture (`CaptureFlow.kt:21`); `OnSelectPresetToEdit` event (`SettingsUiContract.kt:71`) is unused. |
| | `SettingsFlowsScreen.kt:259-308` | Flow Actions | **Add Step** (dialog `:388-455`), **Reset Steps** (system presets) / **Delete Flow** (custom presets) | **Bug (`:391`):** Filters out `CaptureComponentType.CADENCE`, preventing users from adding `Reminder` button in Settings. Uses legacy `"Step"` copy. |
| **Tag Taxonomy** (`settings/tags`) | `ui/settings/SettingsTagsScreen.kt:70-440` | Top Bar | Info (`showTaxonomyInfoDialog`) + `+` (`AddTagDialog`) | Active (`:125-146`). |
| | `SettingsTagsScreen.kt:163-200` | *(Ungrouped top row)* | **Display Terminology** -> `DisplayTerminologyModalSheet` (`:378-440`) | **Buried:** Non-discoverable home for terminology; `FRIENDS` description (`RelationshipTerminology.kt:35`) still contains banned `#friends` hashtag. |
| | `SettingsTagsScreen.kt:202-299` | Active Labels (N) / Empty State | Tag rows (color dot, name, contact count, Merge button -> `MergeTagDialog`, Edit button -> `EditTagDialog` w/ Delete + Undo Toast Pill) | Active and well-implemented (`TagDialogs.kt:59-322`). |
| **Appearance** (`settings/appearance`) | `ui/settings/SettingsAppearanceScreen.kt:26-104` | Theme Mode | Radio list: `System default`, `Light`, `Dark` | Active (`:73-89`). |
| | `SettingsAppearanceScreen.kt:91-101` | Motion & Accessibility | **Reduce Animations** switch (0ms cuts) | Active (`:93-99`). |
| **Preferences** (`settings/preferences`) | `ui/settings/SettingsPreferencesScreen.kt:47-288` | Reminder Notification Delivery | 4 fixed radio rows: `08:00 AM`, `09:00 AM`, `10:00 AM`, `06:00 PM` | Active (`:90-95, 129-139`). Hardcodes minute=`0` (`:135`); no custom time picker; reschedules date-only FollowUps & Check-in Digest (`SettingsViewModel.kt:302-319`). |
| | `SettingsPreferencesScreen.kt:142-226` | Notification Access | **Reminder Alerts** (On/Off -> explainer/channel settings) + **Exact Reminder Timing** (API 31+, Exact/Standard -> system alarm settings) | Active (`:145-225`), refreshes on `ON_RESUME` (`:70-79`). Only checks `followup_reminders` channel, not `checkin_digest` channel (`FollowUpNotificationHelper.kt:70-84`). |
| | `SettingsPreferencesScreen.kt:228-246` | Check-in Digest | Radio list: `Off`, `Weekly`, `Every 2 weeks` | Active (`:230-245`), schedules `CheckInDigestWorker` via `CheckInDigestScheduler`. No delivery day-of-week selector or separate digest time. |
| | `SettingsPreferencesScreen.kt:248-261` | Calendar | Radio list: `Monday`, `Sunday` | Active (`:250-260`), synced with `TimelineCalendarHeader`. |
| **Data & Storage** (`settings/data`) | `ui/settings/SettingsDataScreen.kt:38-190` | Local Storage | Static info card (`"SQLite & Portable Exports"`) | Informational only (`:107-137`). Shows zero live DB counts or storage stats. |
| | `SettingsDataScreen.kt:141-173` | Export & Backup Operations | 1. **Export Multi-Format Bundle (.zip)** (SAF `CreateDocument` -> `ExportDataWorker`)<br>2. **Export Contacts as Markdown (.zip / text)**<br>3. **Export Backup (.json)** | **Item 1:** Real ZIP (`ExportBundleGenerator.kt`), but never observes `WorkInfo` completion/failure.<br>**Item 2:** **Broken/Misleading** — shares plain-text name/subtitle list via `ACTION_SEND`, no ZIP, no frontmatter (`SettingsViewModel.kt:208-227`).<br>**Item 3:** **Fake stub** — shares 3-key JSON with `contactsCount` only (`SettingsViewModel.kt:229-238`). |
| | `SettingsDataScreen.kt:175-187` | Local Cache Maintenance | **Rebuild Cache from Markdown (<2s)** | **Fake no-op stub** (`SettingsViewModel.kt:240-245`), architectural remnant from pre-ADR-0006. |
| **About Hello** (`settings/about`) | `ui/settings/SettingsAboutScreen.kt:42-187` | Header | Interactive `AnimatedHelloHorizontalLogo` (tap replays Hello Mark Motion) | Active (`:73-96`). |
| | `SettingsAboutScreen.kt:99-139` | Application | 1. **Hello Personal CRM** (`"v1.0.0-alpha..."`, no-op click)<br>2. **Replay Onboarding** -> `onboarding/replay`<br>3. **Open-Source Licenses** -> `settings/licenses` | Version string is hardcoded (`:102`) and diverges from `app/build.gradle.kts:20` (`versionName = "1.0"`). |
| | `SettingsAboutScreen.kt:141-184` | Principles | 4 static non-interactive invariant rows (Zero Backend, Local SQLite, <50ms Cold Start, Strict Permission Discipline) | Uses clickable `SettingsItem(onClick = {})` ripple on non-interactive cards (`:151, 161, 171, 181`). Item 1 (`:146`) omits mention of ADR-0035's opt-in DiceBear avatar fetch. |
| **Open-Source Licenses** (`settings/licenses`) | `ui/settings/SettingsAboutScreen.kt:342-470` | Artwork & Icons / Fonts & Typefaces / Runtime Libraries | 13 clickable license entries opening `HelloAlertDialog` | Active & thorough (`:241-339`), though misses `androidx.profileinstaller` (`app/build.gradle.kts:73`). |

*(UI polish inconsistency noted during audit: `SettingsScreen.kt:77`, `SettingsAppearanceScreen.kt:36`, `SettingsTerminologyScreen.kt:46`, `SettingsFlowsScreen.kt:65`, and `SettingsDataScreen.kt:49` invoke raw `snackbarHostState.showSnackbar(msg)`, whereas `SettingsPreferencesScreen.kt:84` and `SettingsTagsScreen.kt:90` use `showHelloToast(...)`.)*

---

## 3. Preferences Model vs. UI Coverage Matrix

All persisted keys live in `app/src/main/java/com/example/hello/data/preferences/UserPreferencesRepository.kt:99-114, 256-271`.

| `UserPreferences` Field (Default) | DataStore Key | Where Read | Where Edited | Gap / Audit Status |
|---|---|---|---|---|
| `userName` (`"Alex"`) | `user_name` | `HomeViewModel.kt:52`, `SettingsViewModel.kt:43`, `OnboardingViewModel.kt:37-39` | `SettingsScreen.kt:122-129, 218-259`; `OnboardingViewModel.kt:146` | **Minor gap:** `SettingsScreen.kt:220` disables Save when blank (`inputName.trim().isNotEmpty()`), preventing users from clearing their name even though `HomeGreetingFormatter.kt:35-39` explicitly supports blank names (`"Good Evening"`). |
| `hasCompletedOnboarding` (`false`) | `has_completed_onboarding` | `MainAppShell.kt:327, 597, 611, 651` | `OnboardingViewModel.kt:132, 152` | **OK (internal flag).** Replay Onboarding (`SettingsAboutScreen.kt:107-121`) correctly leaves this untouched (`isReplay = true`). |
| `preferredTerminology` (`PEOPLE`) | `preferred_terminology` | `MainAppShell.kt:326`, `SettingsViewModel.kt:44`, `OnboardingViewModel.kt:43` | `SettingsTagsScreen.kt:164-200, 332-440`; `SettingsTerminologyScreen.kt:95, 110` *(unreachable)*; `OnboardingViewModel.kt:88, 150` | **Navigation / Discoverability gap:** Buried inside Tag Taxonomy while dedicated `SettingsTerminologyScreen` is orphaned dead code. |
| `themeMode` (`SYSTEM`) | `theme_mode` | `MainActivity.kt:199-203`, `QuickCaptureActivity.kt:141-145`, `SettingsViewModel.kt:45`, `OnboardingViewModel.kt:41` | `SettingsAppearanceScreen.kt:73-88`; `OnboardingViewModel.kt:72, 148` | **OK (full coverage).** |
| `themeStyle` (`MONOCHROME`) | `theme_style` | `MainActivity.kt:205`, `QuickCaptureActivity.kt:147`, `SettingsViewModel.kt:46`, `Theme.kt:102` *(parameter ignored!)* | `SettingsViewModel.kt:261-271` *(unreachable event `OnSelectThemeStyle`)* | **DEAD / LEGACY (ADR-0031):** Enum has only 1 entry (`MONOCHROME`, `UserPreferencesRepository.kt:31-41`) and `HelloTheme` ignores it (`Theme.kt:105`). Safe to deprecate/remove from `SettingsUiState`/`SettingsUiEvent`. |
| `firstDayOfWeek` (`MONDAY`) | `first_day_of_week` | `TimelineViewModel.kt:63`, `SettingsViewModel.kt:47`, `OnboardingViewModel.kt:42` | `SettingsPreferencesScreen.kt:249-260`; `OnboardingViewModel.kt:80, 149` | **OK (full coverage).** |
| `dynamicColor` (`false`) | `dynamic_color` | `MainActivity.kt:204`, `QuickCaptureActivity.kt:146`, `SettingsViewModel.kt:48`, `Theme.kt:101` *(parameter ignored!)* | `SettingsViewModel.kt:285-289` *(unreachable event `OnToggleDynamicColor`)* | **DEAD / LEGACY (ADR-0031):** `Theme.kt:105` ignores `dynamicColor` (even though `dynamicDarkColorScheme`/`dynamicLightColorScheme` are still imported at `Theme.kt:10-11`). Remove dead wiring or explicitly decide against Material You per ADR-0031. |
| `reduceAnimations` (`false`) | `reduce_animations` | `MainActivity.kt:195`, `MainAppShell.kt:336, 623`, `QuickCaptureActivity.kt:148, 213`, `SettingsViewModel.kt:49` | `SettingsAppearanceScreen.kt:92-100` | **OK (full coverage).** |
| `notificationHour` (`9`) | `notification_hour` | `MainActivity.kt:179`, `SettingsViewModel.kt:40, 50`, `PersonDetailViewModel.kt:115, 118`, `FollowUpActionReceiver.kt:72, 119` | `SettingsPreferencesScreen.kt:90-95, 130-138` | **Partial coverage + Bug:** Only 4 preset hours (`8/9/10/18`) selectable—no custom time picker. Also **not synced** to `ContactRepository` on `QuickCaptureActivity` cold launch (`QuickCaptureActivity.kt:116-135`), so widget-created reminders default to 9:00 AM. |
| `notificationMinute` (`0`) | `notification_minute` | `MainActivity.kt:180`, `SettingsViewModel.kt:40, 51`, `PersonDetailViewModel.kt:115, 119`, `FollowUpActionReceiver.kt:73, 120` | `SettingsPreferencesScreen.kt:135` *(hardcoded `0`!)* | **Hidden / Uneditable:** Persisted in DataStore and plumbed through alarms/digest, but UI hardcodes `0` minute and hub subtitle (`SettingsScreen.kt:183`) hardcodes `:00`. |
| `checkInDigestFrequency` (`OFF`) | `check_in_digest_frequency` | `MainActivity.kt:174, 178`, `CheckInDigestWorker.kt:175`, `SettingsViewModel.kt:52` | `SettingsPreferencesScreen.kt:229-245` | **Partial coverage:** Frequency exposed, but shares `notificationHour` with reminders, has no preferred weekday selector (`CheckInDigestPlanner.computeInitialDelayMillis` fires 24h after toggle then every 7/14d, `CheckInDigestWorker.kt:109-120`), and its channel (`checkin_digest`) isn't checked in Notification Access. |
| `activeFlowPresetId` (`"preset_default"`) | `active_flow_preset_id` | `QuickActionViewModel.kt:60`, `SettingsViewModel.kt:53-54` | `SettingsFlowsScreen.kt:131`; `QuickActionViewModel.kt:796` | **OK (synced between Quick Capture & Settings),** though Settings Flows editor UI is misaligned with ADR-0040. |
| `widgetImeHeightPortraitPx` (`0`) | `widget_ime_height_portrait_px` | `QuickCaptureActivity.kt:165` | `QuickCaptureActivity.kt:177` | **OK (internal learned cache per ADR-0040).** Should not be exposed in Settings. |
| `widgetImeHeightLandscapePx` (`0`) | `widget_ime_height_landscape_px` | `QuickCaptureActivity.kt:163` | `QuickCaptureActivity.kt:177` | **OK (internal learned cache per ADR-0040).** Should not be exposed in Settings. |

---

## 4. Missing, Buried, or Hardcoded Frontend Features (Ranked by Impact)

### P0 — Must-Have (Trust, Correctness & Broken Promises)

1. **Fix or Remove Stubbed Data & Backup Operations + Add Real Export Completion Feedback**
   - *Evidence:* `SettingsViewModel.kt:208-245` (`OnExportMarkdownZip` emits plain text, `OnExportBackupJson` emits a 3-field stub without records, `OnRebuildCache` is a fabricated no-op); `SettingsDataScreen.kt:143-186`; `SettingsUiContract.kt:20` (`isExporting` unused); `ExportDataWorker.kt:84-93` returns `KEY_CONTACT_COUNT`/`KEY_ENCOUNTER_COUNT`/`KEY_ERROR` that nobody observes.
   - *Fix:* Remove `Rebuild Cache from Markdown` completely (violates ADR-0006). Make `Export Multi-Format Bundle (.zip)` observe `WorkInfo` (show progress + `"Exported X contacts & Y encounters"` or error toast). Either back `Export Backup (.json)` and `Export Markdown (.zip)` with real `ExportBundleGenerator.generateJsonFiles()` / `generateMarkdownNotes()` written via SAF `CreateDocument`, or consolidate cleanly onto the canonical Export Bundle + a real single-file JSON backup.
2. **Import / Restore from Export Bundle (JSON / ZIP)**
   - *Evidence:* Zero import or restore code exists anywhere under `platform/portability/` or `data/repository/` (`ExportBundleGenerator.kt` is export-only). ADR-0006 explicitly motivated JSON export for *"full-fidelity restore (JSON)"* (`.docs/adr/0006-sqlite-canonical-truth-and-multi-format-portability.md:10`).
   - *Fix:* Add `Import / Restore Backup` (`ActivityResultContracts.OpenDocument` for `.zip` or `.json` Export Bundle) with merge/replace confirmation in Data & Storage.
3. **Clear Sample Data & Delete All Local Data (and Fix Auto-Reseed Bug)**
   - *Evidence:* `ContactRepository.seedDatabaseIfEmpty()` (`ContactRepository.kt:216-250`) re-inserts all mock contacts from `SeedDataFactory` whenever `contactDao().getContactCount() == 0`. `ContactDao.deleteAllContacts()` (`ContactDao.kt:53`) exists but is completely unused. Users have no way to remove sample contacts or wipe all local data cleanly.
   - *Fix:* Persist a one-time `hasSeededSampleData` flag (so deleting all contacts never resurrects mock data), and add destructive confirmation controls in Data & Storage: **Clear Sample Data** (if sample IDs remain) and **Delete All Data** (wipes Room tables + local avatars in `filesDir/avatars/` + cancels pending alarms/WorkManager jobs).
4. **Surface Display Terminology Directly & Delete Orphaned `SettingsTerminologyScreen`**
   - *Evidence:* `SettingsTerminologyScreen.kt:36-153` and `SettingsTerminologyRoute` (`AppNavigation.kt:36-38`, `MainAppShell.kt:1431-1446`) are dead/unreachable, while Terminology is hidden inside `SettingsTagsScreen.kt:164-200`. Also `RelationshipTerminology.kt:35` still has a legacy `#friends` hashtag in its subtitle.
   - *Fix:* Promote **Relationship Terminology** to a discoverable row, remove the duplicate dead route/screen, and scrub `#friends` from `RelationshipTerminology.kt:35`.
5. **Reconcile `SettingsFlowsScreen` with ADR-0040 (Quick Add Buttons)**
   - *Evidence:* `SettingsFlowsScreen.kt:142-308, 391` calls Quick Add buttons `"Steps"`, lists `NAME`/`NOTE` (ignored in `QuickActionViewModel.kt:118`), hides `CaptureComponentType.CADENCE` so `Reminder` cannot be added from Settings, and leaks the retired `"Cadence"` / `"How often to keep in touch?"` string (`CaptureFlow.kt:21`) whenever `Reminder` is pinned via `+ -> Customize Quick Add` (`QuickActionViewModel.kt:1071`). Preset descriptions (`CaptureFlow.kt:69-113`) still show arrow-separated wizard steps.
   - *Fix:* Align `SettingsFlowsScreen` with `QuickCaptureDetailKey` (`Location`, `Tags`, `Reminder`, `Occupation`, `Phone & Email`, `Birthday`, `Custom`), rename `"Steps"` -> `"Pinned Buttons"`, replace `CaptureComponentType.CADENCE` display copy with `"Reminder"` (`"Set a follow-up reminder"`), and update built-in preset descriptions.
6. **Add Location Access Row (Or Fix Misleading Hub Subtitle) + Fix Widget Notification Time Sync**
   - *Evidence:* `SettingsScreen.kt:183` promises `"Notifications at ..., Location"`, yet `SettingsPreferencesScreen.kt` has zero Location status/settings despite `LocationService.hasLocationPermission()` (`LocationService.kt:62-73`) and `LocationExplainerDialog.kt`. Separately, `QuickCaptureActivity.kt:116-135` never syncs `notificationHour`/`notificationMinute` to `ContactRepository` (unlike `SettingsViewModel.kt:40` and `PersonDetailViewModel.kt:115`).
   - *Fix:* Add a **Location Access** status row (`Granted` / `Off` -> in-app `LocationExplainerDialog` or Android App Settings, preserving strict foreground-only discipline) under Capture Flow, and sync `defaultNotificationTime` in `HelloApplication` or `QuickCaptureActivity`.

### P1 — High-Value Polish (Daily Ergonomics & Parity)

1. **Tactile Feedback (Haptics) Toggle**
   - *Evidence:* `HelloHaptics.kt:66, 75, 196` (`rememberHelloHaptics(isEnabled: Boolean = true)`) was architected with a toggle flag from day one, yet `MainAppShell.kt:585` and `QuickCaptureActivity.kt:150` hardcode `true` with no `UserPreferences` field.
   - *Fix:* Add `hapticsEnabled: Boolean = true` to `UserPreferences` and expose a **Tactile Feedback** switch in Appearance & Feel.
2. **Custom Reminder Delivery Time Picker & Consistent 12h/24h Time Formatting**
   - *Evidence:* `SettingsPreferencesScreen.kt:90-95, 135` locks users to 4 fixed hours (`8/9/10/18`) and hardcodes minute=`0` despite `notificationMinute` being stored in DataStore (`UserPreferencesRepository.kt:109`). Meanwhile, `DateTimeFormatter.ofPattern("h:mm a")` is hardcoded in `TimelineViewModel.kt:802`, `LivingTimeline.kt:75`, `ReminderEditorSheet.kt:78`, and `QuickCaptureComposerCard.kt:119`, ignoring Android's `DateFormat.is24HourFormat(context)`, while `SettingsScreen.kt:183` prints raw `"${uiState.notificationHour}:00"`.
   - *Fix:* Replace the 4-row radio list with a single **Default Reminder Time** row opening Material 3 `TimePicker` (respecting `DateFormat.is24HourFormat(context)`), and honor system 12h/24h consistently across Settings, Timeline, and Reminder Editor.
3. **Archived Contacts Entry Point in Settings**
   - *Evidence:* `ArchivedContactsScreen.kt` (`ArchivedContactsRoute`, `MainAppShell.kt:1547-1563`) is currently only reachable via a hidden pull-down overscroll gesture on the Relationship Tab (`ContactsScreen.kt:264`) or when the active list is empty (`ContactsScreen.kt:289`).
   - *Fix:* Add an **Archived ${terminology.pluralTitle}** navigation row (with live archived count badge) in Settings that navigates directly to `ArchivedContactsRoute`.
4. **Live On-Device Database Summary in Data & Storage**
   - *Evidence:* `SettingsDataScreen.kt:107-137` renders a static paragraph while `ContactRepository` already holds live counts of active contacts, archived contacts, encounters, reminders, places, tags, and `filesDir/avatars/` disk usage.
   - *Fix:* Display a compact, scannable local-storage summary (`N contacts · M encounters · K reminders · X MB avatars`) above Export/Import actions.
5. **Check-in Digest Channel Health & Preferred Day-of-Week**
   - *Evidence:* `CheckInDigestWorker.kt:246` posts on channel `checkin_digest`, but `SettingsPreferencesScreen.kt:58, 184` only inspects and opens `followup_reminders` (`FollowUpNotificationHelper.kt:30, 83-84`). Also `CheckInDigestPlanner.computeInitialDelayMillis` (`CheckInDigestWorker.kt:109-120`) starts the periodic cadence on whichever day the user toggled the setting, with no preferred weekday.
   - *Fix:* Check both notification channels (or link directly to App Notification Settings when Digest is enabled) and allow picking a preferred **Digest Day** (Sunday–Saturday) when `WEEKLY` or `BIWEEKLY` is active.
6. **Persist Relationship Tab Default Sort Order**
   - *Evidence:* `ContactsViewModel.kt:30, 189-205` initializes `sortMode = ContactSortMode.ALPHABETICAL` in memory only—switching to `RECENTLY_ENCOUNTERED` resets to `ALPHABETICAL` on every app restart.
   - *Fix:* Persist `defaultContactSortMode` in `UserPreferences` (updated automatically when toggled on the Relationship Tab, and exposed under Directory & Tags).
7. **Default Snooze Duration Preference**
   - *Evidence:* `3 days` is hardcoded across 4 separate call sites: `HomeViewModel.kt:93`, `TimelineViewModel.kt:273, 282, 290, 305`, `PersonDetailViewModel.kt:303`, `FollowUpActionReceiver.kt:118`, and notification button text `"Snooze (3d)"` (`FollowUpNotificationHelper.kt:211`).
   - *Fix:* Add a compact **Default Snooze** selector (`1 day`, `3 days [default]`, `1 week`) in Reminders & Schedule and pass it through all 4 call sites + notification label.
8. **About Hello Accuracy & Cleanup**
   - *Evidence:* `SettingsAboutScreen.kt:102` hardcodes `"v1.0.0-alpha"` while `app/build.gradle.kts:20` sets `versionName = "1.0"`; `SettingsAboutScreen.kt:146` claims `"No remote servers"` without noting ADR-0035's opt-in DiceBear Avatar Playground fetch (`NotionistAvatarConfig.kt:46`); static Principle cards use clickable `SettingsItem(onClick = {})` (`:151-181`) causing empty tap ripples; `SettingsAboutScreen.kt:282-339` omits `androidx.profileinstaller` from Open-Source Licenses.
   - *Fix:* Read `PackageManager` `versionName` dynamically, accurately state the opt-in zero-PII DiceBear avatar exception (ADR-0035), render Principles as non-clickable cards, and add `ProfileInstaller` to Licenses.

### P2 — Nice-to-Have (Power-User & Visual Refinement)

1. **Ambient Header Wash Toggle (Home Tab)**
   - *Evidence:* `HomeScreen.kt:106-159` and `Color.kt:37-127` unconditionally paint the 3-phase Day/Dusk/Night **Ambient Header Wash** (ADR-0042).
   - *Fix:* Optional **Ambient Header Wash** switch in Appearance & Feel (`On` by default) to disable the Home gradient for pure monochrome.
2. **Serendipity Prompts Toggle (`"Say hi"` Cards on Home)**
   - *Evidence:* `UpcomingAlertEngine.kt:127-189` and `SerendipityPicker` (`Models.kt:76-80`) always inject up to 2 `"Say hi"` cards (`MIN_GAP_DAYS = 14`, `MAX_SURFACED_PROMPTS = 2`) into Home's Reminders carousel.
   - *Fix:* Optional **Home Serendipity Prompts** toggle (On by default) under Reminders & Schedule for users who want Home Reminders limited strictly to explicit `FollowUp`s and `Birthday Reminder`s.
3. **Allow Blank Greeting Name in "Your Name" Dialog**
   - *Evidence:* `SettingsScreen.kt:220` disables Save when empty (`isSaveEnabled = inputName.trim().isNotEmpty()`), even though `HomeGreetingFormatter.kt:35-39` already gracefully renders `"Good Morning"` without a trailing comma when blank.
   - *Fix:* Allow saving an empty name (resetting to generic time-of-day greeting) or provide a `"Clear"` option.
4. **Global Birthday Reminders Default Toggle**
   - *Evidence:* `birthdayReminderEnabled` is per-contact (`Contact.kt:18`, `PersonEditScreen.kt:430`), while reveal horizons are constants (`FollowUp.BIRTHDAY_HOME_HORIZON_DAYS = 14L`, `FollowUp.BIRTHDAY_TIMELINE_HORIZON_DAYS = 30L`, `FollowUp.kt:46-47`).
   - *Fix:* Keep per-contact overrides primary; optionally clarify that Birthday Reminders fire at Default Reminder Time (ADR-0043).
5. **Cleanup Dead Code (`themeStyle`, `dynamicColor`, `OnSelectPresetToEdit`, inconsistent `showSnackbar` vs `showHelloToast`)**
   - *Evidence:* `UserPreferences.themeStyle` / `dynamicColor` (`UserPreferencesRepository.kt:104, 106`), `SettingsUiState.isExporting` (`SettingsUiContract.kt:20`), `SettingsUiEvent.OnSelectThemeStyle` / `OnToggleDynamicColor` / `OnSelectPresetToEdit` (`SettingsUiContract.kt:62, 64, 71`), unused `Theme.kt:10-11, 18` imports, and mixed `showSnackbar` vs `showHelloToast` across Settings screens.

### Explicitly Out-of-Scope / Anti-Features (Protected by Hello's Philosophy & ADRs)

| Anti-Feature | Why Explicitly Excluded | Source / ADR |
|---|---|---|
| **Cloud Sync, Accounts, Login, or Remote Analytics** | Violates Non-Negotiable Invariant 1 (*Local-First, Zero Backend*). | `AGENTS.md`, `SettingsAboutScreen.kt:145` |
| **Phone Contacts Sync (`READ_CONTACTS` / `WRITE_CONTACTS`)** | Violates Non-Negotiable Invariant 3 (*Strict Permission Discipline*). | `AGENTS.md`, `OnboardingScreen.kt:510` |
| **Background Location / Automatic Geofencing (`ACCESS_BACKGROUND_LOCATION`)** | Violates Non-Negotiable Invariant 3; location is strictly foreground-only on explicit capture. | `AGENTS.md`, `LocationService.kt:48` |
| **Per-Contact Cadences / Overdue SLA Thresholds** | Explicitly retired by ADR-0036 in favor of guilt-free weighted-random `Serendipity Prompt`s. Do **not** add cadence sliders or Serendipity gap-day knobs that recreate cadence anxiety. | `.docs/adr/0036-*.md`, `GLOSSARY.md:47-49` |
| **Multiple Theme Styles / Material You Dynamic Color Switcher** | Explicitly retired by ADR-0031 to preserve the singular Minimalist Monochrome (Mallow & Vellum) identity. | `.docs/adr/0031-*.md`, `Theme.kt:105` |
| **120Hz / High Refresh Rate Toggle** | `HighRefreshRateEffect` (`HighRefreshRateHelper.kt:31-51`) automatically boosts only during active transitions and restores VRR immediately; a user toggle adds hardware jargon with no value. | `HighRefreshRateHelper.kt:25-28` |
| **Markdown Directory / Live SAF Sync Vault Setting** | Retired by ADR-0006; SQLite is canonical truth and Markdown is exported on demand via `Export Bundle`. | `.docs/adr/0006-*.md` |

---

## 5. Proposed Revamped Settings Information Architecture

Preserves the M3 Expressive hub + dedicated sub-screen pattern (ADR-0007), eliminates orphaned/duplicated routes, groups controls by user mental model, and adheres strictly to `GLOSSARY.md` vocabulary.

### Hub (`SettingsRoute` — `settings`)

1. **You & Directory**
   - **Your Name** *(inline edit dialog; allows blank for generic greeting)* — Subtitle: `"Alex"` (or `"Not set — generic greeting"`)
   - **Directory & Tags** -> `settings/directory` *(Relationship Terminology, Tag Taxonomy, Archived Contacts, default sort)* — Subtitle: `"People · 6 tags · 2 archived"`
   - **Capture Flow** -> `settings/flows` *(ADR-0040 Quick Add Flow Presets + foreground Location status)* — Subtitle: `"Default preset · Location granted"`
2. **Reminders & Schedule**
   - **Notifications & Schedule** -> `settings/notifications` *(replaces the vague "Preferences" bucket)* — Subtitle: `"9:00 AM · Snooze 3d · Digest Off"`
3. **Look & Feel**
   - **Appearance & Feel** -> `settings/appearance` *(Theme Mode, Ambient Header Wash, Reduce Animations, Tactile Feedback)* — Subtitle: `"System · Standard motion · Haptics on"`
4. **Data & About**
   - **Data & Portability** -> `settings/data` *(Live DB stats, Export Bundle `.zip`, Backup `.json`, Import/Restore, Clear Sample Data / Delete All Data)* — Subtitle: `"14 contacts · 32 encounters · On-device"`
   - **About Hello** -> `settings/about` *(Dynamic version, Replay Onboarding, Open-Source Licenses, Privacy & Local-First Principles)* — Subtitle: `"v1.0 · Private by design"`

*(6 hub sub-destinations + 1 inline dialog — same compact hub height as today's 7 rows, zero orphaned routes, and every subtitle accurately reflects its destination.)*

---

### Detailed Sub-Screen Breakdown

1. **Directory & Tags (`settings/directory`)**: Relationship Terminology sheet (`People`, `Contacts`, `Friends`, `Connections`), persisted Default Sort Order (`A-Z` / `Recently Encountered`), **Archived ${terminology.pluralTitle}** shortcut with badge, and existing Tag list (add, edit, merge, delete + Undo Toast Pill).
2. **Capture Flow (`settings/flows`)**: Active Flow Preset radio list, Pinned Quick Add Buttons mapped 1:1 to `QuickCaptureDetailKey` (including `Reminder` without `"Cadence"` leak and without no-op `NAME`/`NOTE` rows), Add/Reset/Delete preset actions, and **Foreground Location Access** status row (`Granted` / `Off` -> `LocationExplainerDialog` or App Settings).
3. **Notifications & Schedule (`settings/notifications`)**: Notification Health (**Reminder Alerts** checking both `followup_reminders` & `checkin_digest` channels + API 31+ **Exact Reminder Timing**), Reminder Defaults (**Default Reminder Time** via M3 `TimePicker` + **Default Snooze** `1d`/`3d`/`1w`), Organic Reconnects (**Check-in Digest** frequency + **Digest Day** + **Home Serendipity Prompts** switch), and Calendar & Time (**Week Starts On** Monday/Sunday + system 12h/24h honoring).
4. **Appearance & Feel (`settings/appearance`)**: Theme Mode (`System` / `Light` / `Dark`), **Ambient Header Wash** switch, **Reduce Animations** switch, and **Tactile Feedback** (Haptics) switch.
5. **Data & Portability (`settings/data`)**: Live On-Device Storage Summary, **Export Bundle (.zip)** with live `WorkInfo` progress & completion Toast Pill, real **Export Full Backup (.json)**, **Import / Restore Backup** (SAF `.zip`/`.json` with Merge vs. Replace), and Manage Local Data (**Clear Sample Data** + **Delete All Data** with `hasSeededSampleData` guard). Removes broken plain-text Markdown share & fake `Rebuild Cache` stub.
6. **About Hello (`settings/about` + `settings/licenses`)**: Interactive **Hello Mark Motion** logo, dynamic `versionName`, **Replay Onboarding**, **Open-Source Licenses** (with `ProfileInstaller`), and non-clickable Principles cards accurately noting ADR-0035's opt-in DiceBear avatar fetch.

---

### Suggested Implementation Sequence (Phased)
1. **Phase 1 (Trust & Bug Fixes — P0):** Remove fake `Rebuild Cache` & stub exports, wire `WorkInfo` observation for Export Bundle, fix `seedDatabaseIfEmpty` re-seed bug + add `Delete All Data`, remove dead `SettingsTerminologyScreen` / `themeStyle` / `dynamicColor`, fix `QuickCaptureActivity` notification time sync, and align `SettingsFlowsScreen` with ADR-0040 (`QuickCaptureDetailKey` & remove `"Cadence"` leak).
2. **Phase 2 (Settings IA & Core Controls — P0/P1):** Ship revamped hub IA, Directory & Tags consolidation (with Archived Contacts shortcut & persisted sort mode), Location permission row, `TimePicker` for Reminder Delivery Time (including minutes + 12h/24h locale formatting), `Tactile Feedback` toggle, `Default Snooze`, Check-in Digest weekday + channel check, and real Import/Restore pipeline.
3. **Phase 3 (Refinement — P2):** Ambient Header Wash toggle, Home Serendipity Prompts toggle, blank greeting name support, unify `showHelloToast` across all Settings screens, and About Hello dynamic version & non-clickable principle cards.
