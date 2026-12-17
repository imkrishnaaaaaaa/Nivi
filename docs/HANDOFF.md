# Nivi Android handoff

Read this first, then `PRD_PLAN.md` (top progress table and Part 13) and `docs/android-review.md` section 16.
Last updated 2026-12-17.

## Where things stand

- Repo `imkrishnaaaaaaa/Nivi` (public), branch `main`. It started on 2026-12-05 with a clean SHA-1 history, from the last RupiBook commit `c98a22a`. Older history stays in the public `RupiBook` repo.
- App: native Android in `android-native/` (Kotlin, Compose). The web app was retired on 2026-12-04 and deleted. Data in Supabase, project ref `isqvbtclykhixguxtlkd`.
- Progress bar in `PRD_PLAN.md`: 53% of the planned app.
- Last commit `4a76fb2` (2026-12-09): app lock, update check, version from the release tag, in-app Google sign-in. Details in PRD 13.26.
- Live database: migrations 001 to 003 are applied. Migrations 004 (income, moves, balances), 005 (private logo bucket) and 006 (bank list) are written. Whether the owner has run 004 and 005 is not recorded here. 006 and `supabase/upload-bank-logos.sh` were still to run on 2026-12-09. Until 004 runs, income, moves and "Set balance" only work in demo mode.

## Owner rules for every agent

- Never `git commit` or `git push`. Stage only. The owner commits. No co-author or "Generated with" lines.
- Never publish or share the work: no gists, artifacts, links, PRs to other repos, posts.
- The repo is public, and so is the old RupiBook repo. Never write secrets, the DB password or personal data into tracked files. `data_backup/` and `expense_backup.csv` stay ignored.
- Never edit migrations 001 to 004 once applied. New server changes go in a new numbered migration, written as a test run file and a real run file for the owner.
- Never log into the owner's Google account on the emulator.
- Anything that can lose data or is hard to undo: stop and ask.
- End every reply with "Next work items, in order", owner steps in their own group.
- Plain words, short sentences, no em dashes in chat or files.

## Versions (the build is fixed on these, do not bump casually)

| Tool | Version | Where |
|---|---|---|
| Gradle wrapper | 8.14.3 | `android-native/gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin | 8.13.0 | `android-native/gradle/libs.versions.toml` |
| Kotlin | 2.3.20 | same |
| KSP | 2.3.14 | same |
| Compose BOM | 2026.01.01 | same |
| Room | 2.8.4 (KSP, exportSchema on) | same |
| Ktor client | 3.3.3 (OkHttp engine, mock engine in tests) | same |
| kotlinx serialization | 1.13.0 | same |
| kotlinx coroutines | 1.11.0 | same |
| kotlinx datetime | 0.7.1-0.6.x-compat | same |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 | `android-native/app/build.gradle.kts` |
| Java target | 17 | same |
| JDK that runs Gradle | 21 (any 17 or newer works) | `java -version` |

Upgrade order if ever needed: Kotlin and Compose first, then KSP, then AGP. Keep build and tests green after each step.

## What must be present on the machine

- Android SDK at `~/Library/Android/sdk` with platform 36, build tools, platform-tools (`adb`), emulator and an arm64 system image.
- `android-native/local.properties` with `sdk.dir` (Android Studio writes it).
- The Supabase URL and publishable key (`sb_publishable_...`, kept in the field `SUPABASE_ANON_KEY`) are build config fields in `app/build.gradle.kts`. The key is public by design (row level security protects data). Supabase turned off the old JWT anon and service_role keys on 2026-12-07, so builds before PRD 13.28 cannot reach the server. No other secret is needed for debug builds.
- Release signing needs 4 secrets in CI. The owner set them before v1.0.0, which was published signed.
- Every push to main that passes CI becomes a release. CI picks the next tag (newest `vX.Y.Z` with the last part plus one) and sets `NIVI_VERSION` from it. To try a version locally: `NIVI_VERSION=v0.9.0 ./gradlew :app:assembleDebug`. PRD 13.28.

## Setting up a Linux PC (x86_64, Ubuntu or Debian)

1. JDK 21: `sudo apt install openjdk-21-jdk`, then check `java -version`.
2. Android command line tools: download "Command line tools only" for Linux from developer.android.com/studio, unzip to `~/Android/Sdk/cmdline-tools/latest/`.
3. Add to `~/.bashrc`, then open a new terminal:
   ```
   export ANDROID_HOME=$HOME/Android/Sdk
   export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator
   ```
4. SDK packages. Linux PCs need the x86_64 image. The owner's Mac uses arm64, which does not run on x86_64.
   ```
   yes | sdkmanager --licenses
   sdkmanager "platform-tools" "platforms;android-36" "build-tools;35.0.0" "emulator" \
     "system-images;android-36;google_apis_playstore;x86_64"
   ```
5. The emulator needs KVM: `sudo apt install qemu-kvm`, `sudo adduser $USER kvm`, log out and in, then `ls -l /dev/kvm` must work.
6. Create the emulator:
   `avdmanager create avd -n nivi_test -k "system-images;android-36;google_apis_playstore;x86_64" -d pixel_6`
   Start it with `emulator -avd nivi_test &`. Use this name wherever this file says `avanti_test`.
7. Clone `imkrishnaaaaaaa/Nivi` (branch `main`), create `android-native/local.properties` with one line `sdk.dir=/home/<you>/Android/Sdk`.
8. From `android-native/`: `./gradlew :app:assembleDebug`. The wrapper downloads Gradle 8.14.3 and every library version in the table above. Do not change any of them.
9. On Linux, `~/Library/Android/sdk` in this file means `$ANDROID_HOME`.

## Test login

The test account's email and password are never written in this repo, because it is public. Ask the owner for them privately and keep them only on your machine (for example in `android-native/.env.local`, which git ignores). Most checks need no login: demo mode covers the screens, and `SyncTest` covers sync with a fake server. A real login is only needed to check sync against the live server.

## Build and test

All from `android-native/`:

```
./gradlew :app:assembleDebug            # debug APK in app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest        # 144 JVM tests, about 30 s
./gradlew :app:connectedDebugAndroidTest  # 27 emulator tests, needs a running emulator
```

- `connectedDebugAndroidTest` uninstalls the app when it finishes. Install again before manual checks.
- After a version bump, the first emulator run fails `migrateNToN+1` with "Missing file N+1.json", because the schema file is written after the test files are packed. Run it again.
- Count results from the XML files, not the console: `app/build/test-results/testDebugUnitTest/*.xml` and `app/build/outputs/androidTest-results/connected/debug/`.
- Emulator tests: `MigrationTest` (Room 2 to 6 keep rows), `PruneTest`, `SyncTest` (real sync code against an in-memory fake Supabase built on the Ktor mock engine), `BackupTest`, `CasReaderTest` (builds a password locked PDF on the device, so no real statement is needed).
- `SyncTest` passes a cancelled scope to the repository, so background syncs never race the test. Keep that when adding tests.

## Room database rules

- Current version 6. AutoMigrations 2 to 3, 3 to 4, 4 to 5, 5 to 6. Schemas in `android-native/app/schemas/com.nivi.app.data.local.AppDatabase/`.
- When you change an entity, bump the version and add the AutoMigration in the same change, before any build. A build in between rewrites the old schema JSON and makes the migration test pass falsely. Check `git diff` on the old schema file after building, it must be empty.
- Add a `migrateNToN+1KeepsRows` test each time.

## Emulator

- AVD `avanti_test` works (arm64, host GPU, 60 Hz only). `Pixel_9` fails with "unknown skin".
- Start: `~/Library/Android/sdk/emulator/emulator -avd avanti_test &`, then `adb devices` until it shows `device`.
- Install and open: `adb install -r app/build/outputs/apk/debug/app-debug.apk` then `adb shell am start -n com.nivi.app/com.nivi.app.MainActivity`.
- Cold start takes about 25 s before taps work.
- Demo mode (debug builds only): on the login screen tap the "Nivi" title. Demo never talks to the server, so it can not prove sync. Use `SyncTest` for that.
- Reset app data: `adb shell pm clear com.nivi.app`.
- App lock checks need a screen lock on the emulator: `adb shell locksettings set-pin 1234`. Remove it after with `adb shell locksettings clear --old 1234`. On 2026-12-09 the PIN 1234 was left set, and auto-rotate was turned off.
- Screen 1080x2400. Bottom tabs at about y=2265: Home x=200, Add x=540, Money x=880. Bell (894,206), avatar for Settings (995,212).
- An Undo toast lasts 5 s. Tap Undo in the same shell command as the action. A later command is usually too late.
- `uiautomator dump` hangs while a text box has focus (the blinking cursor). Take a screenshot instead (`adb exec-out screencap -p`).
- The first word typed by `input text` right after focusing a box sometimes loses letters. Sleep 1 s after the tap.
- Quirks: fast `input swipe` (300 ms) is often dropped, use 1200 ms. Taps can fall through dialogs. uiautomator does not list placeholder text inside input boxes. A toast closes in a few seconds, so tap Undo right after the action. Extra Back presses leave the app.
- A failed `uiautomator dump` leaves the last `/sdcard/ui.xml` in place, so a script that reads it shows an old screen. Delete it before each dump.
- To try CAS import: build a made-up, password locked PDF on the Mac, `adb push` it to `/sdcard/Download/`, then pick it from Downloads in the picker. A replaced file can vanish from the picker's Recent list. Delete the test PDFs after.
- Large text check: `adb shell settings put system font_scale 2.0`, and set it back to `1.0` after.
- The emulator is slow on its own (Android Settings also drops frames). Judge smoothness on a real phone only.

## What is in the working tree, not committed yet (2026-12-17)

- Own payout list for FD, RD and bonds: "Edit payouts" on the holding page. Saved as `payouts` in the holding's terms. Empty interest means auto, scaled by the principal still owed. PRD 13.27.
- Fixes: card page crash after a swipe delete, bond month-end extra payout, alert taps open the bell list, taps on empty panel space no longer reach the page below.
- Tests: `PayoutPlanTest` (12), one bond test in `InvestmentMathTest`, 6 Undo and payout list tests in `SyncTest`.

## What landed in commits 41ea5de and 4a76fb2 (2026-12-05 to 2026-12-09)

- `41ea5de`: migration 006 with 63 banks and wallets, and `supabase/upload-bank-logos.sh`. Logos stay out of the repo.
- `4a76fb2`: app lock with the phone's own lock, on by default, after 1 minute away, switch in Settings. Update check against GitHub releases with a notification and a Settings card. Version from the release tag. In-app Google sign-in with Credential Manager, falling back to the Chrome tab. PRD 13.26 has what was checked and what was not.

## What landed in the next commit (investments part 2, 2026-12-02)

- "Mark as received" on payout rows, with Undo, saved in `holding_transactions` (Room version 6, syncs with the live table from 003).
- Fund prices from AMFI's daily `NAVAll.txt` (`data/NavStore.kt`, `finance/Nav.kt`). Fund search and "Units held" on the fund form.
- Gain and yearly return (XIRR) for funds, on the card and in the sheet.
- Plan: `docs/superpowers/plans/2026-12-02-investments-part-2.md`. PRD 13.8 has the details.
- AMFI changed `NAVAll.txt` to 8 parts per line (plan and option before the NAV) by 2026-12-02. `finance/Nav.kt` reads NAV and date from the end, so both layouts work. The address redirects to `portal.amfiindia.com`.
- Card benefits (PRD 13.23.1): a benefits sheet per credit card, lines on each card in Money, a best card tip on Add, card numbers kept to the last 4 digits. Stored in `book_settings` as `card:<account id>`. Plan: `docs/superpowers/plans/2026-12-02-card-benefits.md`.
- CAS import (PRD 13.8): "Import funds from a CAS statement" on the Investments card. `data/CasReader.kt` (pdfbox-android, new dependency), `finance/Cas.kt`, `CasImportSheet` in `ui/screens/InvestScreens.kt`. The password and PDF are never saved. Never commit a real CAS, it holds the PAN.

## What landed in commit 989655e (2026-12-01 and 2026-12-02)

- Categories, subcategories and payment methods screens (PRD 13.22).
- Income: Add has Expense, Income and Move. Home shows money in and out.
- Accounts as the way you pay, Cash in hand, Count my cash, Set balance, moves between own accounts (PRD 13.24). Method row removed.
- Tabs: Home, Add (centre), Money (PRD 13.25). Khata and Ask AI join when built.
- Sync fixes R1 to R10 from `docs/android-review.md` section 16. R1 was critical: every phone upload sent "₹123" and the server refused it.
- Sync tests against a fake server, migration tests, cleanup test, backup test.
- Weekly backup: JSON of every phone table in `Downloads/Nivi`, newest 4 kept, "Back up now" in Settings. No restore screen.
- UX: swipe left to delete with Undo, "Discard changes?" on the edit sheets, layouts checked at 2x text, "Set balance" or "Set amount owed" on accounts never set.
- Investments first version: Money tab card plus an add and edit sheet for FD, RD, bond and SIP with payout schedule, on the live `holdings` table from migration 003 (Room version 5).
- Smoothness: highest refresh rate requested, baseline profile installer.

## Not verified yet (check these first)

1. Investments and card benefits were checked on the emulator in demo mode on 2026-12-02 (FD with mark as received and Undo, delete with Undo keeps payouts, fund search with the live AMFI file, offline restart, card benefits sheet, lounge tap, best card tip). Still open: both against the real server, and on the owner's phone.
2. Sync fixes against the real server, after the owner applies 004.
3. The payout editor and the Undo paths against the real server. Checked in demo mode and with the fake server in `SyncTest` on 2026-12-17.
4. Fast swipe on a real phone. The pager (tab swipe) and row swipe share the left swipe. Material guidance says bottom tabs should not swipe. Ask the owner whether to turn tab swiping off.
5. Backup on Android 8 and 9 (writes to the app's own folder there, which uninstall deletes).
6. 120 Hz and animation feel on the owner's phone.
7. CAS import with a real CAMS or KFintech detailed statement. Only made-up PDFs were tried. Also PDF reading in a release build (R8 build passed, not run).
8. From commit `4a76fb2`: a local release build with R8, the full test run after the last small edits, a real in-app Google sign-in, and the "Download update" tap. See PRD 13.26.

## Known small gaps (deferred)

- "Discard changes?" forgets that a field changed after a screen rotation.
- Home's budget ring text spills a little at 2x text.
- Tags picked before switching to Move come back in Expense. Income starts on the last spending account.
- Deleting an account leaves its moves showing "Account to Cash in hand". Account delete asks first and has no Undo.
- Review items R11 to R18 in `docs/android-review.md` (minor).
- Holdings: no SMS rules. The received amount is the projected one and can not be edited yet (TDS cuts it). `account_id`, `units` and `price` on transactions are not sent yet.
- `docs/android-review.md` was being edited by another session. It does not yet mark R1 to R10 as fixed.

## Next work items, in order

1. Commit the working tree (PRD 13.27). Then a local release build with R8 and a test install.
2. Bank picker in Add account, using the 006 bank list. Waits for the owner's yes.
3. Check the "Not verified" list above on the emulator.
4. Premium animations design pass with the owner, judged on the owner's phone.
5. SMS capture helper app (M5), then Khata, QR pay, Ask AI, loans, insurance, goals (PRD 13.23).

Owner steps: the Android OAuth client for in-app Google sign-in (PRD 13.26), publish `v1.0.1` to try the update flow, run migration 006 and the logo upload script, confirm 004 and 005 ran, the categories cleanup SQL, the Play Protect message.
