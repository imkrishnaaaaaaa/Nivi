# Capture helper, part 1 of 3: helper app, hand-off and release (plan)

> For agentic workers: REQUIRED SUB-SKILL: use superpowers:executing-plans to work through this plan task by task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** a second app, `com.nivi.capture`, catches bank SMS and payment app notifications and hands them to Nivi, which saves them as pending capture events. Both apps ship in every release.

**Architecture:** the helper keeps raw messages in a small SQLite table and shares them through a ContentProvider locked by a signature permission. It pings Nivi with a broadcast. Nivi runs a WorkManager job that reads new rows, parses them with `SmsParser`, saves `capture_events` rows and marks the helper rows read.

**Tech stack:** Kotlin, Android framework only in the helper (SQLiteOpenHelper, ContentProvider, BroadcastReceiver, NotificationListenerService, a plain View status screen). Room and WorkManager on the Nivi side, as today.

**Spec:** docs/superpowers/specs/2026-12-18-capture-helper-design.md

**Later parts (not in this plan):** part 2 is the shared notification reader, the "probably already logged" check, the review list and the Settings row. Part 3 is sync of `capture_events`, `merchant_rules` and `capture_sources`, the phone database version 7, and the backup exclusion of raw text.

## Global constraints

- Nivi's manifest never holds `RECEIVE_SMS`, `READ_SMS`, `RECEIVE_MMS`, `BIND_NOTIFICATION_LISTENER_SERVICE` or accessibility.
- Permission name `com.nivi.permission.READ_CAPTURES`, protection level `signature`, declared by both apps.
- Provider authority `com.nivi.capture.provider`. Broadcast action `com.nivi.capture.NEW`, sent with `setPackage("com.nivi.app")` and the permission above.
- Both apps are signed with the same key: the default debug key locally, the release key from the same environment variables in CI.
- The helper keeps its own version (1.0.0, code 1), raised by hand. It does not read `NIVI_VERSION`.
- minSdk 26, targetSdk 36, compileSdk 36, Java and Kotlin target 17.
- Raw message text never leaves the phone.
- No secrets in tracked files. File text: no em dashes, comments say why.

## Review focus

1. A notification that updates itself many times (progress, "payment processing" then "paid") must not create many rows. Same package, same text, same minute is one row.
2. A long SMS arrives in parts. The parts of one message are joined before filtering.
3. Nivi is not signed in, or is in demo mode with no book: rows stay unread in the helper and are picked up later.
4. The helper is not installed: Nivi's job finds no provider and ends quietly.
5. An SMS from a 10 digit phone number that says "Rs 500 debited" (a scam or a friend) is never kept.

---

### Task 1: helper module that builds, with the same signing

**Files:**
- Modify: `android-native/settings.gradle.kts` (include `:capture`)
- Create: `android-native/capture/build.gradle.kts`, `android-native/capture/proguard-rules.pro`
- Create: `android-native/capture/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: module `:capture`, application id `com.nivi.capture`, namespace `com.nivi.capture`, release signing from `NIVI_KEYSTORE_FILE`, `NIVI_KEYSTORE_PASSWORD`, `NIVI_KEY_ALIAS`, `NIVI_KEY_PASSWORD`.

- [x] Step 1: add the module with the android application and kotlin android plugins, JUnit and Truth for tests, R8 on for release.
- [x] Step 2: run `./gradlew :capture:assembleDebug`. Expected: BUILD SUCCESSFUL.

### Task 2: filters (what is kept)

**Files:**
- Create: `capture/src/main/java/com/nivi/capture/CaptureFilter.kt`
- Test: `capture/src/test/java/com/nivi/capture/CaptureFilterTest.kt`

**Interfaces:**
- Produces: `object CaptureFilter { fun isBusinessSender(sender: String): Boolean; fun looksLikeOtp(text: String): Boolean; fun hasAmount(text: String): Boolean; fun keepSms(sender: String, body: String): Boolean; fun keepNotification(pkg: String, text: String, watched: Set<String>): Boolean; val DEFAULT_APPS: Set<String> }`

- [x] Step 1: write the failing tests:
  - `isBusinessSender("VM-HDFCBK")`, `"AX-PHONPE"`, `"HDFCBK"` true. `"+919876543210"`, `"9876543210"`, `"09876543210"` false.
  - `keepSms("VM-HDFCBK", "Rs 120.00 debited from A/c XX1234 to SWIGGY")` true.
  - `keepSms("VM-HDFCBK", "123456 is your OTP for Rs 500")` false.
  - `keepSms("+919876543210", "Rs 500 debited from A/c XX1234")` false.
  - `keepSms("VM-HDFCBK", "Your statement is ready")` false (no amount).
  - `keepNotification("com.phonepe.app", "Received ₹250 from Ravi", DEFAULT_APPS)` true. Same text from `"com.whatsapp"` false.
  - `hasAmount` true for "₹1,234.50", "Rs.99", "INR 10". False for "rs" inside a word, like "hours 5".
- [x] Step 2: run `./gradlew :capture:testDebugUnitTest`. Expected: FAIL (CaptureFilter missing).
- [x] Step 3: implement. Business sender: no digits-only body after an optional `+`, and at least 3 letters.
- [x] Step 4: run the tests. Expected: PASS.

### Task 3: store and provider (the locked door)

**Files:**
- Create: `capture/src/main/java/com/nivi/capture/CaptureStore.kt` (SQLiteOpenHelper)
- Create: `capture/src/main/java/com/nivi/capture/CaptureProvider.kt`
- Modify: `capture/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: table `captures(_id INTEGER PRIMARY KEY AUTOINCREMENT, channel TEXT, sender TEXT, title TEXT, body TEXT, posted_at INTEGER, read_at INTEGER)` with a unique index on `(channel, sender, body, posted_at / 60000)`. Table `watch(pattern TEXT PRIMARY KEY, channel TEXT, enabled INTEGER)`.
- Produces: `CaptureStore.save(ctx, channel, sender, title, body, postedAt): Boolean` (true when a new row was added, then the broadcast is sent), `CaptureStore.watchedApps(ctx): Set<String>` (the `watch` rows when any exist, else `DEFAULT_APPS`).
- Produces: `content://com.nivi.capture.provider/captures` query (unread rows when the selection is `read_at IS NULL`), update (sets `read_at`). `content://com.nivi.capture.provider/watch` query, insert, delete. Read and write need `READ_CAPTURES`.
- Rows read more than 30 days ago are deleted on each save.

- [x] Step 1: write the store and provider, declare the permission and the provider in the manifest.
- [x] Step 2: `./gradlew :capture:assembleDebug`. Expected: BUILD SUCCESSFUL.

### Task 4: listening

**Files:**
- Create: `capture/src/main/java/com/nivi/capture/SmsCaptureReceiver.kt`
- Create: `capture/src/main/java/com/nivi/capture/NotificationCaptureService.kt`
- Create: `capture/src/main/java/com/nivi/capture/StatusActivity.kt`
- Modify: `capture/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `CaptureFilter`, `CaptureStore.save`, `CaptureStore.watchedApps`.
- Produces: broadcast `com.nivi.capture.NEW` to `com.nivi.app` after each new row.

- [x] Step 1: SMS receiver for `android.provider.Telephony.SMS_RECEIVED`, guarded by `android.permission.BROADCAST_SMS`. Joins parts per sender, then `keepSms`, then save.
- [x] Step 2: notification listener. Reads title, text and big text. `keepNotification`, then save. Skips ongoing notifications and group summaries.
- [x] Step 3: status screen: SMS permission state with an "Allow SMS" button, notification access state with an "Open notification access" button, and the time of the last saved message. Launcher activity.
- [x] Step 4: in debug builds only, `com.android.shell` is added to the default watch list, so `adb shell cmd notification post` can test the listener.
- [x] Step 5: `./gradlew :capture:assembleDebug :capture:testDebugUnitTest :capture:lint`. Expected: all pass.

### Task 5: Nivi side

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/nivi/app/capture/CaptureSignalReceiver.kt`
- Create: `app/src/main/java/com/nivi/app/capture/CaptureImportWorker.kt`
- Create: `app/src/main/java/com/nivi/app/capture/CaptureRow.kt` (pure: helper row to `CaptureEventEntity`)
- Modify: `app/src/main/java/com/nivi/app/NiviApplication.kt` (import once on start)
- Test: `app/src/test/java/com/nivi/app/capture/ManifestGuardTest.kt`, `app/src/test/java/com/nivi/app/capture/CaptureRowTest.kt`

**Interfaces:**
- Consumes: the provider and broadcast above, `SmsParser.parse`, `generateDedupHash`, `CaptureEventDao.insert` (ignores a repeat `dedup_hash`).
- Produces: `fun toCaptureEvent(bookId: UUID, channel: String, sender: String, title: String?, body: String, postedAt: Long, now: Instant): CaptureEventEntity` with `source` = channel, `status` = "pending", `parsed` = JSON with amount (paise), merchant, date, direction.

- [x] Step 1: write the failing tests:
  - `ManifestGuardTest`: the source manifest, and the merged debug manifest when it exists under `build/intermediates`, contain none of the blocked permissions, and do contain `com.nivi.permission.READ_CAPTURES`.
  - `CaptureRowTest`: an HDFC SMS "Rs 120.00 debited from A/c XX1234 to SWIGGY" gives amount 12000, direction DEBIT, status pending, a 64 character dedup hash. A PhonePe notification "Received ₹250 from Ravi" gives amount 25000, direction CREDIT, source "notification". The same row twice gives the same hash.
- [x] Step 2: run `./gradlew :app:testDebugUnitTest --tests '*capture*'`. Expected: FAIL.
- [x] Step 3: manifest: declare and use the permission, `<queries>` for the helper, the receiver guarded by the permission. Receiver enqueues unique work `capture_import` with `ExistingWorkPolicy.APPEND_OR_REPLACE`. Worker: no book or no provider, return success. Else read unread rows, insert events, mark each row read only after its insert, log `Imported N captures`.
- [x] Step 4: run the tests. Expected: PASS. Then the full `./gradlew lint testDebugUnitTest`.

### Task 6: release carries both apps

**Files:**
- Modify: `.github/workflows/android.yml`
- Modify: `app/src/main/java/com/nivi/app/data/Updates.kt`

- [x] Step 1: the release step builds `:app:assembleRelease :capture:assembleRelease` with the same signing variables. The helper APK is renamed to `Nivi-Capture-v<helper versionName>.apk` and added to the release files and the uploaded artifact.
- [x] Step 2: the update check picks the asset whose name starts with `Nivi-v` and ends with `.apk`, so it never offers the helper as a Nivi update.
- [x] Step 3: the workflow file still parses as YAML. Both release APKs build locally with `./gradlew assembleRelease`.

### Task 7: end to end on the emulator

- [x] Step 1: install both debug APKs. Grant `RECEIVE_SMS` with `adb shell pm grant` and notification access with `adb shell cmd notification allow_listener`.
- [x] Step 2: send an SMS from the emulator console with a bank style sender and a debit text. Expected: Nivi logs `Imported 1 captures`.
- [x] Step 3: post a notification from the shell with "Paid ₹42 to Chai Point". Expected: Nivi logs another import.
- [x] Step 4: send an OTP SMS and an SMS from a phone number. Expected: no import.
- [x] Step 5: record what worked and what could not be tested in PRD_PLAN.md and the design doc.

## Rulings made while building (2026-12-18)

- The helper stores messages with SQLiteOpenHelper, not Room. A ContentProvider hands out a Cursor directly, and the helper stays at 36 KB with no annotation processor. Cost if wrong: moving to Room later is one small file.
- The helper must also `uses-permission` READ_CAPTURES, not only declare it. Found by the emulator test: Android refused the "new message" signal with "Permission Denial". Fixed in the helper manifest.
- The update check skips any asset starting with `Nivi-Capture` instead of looking for `Nivi-v`, because old releases name Nivi's APK `app-release.apk`. Tests cover both.
- `toCaptureEvent` takes no "now". The event time is when the message arrived, which is when the payment happened.
- The helper APK in a release is named `Nivi-Capture-v<helper version>.apk`, the helper's own version, not the release tag.
- The capture events keep the phone's `source` column name for now. Lining it up with the server's `channel` waits for part 3 (sync).
