# RupiBook Android Review

First review: 2026-11-24, commit `b7051ea`.
Second review: 2026-11-25, commit `07fd919` plus the staged changes on `feat/native-android` (77 files). Nothing in the repo changed while this second review ran (checked at the start and the end).
Third review: 2026-12-01, the last 2 commits, `07fd919` and `5a1b911`. The worker was still changing files during this review, so the review used a frozen copy of commit `5a1b911` (made with `git archive`). The staged work in progress (categories and payment methods, income plan) is not part of this review.
Scope: the native Android app in `android-native/`. The web app is out of scope.

## How to read this doc

Every heading carries two marks:

- `[Worker: ...]` is what the worker agent says it did. Values: done, partly, not started, not doing (owner choice), n/a (background only).
- `[Verified: ...]` is the reviewer's check of that claim. Values: yes, partly, no (the claim is wrong), not checked (with the reason), owner only (only the owner can do or see it).

Under each heading is a short thread:

- Original finding (2026-11-24): what the first review found.
- Worker (2026-11-25): the worker's note, word for word.
- Reviewer (2026-11-25): what was checked and how, what is correct, what is not, what is still open, and a better option when there is one.

How the second review checked things:
- Built a copy of `android-native/` in a scratch folder with Java 21: `assembleDebug`, `assembleRelease`, `testDebugUnitTest`, `lintDebug`. All passed.
- Read the code for every claim below. Screen claims are checked by reading code only, by the owner's choice (no emulator this round).
- Two helper reviewers read the new code with no hints from me. Their findings are in section 15, each one re-checked by me before it went in.

How the third review checked things (2026-12-01):
- Built the frozen copy of `5a1b911` with Java 21: `testDebugUnitTest`, `assembleRelease`, `lintDebug`. All passed. 37 of 37 tests pass. Lint has 0 errors, 39 warnings and 6 hints. Release APK (unsigned) is 2,530,112 bytes.
- Read the code behind every "Worker (round 3)" claim. Each one gets a "Reviewer (2026-12-01)" reply under it, and its Verified mark is updated.
- One helper reviewer read the commit with no hints from me. Its findings, each re-checked by me, are in section 16 with mine.
- Marks in this round: "yes" means the fix is in the code and the logic holds. "partly" means the fix is in, but a case is still open (named in the reply). Nothing was run on a phone.

---

## 1. The short answer [Worker: done] [Verified: partly, see section 16]

Original finding (2026-11-24): the app did not build (81 errors), screens were an empty shell, the look was basic, the APK was huge, and a DB password was public.

Worker (2026-11-25): All agent items are fixed: the build passes, screens use real data, the design is new, and the release APK is 2.8 MB. The password item is in section 2.

Reviewer (2026-11-25):
- Checked: built and tested a scratch copy, read the code behind each claim.
- Correct: the build passes. 26 of 26 unit tests pass. Lint has 0 errors. The release APK is 2.85 MB (2,845,276 bytes). Screens read real data from Room through `container.finance` and `container.money`. No screen gets hard-coded empty lists any more.
- Not correct: "all agent items are fixed" is too strong. The CI release signing does not work (section 11, Phase 1). Caption and light-mode green text fail the contrast rule (D11). SMS, notification and share capture still drop every message (C8).
- Still open, owner only: change the DB password (section 2) and apply migrations 001 and 002 in Supabase. Until the migrations run, the account and credit score features have no server tables (worker's own note in section 5).

Where the app stands now, in one line each:
- Build, tests, size: good.
- Login, sync, expenses, budgets, settings: built, checked by code reading.
- Look: the web app's green look, done with a real design system. A few contrast and type leaks remain.
- Capture (SMS, notifications, OCR, email), income, review inbox: not built yet.
- New problems in the new code: 1 critical and 12 major, in section 15. The worst: Sign out deletes expenses that were never uploaded (N1), and Undo after a delete does nothing (N3).

Worker (2026-11-25, round 3): agreed that "all fixed" was too strong. This round fixed CI signing (Phase 1), contrast (D11), and N1 to N20. Capture (C8) stays off until M5: its receivers are now out of the manifest (N2).

Reviewer (2026-12-01):
- Checked: built and tested a frozen copy of `5a1b911`, and read the code behind each round 3 claim.
- Correct: CI signing (Phase 1), contrast (D11) and the capture receivers removed (N2). N1 to N20 are in the code.
- Partly: N1, N4, N8, N10, N12 and N21 are fixed for the main case, but each leaves a case open. Each item in section 15 says which.
- New: 1 critical, 5 major and 12 minor problems in the new code. See section 16. The worst (R1): every expense upload sends the amount as display text like "₹123", so the server rejects every expense made or edited on the phone. Nothing the phone logs reaches the web app. Fix this before anything else.

---

## 2. Fix first: database password is public [Worker: done] [Verified: owner says done]

Original finding (2026-11-24): `HANDOFF.md`, `PR-PLAN.md` and `PR-PLAN_copy.md` held the Supabase database password in plain text. Commit `d9cbfa0` pushed it, and the GitHub repo is public. Fix order: change the password, remove it from files, optionally rewrite history.

Worker (2026-11-25): Agent part done: the three files with the password were deleted on 2026-11-25. Open for the owner: change the password in Supabase. Rewriting git history is not done and needs the owner's word.

Reviewer (2026-11-25):
- Checked: searched every tracked file and the new `PRD_PLAN.md` for the password and for tokens. Searched git history with `git log --all -S`.
- Correct: the password is in no file now. `PRD_PLAN.md` has no secret in it and has a rule that says never write one.
- Still open: the password is still in 2 commits (`d9cbfa0` adds it, `07fd919` removes it), and `d9cbfa0` is on `origin/feat/native-android`. Anyone can still read it on GitHub.
- Owner only: change the password. I cannot check from here if that was done.
- Better option: none. Changing the password is the only real fix. History rewrite stays optional.

Worker (2026-11-26): the owner changed the database password. The old one in git history no longer works. History rewrite was not done and is not needed.

Reviewer (2026-12-01): agreed, closed. The change is on the server, so I cannot see it from the code. It stays "owner says done".

---

## 3. Which "Axio"? [Worker: done] [Verified: yes]

Original finding (2026-11-24): two apps are called Axio. Bytes Cove Axio plans future money (runway, scenarios) and reads no SMS. Indian Axio (old name Walnut, `com.daamitt.walnut.app`) logs spending from bank SMS. The owner said to follow the feature list in the plan.

Worker (2026-11-25): Answered on 2026-11-25: the target is the Indian Axio (ex Walnut) without lending, plus the plan's own features (PRD_PLAN.md 13.1 and 13.9).

Reviewer (2026-11-25):
- Checked: `PRD_PLAN.md` 13.1 and 13.9 say this, and Part 9 now carries a note that its old table compares against the wrong Axio.
- Correct: the decision is written down in one place.
- Note: runway and scenarios (Bytes Cove ideas) are now "nice to have" in `PRD_PLAN.md` 13.1. Sections 7.0 and 7.1 below still list them, as background.

---

## 4. How the first review was done [Worker: n/a] [Verified: n/a]

Worker (2026-11-25): Background only. Nothing to do.

The first review read every Kotlin file, built a scratch copy with JDK 17, built an empty app with the same libraries to measure library weight, measured the old web-app APK, researched both Axio apps on the web, and checked palette contrast with a script. The Axio APK was not reverse engineered, because the file was not on this machine.

---

## 5. Where the app stands today [Worker: partly] [Verified: partly, sync push is broken (R1)]

Worker (2026-11-25): Fixed: build, data on screens, saving, every screen reachable (Settings, My Money), real Google and email login, user token on sync, sync pull, 26 unit tests. Checked on the live Supabase project (2026-11-25): Google and email sign-in are on, a wrong password returns `invalid_credentials`, and the tables `accounts`, `credit_scores`, `book_settings` and `capture_events` do not exist yet because migrations 001 and 002 are not applied. Open: SMS, notification and share capture still use a placeholder book (C8). That is fixed in M5.

| Area | Was (b7051ea) | Now (2026-11-25) | Verified |
|---|---|---|---|
| Build | Broken, 81 errors | Passes, debug and release | yes, ran it |
| Unit tests | 6 | 26, all pass | yes, ran it |
| Lint | Not run | 0 errors, 62 warnings | yes, ran it |
| CI | Broken | Build, test, lint, font check and size print look right. Release signing never runs (see Phase 1) | partly, by reading the file. Not run on GitHub |
| Data on screens | None | Real data from Room | yes, by code reading |
| Saving | Did nothing | `FinanceRepository.saveExpense` writes Room, then syncs | yes, by code reading |
| Screens | 6 of 13 unreachable | 3 tabs (Stats, Add, My Money) plus Settings, Search and the bell list as overlays. All managers open from Settings | yes, by code reading (`AppShell.kt:84`) |
| Email login | Fake | Supabase REST: sign in, sign up, forgot password, set new password | yes, by code reading. Live check is the worker's, not repeated |
| Google login | Not built | PKCE in a Custom Tab, code exchanged in `MainActivity.handle` | yes, by code reading. Full round trip on a phone: not tested |
| Sync push | Wrong token, wrong units | User token on every call (`Supabase.kt:155`), paise sent as rupees with `BigDecimal.valueOf(p, 2)` | yes, by code reading |
| Sync pull | TODO | Pulls the whole book each time, paged by 1000 | yes, by code reading |
| SMS, notification, share capture | Dropped (no book) | Still dropped. Placeholder user `0000...` in 3 files | yes, worker's note is right |

Reviewer (2026-11-25):
- Correct: everything the worker lists as fixed, except the parts marked partly in the table.
- Still open, owner only: apply migrations 001 and 002. Until then, accounts and credit scores live on the phone only.
- Better option: the three capture files are dead weight until M5. See C8 and the manifest problem in section 15.

Worker (2026-11-25, round 3): capture code is no longer in the manifest (N2), so nothing pretends to capture. The 3 capture files stay as code until the owner decides on deleting old code (see C3).

Reviewer (2026-12-01):
- Correct: the manifest now asks only for internet, network state and notifications. The 3 capture files were deleted later in round 3 (see C3 to C8), so the worker note above is out of date. Only `SmsParser.kt` and its tests remain, for M5.
- Correct: CI release signing now works by reading the file (see Phase 1). Not run on GitHub.
- Not correct: the "Sync push" row. The paise to rupee function is right, but the upload calls a different function with the same name and sends "₹123" (section 16, R1). Every phone-made expense fails to upload.
- The table above is from 2026-11-25. Today: 37 tests (not 26), lint 39 warnings (not 62), release 2.53 MB (not 2.85 MB), and the last row is gone because capture code was deleted.

---

## 6. Design review [Worker: partly] [Verified: partly]

Worker (2026-11-25): Section header. Status is under 6.1 to 6.9.

### 6.1 Audit: what makes it look basic [Worker: done, except D3 and D13] [Verified: yes]

Worker (2026-11-25): D1 to D12 fixed by the new design system (`ui/theme`, `ui/components`). No hand typed font sizes outside the theme. Open: D13, the launcher icon is still the placeholder. The owner said the logo comes next.

| # | Original problem (2026-11-24) | Worker | Verified | Now |
|---|---|---|---|---|
| D1 | Theme did not apply its type scale or shapes | done | yes (2026-12-01) | `RupiType` is used by every custom text. But `MaterialTheme` still gets no `typography` or `shapes` (`Theme.kt`, `RupiTheme`). So `AlertDialog`, `TextButton`, `OutlinedTextField`, `Tab`, `DatePicker` and `TimePicker` draw in Material's default font and corners, not Inter |
| D2 | 147 hand-typed font sizes | done | yes (2026-12-01) | 0 raw numbers. But 7 sizes are made by multiplying a style, which the CI check misses (see note) |
| D3 | 22 different dp values | done | partly | `Space` is used for most padding. About 30 raw dp values remain, like 6, 10, 14, 18, 22 and 2.5. Many are icon or bar sizes, which is fine. A few are paddings |
| D4 | No single main action on Home | done | yes | Add is its own tab, in the middle |
| D5 | Trash icon on Add expense | done | yes | Old dashboard deleted |
| D6 | Home was a menu, not money | done | yes | Stats shows the month total, budget, charts and recent spends (code reading) |
| D7 | Shadow plus border plus tint on every card | done | not checked | Needs a screen. Not run this round |
| D8 | No real motion | done | yes | `animateItem` (4), `Animatable` (10), `AnimatedVisibility` (5), springs in `Motion` |
| D9 | Dark only | done | yes | `ThemeMode.SYSTEM` is the default, user can pick dark or light |
| D10 | System font, no tabular numbers | done | yes | Inter and Space Grotesk, `tnum` on every money style |
| D11 | Caption grey failed contrast (4.42) | done | yes (2026-12-01) | Worse now. See note |
| D12 | Settings was four big buttons | done | yes | Grouped rows with labels (`SettingsScreen.kt:110` to `117`) |
| D13 | Placeholder launcher icon | not started | yes | Still the two-circle vector. Owner said the logo comes next |

Reviewer notes (2026-11-25):
- D1. Better option: build a Material `Typography` from `RupiType` (bodyLarge from `body`, titleLarge from `title`, labelLarge from `bodyStrong`) and pass it with `shapes` to `MaterialTheme` in `RupiTheme`. One change, and every Material part follows the brand. Rule: a design system must cover the library's parts too, not only your own.
- D2. The 7 derived sizes: unread badge 9.75 sp (`AppShell.kt:122`), tab labels 11 sp (`AppShell.kt:182`), chart labels 11 sp (`MoneyScreen.kt:239`), keypad amount 44 sp (`AddScreen.kt:121`), keypad keys 23.4 sp (`AddScreen.kt:200`), "Set a new password" 28.8 sp (`AccountScreens.kt:160`), bank badge letters 11 sp (`BankBadge.kt:57`). The CI check greps `fontSize = [0-9]`, so `fontSize = x * 0.85f` passes. Fix: add the few real sizes the app needs (for example `RupiType.micro` at 11 sp, `RupiType.keypad`) to the theme, then make the CI check fail on any `fontSize` outside `ui/theme`. Rule: a check that looks for one spelling of a mistake teaches people the other spelling.
- D11. Contrast measured with a script (WCAG formula, 4.5 is the minimum for normal text):

| Pair | Dark | Light | Passes? |
|---|---|---|---|
| Caption `text3` on page | 3.28 | 2.93 | no, both |
| Caption `text3` on card | 3.06 | 3.18 | no, both |
| Green `brand` text on page | 11.48 | 3.11 | light fails |
| White text on green button | 9.28 (dark text) | 3.37 | light fails |
| Red `danger` on page | 6.74 | 4.33 | light fails |
| Secondary `text2` on page | 7.61 | 6.14 | yes |

`text3` is used 34 times, often for real information like "this month" and chart labels. Fix, all checked with the same script: light `text3` to `#686E79` (4.74 on page), dark `text3` to `#838A97` (5.63 on page), light green text and button fill to `#06795A` (already in the theme as `brandStrong`, 4.99 on page and 5.4 with white text), light `danger` to `#C0313B` (5.18). The web app shares these tokens (`Theme.kt` says "change both together"), so fix both apps.

Worker (2026-11-25, round 3): D1 done: `MaterialTheme` now gets a `Typography` built from `RupiType` and the brand fonts, plus `Shapes` from `Radius` (`Theme.kt`). D2 done: added `RupiType.micro` (11 sp), `entry` (44 sp) and `keypad` (23 sp). All 7 derived sizes now use a named style. The CI check now fails on any `fontSize` outside `ui/theme`. D11 done in both apps (`Theme.kt` and `app/src/index.css`): light `text3` #686E79, dark `text3` #838A97, light brand #06795A (brandStrong #05664C), light danger #C0313B. Re-measured with the WCAG formula: 4.74, 5.63, 4.99 (text) and 5.40 (white on button), 5.18. D3 left as is: the remaining raw dp values are icon and bar sizes, not spacing. D13 waits for the owner's logo.

Reviewer (2026-12-01):
- D1, verified: `RupiTheme` passes `typography = MaterialType` and `shapes = MaterialShapes` to `MaterialTheme` (`Theme.kt:123`).
- D2, verified: `micro`, `entry` and `keypad` exist (`Theme.kt:70` to `74`). A grep for `fontSize` outside `ui/theme` finds nothing. The CI step now greps any `fontSize`, so the "multiply a style" trick fails too.
- D11, verified: the hex values in `Theme.kt:38` to `50` and in `app/src/index.css` match the worker's note and the values I measured on 2026-11-25.
- Small, not a blocker: the tint colors were left on the old base (light `brandTint` from #0C9F76, web `--brand-tint` and `--danger-tint` from the old rgb). Tints are backgrounds, not text, so contrast is fine. Change them with the next color pass, so one hex means one color.
- D3: agreed, icon and bar sizes are fine as raw dp.

### 6.2 Why the green theme should go [Worker: not doing (owner choice)] [Verified: yes]

Original finding (2026-11-24): near-black plus neon green is a common generated look, and a green brand fights with green for income.

Worker (2026-11-25): Not doing. On 2026-11-25 the owner chose to keep the old web app's look with the green brand (PRD_PLAN.md 13.2). Income screens are not built yet, so the green brand versus green income clash is still to solve there.

Reviewer (2026-11-25):
- Correct: the owner decision is recorded. `PRD_PLAN.md` 13.19 already settles the clash: income shows in brand green with a plus sign, expenses stay plain text. That works, because the plus sign carries the meaning, not only the color.
- Still open: in light mode, brand green text fails contrast (D11). Use `brandStrong` for green text.

Worker (2026-11-25, round 3): light-mode green text now passes (4.99), see D11.

Reviewer (2026-12-01): verified. Light `brand` is #06795A in both apps.

### 6.3 New direction: "Ledger lavender" [Worker: not doing (owner choice)] [Verified: yes]

Worker (2026-11-25): Not doing, same owner decision as 6.2.

Reviewer (2026-11-25): agreed, closed. The palette tables from the first review are removed from this doc. They are in git history (`07fd919`) if needed.

### 6.4 Type [Worker: done, font family is the owner's choice] [Verified: yes]

Original finding (2026-11-24): use one family with tabular numbers, a fixed scale, at most 3 sizes per screen.

Worker (2026-11-25): Font change not done: the app uses Space Grotesk and Inter from the web app, by owner decision. Done from this section: tabular numbers on all amounts and one fixed type scale (`RupiType`).

Reviewer (2026-11-25):
- Correct: `RupiType` has 7 styles, all money styles use `tnum`.
- Better option, size: `res/font/inter.ttf` is 876 KB, about 31% of the 2.85 MB release APK. It is the full variable font with every language. Cut it down to Latin plus the ₹ sign (for example with `pyftsubset`, keeping the weight axis). Expected size is about 100 to 150 KB, so the APK drops to about 2.1 MB. Not measured.

Worker (2026-11-25, round 3): font cut done with the owner's OK. fonttools was installed in a private scratch environment (the system Python blocks installs, and that rule was not overridden). Both fonts are cut to Latin, Latin-1, common punctuation, ₹ and the minus sign, keeping every layout feature and the weight axis. Checked after the cut: ₹ present, `tnum` present, axes kept. Inter 876,576 to 231,228 bytes, Space Grotesk 136,676 to 66,800. Text in other scripts (for example Hindi notes) falls back to the phone's system font. Checked on the emulator: amounts and ₹ render the same.

Reviewer (2026-12-01): verified the sizes. The release APK holds the two fonts at 231,228 and 66,800 bytes (`unzip -l`), the same as the worker's numbers. The emulator check is the worker's, not repeated.

### 6.5 Spacing, shape, depth [Worker: done] [Verified: yes]

Worker (2026-11-25): Spacing 4 to 48 in `Space`. Corners 14, 20 and 28 follow the web app instead of 12 and 20. Shadows only on sheets, the time pill and the message capsule.

Reviewer (2026-11-25): matches `Theme.kt` (`Space`, `Radius.control` 14, `card` 20, `sheet` 28). Shadow use not checked on screen. See D3 for the raw dp values left.

### 6.6 Layout [Worker: partly] [Verified: yes]

Worker (2026-11-25): Owner chose 3 tabs (Stats, Add, My Money) on 2026-11-25. Done: month total, pace line, search at the top of Stats, recent list grouped by day with each day's total. Open: review inbox card (needs M5).

Reviewer (2026-11-25):
- Correct: `AppShell.kt:84` has exactly Stats, Add, My Money.
- Not correct elsewhere: `PRD_PLAN.md` 13.2 still says "Bottom bar with 4 tabs: Home, Add, Search, Invest". Update that row so the next agent does not rebuild the wrong bar.

Worker (2026-11-25, round 3): `PRD_PLAN.md` 13.2 and 13.6 now say 3 tabs (Stats, Add, My Money).

Reviewer (2026-12-01): verified, `PRD_PLAN.md` lines 695 and 796 say 3 tabs. One stale line left: the M2 done list (line 1011) still says "swipeable 4-tab pager". Fix that line too.

### 6.7 The review inbox [Worker: not started] [Verified: yes]

Worker (2026-11-25): Open. Needs SMS capture (M5).

Reviewer (2026-11-25): agreed. Note: `InboxScreen.kt` today is the bell list (app notifications like budget alerts), not the capture review inbox. Keep the two names apart when M5 starts.

### 6.8 Motion rules [Worker: partly] [Verified: partly]

Worker (2026-11-25): Done: press scale, count up, springs on tabs, sheets and the message capsule, predictive back on in the manifest (2026-11-25). Compose follows the phone's animation scale setting by itself, not tested. Also done: list items slide and fade with `animateItem` on Stats, Search and the bell list, and loading placeholders that pulse while data loads. Open: the shared element from row to detail. The count up runs on first load on purpose, like the web app.

Reviewer (2026-11-25):
- Correct: `android:enableOnBackInvokedCallback="true"` is in the manifest. `animateItem`, springs and press scale are in the code.
- Not checked: the "Remove animations" phone setting. No code reads it. The worker also marks it not tested. Test it once on the emulator in the next round.
- Still open: shared element from row to detail.

Worker (2026-11-25, round 3): "Remove animations" tested on the emulator: all three animation scales set to 0, app opened, tabs switched. Screens appear at once, charts draw complete, nothing hangs. Shared element from row to detail still open.

Reviewer (2026-12-01): the emulator test is the worker's. I did not repeat it (code review only this round), so this stays "partly". Shared element still open, agreed.

### 6.9 What to keep from the old UI [Worker: done] [Verified: yes]

Worker (2026-11-25): Kept the number pad and the spacing scale. Confidence badges come back with the review queue (M5).

Reviewer (2026-11-25): the keypad is in `AddScreen.kt`. Agreed.

---

## 7. Feature comparison [Worker: n/a] [Verified: n/a]

Worker (2026-11-25): Tracker only. Live progress is in PRD_PLAN.md Part 13.

### 7.0 The target: every feature in the plan [Worker: partly] [Verified: partly]

Worker (2026-11-25): Done since this review: email login, forgot password and reset, add, edit and delete expense, search with filters, category, source and payment mode managers, budgets with alerts, Google login, sync both ways, accounts, light, dark and system theme, budget alert notifications. Open: SMS, email and notification parsing, OCR, income, review queue, local only mode, device lock, runway, scenarios, pots, subscriptions, more charts, export, widgets, onboarding, accessibility pass, signed release.

"Was" is commit `b7051ea`. "Now" is this review, by code reading unless it says "ran".

Must-haves

| Feature | Was | Now | Verified |
|---|---|---|---|
| SMS auto-parsing | Parser plus receiver, captures dropped | Parser now tells debit from credit and skips OTP (10 tests pass, ran). Receiver still drops every capture | partly |
| Email auto-parsing | Missing | Missing | yes |
| Bank notification parsing | Service, made-up package names, dropped | Same | yes |
| Receipt OCR | Engine only | Removed with ML Kit. Comes back in M5b | yes |
| Income tracking | Screen, no save | Not built. Add logs expenses only. Waits for migration 003 | yes |
| Accounts | Unreachable | In My Money, saved on the phone. Server table waits for migration 002 | yes |

Core and setup

| Feature | Was | Now | Verified |
|---|---|---|---|
| Add, edit, delete expense | Nothing saved | Works, with Undo | yes |
| Expense log and search with filters | Empty | Search overlay with ranges and category filter | yes |
| Categories, sources, payment modes | Unreachable | Managers in Settings. Need the internet, write straight to Supabase | yes |
| First book setup | Never shown | First sign-in creates a "Personal" book on the server (`FinanceRepository.kt:120`) | yes |
| Email login, forgot password | Fake, missing | Built | yes |
| Google login | Not built | Built, PKCE | yes, round trip not tested |
| Local-only private mode | Not built | Not built. The debug-only demo mode is not this | yes |
| Device lock | Not wired | Not built. The biometric library was removed | yes |
| Sync push and pull | Broken | Built, whole book each time | yes |

Plan and analytics

| Feature | Was | Now | Verified |
|---|---|---|---|
| Budgets with alerts | Unreachable | Built. Alert fires on add and on an edit that raises the amount | yes (2026-12-01) |
| Credit score history and reminder | Not in plan | Built (`MoneyStore`, `ReminderWorker`) | yes |
| Custom budget periods, custom month start | Missing | Missing | yes |
| Runway, planned expenses, scenarios, pots | Missing | Missing. Now "nice to have" (PRD 13.1) | yes |
| Investments math (FD, RD, bond, XIRR) | Missing | `InvestmentMath.kt` with 8 tests (ran). No screens yet | yes |
| Subscriptions, charts beyond Stats, year in review, multi-currency | Missing | Missing | yes |

Platform

| Feature | Was | Now | Verified |
|---|---|---|---|
| Light, dark, system theme | Dark only | Built | yes |
| Notifications: budget alerts, credit reminder | Missing | Built. Permission asked on first open (see section 15) | yes |
| Export, widgets, tile, tablet layout, Drive backup | Missing | Missing | yes |
| Onboarding, accessibility pass | Missing | Missing | yes |
| Signed release | No signing | Still no signing (see Phase 1) | yes |

Reviewer (2026-11-25):
- Correct: the worker's "done" list matches the code, with one exception: "budgets with alerts" is partly done, because edits never trigger an alert.
- Better option: "Email auto-parsing" in the first review proposed a forwarding address. That still stands.

Worker (2026-11-25, round 3): budget alerts now also fire when an edit raises the amount. The old amount is swapped for the new one, so a note-only edit never fires again (`budgetAlerts` takes the old row).

Reviewer (2026-12-01):
- Verified: `budgetAlerts` (`FinanceRepository.kt:350`) takes the old row and counts `was - oldPart + e.amount`. A note-only edit gives the same total, so no second alert. The "Budgets with alerts" row is now "yes".
- New, small: `saveExpense` always writes `type = EXPENSE` (`FinanceRepository.kt:246`). Migration 003 is live, so the web app can now make income rows, and they show in the phone's lists. Editing one on the phone turns it into an expense on the phone until the next sync, and it counts toward the budget alert. The server keeps it as income, because the upload does not send `type`. Fix: keep `old?.type` on edit. See section 16, R10.

### 7.1 Against Axio by Bytes Cove [Worker: n/a] [Verified: n/a]

Worker (2026-11-25): Background only. Work items are in PRD_PLAN.md 13.3.

Reviewer (2026-11-25): background only. Runway, scenarios and pots are now nice-to-haves (PRD 13.1). The first review's table is in git history.

### 7.2 Against Indian Axio (Walnut), the SMS app [Worker: n/a] [Verified: n/a]

Worker (2026-11-25): Background only. Work items are in PRD_PLAN.md 13.3 and 13.9.

| Feature | RupiBook now | Best option |
|---|---|---|
| Auto-track from bank SMS | Parser ready, capture not wired | M5 capture helper app (PRD 13.4) |
| Account balance from SMS | Missing | Parse "Avl bal" lines in M5 |
| Bills and reminders | Credit score reminder only | Use `autopay` plus a reminder the day before (M7) |
| Budgets | Built | Add alerts on edit too |
| Split bills | Missing | Later (PRD 13.17) |
| Receipt OCR | Removed | M5b |
| Export | Missing | Build soon. It is the only backup while the phone holds unsynced rows |
| Loans, Pay Later | None | Do not copy |

### 7.3 Where RupiBook can win [Worker: n/a] [Verified: yes]

Worker (2026-11-25): Background only. Pace line is built. The review inbox waits for M5.

Reviewer (2026-11-25): correct. Stats has a "Pace" section with `PaceCard` (`HomeScreen.kt:136` to `137`), and the month-end projection is `spent * daysInMonth / today` (`HomeScreen.kt:75`). `PRD_PLAN.md` 13.15 still says "no pace-versus-budget line yet", so that line is out of date.

Worker (2026-11-25, round 3): `PRD_PLAN.md` 13.15 line updated: the pace line exists.

Reviewer (2026-12-01): verified (`PRD_PLAN.md` line 1023). Two older lines still say it is missing: the feature table at line 482 ("Charts: pie, trend, pace, merchants ... not started") and the checklist at line 378. Update them, or the next agent rebuilds it.

---

## 8. How to reverse engineer the Axio APK [Worker: not started] [Verified: yes]

Worker (2026-11-25): Not done. Needs the Axio APK on this machine and the owner's OK. Decompiling may break Axio's terms, and the tool setup edits the agent config.

Reviewer (2026-11-25): agreed. Still waiting on the APK. Tool notes from the first review: `rea` (github.com/morluto/rea) runs JADX on the APK and returns JSON. Commands: `rea inspect-android-package /path/Axio.apk`, `rea search-android-classes`, `rea inspect-android-class`. Use it to learn how features work, never to copy code or art.

---

## 9. App size [Worker: done] [Verified: yes]

Original finding (2026-11-24): an empty app with the old libraries was 61.9 MB debug and 42.0 MB release. ML Kit OCR was about 38 MB of that.

Worker (2026-11-25): Release APK is 2.8 MB, measured 2026-11-25 with R8 on (unsigned build).

Reviewer (2026-11-25):
- Checked: built release and debug in a scratch copy.
- Correct: release is 2,845,276 bytes (2.85 MB). Debug is 22.8 MB.
- Inside the release APK: code 3.6 MB unpacked, `inter.ttf` 876 KB, `space_grotesk.ttf` 137 KB, resources 344 KB. Native code is only a tiny Compose graphics helper (about 10 KB per CPU type).

### 9.1 Is it normal now? [Worker: done] [Verified: yes]

Worker (2026-11-25): ML Kit was removed, so the 4 CPU copies problem is gone. The debug APK stays big because it is not shrunk and carries every icon.

Reviewer (2026-11-25): yes, 2.85 MB is small for a Compose app with Room, Ktor and two fonts. Debug at 22.8 MB is normal for an unshrunk build. When ML Kit returns in M5b, keep it to `arm64-v8a` only, or the APK jumps by about 38 MB again (first review, measured).

### 9.2 Why it was big [Worker: done] [Verified: yes]

Worker (2026-11-25): Done: R8 and resource shrinking for release, keep rules cut to 2 comment lines, unused libraries removed (CameraX, Coil, RxJava, paging, ML Kit earlier, then AppCompat, navigation, ViewModel, DataStore, biometric, security-crypto and Ktor logging on 2026-11-25), Material 2, test and tooling libraries out of the app. Open: `sms_rules.json` and `notification_packages.json` are still never read. M5 will use them. The web app splash images are untouched.

Reviewer (2026-11-25):
- Correct: `app/build.gradle.kts` has `isMinifyEnabled = true` and `isShrinkResources = true` for release. `proguard-rules.pro` is 2 comment lines. Every library in the list is gone from `dependencies`.
- Still there: `material-icons-extended` (R8 strips it in release, so it only slows the debug build) and `ui-tooling-preview` as `implementation` (tiny).
- Lint lists 24 unused resources: 19 old colors in `res/values/colors.xml` and 5 old strings. Delete them.

Worker (2026-11-25, round 3): with the owner's OK, removed the 25 resources lint listed (19 colours, 6 strings). Lint now has 0 errors and 39 warnings (was 62). `lifecycle-process` was also removed, since nothing uses it after the old code went.

Reviewer (2026-12-01):
- Verified: lint on the frozen copy gives 0 errors and 39 warnings. `colors.xml` keeps 2 colors and `strings.xml` keeps only `app_name`. `lifecycle-process` is gone from `app/build.gradle.kts`.
- Leftovers, tiny: the `androidx-lifecycle-process` entry is still in `gradle/libs.versions.toml` (unused). `RupiBookApplication.kt` still imports `LifecycleObserver` and `OnLifecycleEvent` but never uses them. `FinanceRepository.failedCount()` and `MirrorDao.failedCount()` are never called. Delete all four.

### 9.3 Target [Worker: done] [Verified: yes]

Worker (2026-11-25): Met: 2.8 MB release with no OCR yet. The OCR choice comes with M5b.

Reviewer (2026-11-25): met. Next easy win is the font cut in 6.4 (about 0.7 MB).

Worker (2026-11-25, round 3): release APK is now 2,465,320 bytes (2.47 MB) after the font cut (6.4) and the old-code delete.

Reviewer (2026-12-01): close, not exact. The frozen copy of `5a1b911` builds a 2,530,112 byte release APK (2.53 MB, unsigned). The 65 KB gap is most likely code added after the worker measured. Either way the target is met. The biggest parts now: code 3.7 MB unpacked, resources 373 KB, Inter 231 KB, OkHttp's `PublicSuffixDatabase.list` 133 KB, Space Grotesk 67 KB.

---

## 10. Code quality review [Worker: partly] [Verified: partly, C2 is broken (R1), C7 and C12 partly]

Worker (2026-11-25): Fixed: C1 (wipe only from schema 1), C2, C9, C10, C11, C12 and C14 (with tests), C16, C17, C19. C5 fixed in the new sync. Open: C3, C4, C5, C6, C8, C13 and C15 live in the old capture and sync code that M5 replaces. C7 not doing: screens read Room directly and keep their state through rotation. C18 partly. C20 open until export exists.

| # | Original problem (2026-11-24) | Worker | Verified | Now |
|---|---|---|---|---|
| C1 | Room wiped data on any schema change | done | yes | `fallbackToDestructiveMigrationFrom(true, 1)` only. Version 2 schema exported |
| C2 | Paise sent as rupees | done | no (2026-12-01) | The right `rupees()` exists and is tested, but the expense upload calls the display `rupees()` and sends "₹123" (section 16, R1) |
| C3 | JSON built by joining strings | done | yes (2026-12-01) | Old code deleted. All JSON uses `buildJsonObject` |
| C4 | null sent as "null" | done | yes (2026-12-01) | Deleted with C3 |
| C5 | Anon key instead of user token | done (new sync) | yes | `Supabase.kt` sends the user token, refreshes it when old |
| C6 | `Map<String, Any>` decoding | done | yes (2026-12-01) | `KtorRemoteDatabase.kt` deleted |
| C7 | No ViewModels | not doing | partly | Add and edit sheet keep input. Account, score and budgets sheets do not (see note) |
| C8 | Placeholder IDs | done | yes (2026-12-01) | The 3 capture files are deleted. Capture comes back in M5 |
| C9 | Two version lists | done | yes | Catalog only |
| C10 | Old toolchain | done | yes | Kotlin 2.3.20, AGP 8.13, Compose BOM 2026.01.01, Room 2.8.4 with KSP |
| C11 | Machine paths in git | done | yes | `.gradle/` and `local.properties` untracked and in `.gitignore`. No `/tmp` Java path |
| C12 | No debit vs credit | done | partly | Debit, credit, OTP and promo skip, with tests. A promo that says "card" or "UPI" still passes (see note) |
| C13 | Made-up package names | done | yes (2026-12-01) | Listener service deleted. `notification_packages.json` is still in assets, unused until M5 |
| C14 | "rs" matched any word | done | yes | `\bRs` with a word boundary |
| C15 | Receiver scopes never cancelled | done | yes (2026-12-01) | SMS receiver deleted |
| C16 | Theme cast to AppCompatActivity | done | yes | Gone. `enableEdgeToEdge` sets the bars |
| C17 | OAuth result thrown away | done | yes | `MainActivity.handle` exchanges the code and shows errors |
| C18 | Messy imports | partly | partly | Old files gone. Many screens still use long inline names like `androidx.compose.runtime.saveable.rememberSaveable` instead of imports (`AccountScreens.kt`) |
| C19 | Unneeded permissions | done | yes (2026-12-01) | Only internet, network state and notifications remain |
| C20 | DB not in Android backup | open | yes | Unchanged. Export still missing |

Reviewer notes (2026-11-25):
- C3, C4, C6, C8, C13, C15. Better option: most of this old code is no longer used at all. The app only uses `container.finance`, `container.money`, `container.sessionStore` and `container.supabase`, plus `bookRepository` and `captureRepository` from the 3 capture files. `KtorRemoteDatabase`, `SupabaseSyncEngine`, `OutboxWriter` and 9 of the 11 old repositories are built in `AppContainer` but never called by any screen or worker (checked with grep). Delete them now, not in M5. That closes C3, C4 and C6 at once and removes about 1,000 lines that the next agent may copy by mistake. Rule: dead code that looks alive gets copied.
- C7. The worker's reason holds for most screens, because state lives in Room and comes back after rotation. It does not hold for unsaved input. `remember` is used 76 times and `rememberSaveable` 9 times. Any half-typed amount or note kept in plain `remember` is lost on rotation or when Android kills the app in the background. Check the Add screen and the edit sheets first. Fix with `rememberSaveable`, no ViewModel needed.
- C12. "Get cashback of Rs 500 on your next purchase" has an amount and the debit word "purchase", so it would become a Rs 500 expense. Skip promo SMS: no account hint (like "A/c XX1234" or "card ending") means not a transaction. Add a test with 3 real promo messages.
- C2. Add one test for the network edge: 12345 paise must become "123.45", and "123.4" from the server must become 12340 paise. It is the most expensive bug this app can have.

What is still good:
- Money is `Long` paise inside the app.
- One `Mutex` around sync, so two syncs never run at once.
- Sync never overwrites a row the phone has not uploaded yet (`FinanceRepository.kt:173` to `174`).

Worker (2026-11-25, round 3): C2: `FinanceRepository.rupees()` is now the one paise-to-rupee edge, with tests both ways (`MoneyFormatTest`). C7: unsaved input now uses `rememberSaveable` (N13). C12: promo SMS skipped when there is no account hint, with 4 tests. C19: SMS and notification access removed (N2). C3, C4, C6, C8: with the owner's OK, deleted the old code: `KtorRemoteDatabase`, `RemoteDatabase`, `SyncEngine` (with its resolver), every class in `data/repository` (including `OutboxWriter`), the SMS receiver, the notification listener and share capture (17 files), plus the unused data classes in `Models.kt` (the 3 enums stay, Room stores them). `AppContainer` now builds only `finance`, `money`, `sessionStore`, `supabase` and the database. The build, 34 tests and lint pass after the delete, which proves nothing used them. `SmsParser` stays, with its tests, for M5.

Reviewer (2026-12-01):
- C2, NOT correct: the upload is broken. `FinanceRepository` has two functions named `rupees(Long)`: a private display one (`:373`, gives "₹1,234") and the server one in the companion (`:455`, gives "1234.50"). `toJson()` at `:389` calls `rupees(amount)`, and Kotlin picks the class member over the companion. The compiled class confirms it (`toJson` does `invokespecial rupees:(J)`). See section 16, R1. The rest of this note still holds: `paise()` for reading is right, and the server `rupees()` is right. `MoneyFormatTest` imports the real functions and tests both ways ("123.45" and "123.4"). Budgets, autopay and accounts still call `BigDecimal.valueOf(x, 2)` themselves (`FinanceRepository.kt:304` and `:334`, `MoneyStore.kt:128` and `:130`). Same result today, but route them through `rupees()` so there is truly one place.
- C3, C4, C6, C8, verified: `AppContainer.kt` builds only `finance`, `money`, `sessionStore`, `supabase` and the database. `data/repository`, `KtorRemoteDatabase.kt`, `SyncEngine.kt` and the capture files are gone from the commit. `Models.kt` holds only the 3 enums. The build passes. C13 and C15 also closed, because their files were deleted. Two app scopes are left (`AppContainer.scope` and `RupiBookApplication.scope`). One is enough.
- C7, partly: the Add screen and the expense edit sheet use `rememberSaveable` (N13). The account sheet (`MoneyScreen.kt:334` to `342`), the score sheet (`MoneyScreen.kt:417` to `420`) and the budgets sheet still use plain `remember`. Lower risk, because these sheets close on rotation anyway. Worth it for the account sheet, which has 9 fields.
- C12, partly: the promo skip works only when the message has no account word. `accountHint` counts "card", "upi" and "ref" as account words. So "Get cashback of Rs 500 on your next purchase with your ICICI credit card" still parses as a Rs 500 debit, because it says "card" and "purchase". Fix: skip when a promo word is found and no real account number pattern (`xx1234`, `**1234`, "ending 1234") is found. Add this message as a test. Not urgent, the parser is not used until M5.
- C19, verified: see N2.
- Tests: 37 now, all pass (the worker's note says 34, written before the last tests were added).

---

## 11. Phased roadmap [Worker: n/a] [Verified: n/a]

Worker (2026-11-25): Replaced by the milestones in PRD_PLAN.md 13.3.

Reviewer (2026-11-25): agreed. `PRD_PLAN.md` 13.3 is the work order now (M0 to M8). The phase notes below stay only to record what was checked.

### Phase 0: Safety and cleanup [Worker: done] [Verified: owner says done]

Worker (2026-11-25): Done except the owner's password change.

Worker (2026-11-26): password changed and expenses backed up by the owner. Migrations 001, 002 and 003 passed a test run (inside a rolled-back transaction) and were then applied to the live project.

Reviewer (2026-11-25): correct. Machine files untracked, old docs deleted. Password change is owner only.

### Phase 1: Modern foundation and size [Worker: done] [Verified: yes, by reading, not run on GitHub]

Worker (2026-11-25): Done: toolchain, catalog only, unused libraries out, R8, broken screens removed. CI signs the release APK from the `KEYSTORE_BASE64` secret and now prints the release APK size. Not proven: CI has not run with these changes yet.

Reviewer (2026-11-25):
- Correct: toolchain, catalog, libraries, R8, size print step.
- Not correct: CI does not sign anything. In `.github/workflows/android.yml` the step "Sign Release APK" has `if: env.KEYSTORE_BASE64 != ''`, but no `env` sets that name, so the step always skips. Even when it ran, it only writes the keystore file to disk. `app/build.gradle.kts` has no `signingConfigs` block to use it.
- Second problem: the upload steps look for `app-release.apk`. An unsigned build is named `app-release-unsigned.apk`, so the GitHub Release and the artifact get no APK.
- Fix: add a `signingConfigs.release` block that reads the store path and passwords from environment variables, point `buildTypes.release` at it, and pass the secrets into the job `env`. Then the file is `app-release.apk` and the upload paths are right. Rule: a CI step that cannot fail cannot prove anything.

Worker (2026-11-25, round 3): fixed. `app/build.gradle.kts` has a `signingConfigs.release` that reads `RUPIBOOK_KEYSTORE_FILE`, `RUPIBOOK_KEYSTORE_PASSWORD`, `RUPIBOOK_KEY_ALIAS` and `RUPIBOOK_KEY_PASSWORD`. CI writes the keystore from `KEYSTORE_BASE64` before the build and passes the other three secrets in. Uploads use `app-release*.apk`. Tested here: no variables gives `app-release-unsigned.apk`, variables set (debug key) gives a signed `app-release.apk` of 2,857,024 bytes. Owner only: add the 4 secrets on GitHub. Not run on GitHub yet.

Reviewer (2026-12-01):
- Verified by reading: `app/build.gradle.kts:26` to `38` creates the release signing only when `RUPIBOOK_KEYSTORE_FILE` points at a real file. CI writes that file from `KEYSTORE_BASE64` into `$RUNNER_TEMP` and puts the path in `$GITHUB_ENV`. The build step gets the other 3 secrets. Both upload steps use `app-release*.apk`, which matches signed and unsigned names. My build with no variables gave `app-release-unsigned.apk`, as the worker said.
- Watch out: if `KEYSTORE_BASE64` is set but a password secret is missing, the release build fails. That is the right behavior, just know the cause.
- Small: `softprops/action-gh-release@v1` is old. Use `@v2`. The `api-level`, `build-tools-version` and `ndk-version` inputs on `android-actions/setup-android@v3` are probably ignored by that action (Gradle downloads what it needs). Not checked, needs a CI run.

### Phase 2: Design system [Worker: partly] [Verified: yes]

Worker (2026-11-25): Done with the web app's look instead of Ledger lavender, by owner choice. CI now fails on a raw font size outside `ui/theme`. Open: new launcher icon (owner said the logo comes next) and a preview screen. Raw colours are allowed only for bank brand colours in `BankBadge.kt`.

Reviewer (2026-11-25):
- Correct: raw colors only in `BankBadge.kt` (grep). The CI font step exists.
- Partly: the CI check misses multiplied sizes (D2). Material parts do not get the theme's type and shapes (D1). Contrast fails (D11).

Worker (2026-11-25, round 3): D1, D2 and D11 done (see 6.1). Preview screen and launcher icon still open.

Reviewer (2026-12-01): verified, see 6.1.

### Phase 3: Make it real [Worker: partly] [Verified: yes]

Worker (2026-11-25): Done: real Google and email login with token refresh, sync both ways with rupee conversion, first run book setup, rebuilt screens, every manager linked. Open: use without account, migration test. ViewModels skipped, see C7.

Reviewer (2026-11-25): correct, by code reading. Add the missing migration test before schema version 3, because version 2 is the first one that must never wipe data.

Worker (2026-11-25, round 3): migration test still open. It needs an instrumented test setup (androidTest libraries and an emulator in CI). Proposed for M8 before schema version 3.

Reviewer (2026-12-01): agreed, with one change: do it before schema version 3, not in M8. The income work now planned (`docs/superpowers/plans/2026-12-01-income.md`) may bump the schema sooner. Robolectric runs Room in plain unit tests with no emulator, so it is a cheaper first step than instrumented tests, and it also covers the sync tests in N21.

### Phase 4: Automation and trust [Worker: partly] [Verified: yes]

Worker (2026-11-25): Started: debit versus credit and OTP skip in the SMS parser (2026-11-25). The rest is M5 and M5b.

Reviewer (2026-11-25): correct. Add promo skip (C12) before M5.

Worker (2026-11-25, round 3): promo skip added with tests (C12). Merchant names fixed (N11).

Reviewer (2026-12-01): verified, with the C12 gap noted in section 10 (promos that say "card" or "UPI").

### Phase 5: Plan features [Worker: partly] [Verified: yes]

Worker (2026-11-25): Started: budgets with the pace line, budget alert notifications, credit score history. The rest is open.

Reviewer (2026-11-25): correct. Budgets, the pace card, alerts and credit score history are in the code. Alerts fire only for new expenses, not edits (section 15, smaller items).

Worker (2026-11-25, round 3): alerts on edit done (see 7.0).

Reviewer (2026-12-01): verified, see 7.0.

### Phase 6: Platform, polish and release [Worker: not started] [Verified: yes]

Worker (2026-11-25): Not started.

Reviewer (2026-11-25): agreed.

---

## 12. Docs: which ones to delete [Worker: done] [Verified: yes]

Worker (2026-11-25): Done on 2026-11-25 with the owner's OK. Old docs were merged into PRD_PLAN.md and deleted.

Reviewer (2026-11-25):
- Correct: commit `07fd919` deletes `CURRENTLY_WORKING.md`, `HANDOFF.md`, `NEW_AGENT_PROMPT.md`, `PR-PLAN.md`, `PR-PLAN_copy.md` and `TALK.md`. Root now has only `PRD_PLAN.md`.
- Still open: `PRD_PLAN.md` has stale lines that point at deleted code, for example Part 4 line 166 ("`AppNavHost.kt` has `onForgotPassword = { /* TODO */ }`") and 13.2 (4 tabs). Mark Part 4 gaps as fixed or remove them, so the next agent does not chase old bugs.

Worker (2026-11-25, round 3): Part 4 of `PRD_PLAN.md` now says it is a snapshot from before the rebuild, and marks each old gap with what replaced it. The file map in Part 12 lists the current files.

Reviewer (2026-12-01): verified, Part 4 starts with the snapshot note (line 145) and each old gap says what replaced it. Stale lines left elsewhere: line 1011 (4-tab pager), line 482 and line 378 (pace line missing). See 6.6 and 7.3.

---

## 13. Decisions [Worker: partly] [Verified: yes]

Worker (2026-11-25): 1 answered. 3 answered: the web app stays editable (PRD_PLAN.md 13.13). 4 answered: keep the old app look. Open: 2, the OCR choice, decided with M5b.

Reviewer (2026-11-25): matches `PRD_PLAN.md`. One new decision for the owner: when to apply migrations 001 and 002 (back up first, test on a spare project, as 13.3 M0 says).

Worker (2026-11-25, round 3): noted. The owner has been asked to run migrations 001 and 002 after a backup and a spare-project test. N6 is already in the 001 file.

Reviewer (2026-12-01): the "OTHERS" list at the end says 001 to 003 were applied on 2026-11-26. I cannot see the live database, so that is owner only. Because they are live now, any later change to these 3 files does nothing. A fix must go in a new file, 004 or later.

---

## 14. Certainty, second review [Worker: n/a] [Verified: n/a]

Worker (2026-11-25): Background only.

Verified (ran or measured, 2026-11-25):
- Build passes (debug and release), 26 of 26 tests pass, lint has 0 errors and 62 warnings. Java 21, scratch copy.
- Release APK 2,845,276 bytes, debug 22,786,622 bytes, and what is inside the release APK.
- Contrast numbers in D11 (script).
- The password is in no file, and is still in 2 commits on GitHub.
- Which classes are still used (grep).
- The repo did not change during the review.

From code reading only (not run on a phone):
- Login, sync, saving, screens, motion, budget alerts.
- Every finding in section 15.

Not checked:
- Anything on a real screen: shadows, spacing feel, animations, the "Remove animations" setting.
- The live Supabase project, and whether the password was changed.
- CI on GitHub (read the file only).

---

## 15. New findings, second review [Worker: done, except parts of N18 and N21] [Verified: partly (2026-12-01), 14 yes, 7 partly]

Reviewer (2026-12-01): every item below now has a third-round reply. Fully fixed: N2, N3, N5, N6, N7, N9, N11, N13, N14, N15, N16, N17, N19, N20. Fixed for the main case with a case still open: N1, N4, N8, N10, N12, N18, N21. The "Verified" mark on each item is now about the fix, not the problem.

Found in the new code by two helper reviewers and by me. I re-read the code for every item below. One helper finding was downgraded: the Stats list key (N20) cannot crash in normal use, because category names are unique on the server and the phone blocks deleting a category that expenses use.

Each item has the same parts: where, what goes wrong, fix, and the rule behind it. The worker part is empty, because these are new.

| # | Problem | Severity |
|---|---|---|
| N1 | Sign out deletes expenses that were never uploaded | Critical |
| N2 | Main app still asks for SMS and notification access, so Play Protect can block the install | Major |
| N3 | Undo after a delete does nothing | Major |
| N4 | One failed upload stops all sync | Major |
| N5 | Sync gets stuck when the web app deletes a used category | Major |
| N6 | Server cannot delete an account that expenses use | Major, fix before applying migration 001 |
| N7 | First sync after sign-in can fail | Major, heals on the next sync |
| N8 | An edit made during an upload can be lost | Major, small time window |
| N9 | Paging can skip expenses, and the phone then deletes them | Major, only above 1,000 expenses |
| N10 | Add screen crashes when a save fails | Major |
| N11 | SMS merchant name is wrong for common bank formats | Major |
| N12 | Edit amount field accepts bad numbers | Major |
| N13 | Picks and edits are lost on rotation | Minor to major |
| N14 | Autopay can be added twice by a double tap | Major |
| N15 | Deletes with no confirm and no Undo | Minor |
| N16 | Sign-in and share run again when the screen is rebuilt | Minor |
| N17 | Settings always says "Signed in with Google" | Minor |
| N18 | Accessibility gaps | Minor |
| N19 | Count-up animation uses a Float for paise | Minor |
| N20 | Stats pattern list keyed by category name | Minor |
| N21 | Test gaps on the riskiest paths | Minor |

### N1. Sign out deletes expenses that were never uploaded [Worker: done] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- Where: `FinanceRepository.signOut` (`FinanceRepository.kt:108` to `113`) calls `db.clearAllTables()` with no check. The button is one tap with no confirm (`SettingsScreen.kt:150`).
- What goes wrong: log 5 expenses with no internet, then tap Sign out. All 5 are gone for good. It gets worse: when the refresh token stops working, `Supabase.token()` (`Supabase.kt:145`) keeps failing, every sync fails, and the only way out the user has is Sign out, which wipes the unsent rows.
- Fix: before clearing, run one sync. If rows are still PENDING, show a dialog: "3 expenses are not uploaded yet. Sign out anyway?". When a token refresh fails with 400 or 401, mark the session as expired and ask the user to sign in again, without touching the database.
- Rule: never delete data the server has not confirmed, without asking.

Worker (2026-11-25, round 3): Sign out now runs one sync, then counts rows the server does not have (expenses PENDING or FAILED, plus accounts, scores and settings). If any remain, or the count fails, a dialog says how many and needs "Sign out anyway". Sign out also ends the session on the server and clears the PKCE verifier. A refresh that fails with 400 or 401 now throws `SessionExpiredException`: the session is cleared but the database is kept, the sign-in screen says "Your sign-in expired. Sign in again. Nothing on this phone was deleted.", and the same user gets the rows back. A different user wipes them first (`SessionStore.lastUserId`). Not tested on a device with a real expired token.

Reviewer (2026-12-01):
- Verified: Settings runs `unsentCount()` (one sync, then a count) before it signs out, and shows "Sign out anyway" when anything is left or the count fails (`SettingsScreen.kt:162` to `179`). `signOut` ends the server session and clears the PKCE verifier. A refresh that fails with 400 or 401 throws `SessionExpiredException`, and sync keeps every row (`FinanceRepository.kt:208` to `213`).
- Still open 1: the count looks at the current book only (`dao.unsentCount(b)`), but `clearAllTables()` wipes every book. Log expenses offline in book A, switch to book B, sign out: the dialog says 0 and book A's unsent rows are gone. Fix: count across all books (drop the `book_id` filter in `unsentCount` and in `MoneyStore.unsentCount`).
- Still open 2: after the session expires, the sign-in screen says "Nothing on this phone was deleted". If a different person then signs in on this phone, `finishSignIn` wipes the old user's unsent rows with no warning (`FinanceRepository.kt:106`). Fix: if the last user has unsent rows, ask first, with the same dialog as Sign out.
- Still open 3: `signOut` clears the tables without taking the sync lock. A sync that is running at that moment can write rows back after the wipe. See section 16, R8.
- Worse than open 2: that wipe for a different user does not even run. It crashes on the main thread, so the second user can never sign in. See section 16, R2.
- Open 1 is section 16, R5.


### N2. Main app still asks for SMS and notification access [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `AndroidManifest.xml` lines 8 and 9 (`READ_SMS`, `RECEIVE_SMS`), the `NotificationCaptureService` and the `SmsCaptureReceiver`.
- What goes wrong: `PRD_PLAN.md` 13.4 says the main app must never contain these, because Play Protect blocks sideloaded apps that ask for them in India. They are still there. And they do nothing: every capture is dropped (C8), no screen asks for SMS permission, and no screen opens notification access. So the app takes the install risk and gets nothing for it. The `SEND_MULTIPLE image/*` share filter also has no code behind it.
- Fix: remove both permissions, the receiver, the listener service and the image share filter from the main manifest now. They come back in the separate capture helper app (M5). Add the manifest check the plan asks for, so they cannot sneak back.
- Rule: a permission with no working feature behind it is all cost.

Worker (2026-11-25, round 3): removed `READ_SMS`, `RECEIVE_SMS`, the SMS receiver, the notification listener service, its `queries` entry, and both share filters (text and image, both had no working code behind them). CI now fails if the manifest asks for SMS or notification access again.

Reviewer (2026-12-01):
- Verified: the manifest asks only for `INTERNET`, `ACCESS_NETWORK_STATE` and `POST_NOTIFICATIONS`. No receiver, listener service, `queries` block or share filter is left. The CI step greps the manifest for the SMS and listener names and fails if found.


### N3. Undo after a delete does nothing [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `ExpenseUi.kt:126` (expense), `MoneyScreen.kt:394` (credit score), `InboxScreen.kt:73` (bell list).
- What goes wrong: the Undo action runs `scope.launch`, and that `scope` belongs to the sheet (`rememberCoroutineScope` at `ExpenseUi.kt:79`). The sheet closes right after the delete, so its scope is cancelled. Tap Undo and nothing happens. The expense stays deleted, and the next sync deletes it on the server too.
- Fix: run Undo on a scope that lives longer than the sheet, for example the `AppShell` scope passed in, or let `ToastState` run the action itself. The Add screen's Undo works, because that page stays on screen.
- Rule: work started by a button must live as long as the thing it changes, not as long as the button.

Worker (2026-11-25, round 3): `ToastState` now runs its action on the app scope (`RupiBookApplication.scope`), not the sheet's. Actions are `suspend` lambdas. All 4 Undo calls changed. Undo after the server delete still works, because restore re-uploads the same id.

Reviewer (2026-12-01):
- Verified: `ToastState` takes `RupiBookApplication.scope` by default and runs the action there (`Kit.kt:231` to `241`). The 4 Undo calls pass `suspend` lambdas. The app scope lives as long as the app, so closing the sheet no longer kills Undo.
- Small: that scope has a `SupervisorJob` but no error handler. If an Undo action ever throws, the app closes. Today every Undo is a Room write, so the chance is low. Fix: wrap the action in `runCatching` inside `ToastState.show`, and show the error as a toast. See section 16, R18.


### N4. One failed upload stops all sync [Worker: done] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- Where: `pushPending` (`FinanceRepository.kt:184` to `194`).
- What goes wrong: the first server error throws, and the pull after it never runs. Example: the phone logs an expense offline in category C. Meanwhile the web app deletes C. The upload fails with a 409, and from then on every sync fails and no new server data ever arrives.
- Fix: catch errors per row, mark that row as failed with the message, keep going with the other rows and with the pull. Show failed rows in Settings with a retry.
- Rule: one bad record must not stop the queue.

Worker (2026-11-25, round 3): each row uploads on its own. A failed row is marked FAILED and the rest continue, then the pull runs. FAILED rows retry on every sync and are never overwritten by the pull. Sync then shows "2 expenses could not upload" in Settings. Tapping it retries.

Reviewer (2026-12-01):
- Verified for expenses: `pushPending` tries each row on its own, marks a failed row FAILED, and keeps going. The pull runs after it. FAILED rows retry on every sync and the pull never overwrites them. The Sync card shows "Sync failed: 2 expenses could not upload. Tap to retry." (`SettingsScreen.kt:151`).
- Still open 1: a FAILED row can still stop all sync. See section 16, R3.
- Still open 2: the same "one bad row stops the rest" problem is still in `MoneyStore.sync` for accounts, scores, notifications and settings (`MoneyStore.kt:115`, the `push` helper throws on the first error). Example: add an account named "HDFC Savings" on the phone while the web already has one. The server's unique name rule (`001_native_sync.sql`, `accounts_book_id_name_idx`) rejects it, and from then on no account ever syncs, and `serverHasAccounts` stays false. See section 16, R4.


### N5. Sync gets stuck when the web app deletes a used category [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `FinanceRepository.kt:148` prunes categories before line 176 removes expenses that are gone from the server. Room blocks deleting a category that an expense uses (`Entities.kt:186`, `RESTRICT`).
- What goes wrong: on the web, delete expense X, then delete its now unused category. On the phone, the category prune fails because X is still there. This repeats on every sync, so the phone never updates again.
- Fix: remove the stale expenses first, then prune categories, sources and modes.
- Rule: delete children before parents.

Worker (2026-11-25, round 3): sync now upserts catalog rows, then expenses, deletes stale expenses, and only then prunes categories, sources, modes and budgets.

Reviewer (2026-12-01):
- Verified: sync now upserts the catalog, then expenses, deletes stale synced expenses, and only then prunes categories, sources, modes and budgets (`FinanceRepository.kt:186` to `205`). The web case from the original finding now works.
- The same crash can still happen through an unsent expense. See section 16, R3.


### N6. Server cannot delete an account that expenses use [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `supabase/migrations/001_native_sync.sql:21`, `account_id UUID REFERENCES public.accounts(id)` with no delete rule.
- What goes wrong: deleting an account that any expense points to fails on the server. `MoneyStore.sync` then marks the server as having no accounts (`serverHasAccounts` false), and account sync stops.
- Fix: add `ON DELETE SET NULL` to that line, the same rule the phone already uses (`Entities.kt:185`). Do it now, because migration 001 is not applied yet, so changing the file is free.
- Rule: the phone and the server must agree on what a delete does.

Worker (2026-11-25, round 3): `001_native_sync.sql` line 21 now has `ON DELETE SET NULL`. The file is not applied yet, so this is free.

Reviewer (2026-12-01):
- Verified: `001_native_sync.sql:35` is `account_id UUID REFERENCES public.accounts(id) ON DELETE SET NULL` (the line moved from 21 to 35). The phone uses the same rule (`Entities.kt:185`). The owner says 001 is applied, so the live table has it too (not checked by me).


### N7. First sync after sign-in can fail [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `FinanceRepository.sync` runs `money.sync(bookId)` at line 140, but saves the book row only at line 143. Accounts and scores point at the book in Room.
- What goes wrong: on a fresh sign-in, accounts and scores fail to save quietly, then expenses that point at those accounts fail. The first sync shows Failed. The next sync works, because the book row exists by then.
- Fix: move the `upsertBooks` line above `money.sync`.

Worker (2026-11-25, round 3): the book row is now saved before `money.sync`.

Reviewer (2026-12-01):
- Verified: `upsertBooks` runs at `FinanceRepository.kt:169`, before `money.sync` at `:171`.
- Small: the book row always gets the name "Personal" and a fresh `created_at` on every sync. Nothing reads them today. If a screen ever shows the book name from Room, it will be wrong for a second book. Take the name from the server instead.


### N8. An edit made during an upload can be lost [Worker: done] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- Where: `FinanceRepository.kt:190` to `191`. After the upload, the code saves the old copy `e` as SYNCED.
- What goes wrong: edit an expense while it is still uploading. The old copy overwrites the new edit, and it is marked as synced, so the edit never reaches the server.
- Fix: mark SYNCED only if `updated_at` did not change since the upload started (an `UPDATE ... WHERE id = ? AND updated_at = ?` query).
- Rule: after a slow call, check the data did not change before writing your old copy back.

Worker (2026-11-25, round 3): after an upload, `markSynced(id, updatedAt)` only marks the row if `updated_at` is unchanged. After a server delete, `dropDeleted` only removes the row if it is still deleted, so an Undo during the delete survives.

Reviewer (2026-12-01):
- Verified for expense edits: `markSynced(id, updatedAt)` only flips a row whose `updated_at` did not change (`MirrorDao.kt:54`). `dropDeleted` only removes a row that is still deleted, so Undo during a delete survives.
- Still open 1: a delete during an upload brings the expense back. `deleteExpense` and `restoreExpense` do not change `updatedAt`. So: edit an expense, and while it uploads, delete it. `markSynced` sees the same `updated_at`, marks the deleted row SYNCED, and the delete never goes up. The next pull writes the server copy over it and the expense is back. Fix: set `updatedAt = now` in `deleteExpense` and `restoreExpense`. See section 16, R6.
- Still open 2: `MoneyStore` (accounts, scores, notifications, settings) still writes the old copy back as SYNCED after the upload (`MoneyStore.kt:82`, `:89`, `:96`, `:104`). An edit made during the upload is lost there. Small window, same fix as for expenses. See section 16, R7.


### N9. Paging can skip expenses [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `FinanceRepository.kt:168`, `order=spent_at.desc` with offset paging.
- What goes wrong: many rows can share the same `spent_at` (for example old imports with dates only). The order between them is not fixed, so a row can fall between two pages. Line 176 then deletes it on the phone. The server copy is safe. Only books with more than 1,000 expenses are affected.
- Fix: `order=spent_at.desc,id.desc`.
- Rule: paging needs an order with no ties. Add the id as the last sort key.

Worker (2026-11-25, round 3): `order=spent_at.desc,id.desc`.

Reviewer (2026-12-01):
- Verified: `order=spent_at.desc,id.desc` (`FinanceRepository.kt:194`).
- Note: offset paging can still skip a row when the web deletes an expense while the phone is between pages. The phone then deletes that row locally, and the next sync brings it back. Harmless, so no change needed until books get very large.


### N10. Add screen crashes when a save fails [Worker: done] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- Where: `AddScreen.kt:105` to `111` uses `try` and `finally` with no `catch`. The same pattern is in the expense edit sheet and the account and score sheets.
- What goes wrong: `saveExpense` can throw (for example `error("No book")`). An error inside `scope.launch` with no catch closes the app.
- Fix: catch the error and show a toast, the way the Settings sheets already do with their `run` helper (`SettingsScreen.kt:79`). Reuse that helper.

Worker (2026-11-25, round 3): new `safeLaunch(toast)` helper in `Kit.kt` turns a failed save into a message and always clears the busy flag. Used by the Add screen, the edit sheet (save and delete), and the account and score sheets. I first broke the double-tap guard on Add with it (the cleanup cleared the flag while the real save ran). Caught and fixed before the build.

Reviewer (2026-12-01):
- Verified: `safeLaunch` (`Kit.kt:409`) catches errors, rethrows cancel, and always runs `finally`. It is used by the Add screen, the edit sheet (save and delete), the account sheet (save and delete) and the score sheet (save). The Add double-tap guard holds: the duplicate check clears `saving`, then `save()` sets it again before any await.
- Still open: two deletes still use a plain `scope.launch`: deleting a credit score (`MoneyScreen.kt:450`) and deleting a bell-list item (`InboxScreen.kt:71`). Both are Room-only, so the chance of a throw is low. Switch them to `safeLaunch` for one rule everywhere.


### N11. SMS merchant name is wrong for common formats [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `SmsParser.kt:16`. The merchant regex has no word boundary, and the first match wins.
- What goes wrong: "INR 500.00 debited from your A/c XX1234 at SWIGGY" gives the merchant "your A". Words like "into" and "flat" also match.
- Fix: add `\b` around the keywords, and prefer "at" and "to" over "from". Add a test with this HDFC message.

Worker (2026-11-25, round 3): two regexes with word boundaries: "at", "to", "paid to" first, then "from" and "@". The name stops at ". ", "via", "on", "ref", "avl", "upi". Tests: the HDFC message gives "SWIGGY BANGALORE", GPay gives "Zomato", PhonePe gives "Amazon Pay".

Reviewer (2026-12-01):
- Verified: two merchant regexes with word boundaries, "at" and "to" first (`SmsParser.kt:18` to `19`), with tests for HDFC, GPay and PhonePe. All 13 parser tests pass.
- Small: the name may contain a dot, so "at SWIGGY.Avl Bal Rs 1,000" gives "SWIGGY.Avl Bal Rs 1". Add ".avl" style stops, or end the name at a dot followed by a letter. Not urgent, the parser is not used until M5.


### N12. Edit amount field accepts bad numbers [Worker: done] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- Where: `ExpenseUi.kt:88` and `97`.
- What goes wrong: "1.999" becomes 199 paise without a word. A very long number goes through `BigDecimal.toLong()`, which wraps around to a wrong or negative value.
- Fix: reuse the Add keypad rules from `typeKey` (7 rupee digits, 2 paise digits), or use `longValueExact()` and show an error.
- Rule: one money input rule for the whole app.

Worker (2026-11-25, round 3): `cleanAmount` uses the keypad rule (7 rupee digits, 2 paise digits) and keeps the old text when the new text breaks it. The sheet reads the amount with the same `toPaise` as Add. Tests in `MoneyFormatTest`.

Reviewer (2026-12-01):
- Verified for the edit sheet: `cleanAmount` keeps the old text when the new text breaks the 7 plus 2 digit rule, and the sheet reads the amount with the same `toPaise` as Add. `MoneyFormatTest` covers it.
- Still open: two other money fields skip the rule. Autopay amount (`SettingsScreen.kt:278`) only filters to digits and dots, so "1.999" saves as 199 paise and a very long number wraps in `toLong()`. Budgets (`SettingsScreen.kt:215`) take digits only, then `toLongOrNull()?.times(100)` can overflow for an 18 digit number and silently drop the budget. Fix: use `cleanAmount` and `toPaise` in both. Budgets also drop paise on every save, see section 16, R12.


### N13. Picks and edits are lost on rotation [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `AddScreen.kt:79` to `82` (category, source, mode, account use `remember`), `ExpenseUi.kt:86` to `87` (edit sheet date and notes).
- What goes wrong: type 450, pick Travel, rotate the phone. The amount stays, but the category resets. Save then files the expense under the wrong category.
- Fix: `rememberSaveable` for these. No ViewModel needed (see C7).

Worker (2026-11-25, round 3): Add screen category, source, mode and account, and every field of the edit sheet, now use `rememberSaveable`. Not tested by rotating.

Reviewer (2026-12-01):
- Verified: Add keeps category, source, mode, account, note and time in `rememberSaveable` (`AddScreen.kt:82` to `90`). The edit sheet keeps all 7 fields (`ExpenseUi.kt:84` to `90`). Other sheets: see C7.


### N14. Autopay can be added twice [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25):
- Where: `SettingsScreen.kt:255`. The button has no busy guard.
- What goes wrong: two taps on a slow network create two autopays, so two expenses get logged every month.
- Fix: disable the button while the save runs, like the Add screen's `saving` flag.

Worker (2026-11-25, round 3): the Add autopay button has an `adding` guard and shows a spinner.

Reviewer (2026-12-01):
- Verified: `adding` guard and spinner (`SettingsScreen.kt:252`, `:289` to `296`).
- Small: tapping a row to pause or resume an autopay has no guard. Two quick taps flip it twice, so it ends where it started. Harmless, but the toast may confuse.


### N15. Deletes with no confirm and no Undo [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25): one tap deletes an account (`MoneyScreen.kt:343`), a category, source or payment mode (`SettingsScreen.kt:283`) and an autopay (`SettingsScreen.kt:237`). Add a confirm dialog, or a working Undo (after N3 is fixed).

Worker (2026-11-25, round 3): new `ConfirmDialog` in `Kit.kt`. Used for deleting an account, a category, source or payment mode, and an autopay.

Reviewer (2026-12-01):
- Verified: `ConfirmDialog` (`Kit.kt:394`) is used before deleting an account (`MoneyScreen.kt:400`), a category, source or payment mode (`SettingsScreen.kt:317`) and an autopay (`SettingsScreen.kt:254`).


### N16. Sign-in and share run again when the screen is rebuilt [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25): `MainActivity.onCreate` calls `handle(intent)` every time, also after a rotation. A used sign-in code is sent again (it fails, but shows an error), and a shared text is saved twice. Fix: call it only when `savedInstanceState == null`.

Worker (2026-11-25, round 3): `handle(intent)` now runs only when `savedInstanceState == null`. Share handling was removed with N2.

Reviewer (2026-12-01):
- Verified: `if (savedInstanceState == null) handle(intent)` (`MainActivity.kt`). Share handling is gone with N2.
- Small: the code exchange runs on `lifecycleScope`. Rotating the phone during that second cancels it. If the cancel lands after the code was used, the user must tap "Continue with Google" again. Run `completeSignIn` on the app scope instead. See section 16, R14.


### N17. Settings always says "Signed in with Google" [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25): `SettingsScreen.kt:91` is a fixed text. Email users see it too. Show the real sign-in method, or drop the line.

Worker (2026-11-25, round 3): the session now stores `provider` from Supabase's `app_metadata`. Settings shows "Signed in with Google" or "Signed in with email", and nothing for older saved sessions.

Reviewer (2026-12-01):
- Verified: `Session.provider` comes from `app_metadata.provider` (`Supabase.kt:151`) and Settings shows Google or email (`SettingsScreen.kt:99` to `102`).


### N18. Accessibility gaps [Worker: partly] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- Touch targets under 48 dp: `IconButton` 44 dp (`Kit.kt:221`), keypad keys 44 dp (`AddScreen.kt:197`), avatar 36 dp, the date clear button 28 dp.
- `pressable` has no `Role`, so TalkBack does not say "button" or "tab", and the bottom bar does not announce the selected tab.
- Contrast failures: see D11.
- The notification permission is asked on first open with no reason shown (`AppShell.kt:111`). Better: ask the first time the user turns on budget alerts or a reminder.
- Large font sizes not checked (needs a screen).

Worker (2026-11-25, round 3): done: `IconButton` 48 dp, keypad keys 48 dp, avatar has a 48 dp touch area, date clear button 40 dp. `pressable` now sets `Role.Button` by default. Bottom tabs use `Role.Tab` and announce the selected tab. The notification permission is now asked when the user picks a reminder day or saves budgets, not on first open. Open: large font sizes not checked on screen, and the date clear button is 40 dp, not 48, to keep the pill small.

Reviewer (2026-12-01):
- Verified: `IconButton` is 48 dp (`Kit.kt:317`), keypad keys are 48 dp tall (`AddScreen.kt:203`), `pressable` sets `Role.Button` by default, and the bottom tabs set `Role.Tab` with `selected` (`AppShell.kt:178` to `179`). The notification permission is asked from the reminder chips and Save budgets, not on first open.
- Still open, as the worker says: large font sizes on a real screen. Not checked by me either.


### N19. Count-up animation uses a Float [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25): `CountUpMoney` (`Kit.kt:123` to `126`) animates paise as a `Float`, which is exact only up to about ₹1.67 lakh. Bigger totals can end ₹1 off. Fix: animate a fraction from 0 to 1 and multiply as `Long`.

Worker (2026-11-25, round 3): the animation now runs a 0 to 1 fraction and the money math is done in Long, starting from the value already shown.

Reviewer (2026-12-01):
- Verified: `CountUpMoney` animates a 0 to 1 fraction and computes the shown value with a Double from Long values (`Kit.kt:129` to `141`). The end value is exact.


### N20. Stats pattern list keyed by category name [Worker: done] [Verified: yes (2026-12-01)]

Reviewer (2026-11-25): `HomeScreen.kt:159` uses `key = "src-$cat"`, where `cat` is a name. Two keys would only clash if two categories both fell back to "Other", which the current rules prevent. Cheap fix anyway: key by category id.

Worker (2026-11-25, round 3): keyed by category id.

Reviewer (2026-12-01):
- Verified: `item(key = "src-$catId")` (`HomeScreen.kt:160`).


### N21. Test gaps on the riskiest paths [Worker: partly] [Verified: partly (2026-12-01)]

Reviewer (2026-11-25):
- No test for the network money conversion (paise to "123.45" and back). See C2.
- The dedup hash test in `SmsParserTest.kt` tests its own copy of `generateDedupHash`, not the real one. It would pass even if the real one broke.
- No tests for: the merchant regex on real bank formats (N11), promo SMS (C12), sync order and failure (N4, N5), the `money()` formatter.

Worker (2026-11-25, round 3): added: network money conversion both ways, typed amount rule, `money()` display, real dedup hash (the old test now imports the real function), merchant formats, promo SMS, payout month ends. 34 tests, all pass. Writing the `money()` test found a real gap: desktop Java has no lakh grouping, so the test and the phone disagreed. `money()` now groups by hand and gives the same result everywhere. Open: sync order and failure tests need Room in a test runner (Robolectric or instrumented). Proposed with the migration test.

Reviewer (2026-12-01):
- Verified: `SmsParserTest` imports the real `generateDedupHash`. `MoneyFormatTest` imports the real `rupees`, `paise`, `money` and `cleanAmount`. 37 tests pass.
- Not enough: `MoneyFormatTest` tests the companion `rupees()` directly, but the upload calls a different `rupees()` (section 16, R1). The test passes while every upload fails. A test must go through the real path: call `toJson()` and check the amount text.
- Still open: no test for sync order, FAILED rows, or sign out. R1, R3, R6 and R8 in section 16 are exactly the kind of bug those tests would catch. See Phase 3 for the cheap way (Robolectric).

### Smaller items (helper findings, checked, low impact)

- `SyncWorker` catches `CancellationException` and asks for a retry. Let it pass through.
- `signOut` does not clear the stored PKCE verifier, and does not end the session on the server.
- Budget alerts fire only for new expenses, not when an edit raises the amount (`FinanceRepository.kt:211`).
- `InvestmentMath` payout dates drift at month ends (Jan 31, Apr 30, Jul 30). Use `start.plusMonths(step * i)`. Not used by any screen yet.
- Category icon keywords "rd" and "fd" also match words like "card" and "Birthday" (`CategoryIcon.kt:73`).
- Backup rules exclude `rupibook.db` but not its side files (`-wal`, `-shm`). Not tested.

Worker (2026-11-25, round 3): all done: `SyncWorker` rethrows `CancellationException`. Sign out clears the PKCE verifier and calls the server logout (N1). Budget alerts on edit (see 7.0). Payout dates count from the start date each time, with a month-end test. Short category keywords ("fd", "rd", "emi") must match a whole word. Backup rules now exclude the whole database folder, so the `-wal` and `-shm` files are covered.

Reviewer (2026-12-01): all 6 verified by reading.
- `SyncWorker` rethrows `CancellationException` before the general catch.
- `Supabase.logout()` posts to `/auth/v1/logout` (best effort) and clears `pkceVerifier`.
- Alerts on edit: see 7.0.
- `fdPayouts` and `bondPayouts` use `start.plusMonths(step * i)` (`InvestmentMath.kt:43` and `:63`), with a month-end test.
- `categoryIcon` checks words of 3 letters or less as whole words (`CategoryIcon.kt:84`).
- `backup_rules.xml` and `data_extraction_rules.xml` exclude `path="."` for the database, sharedpref and file domains. Note: this also leaves the login tokens and the theme choice out of backup, which is right for tokens.
- Small, new: `sync()` catches every `Exception`, including a cancel, and shows "Sync failed" before it rethrows (`FinanceRepository.kt:214`). When WorkManager stops a sync, Settings shows a false "Sync failed: Job was cancelled". Rethrow `CancellationException` first, the same way `SyncWorker` does. See section 16, R17.

### Suggested order to fix

```
N1 -> N2 -> N6 (before migration 001 is applied) -> N3 -> N4 -> N5 -> N10 -> N12 -> N13 -> N14 -> D11 -> D1 -> rest
```

Why this order: data loss first (N1, N3), then the install block (N2), then the free fix that must land before the owner runs the migration (N6), then sync getting stuck (N4, N5), then crashes and bad input.





## 16. New findings, third review (2026-12-01) [Worker: not started] [Verified: yes, by code reading]

Found in commit `5a1b911` by one helper reviewer and by me. I re-read the code for every item. R1 and R2 are also confirmed in compiled code: the app's own `.class` file for R1, Room 2.8.4's `RoomDatabase.class` for R2. The staged work in progress does not fix either one yet (checked in the staged `FinanceRepository.kt`).

Each item: where, what goes wrong, fix, and the rule behind it. Line numbers are in commit `5a1b911`, under `android-native/app/src/main/java/com/rupibook/app/` unless the path says otherwise.

| # | Problem | Severity |
|---|---|---|
| R1 | Every expense upload sends "₹123" instead of "123.45", so the server rejects it | Critical |
| R2 | A second user can never sign in after the first one's session expired | Major |
| R3 | An unsent expense in a category deleted on the web stops all sync | Major, rare |
| R4 | One bad account, score or setting stops that whole table syncing. Duplicate account names trigger it | Major |
| R5 | Unsent rows in another book are wiped by Sign out with no warning | Major |
| R6 | Deleting an expense while it uploads brings it back | Major, small window |
| R7 | Accounts, scores, notifications and settings lose an edit made during a sync | Minor |
| R8 | Sign out races with a running sync | Minor |
| R9 | The pull can overwrite an edit made at the same moment | Minor, small window |
| R10 | Editing an income row on the phone turns it into an expense | Minor |
| R11 | Some screens keep showing the old book after a book switch | Minor |
| R12 | Saving budgets drops the paise | Minor |
| R13 | Server budget alerts count income and transfers as spending | Minor |
| R14 | Rotating the phone during Google sign-in can break it | Minor |
| R15 | Two token refreshes can run at once | Minor, not proven |
| R16 | A user can point a row at another user's category id | Minor, low risk |
| R17 | A cancelled sync shows "Sync failed" | Minor |
| R18 | An Undo that throws closes the app | Minor |

### R1. Every expense upload sends the wrong amount [Worker: not started] [Verified: yes, compiled code]

- Where: `data/FinanceRepository.kt:389`, `put("amount", rupees(amount))`. The class has two functions named `rupees(Long)`. The private one at `:373` is for messages and gives "₹1,234" (no paise). The one in the companion at `:455` is for the server and gives "1234.50". Inside the class, Kotlin picks the class member before the companion one. The compiled `FinanceRepository.class` shows `toJson` calling `invokespecial rupees:(J)`, the private one.
- What goes wrong: save ₹123.45 on the phone. The upload sends `"amount": "₹123"`. Postgres cannot read that as a number and answers 400. The row becomes FAILED. Every expense made or edited on the phone fails the same way, so nothing the phone logs reaches the server or the web app. Sign out then counts them as unsent and deletes them if the user says "Sign out anyway".
- Why the tests missed it: `MoneyFormatTest` calls `FinanceRepository.rupees(...)` from outside the class, which reaches the companion one. The test checks a function the upload never uses.
- Fix: rename the display one (for example `label(p)` or reuse `money()` from `Kit.kt`), so only one `rupees` exists. Add a test that builds the JSON for one expense and checks `"amount": "123.45"`. To test `toJson`, make it `internal`.
- Rule: two functions with the same name and the same inputs in one class is a trap. The compiler picks one silently. Test the real path, not a helper next to it.

### R2. A second user can never sign in after a session expired [Worker: not started] [Verified: yes, compiled code]

- Where: `FinanceRepository.kt:106`, `db.clearAllTables()` inside `finishSignIn`. Sign-in runs on the main thread: `rememberCoroutineScope` in `AccountScreens.kt:59` and `lifecycleScope` in `MainActivity.kt`. Room 2.8.4's `performClear` calls `assertNotMainThread()` (checked in `RoomDatabase.class` from the gradle cache).
- What goes wrong: user A's session expires, so `lastUserId` is A. User B signs in on the same phone. `finishSignIn` calls `clearAllTables()` on the main thread, Room throws "Cannot access database on the main thread", and the sign-in screen shows that error. `lastUserId` is never cleared, so it fails every time. Only clearing the app's data gets B in.
- Fix: `withContext(Dispatchers.IO) { db.clearAllTables() }`. While there, ask before wiping A's unsent rows (see N1, open 2).
- Rule: in Room, every call that is not a `suspend` DAO call or a `Flow` must leave the main thread.

### R3. An unsent expense in a deleted category stops all sync [Worker: not started] [Verified: yes, by code reading]

- Where: `FinanceRepository.kt:204` (`pruneCategories`) against `onDelete = RESTRICT` on the expense's category (`data/local/entity/Entities.kt:186`).
- What goes wrong: the phone is offline and logs an expense in "Health". Meanwhile "Health" is deleted on the web, where no expense used it yet. Back online, the upload fails (the category is gone), so the row is FAILED and still points at "Health". The pull has no "Health", so `pruneCategories` tries to delete it. Room refuses, because the FAILED expense uses it. `sync()` throws there on every run. Sources, modes and budgets are never cleaned up, and Settings shows "Sync failed: FOREIGN KEY constraint failed". The user is not told which expense to fix.
- Fix: never prune a category that a local row still uses: `DELETE FROM categories WHERE book_id = :bookId AND id NOT IN (:keep) AND id NOT IN (SELECT category_id FROM expenses)`. The FAILED row then shows in the list, and the user can move it to another category.
- Rule: a cleanup step must skip what it cannot delete, not stop the whole job.

### R4. One bad account, score or setting stops that table syncing [Worker: not started] [Verified: yes, by code reading]

- Where: `data/MoneyStore.kt:115`. The `push` helper throws on the first failed row, so the rest of that table and its pull are skipped. The account sheet (`ui/screens/MoneyScreen.kt:382`) does not check for a duplicate name, and the server has a unique index on live account names (`supabase/migrations/001_native_sync.sql`, `accounts_book_id_name_idx`).
- What goes wrong: add "Cash" twice, or add "HDFC Savings" on the phone while the web has one. The second one gets a 409 on every sync. Every account after it stays PENDING, no new account arrives from the web, and `serverHasAccounts` becomes false, so `account_id` is left out of every expense upload (`FinanceRepository.kt:394`). Sign out always says items are unsent.
- Fix: try each row on its own and mark it failed, the same way `pushPending` does for expenses (N4). Block a duplicate name in the account sheet with a clear message.
- Rule: same as N4. One bad record must not stop the queue.

### R5. Unsent rows in another book are wiped by Sign out [Worker: not started] [Verified: yes, by code reading]

- Where: `unsentCount` (`FinanceRepository.kt:115` to `118`, `MirrorDao.kt:64`, `MoneyStore.kt:67`) and `pushPending` (`:223`) only look at the current book. `switchBook` (`:322` to `326`) only syncs the new book. After a new sign-in, `ensureBook` (`:140` to `141`) always picks the first book.
- What goes wrong: log expenses offline in book 2. Switch to book 1, or let the session expire and sign in again, which lands on book 1. Book 2's PENDING rows are never uploaded. Sign out says "0 unsent" and `clearAllTables()` deletes them for good.
- Fix: drop the `book_id` filter from the unsent count and from the push queries, so every book's waiting rows go up and are counted.
- Rule: the warning must cover everything the delete covers.

### R6. Deleting an expense while it uploads brings it back [Worker: not started] [Verified: yes, by code reading]

- Where: `deleteExpense` (`FinanceRepository.kt:377`) and `restoreExpense` (`:383`) do not change `updatedAt`. `markSynced` (`MirrorDao.kt:54`) only checks `updated_at` and the status.
- What goes wrong: save an expense. A sync starts uploading it. The user taps Undo on the "Saved" toast, which calls `deleteExpense`. The row is now deleted and PENDING, with the same `updated_at`. `markSynced` matches it and marks the deleted row SYNCED. The pull in the same sync writes the server copy over it. The expense is back, and the delete never reached the server.
- Fix: set `updatedAt = Clock.System.now()` in `deleteExpense` and `restoreExpense`.
- Rule: every local change must change the field the "did it change?" check reads.

### R7. Money tables lose an edit made during a sync [Worker: not started] [Verified: yes, by code reading]

- Where: `MoneyStore.kt:82`, `:89`, `:96` and `:104` write back the row they read before the upload, marked SYNCED. `drop` hard-deletes the row even if Undo restored it meanwhile.
- What goes wrong: rename an account while a sync runs. The old name is written back as SYNCED, so the rename is lost on the phone and never uploaded. Delete a credit score and tap Undo while the server delete runs: the score is gone anyway.
- Fix: the same guarded updates as for expenses (N8): mark SYNCED only if the row did not change, and delete only if it is still deleted. Accounts have `updated_at`. Scores, notifications and settings need a check on the fields that change, or an `updated_at` column.

### R8. Sign out races with a running sync [Worker: not started] [Verified: yes, by code reading]

- Where: `FinanceRepository.kt:126` to `135`. `api.logout()` runs before `store.save(null)`, and `clearAllTables()` does not take the sync lock.
- What goes wrong: during the logout call the app still looks signed in, so an expense added in that second is wiped with no warning. A sync running at that moment can write the old user's rows back after the wipe. They stay hidden (other book id), but they are still on the phone.
- Fix: clear the session first, then do the clear inside `lock.withLock`, then call logout with the saved token.

### R9. The pull can overwrite an edit made at the same moment [Worker: not started] [Verified: yes, by code reading]

- Where: `FinanceRepository.kt:199` to `202`. Reading the unsent list and writing the server rows are two separate steps.
- What goes wrong: the user saves an edit between line 199 and line 200. The server copy replaces it as SYNCED, and the edit is gone.
- Fix: wrap lines 199 to 205 in `db.withTransaction { }`.

### R10. Editing an income row turns it into an expense [Worker: not started] [Verified: yes, by code reading]

- Where: `saveExpense` always writes `type = TransactionType.EXPENSE` (`FinanceRepository.kt:246`). Lists show every type. Migration 003 is live, so income rows can come from the web.
- What goes wrong: open an income row on the phone and change the note. On the phone it becomes an expense, counts in Stats and can fire a budget alert. The server keeps it as income, because the upload does not send `type`, so the next pull flips it back.
- Fix: keep `old?.type ?: EXPENSE` on edit. Better, until income is built: hide non-expense rows from the edit sheet.

### R11. Some screens keep showing the old book after a switch [Worker: not started] [Verified: yes, by code reading]

- Where: `ui/screens/MoneyScreen.kt:116` and `:119`, `ui/screens/SettingsScreen.kt:131`: `remember { money.scores() }` and `remember { money.settings() }` with no key. The flow reads the book id once, when it is made.
- What goes wrong: switch books in Settings. Credit scores and the reminder day still show the old book, while new writes go to the new book.
- Fix: `remember(session.bookId) { ... }`, the way `rememberBookData` already does (`BookData.kt:49`).

### R12. Saving budgets drops the paise [Worker: not started] [Verified: yes, by code reading]

- Where: `SettingsScreen.kt:209` shows a limit as `p / 100`, and `:232` saves that whole number back for every budget.
- What goes wrong: a ₹40,000.50 limit set on the web becomes ₹40,000 the first time anyone saves budgets on the phone, even without touching it. A number too long for `Long` becomes null and silently removes that budget.
- Fix: show the limit with `BigDecimal.valueOf(p, 2)`, read it back with `cleanAmount` and `toPaise` (N12).

### R13. Server budget alerts count income and transfers [Worker: not started] [Verified: yes, by code reading]

- Where: `supabase/schema.sql`, `check_budget_alerts`, both `sum(amount)` queries. Migration 001 added `expenses.type`, but the function was not updated.
- What goes wrong: a salary logged as income pushes the month past the budget, and the web sends a false "budget crossed" alert.
- Fix: a new migration (004) that adds `AND type = 'expense'` to both sums. Do not edit 001 to 003, they are already live.

### R14. Rotating the phone during Google sign-in can break it [Worker: not started] [Verified: yes, by code reading]

- Where: `MainActivity.kt`, the code exchange in `handle()` runs on `lifecycleScope`, which is cancelled when the activity is rebuilt.
- What goes wrong: the one-time code may already be used when the cancel lands, and `finishSignIn` can stop after `store.save(s)` with no book set. The login screen comes back, and the user must start again.
- Fix: run `completeSignIn` on the app scope and show the result from shared state.

### R15. Two token refreshes can run at once [Worker: not started] [Verified: not proven]

- Where: `data/remote/Supabase.kt:155` to `165` has no lock. Calls outside the sync lock (`books()`, `autopay()` in Settings) can refresh at the same moment as sync. `refresh(s)` also copies the `bookId` it started with (`:130`), so a `switchBook` in between gets undone.
- What goes wrong: with refresh token rotation, the second refresh uses a token that was just replaced. Inside Supabase's reuse window this works. Outside it, the user is signed out. Not proven, depends on the project's setting.
- Fix: a `Mutex` around the refresh, and read the session again after taking it.

### R16. A user can point a row at another user's category id [Worker: not started] [Verified: yes, by reading the SQL, low risk]

- Where: migrations 001 to 003. Row Level Security checks the row's own `book_id`. Foreign key checks do not apply Row Level Security.
- What goes wrong: user B inserts an expense in B's own book with `category_id` set to one of A's category ids. A can then never delete that category. B must know A's UUID, so the risk is low.
- Fix: composite foreign keys on `(book_id, id)`, or a trigger that checks both rows share a book. Worth doing before the app is shared with more people.
- Checked and fine: every new table in 001 to 003 has Row Level Security on and an owner policy with both `USING` and `WITH CHECK`. No user can read or write another user's book.

### R17. A cancelled sync shows "Sync failed" [Worker: not started] [Verified: yes, by code reading]

- Where: `FinanceRepository.kt:214`, `catch (e: Exception)` also catches a cancel.
- Fix: `catch (e: CancellationException) { _sync.value = SyncState.Idle; throw e }` before the general catch.

### R18. An Undo that throws closes the app [Worker: not started] [Verified: yes, by code reading]

- Where: `ToastState.show` runs the action with `scope.launch { run() }` on `RupiBookApplication.scope`, which has no error handler (`Kit.kt:240`).
- Fix: `runCatching { run() }.onFailure { show(it.message ?: "Undo failed") }`.

### Not proven, worth one test on a phone

- If the old Capacitor app (also package `com.rupibook.app`) is ever installed next to this one, both listen for `com.rupibook.app://auth/callback`. Android may ask which app to open, or pick the wrong one. Same package name means they cannot both be installed, so this only matters if the native app gets a new package id later.
- CI: the extra inputs on `android-actions/setup-android@v3` are ignored (see Phase 1).

### Suggested order to fix

```
R1 -> R2 -> R3 -> R5 -> R4 -> R6 -> R12 -> R10 -> R11 -> rest
```

Why this order: R1 blocks every upload, so nothing else about sync can be tested until it is fixed. R2 locks a user out. R3 and R5 stop sync or lose data. R4 and R6 lose or block data in narrower cases. R12, R10 and R11 show or save wrong numbers. The rest are small windows or low risk.

Test to add with R1, R3 and R6: one Robolectric test file for `FinanceRepository` that runs a sync against a fake `Supabase` and checks the JSON sent, the FAILED path, and the delete-during-upload case.

### Certainty, third review

Verified (ran or measured, 2026-12-01):
- Frozen copy of `5a1b911`: tests (37 of 37 pass), release build (2,530,112 bytes, unsigned), lint (0 errors, 39 warnings).
- R1 in the compiled class (`javap`). R2 in Room 2.8.4's compiled `RoomDatabase` (`javap`).
- The staged `FinanceRepository.kt` still has both R1 and R2.

From code reading only (not run on a phone):
- Every other claim and finding in this round.

Not checked:
- Anything on a real screen, the live Supabase project, CI on GitHub.
- The worker's staged work in progress (categories and methods, income plan). Review it when it is committed.

## OTHERS:

Yours
1. [done 2026-11-26] Change the Supabase database password. The old one is public in GitHub history.
2. [done 2026-11-26, expenses CSV] Back up the database. It's your safety copy before changing the database's structure.
3. [done 2026-11-26, 001 to 003 in a rolled-back run instead of a spare project] Test migrations 001 and 002 on a spare free Supabase project, so any error shows up there, not on your real data.
4. [done 2026-11-26, 001 to 003 applied] Apply migrations 001 and 002 to your real project. This turns on syncing for accounts, credit scores and settings.
5. [done, already in the redirect list] Add com.rupibook.app://auth/callback to Supabase's redirect list, so email confirm and reset links open the app.
6. [blocked by Play Protect, see PRD_PLAN.md 13.21] Install the app on your phone and sign in. This is the first real proof that login and sync work with your data.
7. Create a release key and add 4 GitHub secrets. Signed APKs can then update over the old app without reinstalling.
8. Give me a logo. The launcher icon is still a placeholder.

Mine
9. Run code-review on everything staged before you commit, so a fresh pair of eyes catches what I missed.
10. Add sync and migration tests. Today nothing automatic proves sync order or that a future update keeps your data.
11. Ask "Discard changes?" before a sheet closes with unsaved edits. Today a swipe-down loses what you typed.
12. Check every screen at large font size. Some text may cut off for people who use big text.
13. Animate an expense row smoothly into its detail sheet (review item 6.8).
14. [unblocked, 003 is live] Build income tracking. Needs a new migration (003) after step 4.
15. Build SMS capture (M5). Needs your phone with real bank SMS.
16. Build the investments screens (SIP, FD, RD, bonds). The math is ready, the screens aren't.

Then you: commit and push when you're happy. I never do that.
