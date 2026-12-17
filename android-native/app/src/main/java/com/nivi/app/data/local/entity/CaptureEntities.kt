package com.nivi.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.nivi.app.data.local.converters.Converters
import com.nivi.app.domain.model.SyncStatus
import kotlinx.datetime.Instant
import java.util.UUID

/** The category a merchant got last time, so the next draft from the same merchant is filled in. */
@Entity(tableName = "merchant_rules", indices = [Index("book_id", "merchant_pattern", unique = true)])
@TypeConverters(Converters::class)
data class MerchantRuleEntity(
  // Made from the book and the merchant, so two phones learning the same merchant write the same server row.
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  @ColumnInfo(name = "merchant_pattern") val merchantPattern: String,
  val type: String?,
  @ColumnInfo(name = "category_id") val categoryId: UUID?,
  @ColumnInfo(name = "source_id") val sourceId: UUID?,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
)

/** One app or SMS sender the capture helper watches, switched on or off, with the account it pays from. */
@Entity(tableName = "capture_sources", indices = [Index("book_id", "channel", "pattern", unique = true)])
@TypeConverters(Converters::class)
data class CaptureSourceEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val channel: String,
  val pattern: String,
  val enabled: Boolean,
  @ColumnInfo(name = "account_id") val accountId: UUID?,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
) {
  companion object {
    fun idFor(book: UUID, channel: String, pattern: String): UUID = UUID.nameUUIDFromBytes("$book|$channel|$pattern".toByteArray())
  }
}
