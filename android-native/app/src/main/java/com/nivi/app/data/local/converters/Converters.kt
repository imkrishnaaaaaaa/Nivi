package com.nivi.app.data.local.converters

import androidx.room.TypeConverter
import com.nivi.app.domain.model.AccountType
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import kotlinx.datetime.Instant
import java.util.*
import java.util.UUID

class Converters {

  @TypeConverter
  fun fromInstant(value: Instant?): Long? = value?.toEpochMilliseconds()

  @TypeConverter
  fun toInstant(value: Long?): Instant? = value?.let { Instant.fromEpochMilliseconds(it) }

  @TypeConverter
  fun fromAccountType(value: AccountType?): String? = value?.name

  @TypeConverter
  fun toAccountType(value: String?): AccountType? = value?.let { AccountType.valueOf(it) }

  @TypeConverter
  fun fromTransactionType(value: TransactionType?): String? = value?.name

  @TypeConverter
  fun toTransactionType(value: String?): TransactionType? = value?.let { TransactionType.valueOf(it) }

  @TypeConverter
  fun fromSyncStatus(value: SyncStatus?): String? = value?.name

  @TypeConverter
  fun toSyncStatus(value: String?): SyncStatus? = value?.let { SyncStatus.valueOf(it) }

  @TypeConverter
  fun fromListString(value: List<String>?): String? = value?.joinToString(",")

  @TypeConverter
  fun toListString(value: String?): List<String>? = value?.split(",")?.filter { it.isNotBlank() }

  @TypeConverter
  fun fromMapStringAny(value: Map<String, Any>?): String? = value?.entries?.joinToString(";") { "${it.key}=${it.value}" }

  @TypeConverter
  fun toMapStringAny(value: String?): Map<String, Any>? = value?.split(";")
    ?.map { it.split("=", limit = 2) }
    ?.filter { it.size == 2 }
    ?.associate { it[0] to it[1] }
    ?.filterValues { it.isNotBlank() }

  @TypeConverter
  fun fromUUID(value: UUID?): String? = value?.toString()

  @TypeConverter
  fun toUUID(value: String?): UUID? = value?.let { UUID.fromString(it) }
}