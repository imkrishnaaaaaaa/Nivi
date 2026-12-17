# Nivi: Product Requirements, Plan and Progress Tracker

Last updated: 2026-12-17
Repo: `imkrishnaaaaaaa/Nivi` (public), branch `main`. It started on 2026-12-05 with a clean SHA-1 history, from the last RupiBook commit `c98a22a`. The old `RupiBook` repo stays public and holds the earlier history.
Owner: the repo owner. Agents work for the owner and follow Part 1.

This is the one tracker for the whole project. It replaces these files, which were merged into it and deleted: `PR-PLAN.md`, `PR-PLAN_copy.md`, `HANDOFF.md`, `CURRENTLY_WORKING.md`, `TALK.md`, `NEW_AGENT_PROMPT.md`, `todo.md`, `checklist.md`, `revamp.md`, `axio-rupi.md`. Their old text is still in git history (commit `b7051ea` and earlier).

Reference docs that stay separate are listed in Part 12.

## Overall progress

```
[#######################.................] 57% of the planned app
[##############################..........] 76% of the UI revamp (docs/UI_REVAMP.md)
```

How the number works. Every feature below has a size: small 1, medium 2, large 3. Done counts its full size, partly counts half, not started counts 0. Progress is the counted points divided by all points. Update a row and the bar each time a feature lands. Non-goals (Part 2) are not counted.

Today: done 29 points, partly 22 points counted as 11, not started 19 points. (29 + 11) / 70 = 57.1%, shown as 57%. The web app row was dropped on 2026-12-04, when the web app was retired. On 2026-12-17 release signing moved to done, and the app lock and update check rows were added. On 2026-12-18 the UI revamp reached 82% (13.29, 13.32), and bank notification capture moved to partly (13.30). The same day the review queue for drafts moved to done (13.31). It sits inside the "Smoothness and premium animations" row, which stays partly done until the revamp is finished, so the app bar did not move.

| Area | Feature | Size | Status |
|---|---|---|---|
| Base | Build, CI and release signing | 2 | done: v1.0.0 was published as a signed APK. The version now comes from the release tag (13.26) |
| Base | Supabase sync between phone and server | 3 | partly: works. Review items R1 to R10 fixed (docs/android-review.md section 16), with sync tests against a fake server. Minor items R11 to R18 open |
| Base | Sign in: Google, email, password reset | 2 | done. In-app Google sign-in is built and waits for an owner step (13.26) |
| Base | App lock with the phone's own screen lock | 1 | done: checked on the emulator 2026-12-09 (13.26) |
| Base | Database migrations 001 to 003 live | 1 | done |
| Money | Add and edit expenses | 2 | done |
| Money | Categories, subcategories, payment methods screens | 2 | done (staged 2026-12-01) |
| Money | Income tracking | 2 | partly: phone built, migration 004 not run, web shows no income |
| Money | Accounts: bank, card, wallet | 2 | done |
| Money | Budgets and alerts | 2 | done |
| Money | Search with filters | 1 | done |
| Money | Stats and insights | 2 | done |
| Money | Credit score history | 1 | done |
| Money | Notifications bell | 1 | done |
| Money | Autopay | 1 | done |
| Capture | SMS auto-capture (helper app, M5) | 3 | partly: the helper catches bank SMS, Nivi turns them into drafts, guesses account and category, and syncs them without the message text. Checked on the emulator 2026-12-18 (13.30, 13.31). Not tested on a real phone with real bank SMS |
| Capture | Bank notification capture | 2 | partly: the helper catches payment and bank app notifications with an amount, from a watch list of 7 payment apps and 13 bank apps. Checked on the emulator 2026-12-18 (13.30). The review list works (13.31). Not tested on a real phone with real app alerts |
| Capture | Email receipt capture | 2 | not started |
| Capture | Receipt photo (OCR) | 2 | not started |
| Capture | Review queue for drafts | 2 | done: "N payments to check" on Home, a review panel with Confirm, Edit, Skip and Undo, income or paid back asked each time, "Probably already logged", learned categories. Checked on the emulator 2026-12-18 (13.31) |
| Planned | Investments: SIP, FD, RD, bonds | 3 | partly: screens built 2026-12-02 (add, edit, delete, payout schedule, mark as received, fund NAV from AMFI, gain and yearly return) on the live holdings and holding_transactions tables, checked on the emulator in demo mode 2026-12-02. Own payout list per holding added 2026-12-17 (13.27). Not checked against the real server. No SMS matching |
| Planned | Import CAS statement for fund units (13.8) | 2 | partly: built 2026-12-02, checked on the emulator with a made-up password locked PDF and the live AMFI file. Not checked with a real CAMS or KFintech statement |
| Planned | Moves between own accounts, Cash in hand, balances (13.24) | 3 | partly: built and staged 2026-12-01, needs migration 004 run |
| Planned | Weekly backup (13.23.5) | 1 | done: a JSON file of every phone table in Downloads/Nivi each week, newest 4 kept, "Back up now" in Settings. No restore screen yet |
| Planned | Cards and their benefits (13.23.1) | 2 | partly: built 2026-12-02 (benefits sheet, card lines in Money, best card tip on Add, last 4 digits only), checked on the emulator in demo mode. "Fill with AI" waits for Ask AI |
| Planned | People: khata and splits (13.23.2) | 3 | not started |
| Planned | QR pay (13.23.3) | 2 | not started |
| Planned | Ask AI (13.23.4) | 3 | not started |
| Planned | Loans and EMIs (13.23.5) | 2 | not started |
| Planned | Insurance (13.23.5) | 1 | not started |
| Planned | Goals and net worth (13.23.5) | 2 | not started |
| Quality | Five tab layout (13.25) | 1 | done: Home, Add (centre), Money. Khata and Ask AI join when they are built |
| Quality | Smoothness and premium animations | 2 | partly: UI revamp 76% on 2026-12-18 (docs/UI_REVAMP.md, 13.29) |
| Quality | UX backlog: swipe actions, "Discard changes?", large font | 2 | done: swipe left to delete with Undo, "Discard changes?" on the edit sheet, checked at 2x text, "Set balance" on accounts never set |
| Quality | Automatic tests for sync and migrations | 2 | done: 17 emulator tests (sync against a fake server, migrations, cleanup, backup) |
| Release | Install without the Play Protect block | 2 | not started, waits for the owner's message |
| Release | Update check and notice for new releases | 1 | done: checked on the emulator 2026-12-09 with a test build (13.26) |

### Rename to Nivi: what is left (2026-12-04)

The app was renamed from RupiBook to Nivi, app ID `com.nivi.app`. All code, build files, scripts and living docs say Nivi. These items could not be done in code, or wait for the new Supabase project.

- [ ] Owner: Supabase, Authentication, URL Configuration: add `com.nivi.app://auth/callback`. Google sign-in fails until this is done. Remove `com.rupibook.app://auth/callback` once RupiBook is uninstalled.
- [ ] Owner: Google Cloud, OAuth consent screen: set the app name to Nivi.
- [x] Owner: make the release keystore and add 4 secrets to the Nivi repo. Done before v1.0.0: GitHub's reply for that release lists a signed `app-release.apk`. Backup of the keystore in 2 safe places: owner to confirm.
- [x] Local signing environment variables: checked 2026-12-04, none existed, nothing to rename.
- [ ] Owner: Cloudflare: delete or pause the old web app worker.
- [ ] Owner: on the phone, open RupiBook and let it sync, install Nivi, sign in, check the data, then uninstall RupiBook. The phone treats Nivi as a new app with empty local data.
- [~] In-app Google sign-in (Credential Manager with Supabase `signInWithIdToken`) instead of the Chrome tab. Built in commit `4a76fb2` (13.26). Until the owner makes an Android OAuth client for `com.nivi.app` in Google Cloud, the phone's sheet fails and the app falls back to the Chrome tab. A real sign-in is not tested yet.
- [ ] With the new Supabase project: rename the project, the pg_cron jobs `rupibook-autopay` and `rupibook-budget-alerts`, and the header comments in `supabase/schema.sql` and the migrations. Migrations that already ran are never edited, so new names go in a new migration.
- [x] New home, done 2026-12-05: a new public repo `imkrishnaaaaaaa/Nivi` with a clean history, local folder `~/Personal/Projects/Nivi`, agent memory moved. The owner keeps the old `RupiBook` repo public as it is. Its history holds the old DB password from commit `d9cbfa0`, which no longer works (changed 2026-11-26 and again 2026-12-05). The first try at this repo used SHA-256 object hashes, and GitHub's checkout step for Actions reads only SHA-1, so every run failed. It was renamed `Nivi-old` and this repo was remade as SHA-1.
- [ ] `docs/android-review.md` still says RupiBook. Another session owns it, so rename it there.
- [ ] Small cleanup: comments that compare with the old web app (`Kit.kt`, `SettingsScreen.kt`, `Catalog.kt`, `FinanceRepository.kt`).
- Kept on purpose: `docs/design/rupibook-marks.html` keeps its name as the record of the logo rounds. Dated plans and specs in `docs/superpowers` record the past.

---

## Contents

- Part 0. How to use this file
- Part 1. Rule book (agents must follow)
- Part 2. Product: vision, users, must-haves, non-goals
- Part 3. Decisions (frozen unless the owner changes them)
- Part 4. Verified state on 2026-11-24
- Part 5. Progress tracker: native Android app
- Part 6. Advanced features roadmap
- Part 7. UX backlog (from owner testing)
- Part 8. Web app (PWA) track
- Part 9. Feature parity with Axio
- Part 10. Architecture
- Part 11. Risks, open problems and fix log
- Part 12. Environment, commands, key files, reference docs
- Part 13. Roadmap v2: the approach to follow (owner direction 2026-11-25)

---

## Part 0. How to use this file

- **Read Part 1 first.** Every agent, every session.
- **One tracker only.** Do not create new status, handoff or "currently working" files. Update this one.
- **Ticks need proof.** Tick an item only after you ran or tested it. Add the date and how you checked it.
- **Old ticks are claims.** Items ticked before 2026-11-24 were ticked by earlier agents. Those agents also wrote "build passes" when the build was broken. Treat an old tick as "claimed" until Part 4 or a dated note says it was verified.
- **Status marks:**
  - `[x]` done
  - `[~]` partly done, the note says what is missing
  - `[ ]` not started
  - `(verified YYYY-MM-DD: how)` proof that it works
  - `(claimed)` ticked earlier, not re-checked
- **At the end of a session**, update Part 4 (what you verified), the tracker ticks, Part 11 (problems), and the "Last updated" date.

---

## Part 1. Rule book (agents must follow)

Each rule comes from a real problem on this branch. See the fix log in Part 11.

### Building

1. **Never say "build passes" without running it.** From `android-native/`, run `./gradlew assembleDebug test lint --no-daemon`. Only write "build passes" if you saw `BUILD SUCCESSFUL` in this session. Write the command and result in Part 4.
2. **Use Java 21.** GitHub CI uses Java 21. Gradle 8.4 supports Java up to 21. Set it with `JAVA_HOME` on your own machine.
3. **No machine paths in tracked files.** Never put a path like `/tmp/...`, `/home/...` or `/Users/...` in `gradle.properties`, `build.gradle.kts`, the CI file, scripts or the commands in this doc. That path does not exist on other machines. Do not set `org.gradle.java.home` in `gradle.properties`.
4. **Code against the library version the build really uses.** Check it with `./gradlew :app:dependencies --configuration debugCompileClasspath`. Then read that version's source or docs, not the latest docs. Today: Material3 `1.1.2`, Compose UI and foundation `1.5.4`, Navigation Compose `2.7.6`.
5. **Every dependency version must exist.** Check Google Maven (`https://dl.google.com/dl/android/maven2/<group path>/<name>/maven-metadata.xml`) or Maven Central before you add or change a version.
6. **One build at a time.** Two Gradle builds on one machine fight over the cache in `~/.gradle` and fail with "Timeout waiting to lock". Wait for the other one. Do not kill it.

### UI and library facts (since the 2026-11-25 upgrade)

7. **Use the design tokens.** Colors, type, spacing, radii and motion live in `ui/theme/Theme.kt` (`nivi`, `NiviType`, `Space`, `Radius`, `Motion`). No raw hex colors or one-off dp values in screens.
8. **Shared pieces live in `ui/components/Kit.kt`:** `RCard`, `Chip`, `ChipRail`, `PrimaryButton`, `CountUpMoney`, `ProgressRing`, `ToastState`, `money()`. Use `Modifier.pressable()` for tap feedback. `rememberRipple` is deprecated, do not use it.
9. Icons are values: `Icon(Icons.Rounded.Add, contentDescription = null)`.
10. Text field colors: `OutlinedTextFieldDefaults.colors(...)` and `TextFieldDefaults.colors(...)`.
11. **Version ceiling.** AGP 8.13 and compileSdk 36 cap the libraries: Compose BOM `2026.01.01`, Navigation `2.9.8`, Ktor `3.3.3` (Ktor 3.6 pulls OkHttp 5.5, which needs SDK 37). Going higher needs AGP 9.1 and compileSdk 37 together.
12. `kotlinx-datetime` is `0.7.1-0.6.x-compat`, which keeps `kotlinx.datetime.Instant` and `Clock`. Moving to plain `0.7+` means switching those imports to `kotlin.time`.
13. **Debug demo mode.** In debug builds, tapping the "Nivi" title on the login screen fills the phone with sample data and never syncs. Use it for screenshots. It is guarded by `BuildConfig.DEBUG`.
14. Big money numbers (`CountUpMoney`) show whole rupees. Lists show exact paise.
15. One import per line, no repeats.

### Android

16. `BIND_NOTIFICATION_LISTENER_SERVICE` and `BROADCAST_SMS` are system-only. Put them on the `<service>` or `<receiver>` as `android:permission`. Never request them with `<uses-permission>`.
17. When you request a hardware permission (camera, SMS), add `<uses-feature ... android:required="false" />`.
18. **Navigation routes must match.** A route with arguments needs them in the pattern, for example `expense_edit?amount={amount}`. A `NavType.LongType` default must be a `Long` (`0L`), not `0`.
19. **Money is `Long` paise in the app** and `numeric(12,2)` in the database. Never `Float` or `Double` for money.

### Git and secrets

20. **This repo is public.** So is the old RupiBook repo. Never write a password, private key or token into any tracked file, docs included. Read it from an environment variable. The Supabase anon key in `build.gradle.kts` is fine, it is public by design.
21. **Never commit build output, caches or keys.** `.gitignore` blocks `.gradle/`, `build/`, `local.properties`, `*.apk`, `*.aab`, `*.jks`, `*.keystore`. Do not force-add them.
22. **Stage only the files you changed**, by path: `git add path/to/file`. Never `git add -A` or `git add .`.
23. **Never commit or push unless the owner asks in that same message.**
24. **One agent per folder.** If another session works in this folder, stop and tell the owner.

---

## Part 2. Product

### Vision

A personal expense tracker that logs money by itself. When money leaves an account, the app already knows, with no typing. It is free, ad-free, works offline, and keeps the data under the owner's control.

### Users

One user today: the owner, on Android, with web access from other devices. The design still assumes many users (row level security per book), so it can grow later.

### Must-haves (owner's words: "I need this at any cost")

| Must-have | What it means | Native status |
|---|---|---|
| SMS auto-parsing | Bank and UPI SMS become expense drafts | [~] `SmsParser.kt` and its tests only. Nothing calls it. The receiver was removed from the main app for Play Protect and comes back in the capture helper app (13.4, M5). Checked 2026-12-01. |
| Email auto-parsing | Email receipts and invoices become drafts | [ ] no code (M5b) |
| Bank notification parsing | Bank app notifications become drafts | [ ] removed from the main app, planned for the capture helper app (13.4) |
| Receipt OCR | Photo or PDF receipt becomes a draft | [ ] removed with ML Kit to keep the APK small, planned for M5b |
| Zero-touch logging | Drafts become expenses with little or no review | [~] one tap: a draft from a known merchant arrives with its category and account filled in (13.31). Nothing saves without the tap, by owner rule. |
| Income tracking | Log income, not only spending | [x] phone built 2026-12-01: Expense or Income switch on Add, income sources, Stats "Money in and out". The web hides income until Part 8. Needs migration 004 run before the first real income. |
| Accounts | Cash, bank, card, wallet with balances | [x] My Money tab: accounts with bank and card details, credit card usage, sync (migration 001 and 002 live) |

### Non-goals (for now)

- Play Store release. SMS permission makes it hard. Distribution is GitHub Releases + Obtainium.
- iOS native app. iOS and desktop use the web app.
- Paid backend. Everything stays on free tiers.

---

## Part 3. Decisions (frozen unless the owner changes them)

| Area | Decision | Why |
|---|---|---|
| Android app | Native Kotlin + Jetpack Compose in `android-native/`, redesigned to look and move like the old web app (owner, 2026-11-25) | SMS, notification listener and OCR need native APIs. Build approach in Part 13. |
| Web app | Retired on 2026-12-04. The React PWA was deleted from this branch, git history keeps it. The Android app is the only app. | Owner decision, 2026-12-04 |
| Backend | One Supabase project (`isqvbtclykhixguxtlkd`) for both apps, additive migrations only | Shared data, free tier |
| Local data | Room, offline-first | App works with no network |
| Sync | Outbox table + WorkManager, last-write-wins | Simple, replaceable later |
| Auth | Email/password + Google OAuth (browser PKCE) + BiometricPrompt, behind `AuthProvider` | Works without Play Services |
| Money | `Long` paise in app, `numeric(12,2)` in DB | No rounding errors |
| OCR | ML Kit bundled model, behind `OcrEngine` | Free, on-device. Swap to Tesseract if F-Droid is ever needed. |
| Distribution | GitHub Releases + Obtainium | Free, no Play Store fee |
| CI | GitHub Actions `ubuntu-latest` | Free on public repos (checked on GitHub's billing docs 2026-11-24) |
| Debug APK | Keep all 4 CPU types (owner, 2026-11-24) | Runs on any phone or emulator. Size is about 63 MB. |
| Release APK size | Turn on R8 for release when signing is set up | Debug stays big on purpose |
| Web stack details | Framer Motion, TanStack Query v5, Recharts, Lucide icons, dark-first theme with mint accent `#2CE0A7` on `#0A0C11` | From the Sep 2026 revamp |
| Web cron | Supabase `pg_cron` for autopay and budget alerts | No server to run |

---

## Part 4. Verified state on 2026-11-24

Checked on the owner's Mac with Java 21. Everything else in this file is a claim until checked like this.

This part is a snapshot from before the 2026-11-25 rebuild. The screens, navigation and auth code it names were deleted then. Current state: Part 13.15 to 13.19 and `docs/android-review.md`. The gaps below are marked with what replaced them.

| Check | Result |
|---|---|
| `./gradlew clean assembleDebug test lint --no-daemon` | `BUILD SUCCESSFUL` |
| `./gradlew assembleRelease --no-daemon` | `BUILD SUCCESSFUL`, makes `app-release-unsigned.apk` |
| Unit tests | 1 file (`SmsParserTest.kt`), 6 tests, all pass |
| Code size | 54 Kotlin files, about 7,900 lines |
| SDK levels | `minSdk 26`, `targetSdk 34`, `compileSdk 34` |
| Screens in code | Accounts, Auth, BookSetup, Budget, CaptureReview, Categories, Dashboard, ExpenseEdit, ExpenseLog, Income, PaymentModes, Settings, Sources |
| Routes in `AppNavHost.kt` | Auth, Dashboard, ExpenseLog, IncomeLog, Accounts, Categories, Sources, PaymentModes, Settings, CaptureReview, Budget, ExpenseEdit |
| APK size | Debug 63 MB, release 56 MB. ML Kit OCR engine is about 37 MB (4 CPU types). Code is about 21 MB. |
| App opened on a phone | Not done since the fixes. No device was connected. |

### Gaps found on 2026-11-25 (emulator and code reading)

- [ ] **Login is fake.** Email sign-in creates a random local user. The Google button only navigates. Fix in Part 13.5.
- [x] (Replaced 2026-11-25: Stats tab and a bottom bar.) **Home is unusable.** The balance card fills the screen, so Add Expense and the other buttons are off-screen, and the page cannot scroll. No bottom tab bar exists. Fix in Part 13.6.
- [ ] **Install is blocked by Play Protect** on the owner's phone. The SMS and notification permissions are gone from the main app (13.4), but the owner still sees a block on 2026-11-26. See 13.21.

### Gaps found by reading code (not tested on a device)

- [x] (Replaced 2026-11-25: the first sign-in creates a "Personal" book.) **BookSetupScreen cannot be opened.** No route in `AppNavHost.kt` points to it. A new user has no way to create the first book.
- [x] (Replaced 2026-11-25: forgot password and set new password screens.) **Forgot password does nothing.** `AppNavHost.kt` has `onForgotPassword = { /* TODO */ }`. There is no ForgotPasswordScreen.
- [x] (Replaced 2026-11-25: the edit sheet.) **Editing an expense from the log likely crashes.** It navigates to `expense_edit/<amount>/...`, but the route pattern is only `expense_edit`. Also the `LongType` arguments use `defaultValue = 0` instead of `0L`.
- [ ] **LocalOnlyAuthProvider does not exist.** It is only a comment in `AuthProvider.kt`. A `LocalAuthProvider.kt` exists.
- [ ] **Email parsing does not exist.**
- [ ] **OCR is not wired.** `OcrEngine.kt` is never called. Old docs named `OcrCaptureSource.kt`, `OcrParser.kt` and `CapturePipeline.kt` as done. None of these files exist. The ML Kit library still adds about 37 MB to the APK.
- [ ] **`PremiumCard` ignores its `elevation` parameter.** The shadow is always 4dp at rest.
- [ ] **`PremiumTextField` stores `isError` once.** A later change to `isError` does not show.

`docs/android-review.md` has a longer review by another session on the same day.

---

## Part 5. Progress tracker: native Android app

### Phase summary

| Phase | Focus | Status |
|---|---|---|
| 0 | Foundation, build, CI, backup script | Done. Build fixed and verified 2026-11-24. |
| 1 | Data layer and offline sync | Code claimed done. Migration not applied. No sync tests. |
| 2 | Authentication | Partly done. Google OAuth, forgot password and private mode missing. |
| 3 | Expense, income, accounts UI | Screens claimed done. Book setup unreachable, edit route likely broken. |
| 4 | Automation (SMS, notifications, share, OCR, review queue) | SMS, notification and share capture exist. OCR not wired. Email missing. Nothing tested on a device. |
| 5 | Budgets, analytics, advanced features | Not started (BudgetScreen exists) |
| 6 | Platform features and polish | Not started |
| 7 | Release and web app parity | Not started |

### Phase 0. Foundation

- [x] Branch `feat/native-android` from `main`
- [x] Gradle project in `android-native/` (Kotlin 1.8.22, AGP 8.1.1, Gradle 8.4)
- [x] Theme matching the web app colors (`Theme.kt`, `Colors.kt`, `Shapes.kt`, `Type.kt`)
- [x] Navigation graph (`navigation/AppNavHost.kt`)
- [x] Manual DI container (`di/AppContainer.kt`), `NiviApplication.kt`, `MainActivity.kt`
- [x] SMS rules asset (`assets/sms_rules.json`, 15 bank and UPI senders)
- [x] GitHub Actions CI (`.github/workflows/android.yml`)
- [x] DB backup script (`backups/backup_db.sh`)
- [x] Build, tests and lint pass (verified 2026-11-24: Part 4)
- [ ] Replace the hand-written `gradlew` with the standard Gradle wrapper script (run `gradle wrapper` once)
- [ ] Move `app/build.gradle.kts` to the version catalog, or delete the unused library entries in `libs.versions.toml`
- [ ] Optional: REA setup for Axio APK analysis (reference only, write own code)

### Phase 1. Data layer and offline sync

- [x] Room entities: Book, Account, Category, Source, PaymentMode, Expense (with type and accountId), Budget, Autopay, IngestKey, Notification, CaptureEvent, OutboxEntry (claimed)
- [x] 13 DAOs with Flow queries (claimed)
- [x] Type converters: Instant, UUID, enums, `List<String>`, ParsedTransaction (claimed)
- [x] `SyncEngine` interface + `SupabaseSyncEngine`, outbox push and pull, soft delete sync (claimed)
- [x] `ConflictResolver` + `LastWriteWinsResolver` (claimed)
- [x] `RemoteDatabase` + `KtorRemoteDatabase` (Supabase REST) (claimed)
- [x] `SyncWorker`: network constraint, every 15 min, exponential backoff, 429/503 handling (claimed)
- [x] Repositories with outbox writes: Book, Account (with balance), Category, Source, PaymentMode, Expense, Budget, Capture, plus `OutboxWriter` (claimed)
- [x] Migration files `supabase/migrations/001_native_sync.sql`, `002_money_alerts.sql`, `003_money_types_investments.sql`
- [x] Change the leaked DB password (owner, 2026-11-26)
- [x] Back up the live DB (owner downloaded an expenses CSV from the dashboard, 2026-11-26). A full `backups/backup_db.sh` run is still better, it also saves categories, sources, payment modes, budgets and books.
- [x] Test run: 001, 002 and 003 inside `BEGIN; ... ROLLBACK;` in the Supabase SQL Editor. Passed (owner, 2026-11-26).
- [x] Real run: the same three files inside `BEGIN; ... COMMIT;`. Applied (owner, 2026-11-26).
- [ ] DAO unit tests (insert, query, soft delete)
- [ ] Sync test: add offline, go online, row reaches Supabase
- [ ] Conflict test: same row edited on two devices
- [ ] Soft delete sync test

### Phase 2. Authentication

- [x] `AuthProvider` interface
- [x] `SupabaseAuthProvider`: email/password, session in DataStore (claimed)
- [x] App lock with the phone's own screen lock on open and after 1 minute away (verified 2026-12-09 on the emulator, 13.26)
- [x] AuthScreen: login, sign up, Google button (claimed)
- [~] Google OAuth: PKCE and deep link code exist in `SupabaseAuthProvider.kt`, `MainActivity.kt` and the manifest. Supabase dashboard config not done. Not tested.
- [ ] Supabase dashboard: Google provider with redirect `com.nivi.app://auth/callback`
- [ ] Forgot password screen and navigation (Part 4 gap)
- [ ] `LocalOnlyAuthProvider` for private mode, no cloud
- [ ] Test: sign in, kill app, reopen, session restored, biometric prompt
- [ ] Decide and test sign-out data handling (plan: keep data offline, wipe when a different user signs in)

### Phase 3. Expense, income and accounts UI

- [x] DashboardScreen with balance, income, expenses, net (compile fixed 2026-11-24)
- [x] ExpenseLogScreen with type and category filter (claimed)
- [x] ExpenseEditScreen with numpad, category and account pickers, date and time (claimed)
- [x] IncomeScreen (claimed)
- [x] AccountsScreen: list, add, edit, delete, balance (claimed)
- [x] CategoriesScreen, SourcesScreen, PaymentModesScreen with add/edit dialog (claimed)
- [x] BudgetScreen: category and overall budgets (claimed)
- [x] SettingsScreen (basic) (claimed)
- [~] BookSetupScreen exists but cannot be opened (Part 4 gap)
- [ ] Fix the expense edit route (Part 4 gap)
- [ ] Transfers between accounts
- [ ] Category icons (Lucide style `ImageVector`)
- [ ] Swipe actions on expense rows (see Part 7)
- [ ] Empty states, loading skeletons, error banners on every screen
- [ ] Test: add expense offline, it shows at once, it syncs later
- [ ] Test: add income, dashboard shows the right net
- [ ] Test: account balance = opening + income - expenses

### Phase 4. Automation pipeline

| Source | Parser | Capture | Review queue | Tested |
|---|---|---|---|---|
| SMS | [x] regex rules from JSON | [x] `SmsCaptureReceiver` with dedup | [~] | [x] unit tests only |
| Notification | [x] | [x] `NotificationCaptureService`, 30-package allowlist | [~] | [ ] |
| Share sheet | [x] heuristic | [x] `ShareCapture` (`ACTION_SEND`) | [~] | [ ] |
| OCR | [ ] no receipt parser | [~] `OcrEngine` reads text from an image URI, nothing calls it, no camera screen | [ ] | [ ] |
| Email | [ ] | [ ] | [ ] | [ ] |

Review queue (`CaptureReviewScreen`), all claimed:
- [x] List with confidence badge
- [x] Confirm creates an expense and marks the capture confirmed
- [x] Edit amount, merchant, notes, type before confirm
- [x] Category, source, payment mode and account pickers
- [x] Duplicate badge from `dedup_hash`, mark duplicate, dismiss
- [~] Auto-confirm threshold setting (placeholder only)
- [~] Enabled sources toggle (placeholder only)

Still to do:
- [ ] OCR: camera or gallery screen, receipt parser (amount, merchant, date), send the result to the review queue
- [ ] Email parsing: pick an approach (Gmail API with OAuth, or forwarding to an ingest address) and build it
- [ ] Device test: real bank SMS reaches the review queue
- [ ] Device test: test notification reaches the review queue
- [ ] Device test: receipt photo gives correct fields
- [ ] Move SMS rules to remote config so new bank formats need no app update

### Phase 5. Budgets, analytics and advanced features

See Part 6 for the full list.

- [~] Budgets: category and overall (BudgetScreen claimed). Custom periods and alerts not started.
- [ ] Analytics screens
- [ ] Financial runway, scenarios, planned expenses, assets, multi-currency

### Phase 6. Platform features and polish

- [ ] Home screen widgets with Glance: runway, quick add, budget
- [ ] Quick Settings tile and app shortcuts: quick add expense
- [ ] Tablet two-pane layout (`WindowSizeClass`)
- [ ] CSV and JSON export and import
- [ ] Google Drive backup (optional)
- [ ] Push notifications: budget alerts, autopay, daily digest
- [x] App lock switch in Settings, on by default. The away time is fixed at 1 minute (verified 2026-12-09 on the emulator)
- [ ] Accessibility: TalkBack labels, large fonts, contrast, touch targets
- [ ] Light, dark and system theme with Material 3 dynamic colors
- [ ] Onboarding flow for new users
- [ ] Deep links for all screens

### Phase 7. Release and web app parity

- [x] CI workflow exists (build, test, lint, upload debug APK)
- [~] Generate a release keystore and back it up in 2 encrypted places. Never commit it. Made by the owner. Backup not confirmed.
- [x] `signingConfigs` in `app/build.gradle.kts`, keys read from the `NIVI_` environment variables
- [x] CI release upload path: the release job renames the APK to `Nivi-<tag>.apk` (or `Nivi-<tag>-unsigned.apk`) and uploads `Nivi-*.apk`
- [~] Turn on R8 for release (`isMinifyEnabled`, `isShrinkResources`) with keep rules for Ktor, kotlinx.serialization and Room, then test on a device. R8 is on. Not yet checked: a local release build with the new Google sign-in, app lock and update code, and whether Credential Manager needs a keep rule.
- [~] GitHub Release with signed APK and checksums. v1.0.0 is signed. No checksums yet.
- [ ] Obtainium test install from GitHub Releases
- [ ] Web app: schema update (accounts, type, capture_events) and regenerated Supabase types
- [ ] Web app: screens for income, accounts and review queue
- [ ] Web app: test on desktop, iOS Safari, Android Chrome
- [ ] README, CHANGELOG and setup guide

### Definition of done (for any phase)

- [ ] Every item has a passing test or a dated device check
- [ ] Offline to online sync checked for that feature
- [ ] `./gradlew assembleDebug test lint` passes
- [ ] Tested on a real device
- [ ] This file updated with what was verified

### Time estimates (from the Nov 2026 master plan)

| Phase | Agent weeks | Depends on |
|---|---|---|
| 0 | 0.5 | none |
| 1 | 1.5 | 0 |
| 2 | 0.5 | 1 |
| 3 | 1.5 | 1, 2 |
| 4 | 2.0 | 1, 3 |
| 5 | 2.0 | 3 |
| 6 | 1.5 | 3, 5 |
| 7 | 1.0 | 6 |

Phases 2 and 3 can overlap after Phase 1. Phase 4 can start after Phase 1.

---

## Part 6. Advanced features roadmap

These close the gap with Axio and go past it. Rough effort is in brackets.

### Financial runway (1 week)
- [ ] Usable reserves: savings minus money set aside
- [ ] Monthly burn rate: average of the last 3 months
- [ ] Runway: how many months the savings last with no income
- [ ] Projection chart that includes autopay and planned expenses

### Scenario modeling, "what if" (2 weeks)
- [ ] Reference plan engine
- [ ] Scenarios: cut spending by X percent, remove a payment, add income, lose income, one-off purchase
- [ ] Inflation and investment return assumptions
- [ ] Side-by-side comparison chart

### Planned expenses over time (1 week)
- [ ] Installments and temporary expenses with start and end dates
- [ ] Projection updates when a payment ends

### Assets and debts, "pots" (2 weeks)
- [ ] Pot types: savings, investments, property, debts
- [ ] Dated balance updates with notes and a chart per pot
- [ ] Net worth from accounts plus pots
- [ ] Currency per pot

### Analytics (2 weeks)
- [ ] Category pie, daily bars, 6-month trend, pace versus budget (the web app has these, port them)
- [ ] Spending flow chart (Sankey): income to categories
- [ ] Period comparison: this month versus last month and last year
- [ ] Year in review ("money wrapped")
- [ ] Merchant breakdown and payment mode split

### Money and periods (1.5 weeks)
- [ ] Multi-currency with Frankfurter.app (free) and historical rates
- [ ] Custom month start day, for example salary day
- [ ] Custom budget periods
- [ ] Sub-categories

### Subscriptions and recurring (1 week)
- [ ] Autopay screen in the native app (the web app has it)
- [ ] Subscription list with cancellation reminders
- [ ] Split bills and group expenses (nice to have)

### Smart logging (after Phase 4 is tested)
- [ ] Suggestions from history: category and payment mode from merchant
- [ ] Auto-confirm captures above a confidence level the user sets
- [ ] Learn from corrections: when the user fixes a category, use it next time for that merchant

---

## Part 7. UX backlog (from owner testing)

These came from testing the web app in Sep 2026. Each one also applies to the native app. Status checked against the native code on 2026-12-01.

1. **Pull to refresh**
   - [x] Keep the spinner until sync really finishes (native, 2026-11-26)
   - [x] Show "Synced" when done. The top capsule says "Syncing…" for the real sync time, then "Synced" or the error (native, 2026-11-26)
2. **No flash on tap**
   - [x] Chart cards must not flash a white box when tapped. Native taps use a soft shrink, no ripple (`pressable` in `Kit.kt`).
3. **Categories in settings**
   - [ ] Drag to reorder, instead of arrow buttons. Replaced by 13.22: lists sort by most used, so no manual order is needed. Drag can come back if the owner asks.
   - [x] Show the real error message when delete fails (native shows the server message)
   - [~] Ask before deleting a category that expenses still use. Native always asks, but does not yet say how many expenses use it or where they go. 13.22 adds "Move N expenses to...".
4. **Swipe actions on expense rows**
   - [ ] Swipe right to delete, with a red background, trash icon and confirm
   - [ ] Swipe left to edit, with a pencil icon, opening the edit screen
   - [ ] Smooth spring animation and haptic feedback
   - [ ] Works on the Dashboard recent list and the analytics results list
5. **Tab navigation**
   - [x] Swipe on the content area to switch tabs (native pager). Row swipe actions are not built yet (item 4).
   - [x] Edge swipe from the left goes back (native back handler, predictive back on)
   - [x] Tabs: replaced by the owner's choice on 2026-11-25. Three tabs: Stats, Add, My Money. Search sits at the top of Stats.
   - [x] Settings left the bottom bar. The avatar at the top right opens it with email, sign-in method and sign out.

---

## Part 8. Web app (PWA) track

Retired on 2026-12-04. The web app (React + Vite + Supabase) and its Capacitor Android wrapper were deleted from this branch. The Android app in `android-native/` is the only app. This part is kept as a record, and its open items will not be built.

### Done (Sep 2026)

- [x] Vite + React 19 + TypeScript, Tailwind v4, design tokens, oxlint, path aliases
- [x] Routes: Log, Dashboard, Analytics, Settings with animated shell
- [x] Supabase schema `supabase/schema.sql`: books, categories, sources, payment_modes, expenses, budgets, autopay, ingest_keys, notifications
- [x] Row level security on all 9 tables with the `owns_book()` helper
- [x] `expense_details` view, `pg_cron` jobs for autopay and budget alerts
- [x] Setup guide `docs/SUPABASE_SETUP.md`, sheet import script `import-sheet-csv.mjs` (retired on 2026-12-04, kept in git history)
- [x] Typed API client with TanStack Query hooks
- [x] UI kit: Button, Card, Sheet, Skeleton, Toast, ProgressRing, EmptyState
- [x] Google sign-in, book switcher, add expense with keypad, dashboard, analytics, edit and delete, undo
- [x] Budgets, autopay, categories, sources and payment modes managers
- [x] Offline queue with auto-flush on reconnect
- [x] PWA manifest, service worker, new SVG app icon

### Still relevant

- [ ] Ingest Edge Function for the iOS Shortcut, authorized by a per-book key
- [ ] Loading skeletons, empty and error states with retry on every page
- [ ] Accessibility pass: labels, focus rings, contrast, touch targets
- [ ] Lighthouse score of 95 or more for performance, accessibility and best practices
- [ ] README and setup guide for the current stack
- [ ] Owner check: was the Google Sheet data imported and the old vanilla app removed? (`main` has a "cleanup old app" commit)
- [ ] Phase 7 parity work (Part 5, Phase 7)

### Moved to the native app

The old Capacitor plan (SMS plugin, biometric lock, push, widgets, Quick Settings tile, share target with OCR, signed release) is now done natively in `android-native/`. Do not build it in Capacitor.

---

## Part 9. Feature parity with Axio

Note (2026-11-25): this table compares against the wrong Axio (Bytes Cove). The reference is the Indian Axio. Use Part 13.9 for the feature list.

Axio (`com.bytescove.axio`, Bytes Cove) is the reference app. Its store listing promises: financial runway, expenses that change over time, scenarios, assets and debts with multi-currency, tablet workspace, widgets, Quick Settings, device lock, local storage and optional cloud backup.

| Feature | Web app | Axio | Native app |
|---|---|---|---|
| Add expense with keypad, tags from notes | yes | yes | claimed done |
| Income tracking | no | yes | claimed done |
| Accounts and balances | no | yes | claimed done |
| Transfers between accounts | no | yes | not started |
| Recurring and autopay | yes | yes | entity only, no screen |
| Category and overall budgets | yes | yes | claimed done |
| Budget alerts | yes (cron) | yes (push) | not started |
| SMS and notification capture | no | yes | code exists, untested on device |
| Receipt OCR | no | yes | wrapper only, not wired |
| Email parsing | no | yes | not started |
| Duplicate detection | no | unknown | claimed done |
| Charts: pie, trend, pace, merchants | yes | yes | not started |
| Sankey, period compare, year in review | no | yes | not started |
| Runway, scenarios, planned expenses, assets | no | yes | not started |
| Multi-currency, custom month start | no | yes | not started |
| Offline-first | yes | yes | claimed done (Room + outbox) |
| Multi-device sync | yes | no | claimed done |
| Biometric lock | no | yes | done, verified 2026-12-09 on the emulator |
| Private mode, no cloud | no | yes | not started |
| CSV/JSON export, Drive backup | no | yes | not started |
| Widgets, Quick Settings, tablet layout | no | yes | not started |
| Web, desktop and iOS access | yes | no | through the web app |
| No ads | yes | no (free tier has ads) | yes |

Where Nivi wins: web and iOS access, multi-device sync, no ads, free forever.

---

## Part 10. Architecture

### Replaceable parts

Each capability sits behind an interface. A new implementation can replace the old one without touching the UI.

| Capability | Interface | Default | Possible swaps |
|---|---|---|---|
| Local database | Room DAOs | Room | SQLDelight |
| Remote database | `RemoteDatabase` | `KtorRemoteDatabase` (Supabase REST) | Firebase, own REST |
| Sync | `SyncEngine` | `SupabaseSyncEngine` (outbox + last write wins) | custom |
| Auth | `AuthProvider` | `SupabaseAuthProvider` | `LocalOnlyAuthProvider` (to build), Firebase |
| OCR | `OcrEngine` | ML Kit bundled | Tesseract, cloud OCR |
| SMS parsing | `SmsParser` | regex rules from JSON | ML model, remote rules |
| Notifications | to design | FCM | local only, UnifiedPush |
| Backup | to design | Supabase | Google Drive, local file |
| Exchange rates | to design | Frankfurter.app | ECB |

DI is the manual `AppContainer`. ViewModels get interfaces through the constructor. Hilt or Koin can replace it later.

### Sync design

- Every write goes to Room and adds an outbox row.
- Push: send outbox rows to Supabase (POST, PATCH, DELETE).
- Pull: fetch rows with `updated_at` newer than the last sync, then upsert into Room.
- Conflicts: the newer `updated_at` wins.
- Deletes are soft (`deleted_at`) so they sync.

### Database changes

The schema changes for the native app are three files in `supabase/migrations/`, run in order. Read them, do not copy them here.

- `001_native_sync.sql`: `accounts` and `capture_events` tables, `type`, `account_id` and `deleted_at` on `expenses`, sync columns on the catalog tables, triggers, row level security and sync indexes.
- `002_money_alerts.sql`: account details (bank, IFSC, UPI ids, card last 4, credit limit, bill and due day), `credit_scores`, notification title and body, `book_settings`.
- `003_money_types_investments.sql`: `kind` on categories (expense or income), `holdings` and `holding_transactions` for SIPs, FDs, RDs, bonds and more, transfer and review columns on `expenses`, `parse_rules`, `merchant_rules`, `capture_sources`.

The naming rules for every migration are at the top of 001. Follow them in any new file: plural snake_case tables, `<singular>_id` links, `*_at` for moments and `*_on` for dates, money as `numeric(12,2)` rupees, lowercase value lists with a CHECK, and on every synced table `id`, `book_id`, `created_at`, `updated_at`, `deleted_at`, a touch trigger, a `(book_id, updated_at)` index and an owner-only policy.

---

## Part 11. Risks, open problems and fix log

### Open problems

1. Done 2026-11-26. **The database password was public** in commit `d9cbfa0`. The owner changed it, so the copy in git history no longer works. Changed again 2026-12-05.
2. Done. The release upload path in `.github/workflows/android.yml` matches `app-release*.apk`.
3. **APK size**: 63 MB debug, kept on purpose (Part 3). Release needs R8.
4. **Code gaps** listed in Part 4.

### Risk register

| Risk | Severity | Plan | Status |
|---|---|---|---|
| Leaked DB password used by someone | Critical | Change the password | Done 2026-11-26, again 2026-12-05 |
| Release keystore lost | Critical | Back up in 2 encrypted places, never in git | Not created yet |
| Migration breaks live data | Critical | `pg_dump` backup first, test on a second free project | Backup script ready |
| No automatic DB backups on free tier | High | Manual `pg_dump` before each migration, CSV export after big changes | Script ready |
| DB backup connection fails (IPv6 route) | High | Use the Supabase pooler (IPv4) connection string | Open |
| SMS permission blocks Play Store | High | GitHub Releases only | Accepted |
| Two agents edit the same folder | High | Rule 24 | Rule added |
| ML Kit is closed source, blocks F-Droid | Medium | Swap to Tesseract behind `OcrEngine` if needed | Interface ready |
| Supabase free tier pauses | Medium | SyncWorker retries with backoff | Claimed done |
| Bank SMS formats change | Medium | Rules in JSON, move to remote config | JSON done |
| OCR misreads Indian receipts | Medium | Edit before confirm in review queue, collect samples | Review queue claimed |
| Kotlin 1.8 and KAPT are old | Medium | Plan a move to Kotlin 2.x + KSP when stable | Not started |
| Analyzing the Axio APK (REA) | Low | Only for reference, write own code | Noted |
| Google OAuth consent limits | Low | Testing mode allows 100 users | Fine |

### Fix log

| Date | Problem | Cause | Fix |
|---|---|---|---|
| 2026-11-24 | Build stopped: "Value '/tmp/jdk-17.0.12+7' given for org.gradle.java.home is invalid" | `gradle.properties` pointed at a Java folder from the old Fedora machine | Removed the line. Gradle uses `JAVA_HOME` (Java 21). Rule 3. |
| 2026-11-24 | 81 Kotlin compile errors in `PremiumComponents.kt`, `DashboardScreen.kt`, `Colors.kt` | Code was written for APIs that Material3 1.1.2 does not have, and never compiled | Rewrote the calls for 1.1.2, same function names and parameters. Rules 4, 7 to 15. |
| 2026-11-24 | Lint: "Could not find androidx.test:core:1.5.3" | That version does not exist | `core 1.5.0`, `rules 1.5.0`, `ext:junit 1.1.5`. Rule 5. |
| 2026-11-24 | Lint: 6 errors | System-only permissions requested, missing `uses-feature`, API 27 theme item | Fixed manifest and theme. Rules 16, 17. |
| 2026-11-24 | Gradle 8.4 download timed out | Java on the owner's Mac cannot reach `release-assets.githubusercontent.com`. `curl` can. | Downloaded with `curl` into `~/.gradle/wrapper/dists/gradle-8.4-all/56r6xik2f6skrm47et0ibifug/` |
| 2026-11-24 | Gradle cache and `local.properties` were tracked by git | Committed by mistake in `d9cbfa0` | Removed from git, added to `.gitignore`. Rule 21. |
| 2026-11-24 | Second build failed: "Timeout waiting to lock" | Another session built at the same time | Waited for it. Rule 6. |
| 2026-11-24 | DB password in docs in a public repo | Earlier agent wrote it into docs | Docs merged here without it. Password change still needed. Rule 20. |
| 2026-11-24 | 10 overlapping status docs that disagreed | Each agent started its own file | Merged into this file. Part 0. |

---

## Part 12. Environment, commands, key files, reference docs

### Environment

- Owner's machine: macOS, Java 21 (Temurin), Android SDK in `~/Library/Android/sdk`
- Earlier sessions ran on a Fedora Linux machine. Paths from it (`/tmp/jdk-*`, `/home/...`) do not exist on the Mac.
- Physical test device: `d79271a`, USB debugging on, currently disconnected
- Supabase project `isqvbtclykhixguxtlkd`, URL `https://isqvbtclykhixguxtlkd.supabase.co`
- Supabase anon key: in `app/build.gradle.kts`, public by design
- Database password: never in files. Set `SUPABASE_DB_PASSWORD` in your shell.

### Commands

```bash
# Build, test and lint (JAVA_HOME must be Java 21)
cd android-native
./gradlew assembleDebug test lint --no-daemon
# APK: android-native/app/build/outputs/apk/debug/app-debug.apk

# Check which library versions the build really uses
./gradlew :app:dependencies --configuration debugCompileClasspath

# Install and watch logs on the device
adb -s d79271a install -r app/build/outputs/apk/debug/app-debug.apk
adb -s d79271a logcat | grep -i nivi

# DB backup before any migration (needs psql)
./backups/backup_db.sh "$SUPABASE_DB_PASSWORD"

# Test the DB connection. URL-encode the password: @ is %40, $ is %24
psql "postgresql://postgres:<url-encoded password>@db.isqvbtclykhixguxtlkd.supabase.co:5432/postgres?sslmode=require" -c "SELECT 1"
```

### Known gotchas

- KAPT with Kotlin 1.8 on Java 21 needs the `--add-exports` flags in `gradle.properties`. They are set.
- Compose versions are set by hand in `app/build.gradle.kts`. Other libraries pull Compose UI and foundation up to 1.5.4.
- Room KAPT needs `javacOptions { option("-source", "1.8"); option("-target", "1.8") }`.
- Supabase REST uses PostgREST syntax: `?col=eq.value`, `gt.`, `lt.`, `order=`.

### Key files

```
.github/workflows/android.yml            CI: build, test, upload APK, lint
android-native/
  settings.gradle.kts                    plugin versions
  gradle/libs.versions.toml              version catalog (plugins only are used)
  gradle.properties                      JVM memory and AndroidX flags
  app/build.gradle.kts                   app module, R8, release signing from env vars
  app/src/main/AndroidManifest.xml       activity, OAuth deep link. No SMS or notification access (13.4)
  app/src/main/assets/                   sms_rules.json, notification_packages.json
  app/schemas/                           Room schema export, keep in git
  app/src/main/java/com/nivi/app/
    data/local/                          Room database, entities, DAOs, converters
    data/FinanceRepository.kt            login, expenses, catalog, budgets, sync (the one place screens write)
    data/MoneyStore.kt                   accounts, credit scores, notifications, settings (phone first)
    data/remote/Supabase.kt              auth (Google, email) and REST calls
    data/session/SessionStore.kt         the signed-in session
    automation/sms/SmsParser.kt          SMS parser (tested). Capture itself comes back in the helper app (M5)
    finance/                             Duplicates, InvestmentMath
    ui/shell/AppShell.kt                 tabs, top bar, overlays
    ui/components/                       Kit, WhenPicker, CategoryIcon, BankBadge
    ui/screens/                          Stats (HomeScreen.kt), Add, Search, My Money, Settings, sign-in, bell list
    ui/theme/Theme.kt                    colours, NiviType, Space, Radius, Motion
    work/                                SyncWorker, ReminderWorker, Notifier
    di/AppContainer.kt                   manual DI
    MainActivity.kt                      entry point, OAuth deep link
  app/src/test/                          parser, duplicates, investment math, money format tests
supabase/schema.sql                      base schema used by the web app
supabase/migrations/001_native_sync.sql  accounts and capture tables, applied 2026-11-26
supabase/migrations/002_money_alerts.sql  account details, credit scores, settings, applied 2026-11-26
supabase/migrations/003_money_types_investments.sql  income, transfers, holdings, SMS rules, applied 2026-11-26
backups/backup_db.sh                     pg_dump + CSV export
```

### Reference docs (kept separate)

- `docs/superpowers/plans/2026-11-21-native-android-master-plan.md`: the detailed native plan with TDD steps. Its status marks are old. This file wins when they differ.
- `docs/android-review.md`: full Android review by another session on 2026-11-24.
- `docs/SUPABASE_SETUP.md`: Supabase setup for the web app. The web app's setup screen links to it.

---

## Part 13. Roadmap v2: the approach to follow (owner direction 2026-11-25)

This part is the build approach for the next phase. Agents follow it as written. Do not pick a different approach without the owner. Lines marked "(agent call)" were chosen by an agent and the owner may change them. Everything else was decided by the owner.

### 13.1 Goal, in the owner's words

- "I want this app to be my financial tracker." Expenses, income, accounts and investments in one place.
- Expenses should log themselves from bank SMS and notifications.
- The UI must feel premium, with smooth transitions and animations, like the old web app.
- Have the useful features of Axio (the Indian app, formerly Walnut). Do not copy Axio's brand or look.

Anti-goals (a failure even if it works):
- Pay later, loans, credit offers or any lending.
- Ads, or selling data.
- A UI that looks like a default template.
- Asking users to turn off Play Protect on every update.

Correction: Parts 6 and 9 compare Nivi with a different app named "Axio" by Bytes Cove (runway, scenarios). The reference app is the Indian Axio. Part 13.9 lists its features. Runway and scenarios stay as nice-to-haves.

### 13.2 Decisions for this phase

| Area | Decision | Who |
|---|---|---|
| UI stack | Fully native Kotlin + Jetpack Compose. Rebuild every screen so it looks and moves like the old React web app (retired on 2026-12-04, kept in git history). | Owner |
| Web app | Stays fully editable for expenses (add, edit, delete) next to the native app. It is also the design reference. Old data stays in the database as it is. See 13.13. | Owner (2026-11-25) |
| Capture | Split into two APKs: the main app with no blocked permissions, and a small capture helper app. See 13.4. | Agent call |
| Toolchain | Upgrade to Kotlin 2.x, the Compose BOM and KSP before the UI rebuild. See 13.3. | Agent call |
| Login | Google sign-in through Supabase with PKCE in a Custom Tab. See 13.5. | Agent call |
| Tabs | Bottom bar with 3 tabs: Stats, Add, My Money, each an icon with a small name. Search opens from a bar at the top of Stats. Settings (from the avatar) and the bell list open from the top bar. Owner choice, 2026-11-25. | Owner |
| OCR and email | Build both after SMS capture works (milestone M5b). Remove the ML Kit dependency now and add it back with the OCR screen. | Owner |
| Money types | Every money row is an expense, income or transfer. Investment payments are expenses linked to a holding. Transfers between own accounts are not expenses. See 13.11. | Owner |
| Where settings live | Parsing rules, learned formats, account details and allowlists are saved in Supabase, not only on the phone. See 13.12. | Owner |
| Database | Stay on Supabase Postgres. See 13.14. | Agent call, owner asked |
| Investments | Holdings with terms, a tested calculator for FD, RD, bond and SIP, NAV fetch for mutual funds. See 13.8. | Owner asked, agent designed |

### 13.3 Work order (milestones)

Do them in this order. Each milestone ends with screenshots from the emulator and, when it touches capture or install, a check on a real phone. Record the result in Part 4.

1. **M0 Safety (owner + agent).** Change the leaked DB password. Back up the DB. Fix migration 001 first: its 11 `CREATE INDEX IF NOT EXISTS ON ...` lines have no index name, and Postgres needs a name with `IF NOT EXISTS`, so the file fails as written. Give each index a name. Make the capture dedup index unique per book: `(book_id, dedup_hash)`, not `(dedup_hash)` alone. Then test it on a second free Supabase project, then apply it to the live project.
2. **M1 Toolchain upgrade.** Kotlin 2.x with the Compose compiler Gradle plugin, the current stable Compose BOM, Material3 1.3 or newer, Room with KSP instead of KAPT, current stable AGP and Gradle. Delete the KAPT `--add-exports` hacks. Rewrite rules 7 to 15 in Part 1 for the new Material3 version. Build, test and lint must stay green. Why first: the redesign needs APIs that the 2023 versions lack (`SharedTransitionLayout`, predictive back, `PullToRefreshBox`), and supabase-kt also needs a newer Kotlin.
3. **M2 Design system and app shell.** Tokens, fonts, motion specs, top bar, bottom bar with pager, sheets, toasts (13.7). Fix the layout bugs in Part 4 on the way.
4. **M3 Real login and real data.** Google sign-in, load the owner's existing books and expenses from Supabase, sync works with RLS (13.5). Update the web app in the same milestone so both apps can edit safely (13.13).
5. **M4 Port the screens.** Add, Home, Search, Profile, Settings and the managers, screen by screen from the web app (13.6).
6. **M5 Capture split.** Capture helper app, hand-off to the main app, money types and learning (13.11, 13.12), review queue, tested with real bank SMS on the owner's phone (13.4).
7. **M5b Email and OCR.** Email receipt parsing, then the receipt camera screen with ML Kit added back.
8. **M6 Investments.** Calculator module with tests first, then migration 002, then screens, then SMS rules for SIP, FD and bonds (13.8).
9. **M7 Axio parity extras.** Bill and card due reminders, balance from SMS, insights, widgets (13.9).
10. **M8 Release.** Signing for both APKs, R8, GitHub Releases, Obtainium (Phase 7).

### 13.4 Install without the Play Protect block

**Version 1 decisions (Owner, 2026-12-18).** Build the capture helper next, before email. Reason: some banks no longer send SMS for small UPI payments, and payment apps still notify each one. The owner receives mostly on PhonePe and pays with several apps, so one shared reader handles every payment app, and messages it cannot read go to review to be tuned from real samples. The full version 1 design, with what is in and what waits for version 2, is in docs/superpowers/specs/2026-12-18-capture-helper-design.md. The helper's own install may hit the block below, so plan to install it once with a cable (`adb install`).

**The problem.** Google Play Protect's "enhanced fraud protection" blocks apps installed from a browser, chat app or file manager when they ask for `RECEIVE_SMS`, `READ_SMS`, `RECEIVE_MMS`, `BIND_NOTIFICATION_LISTENER_SERVICE` or accessibility service permissions. India is a pilot region. Google reads the manifest at install time, so asking for the permission later at runtime does not help. Every update is checked again.

**The approach: two APKs, same signing key.**

| APK | Application id | Holds | Update often? |
|---|---|---|---|
| Main app | `com.nivi.app` | All screens, data, sync, the SMS parser | Yes. Installs with no block. |
| Capture helper | `com.nivi.capture` (new Gradle module `:capture`) | `SmsCaptureReceiver`, `NotificationCaptureService`, a one-time SMS inbox import | Almost never. Owner allows it once. |

How they talk:
- The helper saves each raw message (sender, body, time, source, package name) in its own small Room table. It never parses. All parsing lives in the main app, so new bank formats ship with main app updates only.
- The helper defines a permission `com.nivi.permission.READ_CAPTURES` with `android:protectionLevel="signature"`. Its `ContentProvider` for captured messages requires that permission. Only apps signed with the same key can read it.
- The main app declares `<uses-permission android:name="com.nivi.permission.READ_CAPTURES"/>` and `<queries><package android:name="com.nivi.capture"/></queries>`.
- After saving a message, the helper sends an explicit broadcast with `setPackage("com.nivi.app")`, protected by the same permission. The main app then reads new rows, parses them and fills the review queue. The main app also reads on start and in a WorkManager job, in case a broadcast was missed.
- The main app marks rows as read through the provider. The helper deletes read rows after 30 days.

Privacy (agent call):
- The helper keeps only transaction-style messages. SMS: senders with an alphanumeric business id (like `AX-HDFCBK`), never personal phone numbers. Notifications: only packages in the allowlist that the main app writes into the helper's provider, so a new bank needs no helper update.
- The helper drops any message that looks like an OTP ("OTP", "one time password", "verification code") before saving.
- `raw_text` stays on the phone. Only parsed fields (amount, merchant, date, account hint, confidence) sync to Supabase. Change the `capture_events` sync payload to match. Rules learned from a message are saved in Supabase as patterns (13.12), so nothing the owner teaches is lost with the phone.

First-run SMS import (agent call):
- Import the last 90 days only.
- Before a draft enters the review queue, match it against existing expenses: same amount, date within 1 day, same account or merchant when known. A match is shown as "Probably already logged" and is not counted twice. This matters because the owner already typed expenses in the web app.

Rules:
- The main app manifest must never contain the blocked permissions above. Add a lint check or a unit test that reads the merged manifest and fails if it does.
- Both APKs must use the same keystore, for debug and release. A different key breaks the signature permission.

Onboarding in the main app:
- If the helper is not installed, Home shows a "Turn on auto-capture" card. It explains in plain words: download the helper, allow the install once, grant SMS, then grant notification access.
- On Android 13 and newer, notification access for a sideloaded app is a "restricted setting". The user must open App info for the helper, tap the menu, choose "Allow restricted settings", then grant access. Show these steps with screenshots.

Check on a real phone (the emulator may not have the pilot): install the main app from a browser download and confirm there is no block. Not yet known: whether an `adb install` or Obtainium install is also scanned. Test and record it.

Later, if other people will use it: publish on Google Play. Google allows SMS reading for "SMS-based money management" through a permissions declaration in Play Console, but it decides case by case. Play installs are never blocked by this sideload check.

### 13.5 Real login and real data

What is wrong today: `SupabaseAuthProvider.signInWithEmail` hands off to `LocalAuthProvider`, which makes up a random user id and fake tokens. The Google button only navigates. The owner's real account is a Google account (the web app uses `signInWithOAuth` with Google).

Approach: Supabase Google OAuth with PKCE in a Chrome Custom Tab, using the Ktor client that is already in the app (agent call). Why: no extra Google Cloud setup per signing key, and it is the same account flow as the web app. The native Credential Manager account picker is nicer, but needs an Android OAuth client per signing key SHA-1. Add it later.

Steps:
1. Make a random `code_verifier`. The `code_challenge` is base64url(SHA-256(verifier)).
2. Open `https://isqvbtclykhixguxtlkd.supabase.co/auth/v1/authorize?provider=google&redirect_to=com.nivi.app://auth/callback&code_challenge=<challenge>&code_challenge_method=s256` in a Custom Tab.
3. `MainActivity` receives `com.nivi.app://auth/callback?code=<code>`.
4. POST `/auth/v1/token?grant_type=pkce` with JSON `{"auth_code": "<code>", "code_verifier": "<verifier>"}` and header `apikey: <anon key>`.
5. Save `access_token`, `refresh_token` and `expires_at` in encrypted storage. Refresh with `grant_type=refresh_token` before expiry.
6. Every REST call sends `apikey: <anon key>` and `Authorization: Bearer <access_token>`. Without the user token, row level security returns no rows. Check `KtorRemoteDatabase` for this.
7. Supabase dashboard (owner): Authentication, URL Configuration, add `com.nivi.app://auth/callback` to the redirect URLs. Google is already enabled in Supabase.

After sign-in: fetch the user's books. If there is one, open it and pull its data, so the owner sees existing web expenses. If there is none, open BookSetup.

Remove "Skip for now" and the fake local sign-in until a real private mode (`LocalOnlyAuthProvider`) exists. Remove email/password from the login screen unless the owner asks for it.

### 13.6 Navigation and screens (mirror the old web app)

The old web app's shell, in its `src/components/layout/` folder (retired on 2026-12-04, kept in git history):
- `TopBar.tsx` with avatar (opens Profile) and settings.
- `BottomNav.tsx` with tabs Dashboard, Add, Search, a sliding active "pill" (spring, stiffness 500, damping 40) and arrow-key support.
- Swipe between tabs, `PullToRefresh.tsx` (spring, stiffness 180, damping 18, mass 1.2), `StackPage.tsx` for pushed pages, `Sheet.tsx` for bottom sheets, `Toast.tsx` with an Undo action.

Native version:

```
+--------------------------------------+
| [avatar]   Nivi       [settings] |  TopBar, blurs when content scrolls
|                                      |
|   HorizontalPager, one page per tab  |
|   swipe left or right to switch      |
|                                      |
+--------------------------------------+
|  Home    Add    Search    Invest     |  BottomNav, pill slides with a spring
+--------------------------------------+
```

- 3 tabs: Stats, Add, My Money (owner choice, 2026-11-25, replacing the first 4-tab version). Add stays a tab, as in the web app, because logging is the main job.
- Tapping a tab animates the pager. Swiping the pager moves the pill. One source of truth: the pager state.
- Pushed pages (Profile, Settings, Accounts, Budgets, Autopay, Categories, Sources, Payment modes, Review queue, Holding detail) slide in from the right and support predictive back.
- Edit an expense in a bottom sheet, as the web app does (`ExpenseSheet.tsx`). This replaces the broken `expense_edit/...` route.

Port these screens one by one. Read the web file first, then build the Compose screen with the same sections, order and behavior:

| Web file | Native screen | Must keep |
|---|---|---|
| `pages/Log.tsx` | Add tab | Big keypad first, category then source rails, paid-via rail, note to tags, "when" picker, save toast with Undo, haptic on key press, offline save |
| `pages/Dashboard.tsx` | Home tab | Hero card with budget ring, month KPIs, category pie, daily bars, pace versus budget line, 6-month trend, recent list (tap opens the edit sheet) |
| `pages/Analytics.tsx` | Search tab | Range presets, category chips, live search, summary stats, results list |
| `pages/Profile.tsx` | Profile page | Avatar, email, books, sign out, app version |
| `pages/Settings.tsx` + `CatalogSheet.tsx` | Settings page and managers | Theme, budgets, autopay, categories, sources, payment modes, capture helper status |

Bugs to fix while porting (from the emulator on 2026-11-25):
- The Dashboard balance card fills the whole screen. Its divider `Box`es use `fillMaxHeight()` inside a `Row` with no fixed height, and the column does not scroll. Use `IntrinsicSize.Min` on the `Row`, and make every tab content scroll.
- Status bar icons are dark on a dark background. Call `enableEdgeToEdge()` with dark-scrim settings in `MainActivity`.

### 13.7 Design system (Compose)

Copy the tokens from the old web app's `src/index.css` (retired on 2026-12-04, kept in git history). Do not invent new colors.

Colors:

| Token | Dark (default) | Light |
|---|---|---|
| bg | `#0A0C11` | `#F6F6F3` |
| surface | `#12151C` | `#FFFFFF` |
| surface2 | `#191D26` | `#F1F1EC` |
| surface3 | `#222734` | `#E8E8E2` |
| line | white at 7% | `#16181D` at 8% |
| text1 / text2 / text3 | `#F0F2F5` / `#9BA2AE` / `#5D6470` | `#16181D` / `#565D68` / `#8A919C` |
| brand | `#2CE0A7` | `#0C9F76` |
| onBrand | `#06281D` | `#FFFFFF` |
| danger | `#FF6369` | `#D33B45` |
| warning | `#FFB224` | `#B97A0A` |
| info | `#62A6FF` | `#256FD4` |

- Tints (brand, danger, warning, info) are the same color at 10 to 13% alpha.
- Dark mode has no card shadows. Depth comes from the surface steps. Light mode uses the soft shadows from `index.css` (`--shadow-card`, `--shadow-pop`, `--shadow-float`).
- One accent: brand. Danger is only for money out and errors.

Type:
- Space Grotesk for numbers and headings. Inter for everything else. Bundle both as font resources (both are open-source, OFL licence), so they work offline.
- Use tabular figures for money so digits do not jump while counting.
- At most 3 sizes per screen: display (amounts, 40 sp hero, 28 sp cards), title 17 to 20 sp, body 15 sp, caption 13 sp.
- Sentence case everywhere. No all-caps labels.

Shape and space:
- Card radius 20 dp, sheet radius 28 dp, chips and buttons fully round.
- Spacing scale: 4, 8, 12, 16, 24, 32, 48 dp. No other values.
- Prefer background steps over borders. Use `line` only where two surfaces of the same color touch.

Motion (the "premium" feel comes from here):
- Default easing `CubicBezierEasing(0.22f, 1f, 0.36f, 1f)`, the web app's `--ease-out`. Durations 150 ms (press), 220 ms (small moves), 300 ms (page and sheet).
- Bottom bar pill: `spring(dampingRatio = 0.9f, stiffness = 500f)`, matching the web spring of stiffness 500 and damping 40.
- Pull to refresh: `spring(dampingRatio = 0.6f, stiffness = 180f)`. Keep the spinner until sync really ends, then show "Synced".
- Press feedback: scale to 0.96 with the press spring, plus a light haptic on keypad and save.
- Amounts count up when a screen opens (300 ms). The budget ring fills with the same timing.
- Shared element: an expense row grows into its edit sheet (`SharedTransitionLayout`, after M1).
- Only one moment moves on its own per screen (the count-up). Everything else moves because the user did something.
- If the system animation scale is 0, skip all of these.

Icons: Lucide, like the web app. Use a Compose port of Lucide, or convert the SVGs to `ImageVector`. Then drop `material-icons-extended`.

Quality bar per screen: one primary action, label plus icon (not icon alone), text contrast at least 4.5:1, touch targets at least 48 dp, a screenshot from the emulator in both themes before it counts as done.

### 13.8 Investments

The owner wants SIPs, FDs and bonds tracked like the Stable Money app: enter details once, see the schedule of payouts and how the money grows, edit anything, and let SMS keep it up to date.

**Data model (Room, plus Supabase migration `002_investments.sql`, additive only):**

`holdings`
- `id`, `book_id`, `type` (`MF`, `FD`, `RD`, `BOND`, later `STOCK`, `PPF`, `NPS`, `GOLD`)
- `name`, `institution` (bank, AMC, issuer, or the platform like Stable Money), `reference` (folio, FD number or ISIN)
- `status` (`ACTIVE`, `MATURED`, `CLOSED`), `notes`
- `terms` as JSON with a `version` field, parsed into Kotlin sealed classes (agent call: one table is simpler than one table per type, because the terms differ a lot)
- `created_at`, `updated_at`, `deleted_at`, `sync_status`

Terms per type:
- FD: `principal`, `rate_bps` (750 means 7.50%), `compounding` (none, monthly, quarterly, half-yearly, yearly), `payout` (cumulative, monthly, quarterly, half-yearly, yearly), `start_date`, `maturity_date`, `tds_applies`
- RD: `instalment`, `rate_bps`, `start_date`, `months`, `instalment_day`
- Bond: `face_value`, `units`, `purchase_price`, `purchase_date`, `coupon_bps`, `coupon_frequency`, `first_coupon_date`, `maturity_date`, `isin`, `rating`, `tds_applies`
- MF: `scheme_code` (AMFI code), `plan` (direct or regular), `folio`, `sip_amount`, `sip_day`, `sip_start_date`

`holding_transactions`
- `id`, `holding_id`, `kind` (`INVEST`, `SIP_INSTALMENT`, `INTEREST_PAYOUT`, `COUPON`, `PRINCIPAL_RETURN`, `REDEMPTION`, `FEE`, `TDS`, `VALUE_UPDATE`)
- `date`, `amount_paise`, `units_micro` (units times 1,000,000, for mutual funds), `price_paise`
- `source` (`MANUAL`, `SMS`, `IMPORT`), `capture_event_id`, `note`
- `expense_id`: the matching expense row when this money left a bank account (13.11)

`nav_cache`: `scheme_code`, `date`, `nav_micro`. Filled daily by a WorkManager job from AMFI's free NAV file (`https://www.amfiindia.com/spages/NAVAll.txt`).

**Projected versus actual.** The payout schedule is computed from the terms every time. It is never stored. Real events are rows in `holding_transactions`. When a real row falls within 7 days of a projected payout of the same kind, the real row replaces it on screen. "Edit this payout" saves a real row. So everything stays editable, and the projection keeps working for future dates.

**Built (2026-12-02).** Money tab, Investments card: totals, one row per holding with its next payout or next SIP. The sheet adds or edits an FD, RD, bond or SIP with a live preview and the payouts ahead. Phone table `holdings` (Room version 5) syncs with `holdings` from migration 003, so no new SQL is needed. Terms keys are in `finance/Holdings.kt`. Not built yet: SMS rules.

**CAS import (owner decision 2026-12-02).** CAMS and KFintech email a free Consolidated Account Statement: every fund under the owner's PAN with units and each SIP, whatever app bought it. It is a PDF locked with a password the owner sets when asking for it (AMFI's CAS page links both request forms, MFCentral also has it). Plan:
- The owner picks the PDF with Android's file picker (no storage permission) and types the password. The password and the PDF are never saved or uploaded.
- The phone reads the PDF text with a PDF library (a new dependency, pick one with a free licence) and finds each fund's ISIN, units and the statement date.
- ISIN maps to the AMFI scheme code through `NAVAll.txt` (its second and third parts are ISINs). Each matched holding gets `scheme_code`, `units_micro` and `units_on` = statement date. A fund with no holding yet is offered as a new SIP holding.
- Show what was found before saving, with Save and Cancel.
- Tests use made-up statement text only. Never commit a real CAS: it holds the owner's PAN and money.
- Other free path, not picked: Zerodha's personal API (free since March 2025) covers only Zerodha and needs a login each day.

**Built (2026-12-02, CAS import).** Investments card, "Import funds from a CAS statement": file picker (PDF only), password box, then a list of funds found with what will happen to each, then Save with Undo. The PDF is read with pdfbox-android (Apache 2.0) in `data/CasReader.kt`. `finance/Cas.kt` reads the detailed CAS text (patterns from casparser 1.4.1, MIT): ISIN, closing units, cost, and the latest "NAV on" date as the statement date. The same fund in two folios adds up. Funds with 0 units are left out. A fund is matched by ISIN to the AMFI list. A matched holding gets `scheme_code`, `units_micro` and `units_on`. A new fund is added as a mutual fund with no SIP, and its cost goes to `invested_before`. A statement older than the units already saved does not change them. A fund not in the AMFI list is skipped. The summary CAS (a table with no ISIN lines) finds nothing and says to ask for the detailed one. The fund form now saves a fund with units and no SIP, and keeps `invested_before`. Not built: cost for an existing SIP holding (its invested amount stays the SIP sum, so a lump sum bought before the SIP is missing from it), splitting a fund's IDCW payout and reinvest ISINs (both map to one AMFI code, the second overwrites the first).

**Built (2026-12-02, part 2).** Phone table `holding_transactions` (Room version 6) syncs with the live table from migration 003. In the sheet, a projected payout due by today plus 7 days can be tapped to mark it received, with Undo. A received row within 7 days of a projected one replaces it (`Holdings.rows`). The list shows the last month onward, older received rows only add to "Received so far". A fund can be picked from AMFI's daily NAVAll.txt (cached a day in the app's files) and given units held. Fund value is units times NAV (SIPs after the day the units were typed count at cost), then the typed current value, then the amount invested. Gain is hidden when neither a price nor a typed value is known. The last payout of an FD or bond is saved as `principal_return`. One received payout per holding per day. Undo of a holding delete brings its received payouts back. Funds show gain and a yearly return (XIRR), hidden until the first SIP is a year old or when `invested_before` is set. Not built: editing the received amount (TDS cuts), `units` and `price` on transactions, `account_id`.

**Calculator module.** New pure Kotlin module `:finance-engine` with no Android code, built test-first with JUnit. Money is `Long` paise. Rates are basis points. Do the math in `BigDecimal` and round half-even to paise only at the end.

- FD cumulative: maturity = P x (1 + r/n)^(n x years), with n from compounding. Example: P = 1,00,000, r = 7.5%, quarterly, 1 year. 100,000 x 1.01875^4 = 1,07,713.59. Interest is 7,713.59.
- FD tenure under 6 months: simple interest, P x r x days / 365. This is common bank practice. Keep it editable, because banks differ.
- FD quarterly payout: P x r / 4 each quarter. For 1,00,000 at 7.5% that is 1,875.00 per quarter. Monthly payout: many banks pay a discounted figure, so show the formula result and let the user correct it once. Later payouts follow the corrected value.
- RD: each instalment compounds quarterly until maturity. Total = sum of every instalment's maturity value.
- Bond coupon per period = face value x units x coupon rate / frequency. Example: 10 units of 10,000 face at 10.5% paid monthly gives 100,000 x 0.105 / 12 = 875.00 per month. Schedule: from the first coupon date, step 12 / frequency months until maturity, then add the principal. Show yield to maturity (Newton's method on the purchase price) and TDS when it applies.
- MF: invested = sum of instalments. Current value = units x latest NAV. Return = XIRR over all cash flows.
- Every formula gets a test with the worked example above and with edge cases: leap year, maturity on a holiday, a month with 31 days, zero rate.

**Screens.**
- Invest tab: net worth strip (accounts plus holdings), invested versus current value, gain and XIRR. An "Upcoming money" timeline for the next 90 days (payouts, maturities, SIP debits). Holdings grouped by type.
- Holding detail: terms card, value chart, payout schedule table (projected rows in text2, real rows in text1 with a check), "Mark as received", edit.
- Add holding: pick a type, then a short form with smart defaults (quarterly compounding for FD, monthly SIP day from the start date).

**SMS for investments.** New parser rules in the main app, marked `kind = INVESTMENT`:
- SIP and purchase confirmations from the CAMS and KFintech registrars and from fund houses: amount, scheme, units, NAV, folio.
- FD booking, interest credit and maturity credit SMS from banks.
- Coupon credits that mention an ISIN or a bond name.

A parsed investment SMS goes to the review queue with a suggested holding (matched by folio, ISIN, FD number, or amount and date). "Add to this holding" saves a `holding_transactions` row. A new holding is never created without the user. Auto-attach is allowed only when the folio or ISIN matches exactly.


**Cannot be done:**
- Stable Money and similar platforms have no public API, so their data cannot be pulled. Enter it by hand, and SMS fills in payouts.
- Account Aggregator, India's official data-sharing system, could fetch FD and fund data automatically, but only a regulated entity can use it. Not for a personal app.
- Interest figures can differ from the bank by a few rupees because each bank rounds its own way. The edit feature covers this.

### 13.9 Indian Axio features to match (no lending)

Owner request: everything useful in Axio except pay later and credit. Check each item in the live Axio app before building and correct this list.

- [ ] Automatic expense tracking from bank and UPI SMS (13.4)
- [ ] Bank balance from the latest SMS per account
- [ ] Credit card tracking: spend, bill amount and due date from SMS, reminders before the due date
- [ ] Bill reminders for recurring bills found in SMS (electricity, phone, broadband)
- [ ] Merchant-based auto category, which learns from user corrections
- [ ] Monthly budget with alerts (already in the web app)
- [ ] Insights: month versus last month, top merchants, unusual spends
- [ ] Spends by account and by payment mode (UPI, card, cash)
- [ ] Home screen widget: today's spend, quick add
- [ ] Excluded on purpose: pay later, loans, credit score offers, ads

### 13.10 Risks for this phase

| Risk | What to do |
|---|---|
| Toolchain upgrade breaks the build for days | Upgrade in small steps: Kotlin and Compose first, then KSP for Room, then AGP. Keep build, test and lint green after each step. |
| Helper and main app signed with different keys | Read both keystores from one Gradle signing config. Add a CI check. |
| The sideload block also hits the main app | Unit test on the merged manifest (13.4). Test a browser install on a real phone. |
| Sync shows no data after login | Send the user's bearer token, not only the anon key (13.5 step 6). Apply migration 001 first. |
| Finance math is wrong | Tests first with real examples. Show "projected" clearly until a real payout confirms it. |
| UI drifts from the web app | Compare screenshots side by side with the web app for every ported screen. |

### 13.11 Money types: expense, income, transfer, investment

Owner rules (2026-11-25):
- Money that leaves the owner's bank for someone else's bank is an **expense**.
- Money moved between the owner's own accounts is a **transfer**. It is not an expense and not income.
- Money paid into an SIP, FD, RD or bond is an **expense** and is also recorded against the **holding**. It counts in monthly spend. Insights get a filter "Hide investments" so the owner can see spend with and without them.
- When the app is not sure which type a message is, it asks, and saves the answer with a note.

Data (in migration 002, additive):
- `expenses.type` allows `expense`, `income`, `transfer`.
- New nullable columns on `expenses`: `to_account_id` (for transfers), `holding_id` (for investment payments), `needs_review` (boolean), `review_reason` (text).
- An investment payment is one `expenses` row (type `expense`, category "Investments", `holding_id` set) plus one `holding_transactions` row that points back to it with `expense_id`. Deleting one asks about the other.
- Net worth uses account balances plus holding values. It never adds up expense rows, so the same money is not counted twice.

How a captured message gets its type:
1. Money in or out comes from the SMS words (debited, credited, sent, received).
2. If the other side matches one of the owner's own accounts (13.12: last 4 digits, UPI id or card), suggest **transfer**.
3. If a debit and a credit of the same amount on two own accounts land within 24 hours, pair them as one **transfer** and show it once.
4. If the merchant or text matches a holding (AMC, registrar, folio, FD number, bond ISIN), suggest **expense + holding**.
5. Otherwise use the learned rules (13.12), then the default: debit is expense, credit is income.
6. If a step was a guess, set `needs_review` with a plain reason, like "Is this your own account?" The review queue asks one short question with buttons, plus an optional note.

### 13.12 Bank accounts, learning unknown formats, and where rules are saved

**Bank account details.** `accounts` gets new nullable columns: `bank_name`, `account_number`, `ifsc`, `branch`, `customer_id`, `account_holder`, `upi_ids` (text array), `card_last4` (text array). All editable. Screens show the account number masked (last 4) with a tap to reveal.

Can these be fetched for free, like payment apps do?
- No. UPI apps get your account list through NPCI's UPI system, which needs a licence. Account Aggregator also needs a licence (13.8). There is no free way.
- What the app can do for free: look up bank and branch from the IFSC with Razorpay's free IFSC API (`https://ifsc.razorpay.com/<IFSC>`, open data). And suggest new accounts from SMS: when messages mention an unknown "A/c XX1234", offer "Add account ending 1234?".

**Learning unknown SMS formats.** When a message cannot be matched to an account, payment mode or category, the app flags it in the review queue. The owner answers once, for example "this format is HDFC savings, paid by UPI". The app then saves a rule and uses it for every future message that matches.

New tables (migration 002, all with `book_id`, `updated_at`, `deleted_at`, RLS by `owns_book`):
- `parse_rules`: `sender_pattern` (like `*HDFCBK`), `body_pattern` (the message with the numbers and names turned into placeholders), `direction`, `account_id`, `payment_mode_id`, `category_id`, `type`, `created_from_capture_id`, `hit_count`, `last_used_at`. User rules are checked before the built-in rules in `sms_rules.json`.
- `merchant_rules`: `merchant_pattern` (normalised merchant name), `category_id`, `source_id`, `type`. Saved whenever the owner changes the category of a captured expense.
- `capture_sources`: which SMS senders and which notification apps to capture, with on/off. The main app sends this list to the capture helper.

**Saved in the database, not only the phone (owner rule).** Rules, learned formats, account details, capture source lists and review answers all sync to Supabase like other tables, through the outbox. A new phone signs in and gets everything back. Only the raw message text stays on the phone (13.4, privacy).

### 13.13 Web app as a second editor

The owner will add, edit and delete expenses on the web too. Old rows stay as they are. New features use the new columns. The web app needs these changes in M3, before the phone writes income or transfers:
- Delete becomes soft delete: set `deleted_at` instead of `DELETE` (the old web app's `src/hooks/data.ts` did a hard delete). Otherwise a web delete never reaches the phone.
- `expense_details` and every web query filter `deleted_at is null`.
- Spend totals, charts and the `pg_cron` budget alerts count only `type = 'expense'`. Income shows separately. Transfers are hidden from spend.
- The web add and edit sheet gets a type switch (expense, income, transfer) and an account picker.
- Every write must change `updated_at`. Today the `touch_updated_at` trigger is only on `books`, `expenses` and `autopay` (checked in `supabase/schema.sql`). Migration 002 must add it to `categories`, `sources`, `payment_modes`, `budgets` and every new table. Without it, edits to those tables never sync.
- Investments, rules and the review queue stay phone-only for now. The web shows them read-only later.

### 13.14 Is a relational database right for this?

Yes. Stay on Supabase Postgres. Do not switch.
- This data is made of linked records: accounts have expenses, holdings have transactions, rules point to accounts. That is exactly what relational tables and foreign keys are for.
- The parts that differ per type (FD terms versus bond terms) go in a `jsonb` column, so Postgres also covers the flexible part.
- Postgres can do the math checks too: sums, date ranges and per-book security with RLS, which the app already uses.
- The free tier is enough for one person for years. Size to watch: 500 MB database. Expense rows are tiny.
- Switching to a document database (like Firestore) would lose foreign keys and joins, and would mean rewriting both apps. No gain.

### 13.15 Progress log

**2026-11-25, done and verified on the emulator (Pixel, Android 16) with screenshots:**
- [x] M0 (agent part): migration 001 fixed. Index names added, dedup unique per book, `updated_at` and `deleted_at` added to `capture_events`, touch triggers for 6 tables, policies safe to re-run. Not run against Postgres yet (no local Docker).
- [x] M1 toolchain: Kotlin 2.3.20, AGP 8.13, Gradle 8.14.3, Compose BOM 2026.01.01, Room 2.8.4 with KSP, Ktor 3.3.3. KAPT hacks and the `/tmp` Java path are gone. ML Kit, CameraX, Coil, RxJava, paging and the unused OCR wrapper removed. Debug APK went from 63 MB to 25 MB.
- [x] M2 design system and shell: tokens from the web app, Space Grotesk and Inter bundled, top bar, swipeable 4-tab pager, bottom bar pill on a spring that follows the swipe, toasts with Undo at the top, pull to refresh, correct status bar colors, light and dark themes.
- [x] M3 login code: Google sign-in through Supabase with PKCE in a Custom Tab. Redirect is `com.nivi.app://auth/callback` since the rename on 2026-12-04. The owner adds it to the Supabase allow list. Checked: Supabase answers the authorize request with a 302 to Google. Not checked: the full round trip on a real phone.
- [x] M3 sync: `data/FinanceRepository.kt` pulls categories, sources, payment modes, budgets and all expenses (paged by 1000) and mirrors them in Room. New and edited expenses are pushed at once. Deletes are hard deletes on the server for now, the same as the web app.
- [x] M4 screens: Home (budget ring, month total count-up, daily bars, spend by category with budget bars, 6-month trend, recent), Add (keypad, when, category, source, paid via, note with #tags, Undo), Search (live search, ranges, category filter, totals), edit sheet (edit, delete, Undo), Profile (sync status, theme, sign out).
- [x] M6 part: `finance/InvestmentMath.kt` with FD cumulative and payout, RD, bond coupons, XIRR. 8 unit tests with the worked examples pass.
- [x] Tests: `MoneyInputTest` (keypad rules, paise, tags) and `InvestmentMathTest` pass. Lint passes.

**Changes from the plan (deviations):**
- Sync pulls the whole book each time instead of only changes, because the live database has no `updated_at` or `deleted_at` on most tables until migration 001 is applied. Switch to deltas after that.
- Deletes are hard deletes on the server until migration 001 is applied. This matches the web app, so both stay in step.
- Native income and transfers wait for migration 002, because the live `expenses` table has no `type` column yet. The Add screen logs expenses only, like the web app.
- The web app needs no change yet: the native app writes the same columns. Do 13.13 together with migration 002.
- Home shows spend by category as bars, not a pie. (The pace line was added on 2026-11-25, see 13.16.)
- Investments are a placeholder card in My Money until the investment tables and screens are built.
- Category, source, payment mode and budget managers are not ported yet. Edit them in the web app for now.

**Next, in order:**
1. Done 2026-11-26: password changed, expenses backed up, migrations 001 to 003 tested and applied.
2. Owner: install the debug APK on the phone, sign in with Google, check your web data appears. If the browser stays open after sign-in, add `com.nivi.app://auth/callback` in Supabase (Authentication, URL Configuration).
3. Done 2026-11-25, see 13.16.
4. Agent: M5 capture helper app and review queue (13.4, 13.11, 13.12). Needs phone testing.
5. Agent: migration 003 (money types, rules, holdings) and the Invest screens on top of `InvestmentMath`. Account details moved to migration 002.

### 13.16 Owner feedback round 2 (2026-11-25)

The owner reviewed the emulator build and asked for ten changes. All are built and checked on the emulator, except where noted.

| # | Ask | What was built | Where |
|---|---|---|---|
| 1 | Bottom bar with symbols | Three tabs, each an icon with a small name under it: Stats, Add, My Money | `ui/shell/AppShell.kt` |
| 2 | Search inside Home, Home renamed | Home is now Stats. A search bar sits at the top of Stats and opens a full search screen with a back arrow and the keyboard up | `ui/screens/HomeScreen.kt`, `SearchScreen.kt` |
| 3 | Missing charts | Pace chart (running total against the budget line, or against last month when there is no budget, plus the month end forecast), 6 month bars with amounts, and pattern cards: sources inside each category (Online and Offline), day of week, paid via, paid from | `HomeScreen.kt` |
| 4 | Bad date, money sources | Date and time picker. A "Paid from" rail with the user's accounts (bank, card, wallet, cash) and an "Add account" chip | `AddScreen.kt`, `ui/components/WhenPicker.kt` |
| 5 | My Money tab, cards, CIBIL | Accounts with bank details, card usage this bill cycle against the limit, credit score history with a chart, a monthly reminder day, and an investments placeholder | `MoneyScreen.kt`, `work/ReminderWorker.kt` |
| 6 | Date and time picker like the old app | Same picker as 4, also in the edit sheet. Future dates are blocked | `WhenPicker.kt`, `ExpenseUi.kt` |
| 7 | Duplicate warning | Weighted score, see below. Warns at 75 or more, the user decides | `finance/Duplicates.kt`, `DuplicatesTest.kt` |
| 8 | Bell with notifications | Bell with an unread count. List with mark read, mark all read, delete with Undo. Budget alerts and the credit score reminder land here and also as phone notifications | `InboxScreen.kt`, `data/MoneyStore.kt`, `work/Notifier.kt` |
| 9 | Back as a symbol | A back arrow icon on every inner screen | `ui/components/Kit.kt` `BackBar` |
| 10 | Online and offline per category | Already filtered by category. Demo data now has sources, and the patterns section charts them | `AddScreen.kt`, `HomeScreen.kt` |
| 11 | Required fields marked | Red star on When, Category, Where (when the category has sources) and Paid via. The Save button names the missing field | `AddScreen.kt` |
| 12 | Settings like the old app | Account, Books (switch and create), Budgets, Autopay, Categories, Sources, Payment modes, Sync, Appearance, Sign out. Profile is merged into it | `SettingsScreen.kt` |

**Duplicate score.** Each fact has a weight. The total is 0 to 100.

| Fact | Weight | Full credit | Partial credit |
|---|---|---|---|
| Amount | 35 | within 1 rupee or 1 percent (97.63 typed as 98) | half within 5 percent |
| Time | 30 | within 5 minutes | 0.85 within 30 min, 0.7 within 1 hour, 0.3 within 2 hours, 0.1 within 6 hours, 0.05 within a day |
| Category | 15 | same | half when one side is unknown |
| Paid via | 10 | same | half when one side is unknown |
| Source | 5 | same | half when one side is unknown |
| Account | 5 | same | half when one side is unknown |

Different amounts, or more than a day apart, always score 0. Worked example: SMS says 97.63 at 11:50 on Transport by UPI from HDFC. The user types 98 at 11:00, Transport, UPI, Uber. Score is 35 + 21 + 15 + 10 + 2.5 + 2.5 = 86, so the app warns. Two 20 rupee teas three hours apart score 73, so it does not. When SMS capture lands (M5), it uses the same function before it saves.

**Credit score facts (checked 2026-11-25).**
- CIBIL gives one free full report a year on cibil.com. Many bank and credit apps show a free score more often.
- There is no free bureau API for a person. Bureau APIs need a business licence. So the score is typed in by hand.
- RBI made lenders report to bureaus every 15 days from January 2025. Later rules move toward weekly updates in 2026, and sources disagree on the exact dates. So there is no single "update day". The app reminds once a month on a day the user picks (default the 1st, can be off).

**Where the new data lives.** Accounts, credit scores, notifications and settings are saved on the phone first and uploaded by sync. They need migration 001 (accounts) and the new `supabase/migrations/002_money_alerts.sql` (account details, `credit_scores`, notification title and body, `book_settings`). Until those run, the rows wait on the phone as pending and sync skips only those tables. Expenses send `account_id` only after the server has it, so expense sync never breaks before 001.

**Deviations.**
- Migration 002 now holds the money and alerts tables. Money types, parse rules, merchant rules, capture sources and holdings move to migration 003.
- The Settings managers write straight to Supabase, the same as the web app, so they need the internet. Demo mode changes only the phone copy.
- Autopay is managed from the phone, but the web app still does the monthly logging. The phone does not log autopay yet.

**Known gaps.**
- Room wipes the phone database only when upgrading from schema version 1. From version 2 on, every schema change needs a Migration or AutoMigration, or the app stops at start (by design, so data is never lost silently). A migration test with `MigrationTestHelper` is still missing.
- Sign out clears the phone database, including rows still waiting for migration 002. Warn before sign out when anything is pending.
- The Settings budget sheet uses one alert percentage for all budgets, like the web app.

### 13.17 Future: share expenses with a partner (not built)

The owner wants to share their expense book with one person (for example a partner), see what that person shares back, and stop sharing at any time. Plan only. Build after M5.

**What the owner sees.**
- Settings gets a "Sharing" section with two lists: "Shared with" (people who can see my expenses) and "Shared with me" (people whose expenses I can see).
- Invite by link or by the other person's email. The link opens the app (or the web app) and asks the other person to accept.
- Opening a "Shared with me" entry shows that person's Stats, list and search, read only. No add, edit or delete.
- The owner of a book can turn sharing off at any time. Access ends at once, on the next request.

**"Seen" notifications, with a one hour quiet window.**
- When I open her shared view, she gets one notification: "<viewer name> looked at your expenses".
- If I open it again within one hour of the last notification, no new notification is sent. After an hour, the next open sends one again. So 10 opens in one hour give one notification.
- Her sharing screen also shows "Last seen: today, 9:20 pm" for each viewer.
- How: a `share_views` row per (share, viewer) with `last_seen_at` and `last_notified_at`. On open, set `last_seen_at = now()`. If `last_notified_at` is null or older than one hour, set it to now and insert a notification for the book owner. Do this in one Postgres function (`record_share_view`) so two quick opens cannot both send one.

**Data model (migration, later).**
- `book_shares`: `id`, `book_id`, `owner_id`, `viewer_id` (null until accepted), `invite_email`, `invite_token` (random, single use, expires in 7 days), `status` (pending, active, revoked), `created_at`, `revoked_at`.
- `share_views`: `share_id`, `viewer_id`, `last_seen_at`, `last_notified_at`.
- RLS: change `owns_book(book_id)` reads into `can_read_book(book_id)`, which is true for the owner or for a viewer with an active share. Writes stay owner only. This is the main risk: one wrong policy leaks data, so test it with two real accounts before release.
- Notifications for the owner go into the `notifications` table of the owner's book. The phone shows them through the normal bell and sync. Push to a closed app needs Firebase Cloud Messaging, which is a separate decision.

**Open questions for the owner, ask before building.**
- Share everything, or let the owner hide some categories or notes from the viewer?
- Should the viewer also see My Money (accounts, cards, credit score), or only expenses?
- Two way by default, or each person shares separately?


### 13.18 Later polish (owner direction 2026-11-25)

Done since 13.16:
- Add tab in three parts: the amount stays fixed on top, only the options scroll, the keypad stays at the bottom. Date and time is a small pill on the right of the first label (Category, Source or From), so it never covers an option.
- Credit score: a larger chart with score lines and dates, plus a history list. Tap a reading to edit its score, bureau, date or note, or delete it with Undo.

Planned, start after the logo and other polish are done:
- **Sign-in screen.** Full white background (dark theme: the app background), all text and the Google button at the bottom of the screen, like now. The empty space above gets one smooth animation that runs forever, for example slow drifting shapes in the brand green or rupee notes floating up. Rules: it must loop with no visible jump, stay smooth at 60 fps on a mid-range phone, stop when the screen is off or the app is in the background, and fall back to a still picture when the phone has "Remove animations" turned on. Build it with Compose Canvas and an infinite transition, not a video or a Lottie file, to keep the app small.
- **Discard guard on sheets.** Swiping a sheet down, tapping outside it or pressing Back with unsaved edits should ask "Discard changes?". Today the edits are lost.

### 13.19 Owner decisions round 3 (2026-11-25)

Built:
- Email and password sign in, create account, forgot password and "set a new password" screens. Google sign in stays. All on the bottom-aligned sign-in screen.
- Account types explained in the add account sheet. "Cash" is now "Cash in hand".
- Credit score reminder day moved to Settings, under Reminders.
- Bank badges: each account shows a round badge in its bank's colour with short letters (HD for HDFC, PT for Paytm). No logo files, because logos are the banks' trademarks and this repo is public. Owner chose this over fetching or bundling real logos.
- Changed by the owner on 2026-12-05: real logos now live in a private Supabase bucket (migration 005), never in the repo. Migration 006 holds the list of 63 banks, and `supabase/upload-bank-logos.sh` uploads the logos. The letter badge stays as the fallback.
- Older credit scores: the add score sheet takes any past date, with a hint on how to jump years.

Owner setup needed in Supabase for email sign in:
- Authentication, Providers, Email: enabled. Decide whether "Confirm email" stays on. When it is on, a new account must open the email link first.
- Authentication, URL Configuration: `com.nivi.app://auth/callback` must be in the redirect list. The confirm and reset emails link back to it.
- The reset link only works when opened on the same phone that asked for it, because that phone holds the matching code.
- An account first made with Google can add a password through "Forgot password". Not tested yet.

Next feature: income tracking (owner said yes, full version):
- Data: expenses get `type` (expense, income, transfer) from 13.11. Income has its own source list: Salary, Freelance, Business, Interest, Dividends, Refund, Cashback, Rent received, Gift, Other. User can add more. "Received into" points at an account.
- Add tab: an Expense or Income switch at the top. Income hides "Where" and "Paid via" and shows "Source" and "Received into".
- Stats: money in against money out each month, savings rate (in minus out, divided by in), income by source, a 6 month in and out chart.
- SMS: a "credited" message suggests income in the review queue (the parser already tells credit from debit). Credits from the owner's own accounts are transfers, never income (13.11). Refunds can link back to the expense they reverse.
- Web app: shows the same type field and filters (13.13).
- Needs migration 003 (the `type` column and income sources). Colour rule: income amounts show in the brand green with a plus sign, expenses stay in plain text.
- Built 2026-12-01 (plan `docs/superpowers/plans/2026-12-01-income.md`). Phone: Expense or Income switch on Add, "Edit income", Spending and Income lists in Settings, Categories, and a Stats card with in, out, saved, the savings rate, 6 months of paired bars and this month's income rows. Phone database version 3 adds `kind` to categories, with a migration test.
- Migration 004 (`supabase/migrations/004_income_safe_totals.sql`) limits the `expense_details` view and the daily budget alert to `type = 'expense'`. The web app reads only that view, so it keeps showing spending alone. The owner runs 004 before logging real income.
- Not built yet: income in Search and the Recent list, the web type switch, SMS credit suggestions, refunds linked to their expense.

### 13.20 Owner feedback round 4 (2026-11-26)

- Search: the date capsules are gone. A filter button sits beside the search bar and shows how many filters are on. It opens a popup in the middle of the screen with dates (quick picks or a from and to range), categories, sources, payment modes, accounts and an amount range. Nothing changes until "Show N expenses" is pressed. Back or Cancel keeps the old filters. A source name used by two categories shows its category, like "Online (Food)".
- Sync message: the top capsule says "Syncing…" with a spinner for as long as the real sync takes, then turns into "Synced" or the error. It stays at least 0.7 s so a fast sync does not flash by. Pull to refresh and the Settings Sync card both use it.
- Credit score chart: tap or slide to pick a reading. A bubble shows the score, the change from the last reading, the bureau, the date and the note. Readings with a note have a ring. Sliding on the chart does not switch tabs.
- Migration 003 written. 001 and 002 were checked against the naming rules (account types `credit_card` and `wallet` match the app, capture source column is `channel`). All three were applied to the live project on 2026-11-26.
- Not done yet: a migration test for the phone database (`MigrationTestHelper`), a sync test against a real server, and income screens (need 003 live).

### 13.21 Installing and updating the APK (2026-11-26)

**Updates.** Android installs a new APK over the old one only when both are signed with the same key. Otherwise the owner must uninstall first, which deletes rows still waiting on the phone. CI builds an APK on every push to `main` and attaches it to a GitHub Release when one is published. Without the 4 signing secrets (Phase 1 in `docs/android-review.md`), CI builds `app-release-unsigned.apk`, and Android refuses to install an unsigned APK at all.

**Play Protect.** The main app now asks only for internet, network state and notifications, so the SMS rule in 13.4 should not apply. The owner still sees a block. The exact message is not known yet, and it decides the fix:
- A warning with "Install anyway" or "More details": Play Protect does not know the app or its signer. Signing every build with the one release key builds trust over time. "Send app for scanning" in the same dialog lets Google check it.
- A hard block with no install option: needs the exact text before any fix.
- Long term, the clean path is Google Play internal testing (one-time developer fee). Installs and updates come from the Play Store and are never blocked. Google's developer verification for apps installed outside the Play Store starts in Brazil, Indonesia, Singapore and Thailand in September 2026 and goes global in 2027, so a verified developer account is needed anyway.


### 13.22 Categories cleanup and easy Settings (owner decisions 2026-11-26 and 2026-12-01)

**In one line.** Each field on an expense answers one question only, and Settings makes adding and fixing these lists easy.

**The fields after this change.**

| Field | Question it answers | Example | Stored in |
|---|---|---|---|
| Category | What was it for? | Transport | `categories` |
| Subcategory (optional) | What kind, more exactly? | Cab | `sources` (already belongs to one category) |
| Tags (optional) | Any extra label | online, offline, trip | `expenses.tags` (text array, already exists) |
| Paid from | Which money paid? | HDFC Savings, ICICI card, Cash | `expenses.account_id` (migration 001) |
| Method | How it was paid | UPI, Card, Cash, Net banking, Wallet | `payment_modes` |

No new migration is needed. The tables exist. Only the data and the screens change.

**Why.** "Where" (sources) mixed two questions. Rapido, Petrol and Rent say what was bought. Online, Offline and E-Commerce say how it was bought. 10 expenses even used Food's "Online" under Donate, Shopping and Fashion. Reports like "all online spend" were impossible. Rule: if you cannot name the one question a field answers, split it.

**Owner decisions.**
- "Where" becomes subcategories inside each category. Online and offline become tags.
- "Paid from" is the account. The method (UPI, Card) is a small fixed detail, later filled by SMS.
- Only the owner's book (`00c30978...`, 172 expenses) is cleaned. The 2 other books belong to other logins and are not touched.

**Data cleanup for the owner's book.**

| Category | Today | After | Expenses |
|---|---|---|---|
| Transport | Rapido / uber | Cab | 74 |
| Transport | City Travel, Long Travel | same names | 11 |
| Transport | Petrol | Fuel | 1 |
| Transport | Others, empty | no subcategory | 2 |
| Food | Online | Delivery, tag `online` | 19 |
| Food | EatOutside, Offline | Eat out, tag `offline` | 17 |
| Groceries | Outside | Store, tag `offline` | 11 |
| Groceries | QuickDelivery | Quick delivery, tag `online` | 3 |
| Shopping | E-Commerce, Offline | no subcategory, tag `online` or `offline` | 16 |
| Donate, Fashion | Online (Food's) | no subcategory, tag `online` | 7 |
| Bills, Others | Others | no subcategory | 3 |

- Unused subcategories stay: Movies, Subscription, Rent, Mobile Recharge, Electricity, Consultation, Medicine, Salon.
- Method: `Credit Card` is renamed `Card`, because the account already says credit or debit. 122 expenses keep no method.
- Assumed, not confirmed: Food "Offline" (5 expenses) means eating at a restaurant, so it joins "Eat out".
- How to run it: one SQL script. First inside `BEGIN; ... ROLLBACK;` in the Supabase SQL Editor (a test run, nothing kept), then with `COMMIT`. Back up the 5 tables first (the owner keeps CSVs in `data_backup/`, git ignored).

**Settings design (owner asked for it to be easy to add and understand).**

One Categories screen. Each category shows its subcategories inside it.

```
Categories                                      + New
Say what the money was for. Subcategories are optional.

  Transport                         87 expenses   >
    Cab   City travel   Long travel   Fuel   + Add
  Food                              36 expenses   >
    Delivery   Eat out   + Add
```

- Add: "+ Add" sits under each category. A new category gets suggestions (Transport gets Cab, Fuel, Metro).
- Rename: tap a name. Old expenses follow, because they point at the id, not the text.
- Delete: "74 expenses use Cab. Move them to:" and the owner picks. No expense is ever left without a label.
- Order: most used first. No drag needed.
- Method: a fixed list (UPI, Card, Cash, Net banking, Wallet) the owner switches on or off. No free typing, so "Card" and "Credit Card" cannot both appear again.
- Each screen has one plain line saying what the list is for.

**Add screen changes.**
- "Where" becomes an optional "Subcategory" row under the chosen category.
- Tags become tap chips: `online`, `offline` and recent tags. Typing `#tag` in the note still works.
- "Paid via" becomes "Paid from" (the account). Method shows small under it.

**Open items.**
- Phone sync already removes categories, sources and payment modes the server no longer has (`FinanceRepository.sync()`, the prune lines). It ignores `deleted_at`, but nothing sets it today, since the web app and the phone both delete rows for real. If a soft delete is ever added, sync must skip rows with `deleted_at` set.
- The web app saves the category, subcategory, method and note words as tags (the old web app's `src/pages/Log.tsx`, `derivedTags`). The owner's book has 102 different tags, like `upi` 122 times and `transport` 90 times. So the phone offers only `online`, `offline` and tags typed as `#tag` as chips. The web Log screen should stop adding the auto words (web track, Part 8).
- Some typed tags look like card names: `superaxiscard` (12), `upiitcard` (9), `amazonwallet` (5). A later step could turn them into "Paid from" accounts.
- Built on 2026-12-01 (plan `docs/superpowers/plans/2026-12-01-categories-and-methods.md`): the Categories sheet, the payment methods on/off list, and the Add and Edit changes. Subcategory and method are optional on the phone. Editing an expense keeps its tags.
- The web app still says "Source" and "Payment mode". The data stays correct. Rename its labels in the web track (Part 8).
- Category icons wait for the owner's logo and icon style.
- Merging categories (for example Fashion into Shopping) only if the owner asks.

### 13.23 Money in one place: cards, people, QR pay, AI and extras (owner decisions 2026-12-01)

**Goal in the owner's words.** Make money and finances easy to manage in one place. Everything must be free to run. The owner never pays to maintain it.

**Map.**

```
Nivi
+-- Cards      each credit card with its bills and benefits
+-- People     khata (who owes whom) and bill splits, one balance per person
+-- QR pay     scan a shop QR, get the best way to pay, open the pay app
+-- Ask AI     chat about your own money with your own free AI key
+-- Extras     weekly backup, loans and EMIs, insurance, goals, net worth
```

Build order, after the work already planned (13.22, income, SMS capture, investments):

```
Backup > Cards > People and splits > QR pay > Ask AI > Loans, insurance, goals
```

Why this order: backup first, because lost data is the one mistake that cannot be undone. QR pay needs card benefits. AI is most useful once the data is there.

#### 13.23.1 Cards and their benefits

What one card holds:

| Part | Example |
|---|---|
| Bill day, due day, limit | already built (migration 002) |
| Network | RuPay, Visa, Mastercard, Amex |
| Reward rate per shop type | 5% on Amazon and Swiggy, 1% on the rest |
| Points balance and value | 4,200 points, 1 point = 0.25 rupees |
| Annual fee and waiver target | fee 1,000, waived on 1 lakh spend a year |
| Lounge visits | 1 of 2 used this quarter |
| Milestones and renewal month | 1 lakh spend gives a voucher, renews in March |

Features:
- Best card tip: "On Swiggy, use HDFC, 5% back".
- Fee waiver alert: "Spend 20,000 more by March to skip the 500 fee".
- Benefits come from the owner plus AI (owner decision). The owner adds a card, taps "Fill with AI", checks and saves. Fields filled by AI keep a "from AI, check with bank" tag until the owner edits or confirms them. Without an AI key, the owner types them.
- Never store a full card number or CVV. Last 4 digits only.
- No free API exists for Indian card benefits, and banks change offers often. That is why there is no built-in card list.

**Built (2026-12-02).** Benefits are one JSON value per card in the synced `book_settings` table, key `card:<account id>`, so no new server table is needed. The math is in `finance/Cards.kt` (tested), the screens in `ui/screens/CardScreens.kt`. Each credit card in Money shows its network and rates, points and their worth, the fee waiver target with its date, the next milestone, and lounge visits used this quarter (tap after a visit, with Undo, and a "used so far" box in the sheet to correct it). The card year starts on the 1st of the renewal month. Add shows "Best here: <card>, 5% back" when a shop reward matches the category, subcategory or note, or when another card pays more than the card picked. From a bank or wallet only a shop reward gives a tip, so the base rate does not nag on every spend. The card number box keeps the last 4 digits only, also on save. Plan: `docs/superpowers/plans/2026-12-02-card-benefits.md`. Not built: "Fill with AI" and its "from AI" tag (needs Ask AI), a list of rewards per month, cleanup of the settings row when a card is deleted (harmless, nothing reads it).

#### 13.23.2 People: khata and splits

Khata is a notebook of who owes whom. A split is a quick way to write khata lines. Both use one ledger, so a friend never shows two different balances. Rule: if two features track the same fact, store it once and show it twice.

Khata:
- One page per person with a running balance: "Ravi owes you 850".
- Entries: you gave, you got, partial payback, due date, note. "Mark settled" closes it.
- Remind on WhatsApp with a ready text. Settle with a UPI link that opens a pay app with the amount filled.

Splits (owner decisions):
- Only the owner records. Friends never need to sign in.
- Split types: equal, by amount, by percent, by shares. Groups like Flat, Goa trip, Office lunch.
- A split goes to khata only. Spending does not change until the owner decides.
- One setting decides when the owner's share goes to spending: "Ask me when settled" (default), "Add by itself when settled", or "Only when I tap". Every group also has an "Add to spending" button. Extra choices hide under "More" on a group, so the screen stays clean.
- The share lands on the date of the bill, not the settle date (owner decision). Example: a November trip settled in December raises November's total.
- Only the owner's share counts as spending. The owner paid 1,200 for 3 people, so Food goes up by 400. The other 800 is money owed, not spending.

Cases:

| Case | What happens |
|---|---|
| Trip still going | Bills collect in the group. A line shows "Not in spending yet: 4,000". |
| Everyone paid | One prompt: "Goa trip settled. Add your 4,000 to spending?" |
| Friend never pays | "Write off 400" on that person. It asks if the 400 counts as the owner's spending. |
| A friend paid for the owner | Same flow the other way. Paying them back adds the owner's share. |
| Bank SMS shows 1,200 out | The SMS is linked to the split, so it is not added again as a new expense |

Sharing a split (owner decision):
- As an image: group name, every bill, who paid, who owes how much, and a UPI QR code. Shared like a photo on WhatsApp.
- As a view link: a read-only page of the web app that shows live status. A friend who has the app opens it in the app.
- Link safety: a long random code in the link, only that group is shown, the owner can turn it off, and it closes by itself when everyone has settled.

#### 13.23.3 QR pay: scan, pick the best method, pay

A shop's UPI QR holds text like `upi://pay?pa=cafecoffee@icici&pn=Cafe Coffee&mc=5812`. `pa` is where money goes. `pn` is the shop name. `mc` is the shop type (5812 is a restaurant).

| Step | Possible? | Catch |
|---|---|---|
| Scan with the camera | yes, on the phone, free | none |
| Read the shop name | yes, from `pn` | small shops sometimes show a person's name |
| Know the category | often, from `mc` | many small shop QRs have no `mc`. Then the owner's past choice for that shop decides (`merchant_rules`, migration 003). |
| Suggest the best method | yes, from card benefits | only RuPay credit cards can pay a UPI QR. Never suggest a Visa or Mastercard card here. |
| Open GPay, PhonePe or super.money | yes, amount filled | some pay apps block or warn on payments opened by another app. Not tested yet. |
| Log the expense after paying | often | the pay app returns "success" only sometimes. Otherwise the app asks "Did it go through?" |

Example screen after a scan:

```
Cafe Coffee, Restaurant
  Best: HDFC RuPay card on UPI     5% back, about 15
  Next: super.money UPI            1% back
  [Open in GPay]  [Open in super.money]  [Other app]
```

Pass the scanned QR text to the pay app unchanged. Verified merchant QRs carry a signature that breaks if the text is rebuilt.

#### 13.23.4 Ask AI

- The owner pastes a free key in Settings: Gemini, OpenRouter or NVIDIA. All three accept the same OpenAI style request, so one chat screen works for all. Each provider needs a base URL, a key and a model name.
- The key stays on the phone only, encrypted with the Android Keystore. It never goes to Supabase.
- The app does the math, the AI only talks. The app gives the AI small tools such as "total spend by category for a date range". The app computes exact numbers on the phone. The AI turns them into words. AI models are bad at adding numbers.
- The AI can add or fill data when asked (owner decision). Examples: "add 250 for chai today, UPI" or "fill my HDFC Millennia benefits". The AI only suggests. The app shows a card with Save, Edit and Cancel. Nothing saves without the owner's tap, and every AI save can be undone.
- Privacy: free AI tiers may keep messages to improve their models. Google says this for the Gemini free tier. Send totals and names, never account numbers, full card numbers or raw SMS text. Each answer has a "what the AI saw" view.
- Free limits per day exist and change. When a limit is hit, show it plainly and suggest switching provider.
- Name (owner decision 2026-12-03): the assistant is called OrbAit. Its mark joins two ideas from logo round 1: coins orbiting between the rings (07 Orbit) and echo rings flowing out of the core (10 Ripple). The same moving mark is the chat avatar, the "thinking" loader and the nav bar tab. The design file is docs/design/rupibook-marks.html, page 2. The owner picked version C, "Chase": two coins share one orbit, one speeds up and slows down, so they meet and part. The mark is static everywhere, including the nav bar. It moves only while a conversation answer is loading, and goes back to the static mark once the answer arrives.

#### 13.23.5 Extras (owner picked all four)

- Weekly auto backup: the phone saves a full copy of the owner's data as a file every week. Supabase free has no backups.
- Loans and EMIs the owner pays: amount left, EMI day, end date, interest paid. Tracking only, no lending, so it keeps the "no lending" rule in 13.1.
- Insurance and renewals: policy, premium, renewal date, reminder before it is due. Yearly fees like card fees too.
- Savings goals and net worth: goals like "Goa trip: 18,000 of 30,000". Net worth is accounts plus investments plus money people owe, minus loans and money the owner owes.

#### 13.23.6 Free to run

| Feature | Cost |
|---|---|
| Cards, khata, splits, goals, loans, insurance | 0, stored in the Supabase free tier |
| Reminders | 0, made on the phone, no server |
| UPI settle, WhatsApp remind, QR pay | 0, other apps do the sending and paying |
| AI chat | 0 with a free key, daily limits apply |
| Split view link | 0 if the web app is on a free host |

#### 13.23.7 Open items

- The view link needs the web app hosted. No hosting setup exists in the repo. Free hosts: Cloudflare Pages or GitHub Pages.
- Whether pay apps accept a payment opened from Nivi must be tested on the owner's phone.
- Data model for cards, people, splits, loans, insurance and goals is not designed yet. It needs a new migration that follows the naming rules at the top of 001.
- App lock with fingerprint is already planned (Part 3). It matters more now, because khata and the AI key are private.

### 13.24 Accounts as the way you pay, Cash in hand, and moves (owner decisions 2026-12-01)

**In one line.** You pick the real money an expense came from, every account shows its balance, and money moved between your own accounts (ATM, card bill) is a move, never spending or income.

**Owner decisions.**
- The Add screen has three modes: Expense, Income, Move.
- The "Method" row (UPI, Card, Cash from Settings) is removed from Add and Edit. The account says how you paid. Old expenses keep their method. SMS capture can still fill it later in the background.
- "Cash in hand" is an account of type Cash with a running balance, so the owner knows what is in the wallet without opening it.
- An ATM withdrawal is a move: from the bank account to Cash in hand. Paying a credit card bill is a move from the bank to the card.

**Add screen.**

| Mode | Rows |
|---|---|
| Expense | Category, Subcategory, Paid from, Tags, Note |
| Income | Source, Received into, Tags, Note |
| Move | From, To, Note |

- "Paid from" stays optional but starts on the account used last. Without an account an expense changes no balance.
- A move needs From and To, and they must differ.

**Balances.**

| Account | Starts at | Goes up | Goes down |
|---|---|---|---|
| Bank, wallet, Cash in hand | the balance typed by the owner | income, moves in | spending, moves out |
| Credit card (shown as "Owed") | what the owner owes when typed | spending on it | bill paid (a move in) |

- The starting balance has a date ("balance as of"). Only rows on or after that moment change the balance, so old expenses never pull today's balance down.
- Example: Cash in hand starts at 500. ATM 2,000 moves in, chai 150 is paid in cash. Cash is 500 + 2,000 - 150 = 2,350. HDFC goes down 2,000. Spending this month counts only the 150.

**Count my cash.** The owner types what is really in the wallet.
- Less than the app shows: the gap is saved as an expense in "Cash I forgot to log", from Cash in hand, so the balance and spending both become true.
- More than the app shows: the starting balance and its date are reset to the counted amount. No fake income is created.
- Bank and card accounts get "Set balance", which only resets the starting balance and its date.

**Other calls (agent, approved with the design).**
- "Cash in hand" is not created silently. My Money shows an "Add cash in hand" button that asks how much cash there is now.
- The Payment methods screen in Settings is hidden, because Add no longer uses it. The data stays.
- Moves never count in spending, income, budgets, Stats or the web app. Migration 004 limits the web view and budget alerts to `type = 'expense'`.

**Data (folded into migration 004, which the owner has not run yet).**
- `categories.kind` also allows `transfer`. Each book gets one hidden "Move" category, because `expenses.category_id` is required. Pickers on the phone and the web show only `expense` or `income` kinds.
- `accounts.balance_at` (timestamp, nullable): the moment the starting balance was true. Null means the account's `created_at`.
- A move row: `type = 'transfer'`, `account_id` is From, `to_account_id` is To (live since 003).
- Phone database version 4 adds `to_account_id` to expenses and `balance_at` to accounts.

**Built 2026-12-01** (plan `docs/superpowers/plans/2026-12-01-accounts-cash-moves.md`). Add has Expense, Income and Move. The Method row is gone from Add and Edit, and the Settings row is hidden. My Money shows each balance (Owed for cards), "Add cash in hand", "Count my cash" or "Set balance", and the last 5 moves. Phone database version 4. Checked in demo mode: 500 + 2,000 - 150 = 2,350, then a count of 2,300 logged 50.

**Open items.**
- Money moved to a person (khata) is a different feature (13.23.2).
- Cash withdrawn abroad or in another currency is out of scope.

### 13.25 Bottom tabs for the full app (owner decisions 2026-12-01)

**In one line.** Five tabs, each answering one question, with the most used action in the centre.

```
Home      Money      ( + )      Khata      Ask AI
```

| Tab | Its one question | What lives inside |
|---|---|---|
| Home (opens at launch, today's Stats) | How am I doing this month? | Spending and budget, money in and out, insights, upcoming bills and EMIs, SMS drafts waiting for a yes. Search stays at the top. |
| Money (today's My Money) | What do I have and owe? | Net worth on top, accounts with balances, Cash in hand, cards and their benefits, investments, loans, insurance, goals |
| + Add (centre) | Log something now | Expense, Income, Move, and a scan button for QR pay |
| Khata | Who owes whom? | Opens on "You'll get" and "You owe", with People and Splits switches. Settle up and the share link live here. |
| Ask AI (right end) | Ask or tell anything | Chat that reads the owner's data and adds entries when asked |

**Owner decisions.**
- The first tab is called Home, because it is the page that opens with the app. "Dashboard" may be used as the page title.
- The fourth tab is called Khata and opens straight on the balances, not on a menu. Khata and splits are one idea (money between the owner and other people), and a split goes into the khata first (13.23.2).
- Cards and their benefits live in Money, next to the accounts they are.

**Rule for every new feature.** Ask one question: is it about me and other people, about my money, or doing something now? The answer picks the tab (Khata, Money or Add). No hub or "More" tab, because a tab that collects anything new hides things.

**Why (rejected options).**
- A "Dashboard" label: long words get cut off in a 5 tab bar at large font sizes.
- A menu as the Khata start screen: it costs one more tap on every visit to serve rare tools.
- AI as a floating button on every screen: it covers content and competes with Add.
- Separate tabs for cards or investments: they are checked rarely and belong with the money they are.

**Built (2026-12-02).** The bar shows Home, Add and Money, with Add in the middle and always in the brand colour. When Khata and Ask AI land, Money moves to the second slot and Add stays in the middle.

**Rollout.** The bar shows a tab only once its feature exists, so it never shows an empty tab. Build after 13.24, because Money gets its new shape there. The bell and the avatar (Settings) stay in the top bar on every tab.

### 13.26 App lock, update check, version from tag, in-app Google sign-in (commit `4a76fb2`, 2026-12-09)

**Owner decisions (2026-12-09).** Use the phone's own lock, not a new one made for the app. On by default, with a Settings switch. Lock after 1 minute away. Check for new releases, notify, and show the update in Settings. Take the version from the release tag. Finish in-app Google sign-in.

**Built:**
- App lock (`ui/shell/AppLock.kt`): the phone's fingerprint, face, pattern, PIN or password through BiometricPrompt. It locks on a fresh open and after 1 minute away. The Recent apps preview is hidden while the lock is on (Android 13 and newer). A phone with no screen lock never locks, and the switch shows how to set one. Turning the lock off asks for the phone's lock first.
- Update check (`data/Updates.kt`, `work/UpdateWorker.kt`): reads the newest GitHub release once a day, and on open when the last check is over 6 hours old. Each new version is announced once with a notification. Settings shows a blue to purple card with a "Download update" button, and an About row that checks on tap. A release with no APK attached yet is ignored.
- Version from tag: CI passes the release tag as `NIVI_VERSION`. `v1.2.3` gives version name 1.2.3 and version code 10203. A bad tag fails the build. Builds without a tag are 1.0.0. The owner never edits a version in code: publish a release tagged like `v1.0.2`.
- In-app Google sign-in: Credential Manager shows the phone's account sheet, and the token goes to Supabase with a nonce. On any sheet error the app falls back to the Chrome tab. Cancel does nothing.

**Verified on 2026-12-09** (emulator `avanti_test`, test build tagged v0.9.0): version 0.9.0 and code 900 from the tag. The Google sheet opens and Back returns to login with no error. Lock: on by default, a fresh open locks, 10 s away stays open, 62 s away locks, rotation gives no extra prompt, Back on the lock cover leaves the app, turning it off needs the PIN. The update notification and the Settings card show. 131 unit tests and 21 emulator tests passed before the last small edits to `Notifier.kt`, `Updates.kt` and `SettingsScreen.kt`.

**Not verified:**
- A real in-app Google sign-in. It needs the owner step below and a Google account.
- The "Download update" tap and installing over the old app.
- A local release build with R8 on this code. The run was stopped on 2026-12-09.
- The full test run after the last small edits.
- Device lock on Android 9 and 10.

**Owner steps:**
1. Google Cloud, same project as the web client `336999699956-...`: create an Android OAuth client for package `com.nivi.app` with the release key's SHA-1. Get the SHA-1 in your own Terminal with `keytool -list -v -keystore <your keystore> -alias nivi`. Add the debug SHA-1 too, for emulator tests.
2. Supabase, Authentication, Google provider: check that Client IDs include the web client ID.
3. Publish a release tagged `v1.0.1` to try the update flow on the phone.

**Open (agent):**
- Run `./gradlew :app:assembleRelease` and check R8 keeps the Credential Manager classes. Add a keep rule only if the build or a run proves it is needed.
- Rerun the unit and emulator tests.
- The notification's small icon shows as a plain circle, because there is no one-colour icon yet.

### 13.27 Release checks: delete and Undo, alert taps, own payout list (2026-12-17)

**Owner request (2026-12-17).** Basic home, add, edit, delete and Undo must work with no issues for the first release. Check the notification taps and other actions. Payouts of bonds and FDs are not always regular, so the owner must be able to set them and mark each one received.

**Owner decisions (2026-12-17).** An "Edit payouts" list on the FD, RD or bond page, starting from the calculated payouts. Each row has a date, interest and principal back. Rows can be changed, added or removed. "Reset to calculated" undoes it all. The list is saved in the holding's terms as `payouts`, so it syncs with no new SQL. An empty interest box means auto: the interest scales with the principal still owed. Typed interest is never changed.

**Built:**
- Own payout list: `Holdings.readPlan`, `planJson`, `startPlan`, `planProblem` and `planned` in `finance/Holdings.kt`. The page, next payout, value and "Received so far" all read the list when there is one. The editor sheet in `InvestScreens.kt` warns on two payouts on one day and on an empty list, asks before throwing edits away, and its Save has Undo. A list equal to the calculated one is not stored.
- Bond fix: a first coupon at a month end (30 Jun) drifted to 30 Mar, one day before maturity, which made an extra payout. A coupon within 7 days before maturity is now the maturity payout.
- Crash fix: on a card page, swipe deleting a row and then swiping the row that took its place crashed the app ("Cannot round NaN value"). Each expense row now keeps its own swipe state.
- Alert taps: tapping a budget or score notification opens the bell list. Before, it opened the app on the last screen.
- Panels: taps on empty space in the bell list, Settings or Search no longer reach the page below, and screen readers skip the hidden page. Before, a tap there typed into the Add keypad.

**Verified on 2026-12-17** (emulator, demo mode, debug build): add then Undo, home swipe delete then Undo, edit amount, edit sheet delete then Undo, card page swipe delete twice with no crash (the crash came back when the fix was taken out), Search swipe delete then Undo, income add, edit, delete then Undo, move add, credit score delete then Undo, FD delete then Undo, payout received, not received, then Undo, the payout editor (typed interest, principal paid back early halves the later auto interest, totals, remove a row, same day error, Back twice keeps the edits, Discard, rotation, Save then Undo), bell delete then Undo, tap to mark read, mark all read, alert tap opens the bell list. 144 unit tests and 27 emulator tests pass. SyncTest has 6 new tests for Undo during and after a server delete, and for the payout list going up and coming back.

**Not verified:**
- Any of this against the real server or on the owner's phone.
- The lounge visit Undo.
- The update notification tap (it opens the release page in a browser, unchanged).
- Opening the app from Recent apps after an alert tap. The code skips the bell then, but the emulator could not drive that path.

**Known gaps:**
- Deleting an account asks first and has no Undo. Its expenses and moves stay, without the account.
- The Undo toast shows for 5 seconds.

### 13.28 CI fix and automatic releases (2026-12-17)

**Owner request (2026-12-17).** Fix CI if it fails. Every push to main should make a new release by itself, with no manual step and no gh setup. Users are told the app is out of date and update from the release page.

**Owner decision (2026-12-17).** Release on every push to main, not only on chosen pushes. The cost was named and accepted: each release gives users one "Update available" notice.

**Built:**
- CI had failed since `4a76fb2` at the lint step: the lock screen cast `LocalContext` to an activity. It and the same cast in Settings now use `LocalActivity`.
- The release job runs on every push to main after the build job passes, and on a manual run. It takes the newest `vX.Y.Z` tag, adds one to the last part (99 rolls over to the middle part), builds the signed APK with that version, then creates the tag and the release with the APK and made-up notes. The publishing release does not start the workflow again.
- Without the signing secret the release job fails and publishes nothing, because phones refuse unsigned APKs.
- The "release published" trigger is gone. Releases made by hand on the website no longer build anything.
- Server key: Supabase turned off the old JWT anon key on 2026-12-07, so every app call got "401 Legacy API keys are disabled" (sign-in and sync, in every build including v1.0.2). The app now ships the publishable key. Probes with it on 2026-12-17: tables and columns from migrations 001 to 004 exist, `banks` (006) does not. The app does not read `banks` yet (its bank list is built in), and logos fall back to letter badges, so 005 and 006 can wait. Google sign-in is on in Supabase auth.

**Verified on 2026-12-17:** lint, 144 unit tests, both grep checks and a release build with R8 pass locally. The version bump script gave the right next tag for no tags, v1.0.1, v1.0.10 next to v1.0.9 and junk tags, v1.0.99 and v1.99.99. The release build ran on the emulator: add, swipe delete then Undo, and the data stayed after a restart.

**Not verified:**
- The new release job on GitHub itself. It first runs on the next push.
- Edit in the release build: the emulator's System UI and keyboard froze, with no Nivi code in the stuck thread.
- The release build against the real server.

### 13.29 UI revamp: titles, large text, cards, motion, search, tiles, sheets, step line (branch `krishna/feat/new-release-features`, 2026-12-17 and 2026-12-18)

**Owner request (2026-12-17).** Carry on with the next items in docs/UI_REVAMP.md and fix Home amounts that break across two lines at large text.

**Owner decisions:**
- 1.4: page titles sit beside the back arrow, not on their own line below it.
- 2.2: no white inner panel inside grey cards, because a card inside a card crowds the screen and no screen needs one.

**Built:**
- 1.4 Titles. Back-arrow pages use the 30 sp headline. Bottom sheets and big panels use a new 22 sp `sheetTitle`. Small popups stay at 18 sp. Long titles end in "..." instead of wrapping.
- Large text. The In, Out and Saved amounts on Home and the Total, Entries and Average row on Search stay on one line and shrink a little to fit, with a small gap between columns. At normal text size they look exactly as before.
- 2.5 Tab change motion. While a tab page moves off centre it fades to half and shrinks to 94%, and the arriving page does the reverse. Pages still slide the full width so a swipe follows the finger.
- 2.6 Home entrance. At app start the hero card, "Money in and out" and Pace rise in one after another, 260 ms each, 50 ms apart.
- Reduce motion turns off both 2.5 and 2.6.
- 2.7 Search field. The field is a pill and the filter button a round ink button, white in dark mode. A small count badge shows how many filters are on, and screen readers hear "Filters, 1 on".
- Large text, second pass. Long category names in list rows end in "...". The tab switch labels too.
- 2.8 Category tiles. Picking a category on Add and in the Edit expense sheet uses square tiles with an icon over the name. They widen at large text and open scrolled to the picked one.
- 2.10 Rolling number, more places. A holding's value on its page and the card's "This cycle" amount roll digit by digit when they change. Narrow columns keep shrink to fit instead. Account balances do not roll yet, so 2.10 stays partly done.
- 2.14 Stat tiles. Invested, Worth and Fund gain on Investments have icons, and the value shrinks to fit.
- 2.15 Sheets. One shared sheet for all 8 form sheets: round 32 dp top, a small handle, and a strip that turns to glass once the form scrolls under it. At rest it is plain, because blur would smear the title.
- 2.9 Step line. Done payout dots are bigger with a check. Funds show their last five SIP months and the next one on the same line.
- UI revamp progress: 76% (42 of 56 items done, 1 partly done).

**Verified (emulator, debug build):** lint, 144 unit tests and the CI font check pass. Screenshots of Home and Search at 2x text, before and after. Tab change frames at 10x slower animation in light mode. App start frames at 10x slower: the header shows while the hero card and cards are still hidden, then all are in place. Search in light and dark mode, with one filter on: the badge shows "1". On 2026-12-18: "Entertainm..." in Search at 2x text, category tiles on Add at 1x and 2x and in dark mode, the Edit expense and Edit investment sheets with the new handle, swipe down still closes a sheet, Investments tiles with icons, FD and bond lines with checks, the fund's SIP line, the holding page value and the card's "This cycle" line.

**Not verified:**
- The middle of the Home rise (frames landed before and after it).
- The sheet glass while scrolled: no demo sheet is taller than the screen, and the emulator keyboard floats, so no form scrolled.
- A rolling number changing while watched (the values did not change during the checks).
- The step line in dark mode.
- A dark mode frame in the middle of a tab change.
- Smoothness on a real phone.
- Investments and Credit cards titles on screen.

**Seen, not fixed yet:** after a dark mode or text size change the debug build shows black for 8 to 30 s and reopens on Home. Once, the phone's Back did not close the card page (the arrow did). Not checked further.

### 13.30 Capture helper, part 1: catch and hand over (2026-12-18)

**Owner request (2026-12-18).** Build the capture helper first, because some banks no longer send SMS for small UPI payments and payment apps still notify. Several people use Nivi on many phone models. Decisions are in the design doc docs/superpowers/specs/2026-12-18-capture-helper-design.md, the steps in docs/superpowers/plans/2026-12-18-capture-helper.md.

**Built:**
- A second app, `com.nivi.capture` (Gradle module `:capture`, 36 KB). It catches bank SMS from letter senders like VM-HDFCBK and notifications from watched payment and bank apps, when they name an amount. It drops OTPs and anything from a phone number. It saves each message in its own small database and shows a status screen with buttons to allow SMS and notification access.
- A locked door: only an app signed with Nivi's key can read the helper's messages (signature permission `com.nivi.permission.READ_CAPTURES`). Both apps declare it, so the install order does not matter.
- Nivi gets a "new message" signal, reads unread messages, parses them with the SMS reader and saves pending capture events. It also checks on every app start. A message is marked read only after it is saved.
- A test fails if Nivi's manifest ever asks for SMS, notification or accessibility access. Proven by adding SMS access for a moment: the test failed.
- Every release also builds and signs the helper with the same key, as `Nivi-Capture-v1.0.0.apk`. The helper keeps its own version, so people reinstall it only when it changes. The update check never offers the helper as the Nivi update.

**Verified on the emulator (debug builds, 2026-12-18):** a bank SMS (₹120 Swiggy), a card SMS (₹349 Zomato) and a payment notification (₹42 Chai Point) each became a pending capture event in Nivi with the right amount and merchant. An SMS sent while the signal was failing was picked up by the next import. An OTP SMS, an SMS from a 10 digit number and a notification with no amount were all ignored. Lint passes, 151 Nivi tests and 7 helper tests pass, both release APKs build, and the release rename step was run locally.

**Not verified:**
- A real phone, real bank SMS and real app notifications.
- Whether Play Protect blocks the helper install, and the steps around it.
- The release job on GitHub with the real key (it runs on the next push to main).
- The package names in the watch list, taken from the Play Store from memory.

**Next (part 2):** the shared notification reader, "Probably already logged", the review list on Home, and the Auto-capture row in Settings with steps per phone brand. Then part 3: sync of capture events and learned rules, phone database 7, and keeping raw text out of the backup file.

### 13.31 Capture helper, parts 2 and 3: review list, learning and sync (2026-12-18)

**Owner request (2026-12-18).** "complete the capture part 2 and 3". Design in docs/superpowers/specs/2026-12-18-capture-helper-design.md.

**Built (part 2, review):**
- One reader for SMS and app alerts. It also reads the last 4 digits of the account ("A/c XX1234", "Card ending 4321") and stops the name before "successfully" or "using".
- A bank SMS and the app alert for the same payment (same amount and direction, within 10 minutes) become one draft. The SMS gives the account, the app gives the shop or person.
- Home shows "N payments to check" when drafts wait. It opens a panel, the same way Search opens. The bell stays for budget and score alerts.
- Each draft shows the shop or person, amount, where it came from, time, and the guess. Money out starts as Expense. Money in asks Income or Paid back each time (owner rule). Move is offered on both.
- Confirm saves at once when the category is known. Otherwise "Fill in" opens the expense sheet, already filled, and asks for a category before it saves. Skip has Undo. A message Nivi cannot read shows its text with Skip and "Add by hand".
- "Probably already logged": same amount and type, within a day, same account when both are known, from a row typed by hand. Skip becomes the main button.
- Paid back is saved as income with the tag paidback under a "Paid back" category. It changes the account balance but stays out of income totals and the savings rate.
- Nivi learns: the category picked for a merchant fills the next draft from there, and the account picked for an app alert fills the next alert from that app.
- Settings, Auto-capture: whether the helper works, when it last caught a payment, the steps still left on this phone (read from the brand and Android version, never asked), a warning after 3 quiet days, "Get Nivi Capture" when the release has it, a newer helper notice, and a switch for each of the 20 watched apps.

**Built (part 3, data):**
- Phone database 7: capture `source` renamed to `channel` with rows kept, `note` on captures, `capture_event_id` and `needs_review` on expenses, and the `merchant_rules` and `capture_sources` tables.
- Sync pushes captures, rules and app switches before expenses, then pulls the last 90 days of captures and all rules. Message text is never sent. Rules use ids made from the book and the name, so two phones write the same server row.
- An expense row sends `capture_event_id` only when it has one, so typed rows never depend on it.
- The backup file leaves out message text.
- After each sync, and whenever Settings sees the helper, Nivi sends the app switches to the helper.

**Verified on the emulator (debug builds, 2026-12-18):** the old version 6 data moved to version 7 with all 3 drafts kept. Home showed "3 payments to check". Fill in, Food and HDFC Savings saved a linked expense and taught "swiggy → Food". The next Swiggy SMS arrived as "Food, from HDFC Savings" with Confirm, which saved it. A ₹55 SMS and a ₹55 app alert became one draft named "Ramu Tea Stall" on HDFC Savings. A ₹123 alert matching a typed ₹123 row showed "Probably already logged". Skip with Undo brought a draft back. Switching PhonePe off reached the helper's list. With the helper removed, Settings showed the 5 steps. Lint passes, 173 Nivi tests and 7 helper tests pass.

**Not verified:**
- Sync with a real account: the emulator runs in demo mode, which never talks to Supabase. The first real sync is the test.
- A real phone, real bank SMS and app alerts, and Play Protect.
- "Get Nivi Capture" with a real download link: no release carries the helper yet.
- The battery warning after 3 quiet days.

**Rulings:**
- Paid back is income with a tag, not a new type, so the server needs no migration. Cost if wrong: a later move to splits reads the tag.
- Expenses made from captures never count as "already logged", because twins are merged first. So two chais of the same price on one morning stay two drafts.
- The 90 day pull window keeps a new phone fast. Older decisions are not needed for review.

### 13.32 Fixes from the review list and UI polish (2026-12-18)

These close items from docs/android-review.md. That file belongs to another review, so the fixes are written down here.

- Card page Back: the card and investment pages stayed alive on a tab that was off screen and took the Back press. Their Back now works only while their tab is the one on screen (LocalTabActive in Kit.kt). Checked on the emulator: open a card, switch to Add, press Back, and Nivi leaves as expected. On Money, Back closes the card page.
- R12 budgets keep paise: the budget sheet shows and saves paise. A ₹40,000.555 typed becomes ₹40,000.55, saved as 4000055 paise, and shows the same on reopening. Tests: MoneyInputTest.budgetLimitKeepsPaise.
- Autopay amount: uses the same 7 rupee digit and 2 paise digit rule as the keypad. Typing "1.999" keeps "1.99". Tests: MoneyInputTest.typedAmountsFollowTheKeypadRule.
- R14 sign-in and rotation: the Google code exchange runs on the app's scope, and the busy and error state lives outside the screen. Turning the phone mid sign-in no longer cancels it. Not tested, because demo mode has no real Google sign-in.

- Add screen sizes: the keypad was taking a quarter of the screen and "Paid from" was hidden under a scroll. Keys are now 48 dp (the smallest safe touch size) with 6 dp gaps, the amount area 72 dp and category tiles 68 dp. Category, Subcategory and Paid from now show without scrolling on a 1080 by 2400 screen. Checked on the emulator for Expense, Income, Move and a 9 digit amount.

UI revamp items 2.10, 2.13, 6.4 and 6.5 are done, see docs/UI_REVAMP.md. 6.1 dark mode pass is not started.
