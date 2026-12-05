# Hello Domain Model

Local-first personal CRM and relationship keeper for Android, designed around ease of use and seamlessness to help users cultivate meaningful personal and professional relationships through effortless capture and organic serendipity.

## Relationships

**Contact**:
An individual with whom the user maintains a personal or professional relationship.
_Avoid_: Person, Connection, Client, Account

**Nickname**:
An informal, alternative, or familiar name attached to a Contact to aid natural search and recognition.
_Avoid_: Alias, Handle, Username

**Favorite Contact**:
A starred **Contact** surfaced in dedicated quick-access Favorites sections on both the Home Tab (positioned between Upcoming reminders and Recent Memories) and the **Relationship Tab** (a horizontal scrolling strip beneath the tag filter bar), ordered by most recently met, edited, or updated.
_Avoid_: Pinned Contact, VIP, Bookmarked Person, Starred Account

**Tab Name**:
The user's chosen display label (People, Friends, Connections, or Contacts) used for the **Relationship Tab** and primary add actions to match their personal mental model.
_Avoid_: Display Terminology, Relationship Terminology, Directory Name, User Role, Category Type, Custom Entity

**Tag**:
A clean, lightweight freeform label (strictly without `#` prefix) attached to **Contact**s to support flexible categorization and ad-hoc filtering. Tags are automatically pre-colored using deterministic palette mapping and displayed across all surfaces as **Tonal Tag Pill**s. Serves as the single categorization primitive across the entire application.
_Avoid_: Circle, Group, Sphere, Category, Label, Active Label, Folder, Hashtag, Taxonomy

**Tonal Tag Pill**:
A borderless Material 3 Expressive visual component displaying a **Tag**'s name using a soft tinted background fill and matching saturated text with uniform proportional padding. Renders as a full stadium pill when unselected or displayed as a badge, and smoothly morphs into a saturated squircle when selected.
_Avoid_: Hashtag chip, Outlined tag, Bordered badge, Category box

**Memory**:
A recorded interaction, catch-up, or moment shared with one or more **Contact**s, preserving notes, **Place**, and recency.
_Avoid_: Encounter, Interaction, Touchpoint, Meeting, Event, Met Again, Catch-up

**Place**:
A named physical venue or location where a **Memory** takes place.
_Avoid_: Venue, Location, Spot

**Reminder**:
An actionable stay-in-touch prompt tied to one or more **Contact**s, with a scheduled due time and completion state (either one-time or a recurring yearly **Birthday Reminder**).
_Avoid_: FollowUp, Follow-up, Task, To-do, Ping

**Birthday Reminder**:
A recurring annual **Reminder** automatically linked to a **Contact**'s birthday, revealed within 30 days on the Living Timeline and **Contact Profile Screen** and within 14 days on the Home Upcoming feed. Marking it done records a completed reminder on the timeline and advances it to next year; if left unactioned, it auto-expires the day after the birthday without becoming overdue.
_Avoid_: Birthday Milestone, Birthday Alert, Birthday Task

**Say Hi Suggestion**:
A quiet, in-app-only weighted-random reconnect suggestion surfaced on Home (`"Say hi"` badge, capped at 2 cards per day, zero push notifications) drawn each day from active **Contact**s not seen in 14+ days. Tapping `"Skip"` shows the next eligible **Contact** for today, and tapping `"View"` opens the **Contact Profile Screen** without creating fake **Memory** records.
_Avoid_: Serendipity Prompt, Organic Reconnect, Cadence, Manual Frequency, Overdue SLA, Ping Schedule, Subconscious Check-In

**Check-in Summary**:
An opt-in, periodic local notification (Weekly or Biweekly, default Off) that batches 2–3 quiet **Contact**s selected via **Say Hi Suggestion** weighting into a single low-pressure nudge at the user's preferred delivery time.
_Avoid_: Check-in Digest, Cadence Alert, Overdue Digest, Push Nag, Ping Schedule

**Data Export**:
A user-generated, portable `.zip` archive containing readable representations of relationship data in JSON, individual Markdown notes, and CSV formats.
_Avoid_: Export Bundle, Backup dump, Database export, System dump

## Quick Add

**Quick Add**:
The single-surface floating composer presented above the keyboard for adding a **Contact** or recording a **Memory** with minimal friction, combining an auto-focused primary input, expandable Notes line, floating detail popovers hovering above the composer card, a `+` overflow menu, and a right-thumb Save button.
_Avoid_: Capture Flow, Quick Capture, Wizard, Form, Onboarding, Input Funnel

**Quick Add Preset**:
A named, customizable set of pinned **Quick Add Field**s (such as Default, Conference, Casual Party, or Campus) that controls which detail buttons appear in the **Quick Add** bar and in what order.
_Avoid_: Flow Preset, Capture Preset, Template, Profile, Form Schema

**Quick Add Field**:
A modular detail unit (such as Location, Tags, Reminder, Time, Occupation, Phone & Email, Birthday, or Custom Field) surfaced as a button or inside the `+` overflow menu within **Quick Add**.
_Avoid_: Capture Component, Form Item, Input Widget

## Presentation & Navigation

**Bottom Bar**:
The floating bottom navigation bar housing the three primary tabs (Home Tab, **Relationship Tab**, and **Timeline Tab**) alongside the companion **Add Button** on root screens, morphing in place into the split Profile Action Bar (**Profile Reminder Pill** + **Profile Memory Pill**) on the **Contact Profile Screen**.
_Avoid_: Floating Bottom Dock, Navbar, Tab bar

**Add Button**:
The right-anchored `+` button beside the **Bottom Bar** that opens the **Add Menu** (`Add Memory` and `Add [Tab Name]`), morphing from a rounded square into a circle when open and into the **Profile Memory Pill** on a **Contact Profile Screen**.
_Avoid_: FAB, Quick-Add FAB, Floating Action Button

**Add Menu**:
The compact two-option popup (`Add Memory` and `Add [Tab Name]`) that rises above the **Add Button** over a dimmed backdrop.
_Avoid_: Speed Dial, Action Menu, Overflow Menu

**Profile Memory Pill**:
The right-anchored bottom action button (`+ Add Memory`) on the **Contact Profile Screen** that morphs from the **Add Button** alongside the **Profile Reminder Pill** to record a new **Memory** for the viewed **Contact**.
_Avoid_: Profile Encounter Pill, Catching up button, Log Meet button, Profile FAB, Inline Log Met button

**Profile Reminder Pill**:
The left-anchored bottom action button (`Remind`) on the **Contact Profile Screen** that morphs from the **Bottom Bar** beside the **Profile Memory Pill** to schedule a **Reminder** for the viewed **Contact**.
_Avoid_: Inline reminder form, Top-bar bell button, Ping button, Navigation button

**Toast Pill**:
A floating capsule notification rendered as a high-contrast surface to deliver lightweight transient feedback (confirmations, destructive alerts, and undo prompts) with semantic icons, a bottom countdown line, and an optional right-anchored **Undo Action**. Positioned above the **Bottom Bar** on root tabs and above system navigation bars on sub-screens; single-**Contact** save and update confirmations (new **Contact**, single-**Contact** **Memory**, or **Contact** edit) can be tapped to jump directly to that **Contact Profile Screen**.
_Avoid_: Toast, Snackbar, Banner, Flash message, Notification bar

**Undo Action**:
A transient 5-second recovery action surfaced on a **Toast Pill** following a destructive operation (such as archiving or deleting a **Contact** or **Memory**), restoring the item immediately without interrupting navigation.
_Avoid_: Revert Button, Restore Dialog, Rollback Trigger

**Timeline Tab**:
The primary navigation tab within the **Bottom Bar** that presents the app-wide Living Timeline—a continuous descending chronological spine anchored at Today and synchronized two-way with the **Timeline Calendar Header**, uniting upcoming **Reminder**s and **Birthday Reminder**s with past **Memory** entries.
_Avoid_: Activity Feed, History Screen, Global Log, Audit Trail

**Timeline Calendar Header**:
The interactive temporal navigation header at the top of the **Timeline Tab** pairing a tappable short abbreviated date heading, a Today return action when away from today, and a swipeable 7-day week strip with entry indicators synchronized two-way with the Living Timeline.
_Avoid_: Agenda bar, Date navbar, Week picker, Filter bar

**Timeline Node**:
A chronological waypoint along the Living Timeline representing a **Memory** or **Reminder** (including **Birthday Reminder**).
_Avoid_: Event Marker, Dot, Checkpoint

**Ambient Depth Scrim**:
A subtle vertical gradient beneath fixed or sticky headers allowing scrolling list content to tuck smoothly underneath without a harsh visual cutoff.
_Avoid_: Drop shadow, Box shadow, Divider bar

**Ambient Header Wash**:
A soft, full-bleed atmospheric gradient anchored along the top edge of the Home Tab that shifts across day, dusk, and night phases on app launch, dissolving smoothly into the neutral screen canvas.
_Avoid_: Hero banner, Background wallpaper, Pastel theme, Gradient card, Sunrise Wash

**Relationship Tab**:
The primary navigation tab within the **Bottom Bar** that opens the contacts directory, dynamically labeled according to the active **Tab Name** (People, Friends, Connections, or Contacts).
_Avoid_: People Tab, Contacts Tab, Navbar item

**Archived Contacts Screen**:
A dedicated full-screen destination accessed by pulling down past the activation threshold at the top of the Relationship Tab, displaying archived Contacts in a clean list with instantaneous single-tap Restore capabilities.
_Avoid_: Trash Can, Vault, Cold Storage

**Restore Action**:
An action that reactivates an archived Contact, removing them from the Archived Contacts Screen, moving them back into the active relationship directory, and resuming proactive check-in cadences.
_Avoid_: Unarchive, Recover, Undelete

**Contact Card**:
The Material 3 Expressive connected surface representing a Contact across the Relationship Tab and Home Screen, featuring a 56dp Contact Avatar, prominent name, tonal recency badge, contextual notes preview, and relationship tags.
_Avoid_: People Card, Person Card, Contact Row, Contact Tile

**Contact Avatar**:
The circular visual identity badge for a **Contact** across all surfaces, displaying their custom cropped portrait photo or opt-in **Illustrated Avatar** when set, and falling back to a minimalist user icon on a neutral surface otherwise.
_Avoid_: Profile Picture, Thumbnail, Headshot, Initials Monogram

**Illustrated Avatar**:
An opt-in, hand-drawn monochrome character illustration customized for a **Contact** and stored locally on device for offline rendering.
_Avoid_: Notionist Avatar, Doodle Avatar, Cartoon Avatar, Generated Icon, AI Avatar

**Avatar Editor**:
The dedicated full-screen customization screen launched from Edit Contact where the user crafts or edits a **Contact**'s **Illustrated Avatar** across facial, hairstyle, accessory, and background traits while online.
_Avoid_: Avatar Playground, Avatar Studio, Character Creator, Notionist Maker, Avatar Editor Modal

**Upcoming Alert Card**:
The uniform Material 3 Expressive card surface representing time-sensitive relationship prompts (**Reminder**, including **Birthday Reminder**, or **Say Hi Suggestion**) in the Upcoming feed, featuring a 40dp tonal icon badge, strict 1-line text truncation, and bottom-aligned action buttons ("Skip" / "View" for **Say Hi Suggestion**s).
_Avoid_: Reminder Card, Ping Tile, Event Box, Alert Banner

**Birthday Celebration Card**:
An ambient, high-visibility celebration card surfaced on Home Recent Memories and the Living Timeline when today matches a **Contact**'s birthday. It highlights the milestone with celebratory styling without generating synthetic fake records, providing a one-tap shortcut to pre-fill a **Memory** note ("Celebrated [Name]'s Birthday 🎉").
_Avoid_: Birthday Alert Banner, Auto-Encounter, Birthday Notification

**Contact Selection Mode**:
The contextual interaction phase entered via long-press on a **Contact Card** within the **Relationship Tab**, enabling multi-contact batch actions (Share via vCard, Archive with confirmation, Delete with confirmation, Select All). During this mode, selected **Contact Card**s visually decouple from connected groupings into independent fully-rounded surfaces with theme-aware red tinting and an avatar selection checkmark overlay, while a floating vertical action tray docks on the right edge and the **Bottom Bar** recedes off-screen.
_Avoid_: Edit Mode, Multi-select checkbox mode, Batch screen

**Timeline Selection Mode**:
The contextual interaction phase entered via long-press on a **Memory** or **Reminder** card within any Living Timeline surface (the global **Timeline Tab** and the **Contact Profile Screen**), enabling multi-item deletion with confirmation and Select All.
_Avoid_: Timeline edit mode, Event delete mode, History multi-select

**Contact Profile Screen**:
The dedicated Material 3 Expressive view displaying a **Contact**'s properties, **Tag**s, notes, and the Living Timeline (with upcoming **Reminder**s including any **Birthday Reminder** within 30 days above the Today divider, followed by past **Memory** entries and completed **Reminder**s).
_Avoid_: User Profile, Person Detail, Contact Detail Screen, Address Book Entry

**Semantic Tactile Feedback**:
The centralized interaction feedback layer providing deliberate haptic sensation mapped to interaction gravity across taps, toggles, confirmations, and destructive actions.
_Avoid_: Raw vibrations, Buzzers, Game haptics, Hardware buzz

**Contact Departure Motion**:
The choreographed two-phase exit animation system driving spatial tucks upon archiving, dissolution upon deleting, and horizontal glide upon restoring, followed by spring-loaded reflow of neighboring **Contact Card**s and group headers.
_Avoid_: Sudden vanish, Instant card delete, Jump-cut removal

**Hello Mark Motion**:
The signature handwriting animation system for the Hello name-tag mark and wordmark, evoking jotting someone's name down across app launch, welcome presentation, and save confirmation inside **Toast Pill**.
_Avoid_: Splash spinner, Brand loader, Decorative logo bounce, Note-saved badge

**Backup File**:
A complete, self-contained JSON export of all on-device Hello data (**Contact**s, **Memory** entries, **Reminder**s, **Tag**s, and metadata) suitable for full-fidelity **Restore Backup** operations without data loss.
_Avoid_: Backup Snapshot, Export stub, Partial backup, Cloud sync file, Settings dump

**Restore Backup**:
An on-device import action that reads a **Backup File** and applies it locally either in **Merge** mode (upserting records by ID while preserving existing items) or **Replace All** mode (clearing existing data before restoring, behind a destructive confirmation).
_Avoid_: Cloud restore, Sync pull, Overwrite import

**Clear Sample Data**:
A non-destructive cleanup action that removes only the pre-seeded sample Contacts and their associated records while preserving user-created data and preventing automatic sample re-seeding.
_Avoid_: Factory reset, Wipe database, Delete all data
