package com.nivi.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.CreditScoreEntity
import com.nivi.app.data.local.entity.NotificationEntity
import com.nivi.app.data.local.entity.SettingEntity
import com.nivi.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

// Rows the phone creates first and uploads when the server table exists.
@Dao
interface LocalDao {
  @Upsert suspend fun upsertAccounts(rows: List<AccountEntity>)
  @Upsert suspend fun upsertScores(rows: List<CreditScoreEntity>)
  @Upsert suspend fun upsertNotes(rows: List<NotificationEntity>)
  @Upsert suspend fun upsertSettings(rows: List<SettingEntity>)
  @Upsert suspend fun upsertHoldings(rows: List<com.nivi.app.data.local.entity.HoldingEntity>)
  @Query("SELECT * FROM holdings WHERE book_id = :b AND deleted_at IS NULL ORDER BY created_at")
  fun holdings(b: UUID): Flow<List<com.nivi.app.data.local.entity.HoldingEntity>>
  @Query("SELECT * FROM holdings WHERE book_id = :b AND sync_status = :s") suspend fun holdingsWith(b: UUID, s: SyncStatus): List<com.nivi.app.data.local.entity.HoldingEntity>
  @Query("SELECT * FROM holdings WHERE id = :id") suspend fun holding(id: UUID): com.nivi.app.data.local.entity.HoldingEntity?
  @Query("DELETE FROM holdings WHERE id IN (:ids)") suspend fun deleteHoldings(ids: List<UUID>)

  @Upsert suspend fun upsertTxns(rows: List<com.nivi.app.data.local.entity.HoldingTxnEntity>)
  @Query("SELECT * FROM holding_transactions WHERE book_id = :b AND deleted_at IS NULL ORDER BY occurred_on")
  fun txns(b: UUID): Flow<List<com.nivi.app.data.local.entity.HoldingTxnEntity>>
  @Query("SELECT * FROM holding_transactions WHERE book_id = :b AND sync_status = :s") suspend fun txnsWith(b: UUID, s: SyncStatus): List<com.nivi.app.data.local.entity.HoldingTxnEntity>
  @Query("SELECT * FROM holding_transactions WHERE id = :id") suspend fun txn(id: UUID): com.nivi.app.data.local.entity.HoldingTxnEntity?
  @Query("DELETE FROM holding_transactions WHERE id IN (:ids)") suspend fun deleteTxns(ids: List<UUID>)
  @Query("SELECT * FROM holding_transactions WHERE holding_id = :h AND deleted_at IS NULL") suspend fun txnsOf(h: UUID): List<com.nivi.app.data.local.entity.HoldingTxnEntity>
  @Query("SELECT COUNT(*) FROM holding_transactions WHERE holding_id = :h AND occurred_on = :day AND deleted_at IS NULL AND id != :id")
  suspend fun othersOn(h: UUID, day: String, id: UUID): Int

  @Query("SELECT * FROM accounts WHERE book_id = :b AND deleted_at IS NULL AND archived = 0 ORDER BY type, name")
  fun accounts(b: UUID): Flow<List<AccountEntity>>
  @Query("SELECT * FROM credit_scores WHERE book_id = :b AND deleted_at IS NULL ORDER BY checked_at DESC")
  fun scores(b: UUID): Flow<List<CreditScoreEntity>>
  @Query("SELECT * FROM notifications WHERE book_id = :b AND deleted_at IS NULL ORDER BY created_at DESC")
  fun notes(b: UUID): Flow<List<NotificationEntity>>
  @Query("SELECT * FROM book_settings WHERE book_id = :b")
  fun settings(b: UUID): Flow<List<SettingEntity>>

  @Query("SELECT * FROM accounts WHERE id = :id") suspend fun account(id: UUID): AccountEntity?
  @Query("SELECT * FROM credit_scores WHERE id = :id") suspend fun score(id: UUID): CreditScoreEntity?
  @Query("SELECT * FROM notifications WHERE id = :id") suspend fun note(id: UUID): NotificationEntity?
  @Query("SELECT * FROM book_settings WHERE book_id = :b AND `key` = :k") suspend fun setting(b: UUID, k: String): SettingEntity?

  @Query("SELECT (SELECT COUNT(*) FROM accounts WHERE sync_status = 'PENDING') + (SELECT COUNT(*) FROM credit_scores WHERE sync_status = 'PENDING') + (SELECT COUNT(*) FROM book_settings WHERE sync_status = 'PENDING') + (SELECT COUNT(*) FROM holdings WHERE sync_status = 'PENDING') + (SELECT COUNT(*) FROM holding_transactions WHERE sync_status = 'PENDING')")
  suspend fun unsentAll(): Int
  @Query("SELECT * FROM accounts WHERE book_id = :b AND sync_status = :s") suspend fun accountsWith(b: UUID, s: SyncStatus): List<AccountEntity>
  @Query("SELECT * FROM credit_scores WHERE book_id = :b AND sync_status = :s") suspend fun scoresWith(b: UUID, s: SyncStatus): List<CreditScoreEntity>
  @Query("SELECT * FROM notifications WHERE book_id = :b AND sync_status = :s") suspend fun notesWith(b: UUID, s: SyncStatus): List<NotificationEntity>
  @Query("SELECT * FROM book_settings WHERE book_id = :b AND sync_status = :s") suspend fun settingsWith(b: UUID, s: SyncStatus): List<SettingEntity>

  @Query("DELETE FROM accounts WHERE id IN (:ids)") suspend fun deleteAccounts(ids: List<UUID>)
  @Query("DELETE FROM credit_scores WHERE id IN (:ids)") suspend fun deleteScores(ids: List<UUID>)
  @Query("DELETE FROM notifications WHERE id IN (:ids)") suspend fun deleteNotes(ids: List<UUID>)

  @Query("UPDATE notifications SET read_at = :at, sync_status = 'PENDING' WHERE book_id = :b AND read_at IS NULL")
  suspend fun readAll(b: UUID, at: Long)
}
