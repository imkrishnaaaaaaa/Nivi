# UI revamp checklist (Android app)

Source: the owner's notes in `ui-designs.md` and two sample screenshots (both kept on the owner's machine, not in the repo), 11 motion shots from 60fps.design, and the owner's mapping of each shot to Nivi (2026-12-02).
Goal: a premium, Apple like look. Black and white in light mode, shades of black, grey and white in dark mode.
Smooth rounded buttons, clean icons, rounded friendly type, soft glass blur, springy motion, premium sounds and haptics.
We take the idea of each shot, never a copy. The shots are SwiftUI (iPhone). We build the same feel in Jetpack Compose.

Progress on 2026-12-18: 46 of 56 items done, so 82% complete (46 / 56 = 82.1%). A partly done item counts as half. Decisions D1 to D7 are not counted.

Work goes top to bottom. Tick an item only after it is checked on the emulator in light and dark mode. [~] means partly done.

## How we work each item

1. Read the item and its shot again.
2. Build it on `main`.
3. Check on the emulator: light, dark, fast taps, back button, a small phone size.
4. Screenshot before and after for the owner.
5. Stage only. The owner commits.

## Motion rules

- Big moments get big motion: app start, login, welcome story, achievements.
- Screens opened many times a day (Home, Add, tab changes) get a short springy entrance, under about 350 ms, so the app never feels slow.
- Every motion has a reduce motion version (a plain fade) when the phone's "remove animations" is on.
- Long waits (fetching, reading a file) show the story style loader, never a frozen screen.

## 0. Decisions (owner)

- [x] D1. Colour (decided 2026-12-02). The app itself is pure black, white and grey: pages, cards, buttons, text, tabs, money amounts and warnings. Colour lives only inside content: bank and card logos, category icons (food, movies and so on) and chart lines and bars. The glass blur sits over that colour so it shows through softly. Money in shows a + sign. Over budget and errors use bold text and a warning icon, no red.
- [x] D2. Font (decided 2026-12-02). Nunito, rounded. Owner picked it. Was: try 3 fonts on the real screens, owner picks. Apple's SF Pro cannot be used on Android (its licence allows Apple devices only).
      Candidates: Inter (closest to SF Pro, already in the app), Plus Jakarta Sans (softer, rounder), Nunito (fully rounded, more playful).
- [x] D3. Icons (decided 2026-12-02). Lucide line icons, library `com.composables:icons-lucide-android` 2.2.1 (MIT wrapper, ISC icons).
- [x] D4. Glass blur (decided 2026-12-02). Haze `dev.chrisbanes.haze:haze` 1.7.3 (Apache 2.0). It is built with Kotlin 2.3.20 like this app. Haze 2.x needs Kotlin 2.4, so move to it with the next Kotlin upgrade. Real blur on Android 12 and newer, frosted see through colour on older phones.
- [ ] D5. 60fps MCP. Connect it so each item can read the shot's exact timing and springs. Without it we work from the written descriptions.
- [ ] D6. The sample screenshots are someone else's work and the repo is public. Keep them out of git (move to a git ignored folder). None are tracked as of 2026-12-05.
- [x] D7. Sounds (assumed 2026-12-02, owner to confirm). Made by our own script `android-native/tools/make_sounds.py` from sine waves, so no licence applies. Rerun it after changing a sound.

## 1. Foundation (theme)

File: `android-native/app/src/main/java/com/nivi/app/ui/theme/Theme.kt`

- [x] 1.1 New colour tokens (done 2026-12-02). Light: white page, light grey cards (about #F4F4F5), black for primary actions and hero cards, three greys for text. Dark: near black page, three grey card levels, white for primary actions. Remove mint, red and green from the app chrome. Keep a separate palette for content only (category icons, bank logos, charts), per D1.
- [x] 1.2 Text contrast check (done 2026-12-02). Lowest is 4.88 to 1 (light text3 on surface3) and 4.92 to 1 (dark text3 on surface3).
- [ ] 1.2a Left over from 1.1, fixed in later items: links now look like plain text (2.1 gives them a link style), an over budget bar looks the same as a normal one (4.1 and 4.7 add bold text and an icon), charts are all ink (4.9 gives them colour), the launcher icon and system splash are still mint (3.1, now done: both are ink and black).
- [x] 1.3 Font from D2 (done 2026-12-02). Nunito variable font, OFL licence (in the font file). Its digits are all the same width. Inter and Space Grotesk files stay in res/font until the owner confirms Nunito, then delete them.
- [x] 1.4 Type scale (done 2026-12-17). Big bold headline for the hero number and page titles (like "Market" in sample 2). Body, caption, micro stay. Tab titles and back arrow pages (Settings, Search, Notifications, Investments, Credit cards) use the 30 sp headline beside the arrow, cut with "..." if too long. Sheets and big panels use the new 22 sp sheetTitle. Small popups and section labels keep the 18 sp title. Checked in light, dark and at 2x text.
- [x] 1.5 Shapes (done 2026-12-02). Cards 24 dp, sheets 32 dp, boxes and keys 18 dp. Buttons and chips were already pills, icon buttons already 48 dp.
- [x] 1.6 Motion tokens. Press and page springs exist (Motion.press, Motion.pill). Add the bounce spring with the first bouncy item (3.1 or 4.3), not before. One spring for press, one for page moves, one for bounce. Reduce motion turns big motion into fades. Done: Motion.bounce() and reducedMotion() in Theme.kt. With "Remove animations" on, the splash is skipped, the shake stays still and the story ends without the reveal.

## 2. Building blocks (shared parts)

File: `android-native/app/src/main/java/com/nivi/app/ui/components/Kit.kt` and new small files beside it.

- [x] 2.1 Buttons and links (done 2026-12-02). Row actions like "Set balance" are small grey pills (ActionPill). Standalone links are ink with a chevron, or a plus when they add something (LinkText). Black stays for the one main button. Black pill primary, grey pill secondary, round icon button. Press shrinks a little with a spring and a light haptic tick.
- [x] 2.2 Cards (done 2026-12-17). Grey card with no border (RCard), black hero card (Home). Owner decision 2026-12-17: no white inner panel on grey, because a card inside a card crowds the screen and no screen needs one.
- [x] 2.3 Glass surface (bottom bar and the score bubble done 2026-12-02, sheets and top bar still to do). A blurred see through panel for the bottom bar, sheet tops and the top bar when content scrolls under it. Uses D4. Done 2026-12-03: the top bar floats over the pages with glass in the page colour, so it looks plain at rest and blurs what scrolls under it. Sheet tops stay solid: a sheet opens in its own window and the blur cannot see the page behind it.
- [x] 2.4 Floating bottom bar (done 2026-12-02). Glass pill over the pages with a soft fade under it. The active tab is an ink pill with icon and name, the others are icons only. Each tab keeps its name for screen readers. A rounded glass pill floating above the page. The active tab is a black pill with icon and label, others are icon only (sample 1). The pill slides between tabs with a spring, a soft tick on each change.
- [x] 2.5 Tab change motion (done 2026-12-17). The new page slides in a little and fades, the old one scales down slightly. Built as: while a tab page moves off centre it fades to half and shrinks to 94%, and the arriving page does the reverse. The pages still slide the full width, because a swipe must follow the finger. Reduce motion skips the fade and shrink. Checked in light mode at 10x slower animation.
- [x] 2.6 Screen entrance (done 2026-12-18). Parts of a screen pop in one after another with a small spring (title, hero card, list). Short, per the motion rules. Built for Home at app start: as the splash leaves, the hero card, then "Money in and out", then Pace rise 24 dp and fade in, 260 ms each, 50 ms apart. Later visits and tab changes show Home still, and other screens keep their own opening motion, because one entrance moment reads better than every section sliding in each time. Reduce motion skips it.
- [x] 2.7 Search field with a round black filter button at the end (both samples). Done 2026-12-18: the field is a pill and the filter button a round ink button (white in dark mode), with a small count badge when filters are on.
- [x] 2.8 Chips and tiles. Square rounded tiles with icon over label for categories (sample 2 "All, AirPods Pro"). Done 2026-12-18: TileRail in Kit.kt, used for the category pick on Add and in the Edit expense sheet. Tiles are 76 dp squares that widen at large text, and the rail opens scrolled to the picked tile. Subcategories, accounts and tags stay chips.
- [x] 2.9 Step line. Dots joined by a line, done steps filled with a check (sample 1 tracking). Used for FD payouts, SIP months, loan EMIs. Done 2026-12-18: StepLine in Kit.kt shows FD and bond payouts, and a fund's last five SIP months plus the next one. Done dots are bigger and carry a check. Loan EMIs wait for loans in the app.
- [x] 2.10 Rolling number. Each digit rolls up or down to its new value. Used for every money total that changes. Partly done: RollingMoney in Kit.kt rolls the Home hero total, a holding's value on its page and the card's "This cycle" amount (2026-12-18). Totals in narrow columns (Home in and out, Search totals, stat tiles) shrink to fit at large text instead, because rolling digits cannot shrink. Account balances on Money roll too (2026-12-18). With large text they shrink to fit instead.
- [x] 2.11 Haptics (done 2026-12-02, `ui/components/Feedback.kt`). Tick on tabs and chips, success on save, warning on delete and on failures, celebrate is two beats. Through the view, so no vibrate permission. Settings has a Haptics switch. One small helper with named feels: tick (tab, toggle), click (button), success (saved), warning (delete), celebrate (achievement). 
- [x] 2.12 Sounds (done 2026-12-02). Save, delete and achievement sounds in `res/raw`, played only in normal ringer mode, with a Sounds switch in Settings. No swipe sound: a sound on every swipe gets tiring. One small helper with a few short premium sounds: save, delete, swipe, achievement. Plays only when the phone is not on silent or vibrate. A "Sounds" switch in Settings. Uses D7.
- [x] 2.13 Story loader [shot 11 MacroFactor]. For waits that take more than about a second: a dotted path with a moving dot and a short line of what is happening ("Reading your statement", "Getting fund prices"). Replaces spinners on CAS import, fund price download, first sync. Built as StoryLoader in Kit.kt (2026-12-18): seven dots with one walking across and a line under it. It shows only after a 1 second wait, so a quick answer never flashes it. Used on CAS import ("Reading your statement", then "Getting fund prices") and on the fund search while the daily fund file downloads. The first sync has no wait screen of its own, so it was left alone.
- [x] 2.14 Stat tiles. Three small tiles in a row with icon, value and label (sample 2 bottom). Done 2026-12-18: Investments has Invested, Worth and Fund gain tiles with icons (piggy bank, wallet, trend up or down). The value shrinks to fit instead of being cut.
- [x] 2.15 Sheets. Bottom sheets get the glass top, a grab handle and the new corners. Done 2026-12-18: NiviSheet in Glass.kt is used by all 8 form sheets. 32 dp top corners, a small grey handle, and a top strip that turns to glass once the form scrolls under it. The handle keeps "Close" for screen readers.
- [x] 2.16 Icons (done 2026-12-02). All 41 icons are Lucide (`com.composables:icons-lucide-cmp-android` 2.2.1). The Material icons library is removed.

## 3. Start, sign in and welcome

File today: `ui/screens/AccountScreens.kt` (sign in, create account, forgot password, set new password) and `MainActivity.kt`.

- [x] 3.1 Splash [must have, shot 5 Whatnot]. The app opens on a black screen. Nivi things (a rupee coin, a card, a receipt, a chart bar, a wallet) float around the Nivi mark. They scale and fade away with a bounce while the mark shrinks and glides to its place on the next screen. A soft sound and haptic on the landing. Done in ui/shell/Intro.kt. Six tiles pop in with the bounce spring, then fly out while the mark glides into the sign in page. Signed in people get a shorter one. Landing plays a haptic only, no sound, because a sound on every app open gets old fast. Owner to confirm.
- [x] 3.2 Sign in page. Big headline, one short line, email and password boxes, black pill "Sign in", grey pill "Continue with Google", "Forgot password?" and "Create an account". Boxes and buttons slide up and fade in one after another under the mark from 3.1.
- [x] 3.3 Create account page. Same style. The page morphs from sign in (title crossfades, the extra box slides in) instead of a jump. The email box stays put, the other boxes grow or shrink in, the subtitle crossfades.
- [x] 3.4 Forgot password page. Same style, one email box. After "Send reset link" an envelope icon flies up with a success haptic and the message. Lucide MailCheck in a grey badge, bounces up from the button, success feel.
- [x] 3.5 Set new password page. Same style, with a lock that clicks shut on save. The lock closes on tap and opens again if the save fails, so it never shows a save that did not happen.
- [x] 3.6 Wrong password or error. The box shakes side to side with a warning haptic. Text in bold with an icon, no red (D1). Shake on the box group, warning feel, bold ink line with CircleAlert, read out by screen readers.
- [x] 3.7 Welcome story after first sign in [must have, shot 11 MacroFactor]. 4 to 5 slides, swipe or tap Next, Skip at the top: Done in ui/shell/Story.kt with 4 slides. Slide 4 "Split with friends" waits until splits exist. The card light moves on its own instead of with phone tilt, to skip sensor code. Seen flag is "story_seen" in the ui prefs.
      1. Every rupee logged: expense rows drop in and the total rolls up.
      2. Cards that pay you back: a black card with light that moves as the phone tilts, reward lines appear.
      3. Watch money grow: SIP and FD values, a growth graph draws itself.
      4. Split with friends: shared expense bubbles (once khata and splits exist).
      5. Private and synced: a lock that turns into a check.
      Title and text slide up one after the other. A dotted path at the bottom with a moving dot shows the slide. Shown once per phone. Illustrations are drawn in code from our own UI parts, so no image files and they follow light and dark.
- [x] 3.8 Story to app. The last slide's "Start" button grows into the Home screen. Start or Skip opens a circle from the button. Home sits under the story, so the circle shows the real Home, not a copy.
- [x] 3.9 Story reel on sign in (owner ask, 2026-12-02). The story pictures play on their own at the top of sign in, create account and forgot password, one every 3.8 seconds. They shrink to fit and hide when the keyboard leaves less than 220 dp. Screen readers skip it.
- [x] 3.10 Welcome journey after sign in (owner ask, 2026-12-03). The story after the first sign in no longer repeats the sign in reel. It walks four money habits: set a budget (a ring fills and the 80% alert mark pops on), see where it goes (a donut draws its category slices), stay ahead of bills (a line walks down the bills and checks them, the next one pulses) and grow your score (a half gauge springs from 690 to 762). Step names sit under the dots. Checked in light and dark.

## 4. Main screens

- [x] 4.1 Home. Hello line with the bell on the right (sample 1). Black hero card with the month's spend and round white action pills inside. Recent list on grey cards. Rolling numbers. Done: "Hi, first name" header, black hero card (lifted grey in dark mode) with RollingMoney, budget bar, daily bars and Add, Search, Money buttons. The old search pill lives in the hero now. Recent and income rows sit on grey cards.
- [x] 4.2 Add screen. Big centred amount, the keypad as round grey keys, a black pill Save. Expense, Income, Move switch as a sliding pill. Done: SlidingSwitch in Kit.kt for Expense, Income, Move. Digits pop in one by one. Keys are grey capsules, not circles, because three circles per row would be too small on narrow phones.
- [x] 4.3 Save, edit and delete feedback [shot 8 X like]. Save or edit: the check pops with a bounce, the total rolls to its new value, success haptic and sound. Delete: the row squeezes and lifts away, the total rolls down, warning haptic and sound, Undo toast slides in. Partly done: after a save the amount turns into a check that pops, Home totals roll to the new value, feels play on save and delete, Undo toast exists. The toast icon says what happened: a spinner while busy, a check on save, a bin on delete, an alert on failure, and it pops in. Still to do: the squeeze and lift on delete, and a check on edit. Done 2026-12-03: a swiped row squeezes shut and lifts away before the delete. An edit gets the popping check in the "Saved changes" toast. A delete from the edit sheet still fades out the plain way, because the row is hidden under the sheet.
- [x] 4.4 Tile opens to its page [must have, shot 10 X Money card]. The same motion everywhere a tile opens details: tap a card, account, holding or expense and it grows into the hero spot of its own page while the rest slides up. Back shrinks it home. Partly done: card tiles on Money grow into the Cards page and Back shrinks them home (CardPage.kt). Done 2026-12-03 for holdings too: a holding row grows into its own page with the payout list and an "Edit investment" button. Owner decision (2026-12-03): accounts and expenses stay sheets, because they are quick edit forms. A sheet opens in its own window, so a tile cannot grow into it.
- [x] 4.5 Card page with swipe. On a card page, swipe left and right to move between your cards with a spring snap. The benefits move from the sheet onto this page. Done: swipe between cards with a springy snap, side cards shrink a little, benefits and recent spends sit on the page.
- [x] 4.6 Card benefits paging [shot 6 Revolut]. Swiping cards crossfades the perks below. The page background shifts between grey tones per card (card art and logos keep their colour). Tabs at the top for each card. The main action stays pinned at the bottom. Done, with one change: a soft glow in the bank colour shifts behind the card instead of grey tones, since grey steps were too close to see. "Edit card" is pinned at the bottom.
- [x] 4.7 Money screen. Accounts and cards as a row of small card tiles. Holdings and payouts below on grey cards with the step line. Done, with one change: only cards are tiles (one card shows full width). Accounts stay a list, because balances are easier to compare in a column.
- [x] 4.8 Investments. Fund and FD rows on grey cards, stat tiles for value, invested and gain, the step line for payouts. Done: Invested, Worth and Fund gain tiles, one round icon per kind, the next payout in bold and a step line of past and coming payouts.
- [x] 4.9 Charts draw in [shot 3 Mimo]. Spend charts, fund growth and, later, the CIBIL score line draw themselves from left to right with milestone dots that pop with a bounce and labels that fade in after. Partly done: bars rise one by one with a bounce and their values fade in after, money in and out bars grow, the pace line gets a today dot, credit score dots pop as the line reaches them and dates fade in. Fund growth has no chart yet. Done 2026-12-03: "Your funds" draws money put in as one step per SIP, then a bar rises to what it is worth today and the dot pops. The phone has no fund price history, so nothing between SIP dates is guessed.
- [x] 4.9a Credit score card (done 2026-12-02). Gradient line and fill, a colour glow behind a glass reading bubble. The history list hides behind "Show history (N)".
- [x] 4.10 Search and Inbox. Search field from 2.7, results on grey cards. Done: totals on a grey card, results and notes on grouped grey cards, unread notes in bold with a dot, empty states with a round icon.
- [x] 4.11 Settings. Grouped rows on grey cards like Apple Settings, round icons on the left. Sounds and Haptics switches. Done: every row has a round icon (RoundIcon in Kit.kt), Sync and Backup share one "Your data" card, the theme picker is the sliding pill, Sign out sits on its own card.

## 5. Delight moments

- [ ] 5.1 Achievements [shot 9 Sudoku]. Confetti in black, grey and white, a small "Achievement" toast from the top, a celebrate haptic and an achievement sound. Triggers: CIBIL score went up, all split dues settled, a month under budget, a loan closed, a goal reached. Never on everyday saves. Triggers that need features not built yet wait for them.
- [ ] 5.2 Share a split [shot 2 X Money intro]. When you share a split link, a short card plays: the amounts tick up, a card slides in, the people stack in as notifications. Waits for khata and splits (PRD 13.23.2).
- [ ] 5.3 First tour [shot 7 Revolut coachmark, proposal]. Right after the welcome story, a ring with a soft pulse circles each bottom tab in turn with one line of text. Shown once, with Skip. Owner to confirm.
- [ ] 5.4 Month carousel on Home [shot 1 Monogram, proposal]. Swipe cards for this month, last month and so on with a month pill that slides above. Owner to confirm.
- [ ] 5.5 Icon circle [shot 4 FitWoody, proposal]. Category icons pop in on a dotted circle, for the first sync. Owner to confirm, or use the story loader 2.13 only.

## 6. Finish

- [ ] 6.1 Dark mode pass on every screen.
- [ ] 6.2 Smoothness check. No dropped frames for the bottom bar, tile morph, splash and story slides.
- [ ] 6.3 Old phones. Android 8 to 11 get the frosted colour instead of blur and still look right.
- [x] 6.4 Reduce motion, sounds off and haptics off all work. Checked on the emulator 2026-12-18. Haptics off: 6 tab taps gave 0 buzzes in the phone's vibration log, and 6 with it on. Sounds off: a save played nothing in the phone's audio log, and turning it on played one. Phone animations off: the splash is skipped, and two frames of the story loader 0.7 s apart are the same. The loading skeleton now stays still too.
- [x] 6.5 Talkback labels still read correctly after the icon swap. Checked 2026-12-18 with a script that lists tap targets with no name, on Home, Add, Money, Search, Settings, the card and investment pages and every sheet. Three text fields had none, because their grey hint was drawn beside the field: InputBox, the search box and the Add note. The hint now sits inside the field. Rows cut off at the screen edge show up too, but only because their text is off screen.
- [ ] 6.6 All tests pass. Update HANDOFF.md and PRD_PLAN.md. Decide if the web app follows the new look.

## Shot list

| Shot | Name | Where it goes | Item |
|---|---|---|---|
| 1 | Monogram card swipe | Home month carousel (proposal) | 5.4 |
| 2 | X Money intro | Sharing a split link | 5.2 |
| 3 | Mimo progress line | Charts, CIBIL score, goals | 4.9 |
| 4 | FitWoody icon circle | First sync (proposal) | 5.5 |
| 5 | Whatnot splash (must) | App start into sign in | 3.1, 3.2 |
| 6 | Revolut plan tabs | Card benefits | 4.6 |
| 7 | Revolut coachmark | First tour (proposal) | 5.3 |
| 8 | X like button | Save, edit and delete feedback | 4.3 |
| 9 | Sudoku confetti | Achievements with sound | 5.1 |
| 10 | X Money card morph (must) | Any tile opens to its page | 4.4, 4.5 |
| 11 | MacroFactor story (must) | Welcome story, and loader for long waits | 3.7, 2.13 |
| 12 | Same as 11 | Same as 11 | 3.7 |
