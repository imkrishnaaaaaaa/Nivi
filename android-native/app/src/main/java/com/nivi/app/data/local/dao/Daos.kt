package com.nivi.app.data.local.dao

import androidx.room.*
import com.nivi.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Instant
import java.util.*

@Dao
interface BookDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(book: BookEntity)

  @Query("SELECT * FROM books WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): BookEntity?

  @Query("SELECT * FROM books WHERE user_id = :userId AND deleted_at IS NULL ORDER BY created_at DESC")
  fun getByUserId(userId: UUID): Flow<List<BookEntity>>

  @Query("SELECT * FROM books WHERE user_id = :userId AND deleted_at IS NULL ORDER BY created_at DESC LIMIT 1")
  suspend fun getLatestByUserId(userId: UUID): BookEntity?

  @Update
  suspend fun update(book: BookEntity)

  @Query("UPDATE books SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM books WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<BookEntity>>

  @Query("SELECT * FROM books WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<BookEntity>>
}

@Dao
interface AccountDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(account: AccountEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(accounts: List<AccountEntity>)

  @Query("SELECT * FROM accounts WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): AccountEntity?

  @Query("SELECT * FROM accounts WHERE book_id = :bookId AND archived = 0 AND deleted_at IS NULL ORDER BY name ASC")
  fun getByBookId(bookId: UUID): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY archived ASC, name ASC")
  fun getAllByBookId(bookId: UUID): Flow<List<AccountEntity>>

  @Update
  suspend fun update(account: AccountEntity)

  @Query("UPDATE accounts SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM accounts WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<AccountEntity>>
}

@Dao
interface CategoryDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(category: CategoryEntity)

  @Query("SELECT * FROM categories WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): CategoryEntity?

  @Query("SELECT * FROM categories WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY sort ASC, name ASC")
  fun getByBookId(bookId: UUID): Flow<List<CategoryEntity>>

  @Update
  suspend fun update(category: CategoryEntity)

  @Query("UPDATE categories SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM categories WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<CategoryEntity>>
}

@Dao
interface SourceDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(source: SourceEntity)

  @Query("SELECT * FROM sources WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): SourceEntity?

  @Query("SELECT * FROM sources WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY sort ASC, name ASC")
  fun getByBookId(bookId: UUID): Flow<List<SourceEntity>>

  @Query("SELECT * FROM sources WHERE book_id = :bookId AND category_id = :categoryId AND deleted_at IS NULL ORDER BY sort ASC, name ASC")
  fun getByBookIdAndCategory(bookId: UUID, categoryId: UUID): Flow<List<SourceEntity>>

  @Update
  suspend fun update(source: SourceEntity)

  @Query("UPDATE sources SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM sources WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<SourceEntity>>

  @Query("SELECT * FROM sources WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<SourceEntity>>
}

@Dao
interface PaymentModeDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(mode: PaymentModeEntity)

  @Query("SELECT * FROM payment_modes WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): PaymentModeEntity?

  @Query("SELECT * FROM payment_modes WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY sort ASC, name ASC")
  fun getByBookId(bookId: UUID): Flow<List<PaymentModeEntity>>

  @Update
  suspend fun update(mode: PaymentModeEntity)

  @Query("UPDATE payment_modes SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM payment_modes WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<PaymentModeEntity>>

  @Query("SELECT * FROM payment_modes WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<PaymentModeEntity>>
}

@Dao
interface ExpenseDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(expense: ExpenseEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(expenses: List<ExpenseEntity>)

  @Query("SELECT * FROM expenses WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): ExpenseEntity?

  @Query("SELECT * FROM expenses WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY spent_at DESC LIMIT :limit OFFSET :offset")
  fun getByBookIdPaged(bookId: UUID, limit: Int, offset: Int): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY spent_at DESC")
  fun getAllByBookId(bookId: UUID): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE book_id = :bookId AND type = :type AND deleted_at IS NULL ORDER BY spent_at DESC")
  fun getByBookIdAndType(bookId: UUID, type: String): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE book_id = :bookId AND account_id = :accountId AND deleted_at IS NULL ORDER BY spent_at DESC")
  fun getByAccountId(bookId: UUID, accountId: UUID): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE book_id = :bookId AND spent_at >= :start AND spent_at <= :end AND deleted_at IS NULL ORDER BY spent_at DESC")
  fun getByDateRange(bookId: UUID, start: Instant, end: Instant): Flow<List<ExpenseEntity>>

  @Update
  suspend fun update(expense: ExpenseEntity)

  @Query("UPDATE expenses SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM expenses WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<ExpenseEntity>>

  @Query("SELECT SUM(amount) FROM expenses WHERE book_id = :bookId AND type = 'EXPENSE' AND deleted_at IS NULL AND spent_at >= :start AND spent_at <= :end")
  suspend fun getTotalExpensesInRange(bookId: UUID, start: Instant, end: Instant): Long?

  @Query("SELECT SUM(amount) FROM expenses WHERE book_id = :bookId AND type = 'INCOME' AND deleted_at IS NULL AND spent_at >= :start AND spent_at <= :end")
  suspend fun getTotalIncomeInRange(bookId: UUID, start: Instant, end: Instant): Long?

  @Query("SELECT SUM(amount) FROM expenses WHERE account_id = :accountId AND deleted_at IS NULL")
  suspend fun getAccountBalance(accountId: UUID): Long?
}

@Dao
interface BudgetDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(budget: BudgetEntity)

  @Query("SELECT * FROM budgets WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): BudgetEntity?

  @Query("SELECT * FROM budgets WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY category_id ASC")
  fun getByBookId(bookId: UUID): Flow<List<BudgetEntity>>

  @Query("SELECT * FROM budgets WHERE book_id = :bookId AND category_id IS NULL AND deleted_at IS NULL")
  suspend fun getOverallBudget(bookId: UUID): BudgetEntity?

  @Update
  suspend fun update(budget: BudgetEntity)

  @Query("UPDATE budgets SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM budgets WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<BudgetEntity>>

  @Query("SELECT * FROM budgets WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<BudgetEntity>>
}

@Dao
interface AutopayDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(autopay: AutopayEntity)

  @Query("SELECT * FROM autopay WHERE id = :id AND deleted_at IS NULL")
  suspend fun getById(id: UUID): AutopayEntity?

  @Query("SELECT * FROM autopay WHERE book_id = :bookId AND active = 1 AND deleted_at IS NULL ORDER BY day_of_month ASC")
  fun getActiveByBookId(bookId: UUID): Flow<List<AutopayEntity>>

  @Query("SELECT * FROM autopay WHERE book_id = :bookId AND deleted_at IS NULL ORDER BY day_of_month ASC")
  fun getAllByBookId(bookId: UUID): Flow<List<AutopayEntity>>

  @Update
  suspend fun update(autopay: AutopayEntity)

  @Query("UPDATE autopay SET deleted_at = :now, updated_at = :now, sync_status = 'LOCAL' WHERE id = :id")
  suspend fun softDelete(id: UUID, now: Instant)

  @Query("SELECT * FROM autopay WHERE updated_at > :since AND deleted_at IS NULL ORDER BY updated_at ASC")
  fun getUpdatedSince(since: Instant): Flow<List<AutopayEntity>>

  @Query("SELECT * FROM autopay WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<AutopayEntity>>
}

@Dao
interface IngestKeyDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(key: IngestKeyEntity)

  @Query("SELECT * FROM ingest_keys WHERE id = :id")
  suspend fun getById(id: UUID): IngestKeyEntity?

  @Query("SELECT * FROM ingest_keys WHERE book_id = :bookId ORDER BY created_at DESC")
  fun getByBookId(bookId: UUID): Flow<List<IngestKeyEntity>>
}

@Dao
interface NotificationDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(notification: NotificationEntity)

  @Query("SELECT * FROM notifications WHERE book_id = :bookId ORDER BY created_at DESC LIMIT :limit")
  suspend fun getRecentByBookId(bookId: UUID, limit: Int): List<NotificationEntity>

  @Query("SELECT * FROM notifications WHERE book_id = :bookId AND read_at IS NULL ORDER BY created_at DESC")
  fun getUnreadByBookId(bookId: UUID): Flow<List<NotificationEntity>>
}

@Dao
interface CaptureEventDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insert(event: CaptureEventEntity): Long

  @Query("SELECT * FROM capture_events WHERE id = :id")
  suspend fun getById(id: UUID): CaptureEventEntity?

  @Query("SELECT * FROM capture_events WHERE book_id = :bookId AND status = :status ORDER BY created_at DESC")
  fun getByBookIdAndStatus(bookId: UUID, status: String): Flow<List<CaptureEventEntity>>

  @Query("SELECT * FROM capture_events WHERE book_id = :bookId ORDER BY created_at DESC LIMIT :limit")
  suspend fun getRecentByBookId(bookId: UUID, limit: Int): List<CaptureEventEntity>

  @Query("SELECT * FROM capture_events WHERE dedup_hash = :hash")
  suspend fun getByDedupHash(hash: String): CaptureEventEntity?

  @Update
  suspend fun update(event: CaptureEventEntity)

  @Query("UPDATE capture_events SET status = :status, reviewed_at = :now WHERE id = :id")
  suspend fun updateStatus(id: UUID, status: String, now: Instant)

  @Query("SELECT * FROM capture_events WHERE sync_status IN ('LOCAL', 'PENDING', 'CONFLICT')")
  fun getUnsynced(): Flow<List<CaptureEventEntity>>

  @Query("SELECT * FROM capture_events WHERE book_id = :bookId AND status = 'pending' ORDER BY created_at DESC")
  fun pending(bookId: UUID): Flow<List<CaptureEventEntity>>

  @Query("SELECT * FROM capture_events WHERE book_id = :bookId AND status = 'pending' AND created_at >= :since")
  suspend fun pendingSince(bookId: UUID, since: Instant): List<CaptureEventEntity>

  @Query("SELECT * FROM capture_events WHERE book_id = :bookId AND sync_status != 'SYNCED'")
  suspend fun unsent(bookId: UUID): List<CaptureEventEntity>

  // Only when nothing changed since the upload started, like expenses.
  @Query("UPDATE capture_events SET sync_status = 'SYNCED' WHERE id = :id AND status = :status AND parsed = :parsed")
  suspend fun markSynced(id: UUID, status: String, parsed: String)

  @Query("SELECT id FROM capture_events WHERE book_id = :bookId AND sync_status != 'SYNCED'")
  suspend fun unsentIds(bookId: UUID): List<UUID>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(events: List<CaptureEventEntity>)

  @Query("SELECT id, raw_text FROM capture_events WHERE id IN (:ids)")
  suspend fun rawTexts(ids: List<UUID>): List<IdRaw>
}

data class IdRaw(val id: UUID, @androidx.room.ColumnInfo(name = "raw_text") val rawText: String)

@Dao
interface CaptureRuleDao {
  @Query("SELECT * FROM merchant_rules WHERE book_id = :bookId")
  suspend fun rules(bookId: UUID): List<MerchantRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRules(rules: List<MerchantRuleEntity>)

  @Query("UPDATE merchant_rules SET sync_status = 'SYNCED' WHERE id = :id AND updated_at = :at")
  suspend fun ruleSynced(id: UUID, at: Instant)

  @Query("SELECT * FROM capture_sources WHERE book_id = :bookId")
  fun sources(bookId: UUID): Flow<List<CaptureSourceEntity>>

  @Query("SELECT * FROM capture_sources WHERE book_id = :bookId")
  suspend fun sourcesNow(bookId: UUID): List<CaptureSourceEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSources(sources: List<CaptureSourceEntity>)

  @Query("UPDATE capture_sources SET sync_status = 'SYNCED' WHERE id = :id AND updated_at = :at")
  suspend fun sourceSynced(id: UUID, at: Instant)
}

@Dao
interface OutboxDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: OutboxEntry)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<OutboxEntry>)

  @Query("SELECT * FROM outbox ORDER BY created_at ASC LIMIT :limit")
  suspend fun getPending(limit: Int): List<OutboxEntry>

  @Query("DELETE FROM outbox WHERE id = :id")
  suspend fun delete(id: UUID)

  @Query("UPDATE outbox SET retry_count = retry_count + 1 WHERE id = :id")
  suspend fun incrementRetry(id: UUID)

  @Query("SELECT COUNT(*) FROM outbox")
  suspend fun countPending(): Int
}