# Capture helper: payments become drafts by themselves (design)

Date: 2026-12-18. Owner decisions in this document are marked "Owner". Calls made by the builder are marked "Agent call". The wider plan is PRD_PLAN.md 13.4, 13.11 and 13.12. This document narrows it to version 1.

## Why

The owner types every expense by hand today. Nivi has an SMS reader (`automation/sms/SmsParser.kt`) with tests, but nothing calls it.

Some banks have stopped sending SMS for small UPI payments (the owner says below ₹500). So SMS alone misses many daily spends. Payment apps still show a notification for each payment. The owner receives money mostly on PhonePe and pays with several apps (Owner, 2026-12-18).

Nivi is used by several people, each with their own account and their own phone model (Owner, 2026-12-18). So nothing here may assume one phone, one bank or a computer nearby.

Success: after a payment, a draft shows up in Nivi within a minute. The owner confirms it in one tap, or fixes the amount, category or account first. Nothing is saved as an expense without that tap.

## Goals

- Read bank SMS and payment app notifications on the owner's phone.
- Turn each into a draft with amount, money in or out, the other party, time, and a guessed account and category.
- A review list where each draft is confirmed, edited or skipped.
- Spot drafts that are probably already logged by hand and say so, so nothing counts twice.
- Keep Nivi itself free of the permissions that Play Protect blocks, so Nivi updates always install.

## Non-goals for version 1

- Email capture. Decided later (PRD_PLAN.md Part 5, "Email parsing").
- Importing the last 90 days of SMS on first run (PRD 13.4). Comes in version 2.
- The `parse_rules` table (learning a whole new message format, PRD 13.12). Comes in version 2. Version 1 does use `merchant_rules` and `capture_sources` (see Data and sync).
- Pairing a debit and a credit as one transfer between own accounts (PRD 13.11 step 3).
- Receipt photos (OCR).
- Google Play release.

## Anti-goals (a failure even if it works)

- Saving an expense without the owner's tap.
- Reading notifications from apps that are not payment apps, or SMS from personal phone numbers.
- Sending raw message text to Supabase. Raw text stays on the phone.
- Keeping OTP messages.
- Logging the same payment twice because the bank sent an SMS and the app sent a notification for it.

## Constraints

- Play Protect (India pilot) blocks apps installed from a browser, chat app or file manager when they ask for `RECEIVE_SMS`, `READ_SMS`, `RECEIVE_MMS`, `BIND_NOTIFICATION_LISTENER_SERVICE` or accessibility. Nivi's manifest must never hold these. CI already fails the build if the main manifest asks for SMS or notification access.
- The helper itself asks for these, so its own install may be blocked. Owner decision (2026-12-18): "pause now, Play later". Nivi shows each person how to pause Play Protect scanning for the one helper install, then turn it back on. A cable install (`adb install`) is only an option for the owner. Publishing on Google Play comes later, once more people use capture (Google reviews SMS access case by case, and there is a one-time $25 developer fee). Whether the India block has an "install anyway" button is not checked.
- On Android 13 and newer, notification access for a sideloaded app is a "restricted setting". The owner opens App info for the helper, taps the menu, chooses "Allow restricted settings", then grants access.
- Both APKs must be signed with the same key, or the signature permission below fails. So the helper ships from the same CI release job as Nivi. A debug build of one with a release build of the other will not talk.
- minSdk 26, targetSdk 36, same as Nivi.
- The owner does not use the browser or work profiles for any of this, and does not set up gh. Releases happen on every push to main.

## Approaches

**Apps.**
1. Two APKs: Nivi plus a small helper (PRD 13.4). Picked. Nivi stays clean and updates freely. The helper is allowed once and rarely changes.
2. One APK with SMS and notification access. Rejected: every Nivi update could be blocked on install.
3. Email only. Rejected for now: small UPI payments often send no email.

**Reading many apps.** Owner picked A on 2026-12-18.
- A. One shared reader for every app: amount, direction words, the other party. Messages it cannot read go to review as "Can't read this yet", and the reader is tuned from those real samples. Picked: works on day 1 across all the owner's apps.
- B. A separate reader per app. Rejected: needs real samples from each app first, and a new app means new work.

## How it works

```
SMS or notification
      |
      v
Helper (com.nivi.capture): filter, drop OTP, save raw row
      |  broadcast to com.nivi.app, protected by the signature permission
      v
Nivi: read new rows, parse, match account and category,
      check "already logged", save a capture_events row (pending)
      |
      v
Review list: Confirm -> expense saved, Edit -> sheet, Skip -> rejected
```

### The helper app (`com.nivi.capture`, new Gradle module `:capture`)

- No screens except one small status screen: SMS allowed or not, notification access on or not, a button to open each setting, and "Last message seen at".
- `SmsCaptureReceiver` for `SMS_RECEIVED`. Keeps a message only when the sender looks like a business id (letters, like `AX-HDFCBK` or `JD-PHONPE`), never a phone number.
- `NotificationCaptureService` (a notification listener). Keeps a notification only when its app is in the allowlist and the text has an amount (₹, Rs or INR followed by digits).
- Drops anything that looks like an OTP before saving (same words as `SmsParser`: OTP, one time password, verification code).
- Saves each kept message in its own small SQLite table: id, channel (sms or notification), sender or package name, title, text, posted time, read flag. The same text from the same sender in the same minute is saved once.
- Never parses. All reading lives in Nivi, so a better reader ships with a normal Nivi update.
- Shares rows through a `ContentProvider` that needs the permission `com.nivi.permission.READ_CAPTURES`, protection level `signature`. Only apps signed with the same key can read it.
- After saving, sends an explicit broadcast with `setPackage("com.nivi.app")`, needing the same permission.
- Deletes rows 30 days after Nivi marked them read.
- The watch list starts with all popular payment and bank apps, each switched on (Owner, 2026-12-18). Each person can switch any of them off in Settings. Nivi changes the list through the provider, so a new app needs no helper update. Exact package names are checked before release (Agent call):
  - Payment apps: PhonePe, Google Pay, Paytm, Amazon Pay, CRED, BHIM, MobiKwik, WhatsApp Pay is skipped (it is a chat app)
  - Bank apps: SBI YONO, HDFC, ICICI iMobile, Axis, Kotak, Bank of Baroda, PNB, Canara, Union Bank, IDFC First, IndusInd, Yes Bank, Federal Bank, AU Bank

### Nivi (`com.nivi.app`)

- Declares `<uses-permission android:name="com.nivi.permission.READ_CAPTURES"/>` and `<queries><package android:name="com.nivi.capture"/></queries>`. No blocked permissions.
- Also declares the `READ_CAPTURES` permission itself, with the same signature level. Nivi is installed before the helper, and Android does not grant a permission that no installed app has declared yet.
- A receiver for the helper's broadcast starts a one-off WorkManager job. The same job also runs when the app opens and every few hours, in case a broadcast was missed.
- The job reads unread rows, parses each, saves a `capture_events` row, and marks the helper row read.
- A unit test reads the merged main manifest and fails if a blocked permission is present (PRD 13.4 rule).

### Reading a message

- SMS goes through `SmsParser` (exists, tested).
- Notifications go through one shared reader built on the same pieces: amount, direction (paid, sent, debited versus received, credited), the other party ("to X", "from X", "paid X"), and the posted time.
- Account guess: last 4 digits in the text matched against the owner's accounts and cards. For an app notification with no digits, the `account_id` on that app's `capture_sources` row, set the first time the owner confirms an account for it.
- Type guess (PRD 13.11 owner rules): money out is an expense. Money in asks "Income" or "Paid back" each time (Owner, 2026-12-18). Paid back is kept with a note and left out of income totals, and moves into splits once splits are built. How it is stored is left to the builder. If the other side matches one of the owner's own accounts (last 4 digits, UPI id or card), suggest a transfer. Any guess sets "needs a look" with a plain reason, like "Is this your own account?".
- Category guess: the `merchant_rules` row for the same merchant name, saved whenever the owner confirms or changes a category. Else no category, and the draft asks for one.
- Confidence: high when amount, direction and account are all found. Anything less is marked "needs a look" in review.
- A message with no amount or no direction is kept as "Can't read this yet", showing the raw text on the phone only, with Skip and "Add by hand".

### Twice the same payment

The same payment can arrive as a bank SMS and an app notification. Before a draft is shown (Agent call):
- Same amount, same direction, posted within 10 minutes of another capture: merged into one draft. The SMS wins for the account, the notification wins for the other party's name.
- Same amount and direction as an expense already saved within 1 day, same account when known: shown as "Probably already logged" with Skip as the main button.

### Review list

- Home shows a card "3 payments to check" when there are pending drafts. Tapping it opens a Review panel, the same way Search opens (Agent call).
- The bell's unread count is not used for this, because those are budget and score alerts.
- Each row: the other party, amount, time, app or bank icon, and the guess (category, account).
- Each row shows the type it will save as (expense, income or move). Tapping the type changes it.
- Buttons: Confirm (saves the row as that type with `capture_event_id` set), Edit (opens the existing expense sheet with the guess filled in), Skip (status rejected).
- Confirm on a draft with no category is not possible. It opens Edit instead.

### Data and sync

- Owner rule (PRD 13.12): what the owner teaches is saved in Supabase, so a new phone gets it back. So version 1 syncs `capture_events`, `merchant_rules` and `capture_sources`. All three server tables already exist (migrations 001 and 003).
- `capture_events` on the server has `channel`, `parsed`, `status`, `note`, `dedup_hash`. The phone entity `CaptureEventEntity` names the channel column `source`, and nothing syncs it yet. Version 1 lines the phone up with the server.
- There is no general outbox. Sync in `data/FinanceRepository.kt` pushes waiting expense rows, then pulls whole tables. The three tables get their own push and pull in the same style. `capture_events` is pushed before expenses, because `expenses.capture_event_id` points at it on the server.
- The watch list in the helper comes from `capture_sources`. Nivi writes the enabled packages and senders into the helper's provider after each sync.
- `raw_text` is never sent. It stays in the phone table only. `parsed` holds amount, merchant, date, direction, account hint.
- `expenses.capture_event_id` and `needs_review` exist on the server (migration 003) but not on the phone's `ExpenseEntity`. The phone database goes from version 6 to 7: those two columns, `merchant_rules` and `capture_sources` tables, and the renamed capture column.
- No server migration is expected. If one is needed it is 007. Migrations that already ran are never edited.
- The weekly backup (`data/Backup.kt`) writes every phone table to the public Downloads/Nivi folder. It must leave out `raw_text`.

### Onboarding

- Settings gets an "Auto-capture" row: helper installed or not, SMS on or off, notifications on or off, and which apps are watched, each with a switch.
- When the helper is missing, the row explains the steps in plain words: get the helper APK from the same GitHub release, pause Play Protect scanning for the install if the phone refuses it, turn scanning back on, allow SMS, then allow restricted settings and notification access.
- The steps depend on the phone. Nivi reads the brand and Android version itself and shows only what applies: "Allow restricted settings" on Android 13 and newer, plus autostart and battery steps on Xiaomi, Oppo, Vivo, realme, OnePlus and similar brands that stop background apps. Nobody is asked what phone they have.
- Settings also warns when the helper has not seen any message for a few days while it is switched on, because a battery setting may have stopped it.

### Release

- The CI release job also builds `:capture` with the same key and attaches it to each release as `Nivi-Capture-v<helper version>.apk` (Agent call).
- The helper has its own version number, raised by hand only when the helper changes. It does not follow the release tag, or the owner would be told to reinstall it on every push. Settings shows when the installed helper is older than the one in the release.
- The update check (`data/Updates.kt`) takes the first `.apk` of the latest release. It must pick `Nivi-v*.apk` by name, or it could offer the helper as the Nivi update.
- The CI checks gain one: the `:capture` module builds and its tests pass.

## Testing

- Unit tests: the notification reader on sample texts (made up from each app's known wording until real samples arrive), OTP drop, business sender filter, merge of SMS plus notification, "Probably already logged", and the manifest guard.
- Emulator: the helper can be fed test SMS with the emulator console and test notifications from a tiny test app or `adb shell cmd notification post`. This checks the hand-off end to end.
- Real phone (owner): install both release APKs, make a ₹10 UPI payment from each app the owner uses, receive one on PhonePe, and check each shows up once in review. Record whether the helper install was blocked and how it was done.

## Built so far

Part 1 (plan docs/superpowers/plans/2026-12-18-capture-helper.md) was built on 2026-12-18: the helper app, the hand-off to Nivi, the manifest guard test, the update check fix and the release job. Checked on the emulator: a bank SMS and a payment notification each became a pending capture event in Nivi with the right amount and merchant. An OTP SMS, an SMS from a phone number and a notification with no amount were all ignored. Part 2 (reader, review list, Settings) and part 3 (sync, phone database 7, backup) were built the same day and checked on the emulator, see PRD_PLAN.md 13.31. Left: a real phone test and the first real sync.

## Open checks (not known yet)

- Whether the owner's phone blocks the helper install from a browser, and whether `adb install` is also scanned.
- The exact wording of each app's notifications. Version 1 starts from a shared reader and is tuned from the owner's real samples in review.
- Whether a payment app hides the amount in the notification (some show only "Payment successful"). Those land in "Can't read this yet".
- Which banks still send SMS for small payments.

## Owner questions

- Do the payment apps show a notification when the owner pays someone, with the amount in it? Check: pay ₹10 with each app and look at the notification shade. If an app stays silent on payments it sends, bank app notifications become the main source for small spends.

Answered on 2026-12-18: phones are many brands (steps shown per brand), all popular banks are watched, paybacks ask each time, other people install by pausing Play Protect for now.

## Left to the builder

- Module layout inside `:capture`, Room schema of the helper table, WorkManager job names, how often the safety job runs.
- Exact look of the Review panel and the Home card, following docs/UI_REVAMP.md.
- Which sample texts go in tests before real samples exist.
