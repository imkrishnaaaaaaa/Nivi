package com.nivi.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.nivi.app.data.local.converters.Converters
import com.nivi.app.domain.model.AccountType
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.util.*

@Entity(
  tableName = "books",
  indices = [Index("user_id"), Index("name")],
  foreignKeys = []
)
@TypeConverters(Converters::class)
data class BookEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "user_id") val userId: UUID,
  val name: String,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "accounts",
  indices = [
    Index("book_id"),
    Index("book_id", "archived"),
    Index("book_id", "updated_at")
  ],
  foreignKeys = [
    ForeignKey(
      entity = BookEntity::class,
      parentColumns = ["id"],
      childColumns = ["book_id"],
      onDelete = ForeignKey.CASCADE
    )
  ]
)
@TypeConverters(Converters::class)
data class AccountEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val name: String,
  val type: AccountType,
  val currency: String,
  @ColumnInfo(name = "opening_balance") val openingBalance: Long,
  val archived: Boolean,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL,
  // Typed by the user. Screens show the number masked to its last 4 digits.
  @ColumnInfo(name = "bank_name") val bankName: String? = null,
  @ColumnInfo(name = "account_number") val number: String? = null,
  val ifsc: String? = null,
  @ColumnInfo(name = "customer_id") val customerId: String? = null,
  @ColumnInfo(name = "credit_limit") val creditLimit: Long? = null,
  @ColumnInfo(name = "bill_day") val billDay: Int? = null,
  @ColumnInfo(name = "due_day") val dueDay: Int? = null,
  // When openingBalance was true. Rows before it never change the balance. Null means createdAt.
  @ColumnInfo(name = "balance_at") val balanceAt: Instant? = null,
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", AccountType.CASH, "INR", 0L, false, Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "categories",
  indices = [
    Index("book_id"),
    Index("book_id", "updated_at")
  ],
  foreignKeys = [
    ForeignKey(
      entity = BookEntity::class,
      parentColumns = ["id"],
      childColumns = ["book_id"],
      onDelete = ForeignKey.CASCADE
    )
  ]
)
@TypeConverters(Converters::class)
data class CategoryEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val name: String,
  val icon: String?,
  val sort: Int,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL,
  // "expense" or "income", same as categories.kind on the server.
  @ColumnInfo(defaultValue = "expense") val kind: String = "expense",
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", null, 0, Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "sources",
  indices = [
    Index("book_id"),
    Index("book_id", "updated_at"),
    Index("category_id")
  ],
  foreignKeys = [
    ForeignKey(
      entity = BookEntity::class,
      parentColumns = ["id"],
      childColumns = ["book_id"],
      onDelete = ForeignKey.CASCADE
    ),
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["category_id"],
      onDelete = ForeignKey.SET_NULL
    )
  ]
)
@TypeConverters(Converters::class)
data class SourceEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  @ColumnInfo(name = "category_id") val categoryId: UUID?,
  val name: String,
  val sort: Int,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), null, "", 0, Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "payment_modes",
  indices = [
    Index("book_id"),
    Index("book_id", "updated_at")
  ],
  foreignKeys = [
    ForeignKey(
      entity = BookEntity::class,
      parentColumns = ["id"],
      childColumns = ["book_id"],
      onDelete = ForeignKey.CASCADE
    )
  ]
)
@TypeConverters(Converters::class)
data class PaymentModeEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val name: String,
  val sort: Int,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", 0, Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "expenses",
  indices = [
    Index("book_id"),
    Index("book_id", "spent_at"),
    Index("book_id", "updated_at"),
    Index("account_id"),
    Index("category_id"),
    Index("source_id"),
    Index("payment_mode_id")
  ],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["account_id"], onDelete = ForeignKey.SET_NULL),
    ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = SourceEntity::class, parentColumns = ["id"], childColumns = ["source_id"], onDelete = ForeignKey.SET_NULL),
    ForeignKey(entity = PaymentModeEntity::class, parentColumns = ["id"], childColumns = ["payment_mode_id"], onDelete = ForeignKey.SET_NULL)
  ]
)
@TypeConverters(Converters::class)
data class ExpenseEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val amount: Long,
  val type: TransactionType,
  @ColumnInfo(name = "category_id") val categoryId: UUID,
  @ColumnInfo(name = "source_id") val sourceId: UUID?,
  @ColumnInfo(name = "payment_mode_id") val paymentModeId: UUID?,
  @ColumnInfo(name = "account_id") val accountId: UUID?,
  val notes: String,
  val tags: List<String>,
  @ColumnInfo(name = "spent_at") val spentAt: Instant,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL,
  // A move (type TRANSFER) goes from accountId to this account.
  @ColumnInfo(name = "to_account_id") val toAccountId: UUID? = null,
  // Set when the row was confirmed from a captured SMS or app alert.
  @ColumnInfo(name = "capture_event_id") val captureEventId: UUID? = null,
  @ColumnInfo(name = "needs_review", defaultValue = "0") val needsReview: Boolean = false,
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), 0L, TransactionType.EXPENSE, UUID.randomUUID(), null, null, null, "", emptyList(), Clock.System.now(), Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "budgets",
  indices = [
    Index("book_id"),
    Index("book_id", "category_id", unique = true),
    Index("book_id", "updated_at"),
    Index("category_id")
  ],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.CASCADE)
  ]
)
@TypeConverters(Converters::class)
data class BudgetEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  @ColumnInfo(name = "category_id") val categoryId: UUID?,
  @ColumnInfo(name = "monthly_limit") val monthlyLimit: Long,
  @ColumnInfo(name = "alert_threshold_pct") val alertThresholdPct: Int,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), null, 0L, 80, Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "autopay",
  indices = [
    Index("book_id"),
    Index("book_id", "active"),
    Index("book_id", "updated_at"),
    Index("category_id")
  ],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.RESTRICT)
  ]
)
@TypeConverters(Converters::class)
data class AutopayEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val name: String,
  val amount: Long,
  @ColumnInfo(name = "category_id") val categoryId: UUID,
  @ColumnInfo(name = "day_of_month") val dayOfMonth: Int,
  val active: Boolean,
  @ColumnInfo(name = "last_logged_ym") val lastLoggedYm: String?,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", 0L, UUID.randomUUID(), 1, true, null, Clock.System.now(), Clock.System.now(), null)
}

@Entity(
  tableName = "ingest_keys",
  indices = [Index("book_id")],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE)
  ]
)
@TypeConverters(Converters::class)
data class IngestKeyEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  @ColumnInfo(name = "key_hash") val keyHash: String,
  val label: String,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "last_used_at") val lastUsedAt: Instant?
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", "", Clock.System.now(), null)
}

@Entity(
  tableName = "notifications",
  indices = [
    Index("book_id"),
    Index("book_id", "created_at")
  ],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE)
  ]
)
@TypeConverters(Converters::class)
data class NotificationEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val type: String,
  val payload: String,
  @ColumnInfo(name = "read_at") val readAt: Instant?,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  val title: String = "",
  val body: String = "",
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant? = null,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", "{}", null, Clock.System.now())
}

@Entity(
  tableName = "capture_events",
  indices = [
    Index("book_id"),
    Index("book_id", "status", "created_at"),
    Index(value = ["dedup_hash"], unique = true)
  ],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE)
  ]
)
@TypeConverters(Converters::class)
data class CaptureEventEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  // Stays on the phone. Sync and the backup file both leave it out.
  @ColumnInfo(name = "raw_text") val rawText: String,
  val channel: String,
  val sender: String?,
  val parsed: String,
  val confidence: Float,
  val status: String,
  @ColumnInfo(name = "dedup_hash") val dedupHash: String,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "reviewed_at") val reviewedAt: Instant?,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL,
  // The answer when a draft asked, like "Paid back".
  @ColumnInfo(defaultValue = "") val note: String = "",
) {
  constructor() : this(UUID.randomUUID(), UUID.randomUUID(), "", "manual", null, "{}", 0f, "pending", "", Clock.System.now(), null)
}

@Entity(tableName = "outbox", indices = [Index("created_at")])
@TypeConverters(Converters::class)
data class OutboxEntry(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "entity_type") val entityType: String,
  @ColumnInfo(name = "entity_id") val entityId: UUID,
  val operation: String,
  val payload: String,
  @ColumnInfo(name = "base_remote_version") val baseRemoteVersion: Long?,
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "retry_count") val retryCount: Int
) {
  constructor() : this(UUID.randomUUID(), "", UUID.randomUUID(), "INSERT", "{}", null, Clock.System.now(), 0)
}
/** One credit score reading typed in by the user. Bureaus have no free API for individuals. */
@Entity(
  tableName = "credit_scores",
  indices = [Index("book_id")],
  foreignKeys = [ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE)]
)
data class CreditScoreEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val score: Int,
  val bureau: String,
  @ColumnInfo(name = "checked_at") val checkedAt: Instant,
  val note: String = "",
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant? = null,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
)

/** Small per-book preferences, such as the credit score reminder day. Synced like any other row. */
@Entity(tableName = "book_settings", primaryKeys = ["book_id", "key"])
data class SettingEntity(
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val key: String,
  val value: String,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
)

/** An FD, RD, bond or fund, same as holdings in migration 003. terms is JSON text, read by finance/Holdings.kt. */
@Entity(
  tableName = "holdings",
  indices = [Index("book_id")],
  foreignKeys = [ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE)],
)
data class HoldingEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  val type: String,
  val name: String,
  val institution: String? = null,
  val reference: String? = null,
  val status: String = "active",
  val terms: String = "{}",
  val notes: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant? = null,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
)

/**
 * A payout that really arrived, same as holding_transactions in migration 003.
 * occurred_on is a plain yyyy-MM-dd date, like the server's DATE column. amount is in paise.
 */
@Entity(
  tableName = "holding_transactions",
  indices = [Index("book_id"), Index("holding_id")],
  foreignKeys = [
    ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["book_id"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = HoldingEntity::class, parentColumns = ["id"], childColumns = ["holding_id"], onDelete = ForeignKey.CASCADE),
  ],
)
data class HoldingTxnEntity(
  @PrimaryKey val id: UUID,
  @ColumnInfo(name = "book_id") val bookId: UUID,
  @ColumnInfo(name = "holding_id") val holdingId: UUID,
  val type: String,
  @ColumnInfo(name = "occurred_on") val occurredOn: String,
  val amount: Long,
  val note: String = "",
  @ColumnInfo(name = "created_at") val createdAt: Instant,
  @ColumnInfo(name = "updated_at") val updatedAt: Instant,
  @ColumnInfo(name = "deleted_at") val deletedAt: Instant? = null,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.PENDING,
)
