# Categories, Methods and Tags Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the app part of PRD_PLAN.md 13.22: one Categories sheet with subcategories inside, a fixed payment method list with on and off, and Add and Edit screens with an optional subcategory, Paid from plus method, and tag chips.

**Architecture:** Pure rules (ordering, tag merge, name checks, suggestions) live in one new file `finance/Catalog.kt` with JVM unit tests. `FinanceRepository` gets rename and move-then-delete calls that hit the server first, then fix unsent phone rows, then sync. The two new sheets move out of `SettingsScreen.kt` into `ui/screens/CatalogSheets.kt`.

**Tech Stack:** Kotlin 2.3.20, Jetpack Compose (BOM 2026.01.01), Room 2.8.4, Ktor 3.3.3 to Supabase REST, JUnit 4.

**Spec:** `PRD_PLAN.md` section 13.22.

## Progress checklist

Tick a box when the step is done and checked. Owner steps are marked (owner).

- [x] Task 1: rules and 7 tests in `finance/Catalog.kt` (44 of 44 tests pass)
- [x] Task 2: rename and move calls in the data layer (compiles)
- [x] Task 3: Categories and Methods sheets in Settings
  - [x] Code written, build and tests pass
  - [x] Checked on the emulator in demo mode
- [x] Task 4: Add and Edit screens (subcategory optional, Paid from, method, tag chips)
- [x] Task 5: Fix the 13.22 text in PRD_PLAN.md
- [x] Final review of all changes and the break-it checklist (2 bugs found and fixed)
- [ ] (owner) Run `3_CLEANUP_TEST_RUN.sql` in the Supabase SQL Editor and compare the table
- [ ] (owner) Run `4_CLEANUP_REAL_RUN.sql`
- [ ] (owner) Commit and push the staged files

## Global Constraints

- No new migration. Tables stay as they are (13.22: "No new migration is needed").
- Server rule: `sources`, `categories` and `payment_modes` names are unique per book (`supabase/schema.sql:37,46,55`). A subcategory name is unique across the whole book, not only inside its category.
- Server rule: deleting a category cascades to its sources and budgets. Expenses and autopay block it (`schema.sql:43,63,81,97`).
- Settings writes go to the server first. Demo mode (`isDemo()`) changes only the phone copy.
- The fixed method list, in this order: `UPI`, `Card`, `Cash`, `Net banking`, `Wallet`. Matching an existing row ignores case.
- Each sheet has one plain line saying what the list is for.
- Never block an expense save for a missing subcategory or method. Only amount and category are required.
- File text rules: no em dashes, no semicolons joining sentences, comments say why.
- Do not commit. Stage only. The owner commits.

## Review Focus

1. Editing an old expense must keep tags the owner did not touch (`online`, `offline`, and the web app's auto words). Today `saveExpense` rebuilds tags from the note and drops them. Test: `keptTagsDropsOldNoteTagsOnly` in Task 1.
2. A new or renamed subcategory with a name used in another category (like `Others`) must show "Already used in Transport", not a raw server 409. Test: `nameProblemChecksWholeBookForSubcategories` in Task 1.
3. Double tap on Add, Rename, Move or Delete must do it once. One `busy` flag per sheet locks every control while a write runs. Checked on the emulator in Task 3.
4. No internet: rename, move and delete show the error and leave the phone copy unchanged. Server calls run before any local change. Checked by code order in Task 2, and with airplane mode in Task 3.
5. Deleting a category with autopay rows must move the autopay too, or the server refuses the delete. Covered in Task 2 step 3.

---

### Task 1: Pure rules in `finance/Catalog.kt`

**Files:**
- Create: `android-native/app/src/main/java/com/rupibook/app/finance/Catalog.kt`
- Test: `android-native/app/src/test/java/com/rupibook/app/CatalogTest.kt`

**Interfaces:**
- Produces (all top level in `object Catalog`):
  - `val METHODS: List<String>` = `listOf("UPI", "Card", "Cash", "Net banking", "Wallet")`
  - `fun <T> byUse(items: List<T>, id: (T) -> UUID, uses: Map<UUID, Int>): List<T>` most used first, ties keep input order.
  - `fun mergeTags(noteTags: Collection<String>, picked: Collection<String>): List<String>` lowercase, trimmed, no blanks, no repeats, picked first.
  - `fun keptTags(old: List<String>, oldNotes: String): List<String>` = old minus `FinanceRepository.tagsFrom(oldNotes)`.
  - `fun tagChoices(expenses: List<ExpenseEntity>, limit: Int = 6): List<String>` = `online`, `offline`, then the most used tags that appear as `#tag` in their own expense's note.
  - `fun nameProblem(name: String, taken: Map<String, String?>, self: String? = null): String?` `taken` maps an existing lowercase name to its parent category name (null for top level). Returns `"Enter a name"`, `"Already exists"` (same parent or top level) or `"Already used in <parent>"`, else null. `self` is the row's current name, so renaming to itself is fine.
  - `fun suggestions(category: String, taken: Collection<String>): List<String>` from the map below, minus names in `taken` (ignore case).

Suggestion map (exact copy):
Transport: Cab, Fuel, Metro, Bus, Train, Flight. Food: Delivery, Eat out, Snacks. Groceries: Store, Quick delivery. Shopping: Clothes, Electronics, Home. Bills: Rent, Electricity, Mobile recharge, Internet. Health: Medicine, Doctor, Gym. Entertainment: Movies, Subscriptions, Events. Any other name: none.

- [x] **Step 1: Write the failing tests**

```kotlin
@Test fun byUseOrdersMostUsedFirstAndKeepsTies()     // [a(1), b(5), c(1)] -> [b, a, c]
@Test fun mergeTagsLowercasesAndDedupes()            // mergeTags(listOf("weekend"), listOf("Online", "weekend", " ")) == listOf("online", "weekend")
@Test fun keptTagsDropsOldNoteTagsOnly()             // keptTags(listOf("online", "upi", "weekend"), "Movie #weekend") == listOf("online", "upi")
@Test fun tagChoicesShowsTypedHashtagsOnly()         // 2x tags [upi, trip] note "Goa #trip", 1x tags [food] note "lunch" -> [online, offline, trip]
@Test fun nameProblemChecksWholeBookForSubcategories() // taken {"others": "Transport"}: nameProblem("Others", taken) == "Already used in Transport"
@Test fun nameProblemAllowsSameNameOnRename()        // nameProblem("Cab", {"cab": "Transport"}, self = "Cab") == null, nameProblem("  ", ...) == "Enter a name"
@Test fun suggestionsSkipTakenNames()                // suggestions("Transport", listOf("cab")) starts with "Fuel"
```

- [x] **Step 2: Run and see them fail**

Run: `cd android-native && ./gradlew :app:testDebugUnitTest --tests '*CatalogTest*'`
Expected: FAIL, unresolved reference `Catalog`.

- [x] **Step 3: Implement `object Catalog` in `finance/Catalog.kt`** with the signatures above.

- [x] **Step 4: Run all unit tests**

Run: `cd android-native && ./gradlew :app:testDebugUnitTest`
Expected: PASS, 44 tests (37 old plus 7 new).

- [x] **Step 5: Stage** `git add` the two files.

### Task 2: Repository calls

**Files:**
- Modify: `android-native/app/src/main/java/com/rupibook/app/data/remote/Supabase.kt` (after `delete`, line ~189)
- Modify: `android-native/app/src/main/java/com/rupibook/app/data/local/dao/MirrorDao.kt`
- Modify: `android-native/app/src/main/java/com/rupibook/app/data/FinanceRepository.kt:238-289`

**Interfaces:**
- Consumes: `Catalog.mergeTags` from Task 1.
- Produces:
  - `Supabase.patch(table: String, filter: String, body: JsonObject)` PATCH `rest/v1/$table?$filter`.
  - `FinanceRepository.saveExpense(..., accountId: UUID? = null, extraTags: Collection<String> = emptyList())` saves `tags = Catalog.mergeTags(tagsFrom(notes), extraTags)`.
  - `FinanceRepository.renameCatalog(table: String, id: UUID, name: String)`
  - `FinanceRepository.moveAndDelete(table: String, id: UUID, to: UUID?)` replaces `deleteCatalog`. `to` must be non-null for `categories`.
  - `MirrorDao.moveCategory(b, from, to)`, `moveSource(b, from, to?)`, `moveMode(b, from, to?)`: one `UPDATE expenses` each. `moveCategory` also sets `source_id = NULL`, because a subcategory belongs to its old category.

- [x] **Step 1: Add `patch` and the three DAO updates.**

- [x] **Step 2: Add `extraTags` to `saveExpense`.** Existing callers compile unchanged.

- [x] **Step 3: Write `moveAndDelete`.** Order, server first so a failure changes nothing on the phone:
  1. Not demo: if any expense uses `id`, `patch("expenses", "book_id=eq.$b&<col>=eq.$id", {<col>: to, updated_at: now})`. For categories the body also sets `source_id: null`, and `autopay` gets `patch("autopay", "book_id=eq.$b&category_id=eq.$id", {category_id: to})`.
  2. Not demo: `api.delete(table, id)`. Sources and budgets of a category go with it (server cascade).
  3. Phone: the matching `move*` DAO call, so unsent rows follow too, then prune the row as `deleteCatalog` did.
  4. Not demo: `sync()`.

- [x] **Step 4: Write `renameCatalog`.** Not demo: `patch(table, "id=eq.$id", {name: trimmed})`, then `sync()`. Demo: upsert the phone row with the new name.

- [x] **Step 5: Build.** Run `cd android-native && ./gradlew :app:compileDebugKotlin`. Expected: BUILD SUCCESSFUL apart from the old `deleteCatalog` caller, fixed in Task 3.

- [x] **Step 6: Stage.**

### Task 3: Categories and Methods sheets

**Files:**
- Create: `android-native/app/src/main/java/com/rupibook/app/ui/screens/CatalogSheets.kt`
- Modify: `SettingsScreen.kt:67,123-126,184-189,302-337` (remove `CatalogSheet`, `Manager.SOURCES`, `Manager.MODES`, add `Manager.METHODS`. Make `Sheet` internal so the new file can use it.)

**Interfaces:**
- Consumes: Task 1 `Catalog.*`, Task 2 `renameCatalog`, `moveAndDelete`, existing `addCatalog`.
- Produces: `@Composable fun CategoriesSheet(data: BookData, toast: ToastState, onClose: () -> Unit)` and `@Composable fun MethodsSheet(data: BookData, toast: ToastState, onClose: () -> Unit)`.

Settings rows (exact copy):
- `NavRow("Categories", "What the money was for, and the kinds inside")`
- `NavRow("Payment methods", "UPI, Card, Cash. Switch on what you use")`

Categories sheet (layout from 13.22):

```
Categories
Say what the money was for. Subcategories are optional.
[ New category name          ] (+)
Transport                         87 expenses   (x)
  Cab  City travel  Long travel  Fuel  + Add
Food                              36 expenses   (x)
  Delivery  Eat out  + Add
```

- Categories and their subcategories ordered with `Catalog.byUse`, counts from `data.expenses`.
- Tap a category name or a subcategory chip: a dialog with a name field, "Save" and "Delete". Save is disabled while `Catalog.nameProblem` returns text, and shows that text under the field.
- `+ Add` opens a name field under that category, with `Catalog.suggestions` as tap chips. A tap on a suggestion adds it at once.
- Delete with 0 uses: `ConfirmDialog("Delete Cab?", "No expenses use it.", "Delete", ...)`.
- Delete with uses: a dialog titled `"74 expenses use Cab"`, body `"Move them to:"`, chips of targets, button `"Move and delete"` enabled once a target is picked. Targets for a subcategory: the other subcategories of the same category plus `"No subcategory"`. For a category: every other category, no empty choice.
- One `busy` flag for the whole sheet. While true, every add, save, delete and move control ignores taps.
- Errors show in the toast with the server's plain message.

Methods sheet:

```
Payment methods
How you paid. The account you paid from is picked separately.
UPI                      [on]
Card                     [on]
...
Older methods            (only when the book has names outside the list)
GPay                     (x)
```

- One row per `Catalog.METHODS` name with a Material3 `Switch`. On means a `payment_modes` row with that name exists (ignore case). Turning on calls `addCatalog("payment_modes", name)`.
- Turning off a used method opens the same move dialog, with targets: the other switched on methods plus `"No method"`.
- Same `busy` rule.

- [x] **Step 1: Write `CatalogSheets.kt` and wire Settings.**
- [x] **Step 2: Build and run unit tests.** `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Expected: PASS and BUILD SUCCESSFUL.
- [x] **Step 3: Emulator check in demo mode** (AVD `avanti_test`): add a subcategory from a suggestion, rename it, try a name used in another category (sees "Already used in ..."), delete a used one and move its expenses, double tap Move (one move only), switch Wallet off and on.
- [x] **Step 4: Stage.**

### Task 4: Add and Edit screens

**Files:**
- Modify: `android-native/app/src/main/java/com/rupibook/app/ui/screens/AddScreen.kt:94-145`
- Modify: `android-native/app/src/main/java/com/rupibook/app/ui/screens/ExpenseUi.kt:85-136`

**Interfaces:**
- Consumes: `Catalog.tagChoices`, `Catalog.keptTags`, `saveExpense(extraTags = ...)`.

Field order on both screens (exact labels): `Category` (required), `Subcategory` (only when the category has any, optional), `Paid from` (accounts, Add screen keeps `+ Add account`), `Method` (optional), `Tags` (multi pick chips from `tagChoices`), then the note with hint `"Add a note. #word also adds a tag"`.

- [x] **Step 1: Add screen.** Remove the `"Pick where"` and `"Pick how you paid"` blockers. Picked tags live in `rememberSaveable` as a `List<String>`, cleared with the note after a save. Save passes `extraTags = picked`.
- [x] **Step 2: Edit sheet.** Picked tags start as `Catalog.keptTags(e.tags, e.notes)`, so web auto words and `online`/`offline` stay unless the owner untaps them. Save passes `extraTags = picked`.
- [x] **Step 3: Build, tests, emulator.** Add an expense with no subcategory and no method (saves). Pick `online` (Search finds it by tag). Edit an expense that has `online`, change only the amount (tag still there).
- [x] **Step 4: Stage.**

### Task 5: Docs

**Files:**
- Modify: `PRD_PLAN.md` section 13.22 "Open items"

- [x] **Step 1:** Replace the sync gap item. Correct text: sync already removes phone rows the server no longer has (`FinanceRepository.kt:204`). It ignores `deleted_at`, but nothing sets it today. Add two items: the web app saves category, subcategory, method and note words as tags (102 distinct tags in the owner's book), so the phone shows only `online`, `offline` and typed `#tags` as chips, and the web Log screen should stop adding auto words. Tags like `superaxiscard`, `upiitcard` and `amazonwallet` look like card names, so a later step could map them to Paid from accounts.
- [x] **Step 2: Stage.**
