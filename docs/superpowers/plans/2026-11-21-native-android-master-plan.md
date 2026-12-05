# RupiBook Native Android Master Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a native Android (Kotlin + Compose) expense tracker that matches all Axio features, adds automation (SMS, notifications, OCR, share sheet), keeps full offline-first sync with Supabase, and maintains a replaceable architecture for DB, auth, and services. The PWA (React/Capacitor) stays frozen during native development and gets updated after native is complete.

**Architecture:** Native Android with Room as local source of truth, Supabase for cloud sync and auth, WorkManager for background sync, modular design with clear interfaces so any component (database, auth, OCR, sync) can be swapped. REA (Reverse Engineer Anything) used to study Axio's implementations where needed.

**Tech Stack:**
- Kotlin 2.x, Jetpack Compose (Material 3), Navigation Compose
- Room (KSP) for local DB, supabase-kt 3.x for cloud
- WorkManager for sync, ML Kit Text Recognition v2 (bundled) for OCR
- Ktor OkHttp, kotlinx.serialization, kotlinx-datetime, Coil 3
- GitHub Actions CI, GitHub Releases + Obtainium for distribution
- REA + Ghidra for reverse engineering reference

**Spec:** This plan + `axio-rupi.md` (in repo root) + `supabase/schema.sql` + existing `app/` PWA code

---

## Global Constraints

- **minSdk 26**, targetSdk 36, compileSdk 36, JDK 21
- **Zero cost**: no Play Store ($25), no paid services, all libraries MIT/Apache/BSD
- **Single user** (you). Supabase project is yours. DB backup before any migration.
- **Replaceable components**: Every service (DB, auth, OCR, sync, notifications) behind an interface. Implementation can be swapped without touching UI.
- **Offline-first**: UI reads Room only. Network is optional. Sync is best-effort background.
- **Money**: `Long` paise in app, `numeric(12,2)` in Postgres. Never Float/Double.
- **No commits unless you ask**. TDD: failing test → code → pass → (optional commit).
- **Distribution**: GitHub Releases (debug + release APKs) + Obtainium for auto-updates.
- **PWA**: Frozen in `app/`. Only critical fixes. Updated after native parity.

---

## Review Focus (Five failure modes most likely to bite)

1. **SMS permission + Play Store conflict**: We use `READ_SMS` which Google Play bans for non-SMS apps. We distribute via GitHub Releases, so this is fine. If you ever want Play Store, SMS auto-logging must be removed or we must apply for Google's exception (financial apps can get it).
2. **ML Kit closed source blocks F-Droid**: We use ML Kit for OCR. F-Droid rejects it. GitHub Releases is fine. If F-Droid becomes a goal, swap to Tesseract behind the same OCR interface.
3. **Supabase free tier pauses**: After ~1 week idle, project pauses. Your existing RPC workaround (`log_due_autopay`) helps. SyncWorker must handle 429/503 and retry with backoff.
4. **Release keystore loss = permanent update block**: Generate once, back up securely (encrypted USB, password manager). Document the alias and passwords.
5. **Schema migration on live data**: Additive only, but we dump first. If migration breaks, we restore from CSV backup.

---

# PHASE 0: FOUNDATION & REPO SETUP

**Outcome:** Branch created, JDK 21 installed, native project skeleton builds, CI runs, DB backup done, REA available.

### Checklist

- [ ] **0.1** Create branch `feat/native-android` from `main` ✓ Done
- [ ] **0.2** Install JDK 21 permanently: `sudo dnf install java-21-openjdk-devel`
- [ ] **0.3** Verify Gradle works: `cd android-native && ./gradlew -v` (create skeleton first)
- [ ] **0.4** Create `android-native/` Gradle project:
  - `settings.gradle.kts` with version catalog
  - `build.gradle.kts` (root) with plugins: `android-application`, `kotlin-android`, `compose`, `ksp`, `version-catalog`
  - `app/build.gradle.kts` with Compose BOM, Room, supabase-kt, WorkManager, ML Kit, Coil, Biometric
  - Basic Compose theme matching PWA colors (`#0a0c11` background, `#2ce0a7` accent)
  - Navigation graph with placeholder screens
- [ ] **0.5** GitHub Actions workflow (`.github/workflows/android.yml`):
  - Trigger: push to `feat/native-android`, tags `v*`
  - Build: `./gradlew assembleDebug assembleRelease`
  - Upload: debug APK as artifact, release APK to GitHub Release on tag
  - Cache: Gradle + KSP
- [ ] **0.6** **Database backup** (critical, do before any schema change):
  - Get Supabase DB password from your records
  - Run `pg_dump` to `backups/rupibook_backup_$(date +%F).sql`
  - Also export each table to CSV in `backups/csv/` for human-readable restore
  - Verify backup restores on a second free Supabase project (test project)
- [ ] **0.7** Set up REA:
  - `npx rea-agents setup` (adds MCP server + skill to opencode)
  - Install Ghidra (free) for APK analysis: download from NSA site, unzip to `~/tools/ghidra`
  - Configure REA to use Ghidra
  - Test: `rea analyze-android-apk /path/to/axio.apk --json` (only if you have Axio APK legally)
- [ ] **0.8** Document decisions in this plan file (this file is the living doc)

### Tests

- [ ] `./gradlew assembleDebug` succeeds
- [ ] `./gradlew test` (unit tests) passes (initially empty)
- [ ] CI workflow runs green on push
- [ ] Backup SQL file > 0 bytes, CSV files exist for each table

---

# PHASE 1: CORE DATA LAYER & OFFLINE-FIRST SYNC

**Outcome:** Room schema matches Supabase (with additive changes), repositories work, sync engine pushes/pulls, app works fully offline.

### Schema Changes (Additive Only)

Create `supabase/migrations/001_native_sync.sql`:

```sql
-- New accounts table
create table public.accounts (
  id uuid primary key default gen_random_uuid(),
  book_id uuid not null references public.books(id) on delete cascade,
  name text not null,
  type text not null check (type in ('cash','bank','ewallet','credit','investment','other')),
  currency text not null default 'INR',
  opening_balance numeric(12,2) not null default 0,
  archived boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  unique (book_id, name)
);
create index on public.accounts (book_id) where not archived;

-- Expenses: add type, account_id, deleted_at
alter table public.expenses add column if not exists type text not null default 'expense' check (type in ('expense','income'));
alter table public.expenses add column if not exists account_id uuid references public.accounts(id);
alter table public.expenses add column if not exists deleted_at timestamptz;
create index on public.expenses (book_id, updated_at desc);

-- Capture events: parsed but unconfirmed transactions
create table public.capture_events (
  id uuid primary key default gen_random_uuid(),
  book_id uuid not null references public.books(id) on delete cascade,
  raw_text text not null,
  source text not null,  -- 'sms' | 'notification' | 'share' | 'ocr' | 'manual'
  sender text,           -- phone number or package name
  parsed jsonb not null default '{}',  -- {amount, merchant, date, category_hint, confidence}
  confidence real not null default 0,
  status text not null default 'pending' check (status in ('pending','confirmed','rejected','duplicate')),
  dedup_hash text not null,
  created_at timestamptz not null default now(),
  reviewed_at timestamptz
);
create unique index on public.capture_events (dedup_hash);
create index on public.capture_events (book_id, status, created_at desc);

-- Add updated_at + deleted_at to tables missing them
alter table public.categories add column if not exists updated_at timestamptz not null default now();
alter table public.categories add column if not exists deleted_at timestamptz;
alter table public.sources add column if not exists updated_at timestamptz not null default now();
alter table public.sources add column if not exists deleted_at timestamptz;
alter table public.payment_modes add column if not exists updated_at timestamptz not null default now();
alter table public.payment_modes add column if not exists deleted_at timestamptz;
alter table public.budgets add column if not exists updated_at timestamptz not null default now();
alter table public.budgets add column if not exists deleted_at timestamptz;
alter table public.autopay add column if not exists deleted_at timestamptz;

-- Touch triggers for new columns
create trigger accounts_touch before update on public.accounts for each row execute function public.touch_updated_at();
create trigger capture_touch before update on public.capture_events for each row execute function public.touch_updated_at();

-- RLS (same pattern)
alter table public.accounts enable row level security;
alter table public.capture_events enable row level security;
create policy accounts_owner on public.accounts for all using (public.owns_book(book_id)) with check (public.owns_book(book_id));
create policy capture_owner on public.capture_events for all using (public.owns_book(book_id)) with check (public.owns_book(book_id));

-- Sync indexes
create index on public.expenses (book_id, updated_at);
create index on public.accounts (book_id, updated_at);
create index on public.categories (book_id, updated_at);
create index on public.sources (book_id, updated_at);
create index on public.payment_modes (book_id, updated_at);
create index on public.budgets (book_id, updated_at);
create index on public.autopay (book_id, updated_at);
create index on public.capture_events (book_id, updated_at);
```

### Room Entities (Kotlin)

```kotlin
// Core entities match Supabase with paise (Long) for money
@Entity(tableName = "books", indices = [Index("user_id")])
data class BookEntity(...)

@Entity(tableName = "accounts", indices = [Index("book_id"), Index("book_id", "archived")])
data class AccountEntity(
  @PrimaryKey val id: UUID,
  val bookId: UUID,
  val name: String,
  val type: AccountType, // enum
  val currency: String,
  val openingBalance: Long, // paise
  val archived: Boolean,
  val createdAt: Instant,
  val updatedAt: Instant,
  val deletedAt: Instant?,
  val syncStatus: SyncStatus // LOCAL, SYNCED, PENDING, CONFLICT
)

@Entity(tableName = "expenses", indices = [
  Index("book_id"), Index("book_id", "spent_at"), Index("book_id", "updated_at"),
  Index("account_id"), Index("category_id")
])
data class ExpenseEntity(
  @PrimaryKey val id: UUID,
  val bookId: UUID,
  val amount: Long, // paise
  val type: TransactionType, // EXPENSE, INCOME
  val categoryId: UUID,
  val sourceId: UUID?,
  val paymentModeId: UUID?,
  val accountId: UUID?,
  val notes: String,
  val tags: List<String>,
  val spentAt: Instant,
  val createdAt: Instant,
  val updatedAt: Instant,
  val deletedAt: Instant?,
  val syncStatus: SyncStatus
)

@Entity(tableName = "capture_events", indices = [
  Index("book_id"), Index("book_id", "status", "created_at"),
  Index(value = ["dedup_hash"], unique = true)
])
data class CaptureEventEntity(...)
```

### Sync Engine Design (Replaceable Interface)

```kotlin
interface SyncEngine {
  suspend fun pushLocalChanges(): Result<PushResult>
  suspend fun pullRemoteChanges(): Result<PullResult>
  suspend fun fullSync(): Result<SyncResult>
  fun observeSyncStatus(): Flow<SyncStatus>
}

class SupabaseSyncEngine(
  private val supabase: SupabaseClient,
  private val roomDb: AppDatabase,
  private val outboxDao: OutboxDao,
  private val conflictResolver: ConflictResolver
) : SyncEngine { ... }

interface ConflictResolver {
  fun resolve(local: Entity, remote: Entity): Entity
}
class LastWriteWinsResolver : ConflictResolver { ... } // Default
class ManualConflictResolver : ConflictResolver { ... } // For future
```

### Outbox Pattern

```kotlin
@Entity(tableName = "outbox")
data class OutboxEntry(
  @PrimaryKey val id: UUID,
  val entityType: String, // "expense", "account", etc.
  val entityId: UUID,
  val operation: OpType, // INSERT, UPDATE, DELETE
  val payload: String, // JSON of entity
  val baseRemoteVersion: Long?, // updated_at from server at read time
  val createdAt: Instant,
  val retryCount: Int
)
```

### WorkManager Sync Worker

```kotlin
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
  override suspend fun doWork(): Result {
    val hasNetwork = checkNetwork()
    if (!hasNetwork) return Result.retry()
    return try {
      syncEngine.fullSync().fold(
        onSuccess = { Result.success() },
        onFailure = { Result.retry() }
      )
    } catch (e: Exception) {
      Result.retry()
    }
  }
}
```

### Checklist

- [ ] **1.1** Write migration SQL, test on backup Supabase project
- [ ] **1.2** Apply migration to your live Supabase project (after backup verified)
- [ ] **1.3** Create Room entities, DAOs, database class
- [ ] **1.4** Unit tests: DAO insert/query/delete with in-memory Room
- [ ] **1.5** Implement `SyncEngine` interface + `SupabaseSyncEngine`
- [ ] **1.6** Implement `OutboxDao` + `OutboxRepository`
- [ ] **1.7** Implement `ConflictResolver` (LastWriteWins default)
- [ ] **1.8** Create `SyncWorker` with WorkManager periodic + network constraint
- [ ] **1.9** Integration test: create expense offline → enable network → verify appears in Supabase
- [ ] **1.10** Test conflict: same expense edited offline on two devices → last-write-wins
- [ ] **1.11** Test soft delete: delete offline → sync → remote gets deleted_at

### Tests (TDD each)

- [ ] DAO tests for each entity (insert, query by book, query by updated_at)
- [ ] SyncEngine push test with fake Supabase client
- [ ] SyncEngine pull test with fake Supabase client
- [ ] ConflictResolver test: local newer wins, remote newer wins
- [ ] Outbox ordering test: operations applied in order
- [ ] SyncWorker test with mock network + fake Supabase

---

# PHASE 2: AUTHENTICATION (REPLACEABLE)

**Outcome:** Email/password, Google OAuth (browser PKCE), biometric app lock. All behind `AuthProvider` interface.

### Checklist

- [ ] **2.1** Define `AuthProvider` interface:
  ```kotlin
  interface AuthProvider {
    suspend fun signInWithEmail(email: String, password: String): Result<User>
    suspend fun signInWithGoogle(): Result<User> // Browser PKCE
    suspend fun signUpWithEmail(email: String, password: String): Result<User>
    suspend fun signOut()
    suspend fun resetPassword(email: String): Result<Unit>
    val currentUser: Flow<User?>
    val session: Flow<Session?>
  }
  ```
- [ ] **2.2** Implement `SupabaseAuthProvider` using `supabase-kt` auth-kt
- [ ] **2.3** Google OAuth: Supabase dashboard → Auth → Providers → Google → add redirect URL `rupibooknative://auth-callback`
- [ ] **2.4** Deep link handler in `MainActivity` for `rupibooknative://auth-callback`
- [ ] **2.5** Session storage: encrypted DataStore (or `EncryptedSharedPreferences` via Jetpack Security)
- [ ] **2.6** Biometric app lock:
  - `BiometricPrompt` on app resume (configurable timeout)
  - `AuthProvider` exposes `requireBiometricUnlock(): Result<Unit>`
  - Fallback to device credential (PIN/pattern)
- [ ] **2.7** Auth UI screens: Login, SignUp, ForgotPassword, BiometricSetup
- [ ] **2.8** Test: sign in → kill app → reopen → session restored → biometric unlock works
- [ ] **2.9** Test: sign out → all local data cleared (or kept for offline? decision: keep for offline, wipe on sign in as different user)

### Replaceable Design

```kotlin
// Future: swap Supabase for Firebase, or local-only auth
class LocalOnlyAuthProvider : AuthProvider { ... } // For private mode
```

### Tests

- [ ] AuthProvider contract tests (fake implementation)
- [ ] SupabaseAuthProvider integration test with test Supabase project
- [ ] BiometricPrompt test (requires device/emulator with biometric enrolled)

---

# PHASE 3: EXPENSE/INCOME CRUD + ACCOUNTS UI

**Outcome:** Full offline-first expense and income management with accounts, categories, sources, payment modes.

### Checklist

- [ ] **3.1** Repository layer: `ExpenseRepository`, `AccountRepository`, `CategoryRepository`, etc.
  - All read from Room `Flow<List<T>>`
  - Write goes to Room + Outbox
- [ ] **3.2** UI Screens (Compose + Navigation):
  - `BookSetupScreen`: create first book, default categories
  - `DashboardScreen`: summary cards, recent expenses, budget progress
  - `ExpenseListScreen`: filter by date, category, account, type (expense/income)
  - `ExpenseEditScreen`: amount keypad, category picker, account picker, date/time, notes, tags
  - `AccountsScreen`: list, add/edit/archive, show balance (opening + transactions)
  - `CategoriesScreen`: list, add/edit, icon picker, sort order
  - `SourcesScreen` / `PaymentModesScreen`: similar
- [ ] **3.3** Amount input: custom numpad (like PWA), paise internally
- [ ] **3.4** Date/time picker: Material 3 date + time
- [ ] **3.5** Category icons: Lucide icons via `Compose ImageVector` or mapped resource
- [ ] **3.6** Swipe actions: delete, edit, duplicate
- [ ] **3.7** Empty states, loading skeletons, error banners
- [ ] **3.8** Test: add expense offline → appears in list immediately → syncs when online
- [ ] **3.9** Test: add income → dashboard shows net (income - expense)
- [ ] **3.10** Test: account balance = opening + sum(income) - sum(expense) for that account

### Tests

- [ ] Repository tests with in-memory Room
- [ ] UI tests: Compose `createComposeRule()` for each screen
- [ ] End-to-end: add expense → verify in Room → verify outbox entry → sync → verify in Supabase

---

# PHASE 4: AUTOMATION PIPELINE (SMS, NOTIFICATIONS, SHARE, OCR)

**Outcome:** All four capture sources feed `capture_events` table. Review queue UI for confirmation. This is the CRITICAL MUST-HAVE phase.

### 4.1 Shared Capture Pipeline

```kotlin
interface CaptureSource {
  val sourceId: String // "sms", "notification", "share", "ocr"
  fun startListening(onCapture: (CaptureEvent) -> Unit)
  fun stopListening()
}

data class CaptureEvent(
  val rawText: String,
  val sender: String?, // phone number or package name
  val parsed: ParsedTransaction,
  val confidence: Float
)

data class ParsedTransaction(
  val amount: Long?, // paise
  val merchant: String?,
  val date: Instant?,
  val categoryHint: String?,
  val currency: String = "INR"
)
```

### 4.2 SMS Parsing (`READ_SMS` + `RECEIVE_SMS`)

- **Permission**: `READ_SMS`, `RECEIVE_SMS` in manifest. Runtime request on first use.
- **Receiver**: `BroadcastReceiver` for `SMS_RECEIVED` (or `SmsRetriever` for one-time codes, but we need all bank SMS)
- **Parser**: Regex rules per sender (bank short codes: HDFC, ICICI, SBI, AXIS, KOTAK, etc. + UPI apps: GPay, PhonePe, Paytm, Amazon Pay)
- **Dedup**: Hash of (sender + body + timestamp minute) → `dedup_hash`
- **REA usage**: If you have Axio APK legally, `rea analyze-android-apk axio.apk --target sms-receiver` to see their parser structure. But we write our own from your SMS samples.

**Checklist:**
- [ ] **4.2.1** Add permissions to manifest + runtime request flow
- [ ] **4.2.2** `SmsCaptureSource` implementation
- [ ] **4.2.3** Parser rule engine: JSON asset `sms_rules.json` with sender → regex + field extractors
- [ ] **4.2.4** Collect your SMS samples (5-10 per bank/UPI app). You provide redacted samples.
- [ ] **4.2.5** Unit tests: each rule parses sample correctly
- [ ] **4.2.6** Integration: SMS received → `CaptureEvent` inserted → appears in review queue

### 4.3 Bank Notification Listener (`NotificationListenerService`)

- **Permission**: `BIND_NOTIFICATION_LISTENER_SERVICE`. User enables in Settings → Notification access.
- **Service**: Extend `NotificationListenerService`, filter by bank/UPI package names
- **Parser**: Extract text from `Notification.extras`, same rule engine as SMS
- **REA usage**: `rea analyze-android-apk axio.apk --target notification-listener` for reference

**Checklist:**
- [ ] **4.3.1** `NotificationCaptureSource` + service declaration
- [ ] **4.3.2** Settings screen to launch notification access intent
- [ ] **4.3.3** Package allowlist (configurable JSON asset)
- [ ] **4.3.4** Test: trigger test notification → appears in review queue

### 4.4 Share Sheet (`ACTION_SEND`)

- **Intent filter**: `text/plain` on `MainActivity` or dedicated `CaptureActivity`
- **Parser**: Heuristic parse of shared text (amount patterns, merchant hints)

**Checklist:**
- [ ] **4.4.1** Intent filter in manifest
- [ ] **4.4.2** `ShareCaptureSource` (one-shot, not listening)
- [ ] **4.4.3** Test: share text from Chrome/bank app → appears in review queue

### 4.5 Receipt OCR (ML Kit Text Recognition v2)

- **Dependency**: `com.google.mlkit:text-recognition` (bundled, ~4MB, free, on-device)
- **Camera**: `CameraX` + `ImageAnalysis` → ML Kit → text blocks
- **Parser**: Heuristic: find lines with currency symbols, dates, merchant-like text
- **REA usage**: `rea analyze-android-apk axio.apk --target ocr` for pipeline reference

**Checklist:**
- [ ] **4.5.1** Add ML Kit dependency
- [ ] **4.5.2** `OcrCaptureSource`: camera screen → capture → process → `CaptureEvent`
- [ ] **4.5.3** Gallery picker alternative (for existing photos)
- [ ] **4.5.4** Test: photo of receipt → parsed fields → review queue

### 4.6 Review Queue UI

- **Screen**: `CaptureReviewScreen` list of pending `CaptureEvent`s
- **Item**: shows raw text, parsed fields (editable), confidence badge, source icon
- **Actions**: Confirm (creates Expense/Income), Edit then Confirm, Reject, Mark Duplicate
- **Auto-confirm threshold**: Configurable (e.g., confidence > 0.95 and user enabled)

**Checklist:**
- [ ] **4.6.1** Review queue screen with list
- [ ] **4.6.2** Confirm → inserts Expense + marks capture_event confirmed
- [ ] **4.6.3** Edit parsed fields before confirm
- [ ] **4.6.4** Duplicate detection: same dedup_hash → mark duplicate
- [ ] **4.6.5** Settings: auto-confirm threshold, enabled sources

### Tests

- [ ] SMS parser unit tests with your samples (5-10 per bank)
- [ ] Notification parser unit tests
- [ ] OCR integration test with sample receipt images
- [ ] Review queue UI tests
- [ ] End-to-end: SMS → capture_event → confirm → expense in Room → sync

---

# PHASE 5: BUDGETS, ANALYTICS, ADVANCED FEATURES

**Outcome:** All Axio budgeting/planning features + RupiBook unique visualizations.

### Checklist

- [ ] **5.1** Budgets: category + overall, custom periods (weekly, monthly, custom), alerts
- [ ] **5.2** Financial Runway Calculator:
  - Usable reserves = sum(account balances) - credit card debt
  - Monthly burn = average last 3 months expenses
  - Runway = reserves / burn → years/months
  - Projection chart with planned expenses (autopay)
- [ ] **5.3** Scenario Modeling (What-If):
  - Reference plan (current trajectory)
  - Scenarios: reduce spending %, remove payment, add income, model income loss, test purchase, inflation/return assumptions
  - Compare side-by-side charts
- [ ] **5.4** Planned Expenses That Change Over Time:
  - Installments, temporary expenses with start/end dates
  - Projection updates when payments end
- [ ] **5.5** Asset Tracking (Pots):
  - Savings, investments, property, debts as separate pots
  - Dated updates, notes, charts, multi-currency per pot
- [ ] **5.6** Analytics Charts (Vico or Compose Chart):
  - Sankey flow chart (income → categories)
  - Period comparison (vs last month, vs last year)
  - Year-in-review "Money Wrapped"
  - Merchant breakdown, payment mode split
- [ ] **5.7** Subscription tracking + cancellation reminders
- [ ] **5.8** Multi-currency: exchange rate API (Frankfurter.app free, no key), per-account + per-expense currency, historical rates
- [ ] **5.9** Custom month start day (e.g., salary on 25th → month starts 25th)

### Tests

- [ ] Calculation engine unit tests (runway, scenarios, projections)
- [ ] Chart data transformation tests
- [ ] Multi-currency conversion tests

---

# PHASE 6: PLATFORM FEATURES & POLISH

**Outcome:** Widgets, biometric, backup/export, notifications, tablet UI, accessibility.

### Checklist

- [ ] **6.1** Home screen widgets (Glance):
  - Runway widget (days remaining)
  - Quick add expense
  - Budget progress
- [ ] **6.2** Quick Settings tile: quick add expense
- [ ] **6.3** Tablet optimized UI: two-pane (sidebar + detail) using `WindowSizeClass`
- [ ] **6.4** CSV/JSON export/import (Supabase + local)
- [ ] **6.5** Google Drive backup (optional, user choice)
- [ ] **6.6** Push notifications: budget alerts, autopay logged, daily digest
  - FCM via Supabase Edge Function or local WorkManager
- [ ] **6.7** Biometric lock polish: timeout settings, quick unlock
- [ ] **6.8** Accessibility: content descriptions, TalkBack, large fonts, high contrast
- [ ] **6.9** Dark/Light/System theme (Material 3 dynamic colors)
- [ ] **6.10** Onboarding flow for new users

### Tests

- [ ] Widget tests (Glance)
- [ ] Tablet layout tests (resize emulator)
- [ ] Export/import round-trip test
- [ ] Accessibility scanner test

---

# PHASE 7: RELEASE & PWA PARITY

**Outcome:** Signed release APK, GitHub Releases, Obtainium, PWA updated to new schema.

### Checklist

- [ ] **7.1** Generate release keystore:
  - `keytool -genkeypair -alias rupibook -keyalg RSA -keysize 2048 -validity 10000 -keystore rupibook-release.keystore`
  - Store in `~/.android/` (gitignored), document alias/passwords in password manager
- [ ] **7.2** `signingConfigs` in `app/build.gradle.kts` for release
- [ ] **7.3** GitHub Actions: on tag `v*`, build `assembleRelease`, sign, create Release with APK + checksums
- [ ] **7.4** Obtainium: test installing from GitHub Releases
- [ ] **7.5** Update PWA (`app/`) to new schema:
  - Add `accounts`, `type` (expense/income), `capture_events` (read-only for review)
  - Update Supabase types (`supabase gen types typescript`)
  - Update UI for income, accounts, review queue (web version of capture review)
- [ ] **7.6** Test PWA on desktop, iOS Safari, Android Chrome
- [ ] **7.7** Documentation: README, CHANGELOG, setup guide

---

# RISKS SECTION (Living — Update As We Go)

| Risk | Severity | Mitigation | Status |
|------|----------|------------|--------|
| SMS permission blocks Play Store | High | We use GitHub Releases. If Play needed later, apply for exception or drop SMS. | Documented |
| ML Kit closed source blocks F-Droid | Medium | GitHub Releases primary. Swap to Tesseract behind interface if F-Droid needed. | Interface ready |
| Supabase free tier pauses | Medium | SyncWorker retries with exponential backoff. Existing RPC workaround. | Implement retry |
| Release keystore lost | Critical | Generate once, back up to 2 encrypted locations. Document in `docs/RELEASE_KEYSTORE.md` (gitignored). | Pending |
| Schema migration breaks live data | Critical | **pg_dump before apply**. Test on second free Supabase project first. | Phase 0.6 |
| REA legal: analyzing Axio APK | Low | Only if you own the APK (installed on your device). Use for reference only. Write our own code. | Caution noted |
| Single user = no multi-user test | Low | You are the only user. Design for multi-user anyway (RLS). | Accepted |
| Google OAuth consent screen limits | Low | Testing mode: 100 users. Email/profile scopes don't need verification. | Verified |
| supabase-kt namespace change (late 2026) | Medium | Pin version in catalog. Update when stable. | Pin version |
| No automated DB backups on free tier | High | Manual `pg_dump` before each migration. CSV exports after each major change. | Phase 0.6 |
| OCR accuracy on Indian receipts | Medium | ML Kit is good. Add manual edit in review queue. Collect sample receipts. | Review queue |
| Bank SMS formats change | Medium | Rules in JSON asset, updatable without app update (remote config later). | JSON asset |

**Future risks (add as discovered):** _[Append here]_

---

# DATA BACKUP STRATEGY

**Single user (you). Your data is precious.**

1. **Before any migration**: `pg_dump` to `backups/rupibook_backup_$(date +%F).sql`
2. **After each major change**: Export all tables to CSV in `backups/csv/`
   ```bash
   # Example script (add to repo)
   pg_dump -h db.xxx.supabase.co -U postgres -d postgres \
     --data-only --inserts > backups/backup_$(date +%F).sql
   ```
3. **Local Room backup**: Export Room DB to encrypted file on demand (Settings → Backup)
4. **Supabase Dashboard**: Manual CSV export from Table Editor (UI)
5. **Restore test**: Quarterly, spin up a second free Supabase project, restore from SQL, verify app works.

**Automation**: Add a `backup.sh` script you can run. Not automated (no server), but one-command.

---

# HOW AXIO DOES SMS PARSING ON PLAY STORE (Answer to Your Question)

**Short answer:** Axio went through Google's **SMS/Call Log Permissions Declaration** process and got an exception.

**Details:**
- Google Play policy: Apps requesting `READ_SMS` / `RECEIVE_SMS` must be the **default SMS app** OR have a **core user-facing feature** that requires SMS access AND pass Google's review.
- Financial apps (expense trackers, banking) can qualify under "Financial management" use case.
- Axio (Bytes Cove) submitted a declaration explaining: "Auto-logging expenses from bank SMS is a core feature. Users explicitly enable it. We only read transactional SMS from known bank senders."
- Google approved. Axio's Play Store listing shows "Read your text messages (SMS or MMS)" in permissions.

**Why we can't do the same (yet):**
1. We distribute via **GitHub Releases**, not Play Store. No declaration needed.
2. If we **ever want Play Store**, we must:
   - Submit the same declaration (Google reviews case by case)
   - Prove the feature is core, not incidental
   - Limit SMS reading to transactional messages only (we do this via sender allowlist)
   - Provide privacy policy explaining SMS usage
3. **Alternative for Play Store**: Use `NotificationListenerService` instead. It doesn't need special permission, works on Play Store, but misses SMS that don't generate notifications.

**Our approach:** Build SMS parsing for GitHub Releases (your primary distribution). If Play Store becomes a goal, we either apply for exception or make SMS parsing a "sideload-only" module.

---

# REPLACEABLE ARCHITECTURE (Every Service Swappable)

Each major capability is an interface. Default implementation uses Supabase/Room/ML Kit. You can swap any without touching UI.

| Capability | Interface | Default Impl | Swap Candidates |
|------------|-----------|--------------|-----------------|
| **Database (local)** | `LocalDatabase` (Room DAOs) | `RoomLocalDatabase` | `SqlDelightLocalDatabase`, `ObjectBoxLocalDatabase` |
| **Database (remote)** | `RemoteDatabase` | `SupabaseRemoteDatabase` | `FirebaseRemoteDatabase`, `CustomRestRemoteDatabase` |
| **Sync Engine** | `SyncEngine` | `SupabaseSyncEngine` | `FirebaseSyncEngine`, `CustomSyncEngine` |
| **Auth** | `AuthProvider` | `SupabaseAuthProvider` | `FirebaseAuthProvider`, `LocalOnlyAuthProvider` |
| **OCR** | `OcrEngine` | `MlKitOcrEngine` | `TesseractOcrEngine`, `CloudOcrEngine` |
| **SMS Parser** | `SmsParser` | `RegexSmsParser` | `MlSmsParser`, `RemoteSmsParser` |
| **Notifications** | `NotificationProvider` | `FcmNotificationProvider` | `LocalNotificationProvider`, `UnifiedPushProvider` |
| **Backup/Export** | `BackupService` | `SupabaseBackupService` | `GoogleDriveBackupService`, `LocalFileBackupService` |
| **Exchange Rates** | `ExchangeRateProvider` | `FrankfurterRateProvider` | `EcbRateProvider`, `CustomRateProvider` |

**Implementation pattern:**
```kotlin
// AppContainer (manual DI, replaceable with Hilt later)
class AppContainer @Inject constructor(
  private val context: Context
) {
  val localDatabase: LocalDatabase = RoomLocalDatabase.getInstance(context)
  val remoteDatabase: RemoteDatabase = SupabaseRemoteDatabase(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY)
  val syncEngine: SyncEngine = SupabaseSyncEngine(remoteDatabase, localDatabase, ...)
  val authProvider: AuthProvider = SupabaseAuthProvider(remoteDatabase.auth)
  val ocrEngine: OcrEngine = MlKitOcrEngine(context)
  // ...
}
```

**UI never uses concrete classes.** Only interfaces. ViewModels get interfaces via constructor.

---

# PHASE SUMMARY WITH TIME ESTIMATES

| Phase | Focus | Agent Weeks | Depends On |
|-------|-------|-------------|------------|
| 0 | Foundation, backup, CI, REA | 0.5 | — |
| 1 | Data layer, sync, schema | 1.5 | 0 |
| 2 | Auth (replaceable) | 0.5 | 1 |
| 3 | Expense/Income/Accounts UI | 1.5 | 1, 2 |
| 4 | Automation (SMS, Notif, Share, OCR) | 2.0 | 1, 3 |
| 5 | Budgets, Analytics, Advanced | 2.0 | 3 |
| 6 | Platform (Widgets, Tablet, Export) | 1.5 | 3, 5 |
| 7 | Release, PWA Parity | 1.0 | 6 |

**Total: ~10.5 agent weeks** for full parity + automation. Parallelizable: Phase 2 & 3 can overlap after Phase 1. Phase 4 can start after Phase 1 (capture sources don't need full UI).

---

# DEFINITION OF DONE PER PHASE

A phase is done when:
- All checklist items have passing tests (unit + integration)
- Feature works offline → online sync verified
- No critical lint/type errors
- You have tested on your device (d79271a)
- Plan file updated with actual vs estimated

---

# NOTES FOR FUTURE SESSIONS

- This plan file is **living**. Update it as we go.
- New risks → add to Risks table.
- New decisions → add to Global Constraints or Assumptions.
- If a phase slips, note why and adjust estimates.
- REA findings → document in `docs/rea-findings/` if useful.
- When you say "hard-refresh", I reload config from your dotfiles.

---

*Generated from axio-rupi.md + your requirements. This file supersedes previous plans.*