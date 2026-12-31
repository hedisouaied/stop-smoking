# Technical notes

## Structure

| Module | Contents |
|---|---|
| `shared` | The whole app: `commonMain` for both systems, `androidMain` and `iosMain` for what differs |
| `app` | Android: application, activity, launcher icon, signing |
| `iosApp` | iOS: Swift entry point, icon, XcodeGen project |

What differs between the systems: `Crypto`, `Biometrics`, `Platform.kt` (back button, file pickers) and where the files
are opened. Backups are interchangeable; a test opens an Android 1.0.0 backup on both.

Packages in `shared`:

| Package | Contents |
|---|---|
| `core/time` | Injectable clock; minute ticks that drive live streaks and midnight changes |
| `core/data` | Room database, converters |
| `core/streak`, `core/gamification` | Streak lengths, milestones, XP ledger, levels |
| `core/settings`, `core/security`, `core/backup` | DataStore preferences, PIN and biometric lock, encrypted backup |
| `core/i18n` | Every text in English, French and Arabic; dates, figures and plurals |
| `core/notifications` | One local notification for each badge and recovery phase |
| `core/design` | Theme, components, charts, the lungs and badge pictures, loading screen |
| `feature/smoking` | `data` (Room), `domain` (pure calculations), `ui` (Compose, view model) |
| `feature/settings` | Settings, lock screen, PIN setup |

`AppContainer` wires everything by hand. `AppNavigation` holds the main screen with its four tabs, and breathing,
settings and PIN setup on top of it. No statistic is stored; each is recalculated from records.

## Database, version 1

Exported schema: `shared/schemas`. Instants are UTC milliseconds. Dates are ISO text, fixed in the local timezone when
recorded, so travelling never moves a record.

| Table | Key points |
|---|---|
| `smoking_event` | timestamp, date, category (always `CIGARETTE` since 2.0.0) |
| `smoke_free_attempt` | start, end, duration, status, longest milestone in whole days, event that ended it |
| `smoking_spending` | amounts entered in 1.0.0; kept and backed up, no longer shown |
| `user_progress` | total XP, level |
| `xp_award` | append-only; unique key, so nothing is paid twice |

Badges and recovery points are not stored: they follow from the records. For a schema change, raise `VERSION` and add
a `Migration`. A test fails if a step is missing.

Version 2.0.0 changed no table, so it installs over 1.0.0 without a migration. The daily limit is a preference. Chicha
and vape records from 1.0.0 stay: they are not counted as cigarettes, but their days are not smoke-free.

## Rules

Nothing is counted until the user starts or registers a first cigarette. A cigarette ends the streak. The latest one can
be undone for one hour; the streak it ended then resumes. Older records cannot be edited.

*Tracked days* of a year: from the later of 1 January and the start, to the earlier of 31 December and today.

| Value | Formula |
|---|---|
| Streak | Time since the last cigarette (or the start). One streak day is 24 hours |
| Smoke-free days | Tracked days minus distinct days with an event; today counts |
| Cigarettes per day | Cigarettes / tracked days |
| Time between two | (Last - first) / (cigarettes - 1) |
| Month by month | (Previous - this) / previous; the running month against the same days of the previous one |
| Within the limit | Tracked days of the last 14 with no more than today's limit |

Badges: `Milestones.kt`, 28 from 1 hour to 10 years, worth 5 to 15,000 XP. A month is 30 days and a year 365. Their ledger
keys (`smoke-streak:<attempt>:<days>`, or `1h` to `16h`) must never change, or XP would be paid twice. Missions:
commitment 10 XP, breathing 15 XP, each smoke-free day 20 XP. Level *n* needs 50 x n x (n - 1) XP. A cigarette never adds
or removes XP.

## Recovery timeline

`Recovery.kt` holds the 30 points and their sources, `core/i18n` their wording, checked December 2026. Where a source gives a range, a point
inside it says so in its text.

| Source | Used for |
|---|---|
| [WHO](https://www.who.int/news-room/questions-and-answers/item/tobacco-health-benefits-of-smoking-cessation) | 20 minutes, 12 hours, 2-12 weeks, 1-9 months, 1, 5, 10 and 15 years |
| [NHS 111 Wales](https://111.wales.nhs.uk/livewell/quitsmokingtimeline/) | 20 minutes to 72 hours, 2-12 weeks, 3-9 months, 1, 10 and 15 years |
| [NHS](https://www.nhs.uk/better-health/quit-smoking/staying-smoke-free/managing-nicotine-withdrawal-symptoms/) | Withdrawal, 28 days |
| [CDC](https://www.cdc.gov/tobacco/about/benefits-of-quitting.html) | 24 hours, several days, 1-2, 3-6, 5-10, 10-15, 15 and 20 years |
| [NCI](https://www.cancer.gov/about-cancer/causes-prevention/risk/tobacco/withdrawal-fact-sheet) | Cravings and withdrawal |
| [American Cancer Society](https://www.cancer.org/cancer/risk-prevention/tobacco/guide-quitting-smoking/benefits-of-quitting-smoking-over-time.html) | The hairs that clear mucus |
| [Cochrane](https://www.cochrane.org/evidence/CD013522_does-stopping-smoking-improve-mental-health) | Mental health after at least 6 weeks |
| [Psychopharmacology 2013](https://link.springer.com/article/10.1007/s00213-012-2886-7) | Urges at 6 months |

The dashboard shows the same points organ by organ (`BodySection.kt`): lungs, heart and brain. A point lists the organs its text speaks about; one without any only appears in the timeline. The panel shows nothing but
reached points, time left and recorded cigarettes. It must not show health values: the app measures none.

## Languages

English, French and Arabic. The app follows the phone until a language is chosen in the settings; for any other language
it speaks English. `Strings.kt` lists every text, and `English.kt`, `French.kt` and `Arabic.kt` each implement all of
them, so a missing translation does not compile. A test compares the figures in the medical texts between the languages.

Arabic turns the whole layout around, except the PIN keypad, and uses the digits 0 to 9. Its letters are joined, so
`Theme.kt` removes all letter spacing. To add a language: one more subclass, one more entry in `Language`, and its code
in `CFBundleLocalizations` (`project.yml`) with an `InfoPlist.strings`.

## Notifications

`Announcements.kt` turns every badge and every phase into one notification, 58 in all. `Announcer` plans them again when
a streak starts, ends or resumes, when the switch or the language in the settings changes, and each time the app is opened. iOS holds the
whole plan and shows it by itself; it allows 64 per app, and a test guards that. Android gets one exact alarm for the
next one, set again when it rings, after a restart and after an update. Exact alarms use `USE_EXACT_ALARM`, granted at
install. Google Play reserves it for alarm and calendar apps: a Play release would need `SCHEDULE_EXACT_ALARM`, or the
inexact alarm the code falls back to, which Android may deliver up to an hour late. The time up to which a streak was announced is stored, so nothing is shown twice and an older streak, such as
one from a backup, does not replay its past.

## Pictures

All drawn for this app: `lungs.webp`, `badge_*.webp` (one per badge) and `phase_01` to `phase_30.webp` (one per point of
the timeline). They share a square of 580 units starting at (-34, -50); `Mascot.kt` uses the same outline for locked badges
and the tab icon, and writes the unit on each medal, because that word depends on the language. `splash_lungs.png` (Android) and `LaunchLogo` (iOS) show the figure at the 160 dp of the loading screen.

`xray_*.webp` are drawn for this app too, without a common square: glowing for the dark theme, `_light` in blue ink for the
white cards. `xray_smoke` lies over `xray_lungs` and fades with each
point reached.

## Privacy

- No `INTERNET` permission. Notifications are planned on the phone itself. Cloud backup and device transfer are excluded. Release builds strip
  all log calls.
- iOS: the data folder is excluded from backups, and a plain cover hides a locked app in the app switcher.
- PIN: PBKDF2 hash with salt; pauses start at the fifth wrong attempt. A forgotten PIN cannot be recovered.
- The lock returns after 15 seconds away, and hides the app in the recent-apps view.
- Backup files: AES-256-GCM, key from the password (PBKDF2, 310,000 rounds). Restore validates everything first.
- The database relies on Android's own app sandbox and storage encryption; it has no second encryption layer.

Font: Readex Pro, SIL Open Font License ([text](ReadexPro-OFL.txt)).
