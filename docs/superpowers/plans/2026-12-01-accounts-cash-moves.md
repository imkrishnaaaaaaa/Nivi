# Accounts, Cash in Hand and Moves Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pay from real accounts (Method row removed), see every account's balance, keep a Cash in hand balance, and log ATM withdrawals and card bills as moves that never count as spending or income.

**Architecture:** A move is an `expenses` row with `type = 'transfer'`, `account_id` as From and `to_account_id` as To, under one hidden category of `kind = 'transfer'`. Balances are computed on the phone from the starting balance and every row on or after `balance_at`. Migration 004 (not run yet) gains the `transfer` kind and `accounts.balance_at`. Phone database version 4 adds `expenses.to_account_id` and `accounts.balance_at`.

**Tech Stack:** Kotlin, Compose, Room 2.8.4 AutoMigration, Supabase.

**Spec:** `PRD_PLAN.md` 13.24.

## Progress checklist

- [x] Task 1: Balance math with tests (55 of 55 pass)
- [x] Task 2: Data layer (Room version 4, sync, moves, set balance, count cash)
  - [x] Room version 4 and migration test 3 to 4 pass
- [x] Task 3: Add and Edit: Expense, Income, Move. Method row removed
- [x] Task 4: My Money: balances, Add cash in hand, Count my cash, Set balance, recent moves
- [x] Task 5: SQL 004 extended, Settings row hidden, docs
- [x] Final review and break-it table
- [ ] (owner) Run 004 test run, then real run
- [ ] (owner) Commit and push

## Global Constraints

- Moves never count in spending, income, budgets, Stats or the web.
- Card balance is shown as "Owed". Others as "Balance".
- Only rows with `spent_at >= balance_at` (null means the account's `created_at`) change a balance.
- "Cash I forgot to log" is a spending category, created on first use. "Move" is the hidden transfer category.
- The phone sends `balance_at` only when it is set, so account sync keeps working before 004 runs.
- No commits. Stage only.

## Review Focus

1. A move with From equal to To, or with no To, must not save. Test: `moveNeedsTwoAccounts` (Task 1).
2. Old expenses before the balance date must not change today's balance. Test: `rowsBeforeBalanceDateIgnored` (Task 1).
3. A card: spending raises Owed, a bill move lowers it. Test: `cardOwedGoesUpWithSpendDownWithBill` (Task 1).
4. Room 3 to 4 keeps rows. Test: `migrate3To4KeepsRows` (instrumented, Task 2).
5. The hidden Move category never shows in any picker, Settings list or Stats. Checked on the emulator in Task 3.

---

### Task 1: Balance math

**Files:** create `finance/Balances.kt`, test `test/.../BalancesTest.kt`.

**Interfaces (produces):**
- `object Balances { fun of(account: AccountEntity, rows: List<ExpenseEntity>): Long }` returns paise: balance for bank, wallet and cash, amount owed for a credit card.
- `fun moveProblem(from: UUID?, to: UUID?): String?` returns `"Pick where the money came from"`, `"Pick where it went"`, `"Pick two different accounts"` or null.
- `fun countGap(shown: Long, counted: Long): Long` positive when money is missing.

- [ ] Step 1: Tests `cashGoesUpWithMoveInDownWithSpend` (500 + 2,000 move in - 150 spend = 2,350), `rowsBeforeBalanceDateIgnored`, `cardOwedGoesUpWithSpendDownWithBill`, `moveNeedsTwoAccounts`, `countGapPositiveWhenMissing`.
- [ ] Step 2: Run, see them fail. Step 3: implement. Step 4: all unit tests pass. Step 5: stage.

### Task 2: Data layer

**Files:** `Entities.kt` (ExpenseEntity `toAccountId: UUID? = null` with column `to_account_id`, AccountEntity `balanceAt: Instant? = null` with column `balance_at`), `AppDatabase.kt` (version 4, AutoMigration 3 to 4), `MoneyStore.kt` (read `balance_at`, send it only when set, `setBalance`), `FinanceRepository.kt` (map `to_account_id` both ways, `saveMove`, `countCash`, hidden Move category), `BookData.kt` (three kinds, `moves`, `moveCategoryId`), `MigrationTest.kt`.

- [ ] Step 1: `migrate3To4KeepsRows` fails first, then passes after the version bump.
- [ ] Step 2: Repository and BookData. `saveMove(from, to, paise, note, at)` makes the Move category on first use (kind `transfer`). `countCash(account, counted)`: missing money becomes an expense in "Cash I forgot to log", extra money resets the starting balance and date.
- [ ] Step 3: Build and tests pass. Stage.

### Task 3: Add and Edit

- Switch: `Expense`, `Income`, `Move`. Move shows `From` and `To` (accounts), the note, and the button `Move ₹X`. Toast `Moved ₹X`.
- Method row removed from Add and Edit. "Paid from" starts on the account used in the newest expense.
- Edit sheet for a move: `Edit move`, From and To.
- [ ] Code, build, emulator check, stage.

### Task 4: My Money

- Each account card shows `Balance ₹X` (or `Owed ₹X` for cards). Tap opens a dialog: `Count my cash` for Cash, `Set balance` for others.
- With no Cash account: a button `Add cash in hand`, asking "How much cash do you have now?".
- A "Recent moves" list (last 5), tappable to edit.
- [ ] Code, build, emulator check (the 2,350 example), stage.

### Task 5: SQL and cleanup

- Rename `supabase/migrations/004_income_safe_totals.sql` to `004_income_moves_balances.sql`. Add: categories kind check allows `transfer`, `accounts.balance_at timestamptz`. Regenerate the test and real run files. Check: kind check accepts `transfer`, the column exists.
- Settings: hide the Payment methods row.
- Docs: 13.24 built note, progress table row.
- [ ] Parse SQL, build, stage.
