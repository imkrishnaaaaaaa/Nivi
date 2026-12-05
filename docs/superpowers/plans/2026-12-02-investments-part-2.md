# Investments Part 2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mark payouts as received, show gain and yearly return for funds, and value funds from the daily AMFI NAV file.

**Architecture:** Real payouts are rows in a new phone table `holding_transactions` (Room version 6) that syncs with the live table of the same name from migration 003. The payout list merges projected rows with real ones in pure code (`finance/Holdings.kt`). NAV comes from AMFI's public text file, cached on the phone for a day and parsed in pure code (`finance/Nav.kt`).

**Tech Stack:** Kotlin, Compose, Room 2.8.4 AutoMigration, Ktor mock engine for sync tests, JUnit4.

**Spec:** `PRD_PLAN.md` 13.8 (Projected versus actual, Calculator module, Screens).

## Progress checklist

- [x] Task 1: Merge, gain, return and NAV value in pure code, with tests
- [x] Task 2: AMFI file parser and search, with tests
- [x] Task 3: Phone table version 6, sync, migration and sync tests
- [x] Task 4: Screens: Mark as received, return line, fund search and units
- [x] Final review and break-it table
- [ ] (owner) Commit and push

## Global Constraints

- No new SQL. `holding_transactions` exists live (003): `type` is one of invest, sip_instalment, interest_payout, coupon, principal_return, redemption, fee, tds, value_update. `amount NUMERIC(12,2) >= 0`, `units NUMERIC(18,6)`, `occurred_on DATE`.
- Money is Long paise. Amount goes up as rupee text ("123.45") through `FinanceRepository.rupees`.
- A real row within 7 days of a projected payout replaces it on screen (13.8).
- The projected schedule is never stored.
- NAV URL `https://www.amfiindia.com/spages/NAVAll.txt`. Offline or a bad file must never crash or block a screen. The value falls back to the typed current value, then to the amount invested.
- Stage only. No commits.

## Review Focus

1. A real payout 8 or more days from any projected date shows as its own row, not lost. Test `receivedFarFromScheduleStillListed` (Task 1).
2. Two real rows near one projected date: only one replaces it, the other still shows. Test `eachReceivedRowUsedOnce` (Task 1).
3. AMFI lines with "N.A." or a bad date are skipped, header and fund house lines too. Test `skipsHeadersAndBadLines` (Task 2).
4. Units entered but no NAV known yet: value falls back, no crash. Test `unitsWithoutNavFallsBack` (Task 1).
5. Deleting a holding removes its transactions on the phone (FK cascade) and on the server (003 cascade). Checked by code reading in Task 3.

---

### Task 1: Pure math

**Files:** modify `finance/Holdings.kt`, test `test/.../HoldingsTest.kt`.

**Interfaces (produces):**
- `data class Received(val id: UUID, val date: LocalDate, val amountPaise: Long)`
- `data class Row(val date: LocalDate, val amountPaise: Long, val received: Received?)`
- `fun rows(schedule: List<Payout>, real: List<Received>): List<Row>` sorted by date.
- `Holdings.view(kind, terms, today, nav: BigDecimal? = null)`. `View` gains `gain: Long?` and `yearlyReturn: Double?` (funds only). MF value order: units_micro x nav, then current_value, then invested.

- [ ] Tests: `receivedReplacesProjectedWithin7Days`, `receivedFarFromScheduleStillListed`, `eachReceivedRowUsedOnce`, `fundValueIsUnitsTimesNav` (12.5 units at 100.0000 = 1,250.00), `unitsWithoutNavFallsBack`, `fundGainAndReturn` (gain = value - invested, return not null and above 0 when value beats invested).
- [ ] Red, implement, green, stage.

### Task 2: AMFI parser

**Files:** create `finance/Nav.kt`, test `test/.../NavTest.kt`.

**Interfaces (produces):** `object Nav { data class Fund(val code: String, val name: String, val nav: BigDecimal, val date: LocalDate); fun parse(text: String): Map<String, Fund>; fun search(funds: Collection<Fund>, query: String, limit: Int = 5): List<Fund> }`. Line format: `Scheme Code;ISIN Div Payout/ ISIN Growth;ISIN Div Reinvestment;Scheme Name;Net Asset Value;Date` with date like `01-Dec-2026`. Search matches every word of the query, any case.

- [ ] Tests: `parsesOneFundLine`, `skipsHeadersAndBadLines`, `searchNeedsEveryWord`.
- [ ] Red, implement, green, stage.

### Task 3: Phone table and sync

**Files:** `Entities.kt` (`HoldingTxnEntity`, table `holding_transactions`, FK to holdings with CASCADE), `AppDatabase.kt` (version 6, AutoMigration 5 to 6), `LocalDao.kt`, `MoneyStore.kt` (push and pull after holdings, `markReceived`, `unmarkReceived`, `holdingTxns()` flow), `data/NavStore.kt` (download once a day to `filesDir/nav.txt`, `funds(): Map<String, Nav.Fund>`), `MigrationTest`, `SyncTest`.

- [ ] Version bump and entity in one change, then build. Old schema 5.json must not change.
- [ ] Tests: `migrate5To6KeepsRows`, `receivedPayoutUploadsAmountAsNumber`.
- [ ] All emulator tests pass. Stage.

### Task 4: Screens

**Files:** `ui/screens/InvestScreens.kt`, `ui/screens/MoneyScreen.kt`.

- Payout list shows all rows from `Holdings.rows`, received ones with "Received" in brand colour. Tap a projected row on or before today plus 7 days: "Mark as received" saves it, toast with Undo. Tap a received row: "Not received" removes it, toast with Undo.
- Fund form: "Find your fund" search over the NAV file (5 matches), "Units held". Card and sheet show "Gain ₹X, Y% a year" for funds.
- [ ] Build, stage, update PRD 13.8 and the progress row.
