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
| `core/design` | Theme, components, the flower mark |
| `feature/smoking` | `data` (Room), `domain` (pure calculations), `ui` (Compose, view model) |
| `feature/settings` | Settings, lock screen, PIN setup |

`AppContainer` wires everything by hand. `AppNavigation` holds the main screen with its four tabs, and settings and
PIN setup on top of it. No statistic is stored; each is recalculated from records.

## Database, version 1

Exported schema: `shared/schemas`. Instants are UTC milliseconds. Dates are ISO text, fixed in the local timezone when
recorded, so travelling never moves a record.

| Table | Key points |
|---|---|
| `smoking_event` | timestamp, date, category |
| `smoke_free_attempt` | start, end, duration, status, highest milestone, event that ended it |
| `smoking_spending` | amount in thousandths and period, only for categories the user filled in |
| `user_progress` | total XP, level |
| `xp_award` | append-only; unique key, so nothing is paid twice |

Badges and recovery points are not stored: they follow from the records. For a schema change, raise `VERSION` and add
a `Migration`. A test fails if a step is missing.

## Rules

Nothing is counted until the user starts or registers a first event. Any category ends the streak. The latest event can
be undone for one hour; the streak it ended then resumes. Older records cannot be edited.

*Tracked days* of a year: from the later of 1 January and the start, to the earlier of 31 December and today.

| Value | Formula |
|---|---|
| Streak | Time since the last event (or the start). One streak day is 24 hours |
| Smoke-free days | Tracked days minus distinct days with an event; today counts |
| Average time between events | (Last - first) / (events - 1) |
| Successful streak | Lasted at least one day, the running one included |
| Interrupted streak | Ended by an event |
| Money saved | Amount x smoke-free time / period, for the running streak only |

Milestones: 1, 3, 7, 14, 21, 30, 60, 90, 180 and 365 days, worth 20 to 3000 XP. Each smoke-free day is worth 20 XP.
Level *n* needs 50 x n x (n - 1) XP. An event never adds or removes XP.

## Recovery timeline

`Recovery.kt` holds the points, their wording and sources. The clock is the last event of any category; months and
years follow the calendar. Vaping shows no timeline, because these points were measured in tobacco smokers.

| Point | Sources, checked December 2026 |
|---|---|
| 20 minutes, 12 hours, 2-12 weeks, 1-9 months, 1, 10 and 15 years | [WHO](https://www.who.int/news-room/questions-and-answers/item/tobacco-health-benefits-of-smoking-cessation) |
| 48-72 hours, 1 year, 10 years | [NHS](https://111.wales.nhs.uk/livewell/quitsmokingtimeline/) |
| Different times for carbon monoxide, 1, 10 and 15 years | [CDC](https://www.cdc.gov/tobacco/about/benefits-of-quitting.html) |
| Mucus clearing | [American Cancer Society](https://www.cancer.org/cancer/risk-prevention/tobacco/guide-quitting-smoking/benefits-of-quitting-smoking-over-time.html) |
| Chicha | [WHO advisory note](https://www.emro.who.int/tfi/news/advisory-note-on-waterpipe-tobacco-smoking-second-edition.html), [review hosted by CDC](https://stacks.cdc.gov/view/cdc/79581) |
| Nicotine withdrawal | [NHS](https://www.nhs.uk/better-health/quit-smoking/staying-smoke-free/managing-nicotine-withdrawal-symptoms/) |

The lungs are drawn in code (`LungArt.kt`): one anatomy, four looks. Stages start at 0, 48 hours, 2 weeks and 1 year.

## Privacy

- No `INTERNET` permission and no notifications. Cloud backup and device transfer are excluded. Release builds strip
  all log calls.
- iOS: the data folder is excluded from backups, and a plain cover hides a locked app in the app switcher.
- PIN: PBKDF2 hash with salt; pauses start at the fifth wrong attempt. A forgotten PIN cannot be recovered.
- The lock returns after 15 seconds away, and hides the app in the recent-apps view.
- Backup files: AES-256-GCM, key from the password (PBKDF2, 310,000 rounds). Restore validates everything first.
- The database relies on Android's own app sandbox and storage encryption; it has no second encryption layer.

Font: Readex Pro, SIL Open Font License ([text](ReadexPro-OFL.txt)).
