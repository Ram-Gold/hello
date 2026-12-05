# Hello

A fast, local-first personal CRM for Android. Remember the people you meet, capture quick memories, and stay in touch without accounts, cloud sync, or tracking.

[![Release](https://img.shields.io/github/v/release/Ram-Gold/hello?include_prereleases&label=release)](https://github.com/Ram-Gold/hello/releases)
[![Android CI](https://github.com/Ram-Gold/hello/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Ram-Gold/hello/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/github/license/Ram-Gold/hello)](LICENSE)
[![Android 7.0+ (API 24+)](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84)](#download--install)

> [!NOTE]
> **Alpha Software:** Hello is currently in early public alpha (`v0.1.0-alpha.1`). Before upgrading between alpha builds, we recommend saving a local backup in **Settings -> Backup & Restore** or exporting a **Data Export** `.zip` archive.

---

## Download & Install

Grab the latest signed APK directly from [GitHub Releases](https://github.com/Ram-Gold/hello/releases).

1. On your Android device (**Android 7.0 / API 24 or newer**), open the [Releases page](https://github.com/Ram-Gold/hello/releases) and download `hello-<version>-release.apk` under **Assets**.
2. Tap the downloaded APK file in your browser or Files app.
3. If prompted, allow installing unknown apps for your browser or file manager, then tap **Install**.
4. *(Optional)* Verify the download integrity against the accompanying `.sha256` file:
   ```bash
   sha256sum -c hello-v0.1.0-alpha.1-release.apk.sha256
   ```

Every official release APK is signed with Hello's release signing key (`io.github.ramgold.hello`), so future updates install smoothly in place without losing local data.

---

## Key Features

- **Instant Quick Add & Home Screen Widget:** Designed for sub-50ms capture startup. Open the 1x1 home screen widget or tap the in-app **Add Button** (`+`) to open **Quick Add** above your keyboard with customizable presets and inline detail popovers.
- **Dedicated People Directory:** Keep a focused space for the people in your life, separate from your phone's address book, with Favorites, Nicknames, custom fields, Archive, and borderless **Tonal Tag Pills**.
- **Living Timeline & Memories:** Record single- or multi-contact **Memories** with notes and **Places** on a chronological **Timeline Tab** synchronized two-way with an interactive weekly calendar header.
- **Reminders & Birthday Tracking:** Schedule one-time **Reminders** with Done and Snooze notification actions, plus automatic recurring **Birthday Reminders** surfaced within 30 days on the timeline and 14 days on the Home feed.
- **Low-Pressure Reconnection:** Quiet daily in-app **Say Hi Suggestions** for contacts you haven't caught up with recently, paired with an optional weekly or biweekly **Check-in Summary** notification (off by default).
- **Portable Backups & Exports:** Full local Backup & Restore plus on-demand **Data Export** `.zip` archives containing lossless JSON, Obsidian-compatible Markdown notes with YAML frontmatter, and CSV files saved via Android's Storage Access Framework.
- **Material 3 Expressive Design:** Full light and dark mode support, customizable **Tab Name** (`People`, `Friends`, `Connections`, or `Contacts`), and tactile semantic haptics.

---

## Privacy & Permissions

Hello stores all contacts, memories, tags, and reminders strictly on your device in local Room SQLite + FTS5 storage. There are **no accounts, no cloud sync, no servers, and no remote analytics**.

Hello **never** requests `READ_CONTACTS`, `WRITE_CONTACTS`, or `ACCESS_BACKGROUND_LOCATION`.

| Permission | Purpose |
| --- | --- |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | **Foreground-only**, strictly when you choose to attach a **Place** while logging a Memory. Preceded by an in-app explainer; denying it never blocks app use. |
| `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED` | Delivers your local on-device **Reminders**, **Birthday Reminders**, and opt-in **Check-in Summaries**, and reschedules alarms after device reboot. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Used **only** when you open the Avatar Playground to fetch opt-in monochrome Notionists avatar illustrations via DiceBear. Zero background traffic and zero personal data sent. |
| `VIBRATE` | Provides optional tactile haptic feedback across gestures and actions. |

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
- **Persistence & Search:** Room SQLite + FTS5, bundled SQLite (`androidx.sqlite.bundled`), DataStore Preferences
- **Background & Home Screen:** WorkManager (ZIP Data Export & Check-in Summary), Glance AppWidget (`QuickAddWidget`), Exact Alarm & Notification receivers
- **Architecture:** Local-first unidirectional data flow with manual dependency injection

---

## Building from Source

### Prerequisites
- **JDK 21** (Temurin or Android Studio JBR)
- **Android SDK** with Platform 37 (`compileSdk = 37`, `minSdk = 24`)

### Common Commands

```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug

# Run Android Lint
./gradlew lintDebug
```

### Signed Release Builds

Create a gitignored `keystore.properties` in the project root (or pass `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` environment variables):

```properties
storeFile=release-keystore/hello-release.jks
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

Then build the release APK:

```bash
REQUIRE_RELEASE_SIGNING=true ./gradlew assembleRelease
```

The signed APK is output to `app/build/outputs/apk/release/app-release.apk`.

---

## Creating a Release (Maintainers)

Tagging and pushing a version tag (`v*`) automatically runs `.github/workflows/release.yml` to verify architectural guardrails, execute `./gradlew testDebugUnitTest`, sign the release APK using repository secrets, generate its SHA-256 checksum, and publish a GitHub Release:

```bash
git tag -a v0.1.0-alpha.2 -m "Hello v0.1.0-alpha.2"
git push origin v0.1.0-alpha.2
```

Tags containing `-alpha`, `-beta`, or `-rc` are automatically marked as **Pre-release** on GitHub.

---

## Feedback & Contributing

Found a bug or have an idea for Hello?
- [Report a bug](https://github.com/Ram-Gold/hello/issues/new?template=bug_report.yml)
- [Request a feature](https://github.com/Ram-Gold/hello/issues/new?template=feature_request.yml)

---

## License & Open-Source Credits

Hello is released under the [MIT License](LICENSE).

Bundled typefaces, icons, and third-party libraries (including Nunito, Open Sans, Feather Icons, Koboyo Icons, Notionists via DiceBear, and AndroidX / Jetpack libraries) are credited in-app under **Settings -> About Hello -> Open-Source Licenses**.
