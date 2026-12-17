package com.nivi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nivi.app.data.local.converters.Converters
import com.nivi.app.data.local.dao.*
import com.nivi.app.data.local.entity.*

@Database(
  entities = [
    BookEntity::class,
    AccountEntity::class,
    CategoryEntity::class,
    SourceEntity::class,
    PaymentModeEntity::class,
    ExpenseEntity::class,
    BudgetEntity::class,
    AutopayEntity::class,
    IngestKeyEntity::class,
    NotificationEntity::class,
    CaptureEventEntity::class,
    OutboxEntry::class,
    CreditScoreEntity::class,
    SettingEntity::class,
    com.nivi.app.data.local.entity.HoldingEntity::class,
    com.nivi.app.data.local.entity.HoldingTxnEntity::class,
    MerchantRuleEntity::class,
    CaptureSourceEntity::class,
  ],
  version = 7,
  exportSchema = true,
  autoMigrations = [androidx.room.AutoMigration(from = 2, to = 3), androidx.room.AutoMigration(from = 3, to = 4), androidx.room.AutoMigration(from = 4, to = 5), androidx.room.AutoMigration(from = 5, to = 6), androidx.room.AutoMigration(from = 6, to = 7, spec = AppDatabase.To7::class)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  // The server calls it channel, so the phone does too. Renamed in place, so captured rows are kept.
  @androidx.room.RenameColumn(tableName = "capture_events", fromColumnName = "source", toColumnName = "channel")
  class To7 : androidx.room.migration.AutoMigrationSpec


  abstract fun bookDao(): BookDao
  abstract fun accountDao(): AccountDao
  abstract fun categoryDao(): CategoryDao
  abstract fun sourceDao(): SourceDao
  abstract fun paymentModeDao(): PaymentModeDao
  abstract fun expenseDao(): ExpenseDao
  abstract fun budgetDao(): BudgetDao
  abstract fun autopayDao(): AutopayDao
  abstract fun ingestKeyDao(): IngestKeyDao
  abstract fun notificationDao(): NotificationDao
  abstract fun captureEventDao(): CaptureEventDao
  abstract fun captureRuleDao(): CaptureRuleDao
  abstract fun outboxDao(): OutboxDao
  abstract fun mirrorDao(): com.nivi.app.data.local.dao.MirrorDao
  abstract fun localDao(): com.nivi.app.data.local.dao.LocalDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "nivi.db"
        )
          // Version 1 only ever held demo or server copies, so wiping it is safe.
          // From version 2 the phone holds rows not yet uploaded. Every later version bump needs a
          // Migration or an AutoMigration, or the app stops at start instead of losing data.
          .fallbackToDestructiveMigrationFrom(true, 1)
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}