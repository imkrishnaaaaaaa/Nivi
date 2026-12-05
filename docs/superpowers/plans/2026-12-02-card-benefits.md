# Card Benefits Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each credit card holds its benefits (network, reward rates, points, fee waiver, lounge visits, milestones). Money shows what each card gives, and Add suggests the best card for the spend.

**Architecture:** Benefits are one JSON value per card in the synced `book_settings` table, key `card:<account id>`. No new server table and no Room change. All math is pure code in `finance/Cards.kt`. Screens read it.

**Tech Stack:** Kotlin, kotlinx serialization, Compose, JUnit4.

**Spec:** `PRD_PLAN.md` 13.23.1.

## Progress checklist

- [x] Task 1: Pure card math with tests
- [x] Task 2: Benefits sheet and Money card lines
- [x] Task 3: Best card tip on Add, card number last 4 only
- [x] Final review and break-it table
- [ ] (owner) Commit and push

## Global Constraints

- Money is Long paise. Rates are basis points (500 = 5%).
- Never store a full card number or CVV. Last 4 digits only.
- "Fill with AI" waits for Ask AI (13.23.4). Until then the owner types benefits.
- No new SQL. Stage only, no commits.

## Decisions

- Storage in `book_settings` over a new `accounts.benefits` column: works now with no migration, synced by tested code. Cost if wrong: a small data move later.
- The card year starts on the 1st of the renewal month. Fee waiver and milestones count spend on the card in that year.
- Lounge visits reset each calendar quarter. The used count is stored with its quarter, so a new quarter reads as 0.
- Best card: the highest rate whose shop text appears in the category, subcategory or note, else the card's base rate.

## Review Focus

1. Bad or missing JSON reads as no benefits, never a crash. Test `badTextReadsAsEmpty`.
2. Renewal month later in the year than today: card year started last year. Test `cardYearStartsOnRenewal`.
3. Spend already past the waiver target: "waived", not a negative amount. Test `feeWaivedWhenTargetMet`.
4. A new quarter shows 0 lounge visits used. Test `loungeResetsEachQuarter`.
5. No card has benefits: no tip on Add. Test `noTipWithoutBenefits`.

---

### Task 1: Pure card math

**Files:** create `finance/Cards.kt`, test `test/.../CardsTest.kt`.

**Interfaces (produces):**
- `@Serializable data class Benefits(network, baseBps, rewards: List<Reward(what, bps)>, points, pointPaise, fee, waiverSpend, renewalMonth, loungePerQuarter, loungeUsed, loungeQuarter, milestones: List<Milestone(spend, reward)>)`
- `Cards.key(id: UUID): String`, `Cards.parse(text: String?): Benefits`, `Cards.write(b: Benefits): String`
- `Cards.yearStart(renewalMonth: Int, today: LocalDate): LocalDate`
- `Cards.waiver(b, yearSpend, today): Waiver(left: Long, by: LocalDate)?`
- `Cards.rate(b, text): Int`, `Cards.best(cards: List<Pair<UUID, Benefits>>, text): Pair<UUID, Int>?`
- `Cards.loungeUsed(b, today): Int`, `Cards.quarter(today): String`
- `Cards.nextMilestone(b, yearSpend): Pair<Milestone, Long>?`

- [ ] Tests first, red, implement, green, stage.

### Task 2: Benefits sheet and Money lines

**Files:** create `ui/screens/CardScreens.kt`, modify `ui/screens/MoneyScreen.kt`.

- Each credit card shows: network, points and their worth, fee waiver progress, next milestone, lounge visits used (tap to add one, with Undo), and "Edit benefits".
- The sheet edits every field, has the Discard guard, saves through `MoneyStore.setSetting`.

### Task 3: Add tip and last 4

**Files:** `ui/screens/AddScreen.kt`, `ui/screens/MoneyScreen.kt`.

- Under "Paid from": "Best here: <card>, 5% back" when a card beats the one picked. Tap picks it.
- The card number box keeps the last 4 digits only.
- Update PRD 13.23.1 and the progress row, HANDOFF.
