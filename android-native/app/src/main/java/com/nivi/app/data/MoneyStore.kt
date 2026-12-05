package com.nivi.app.data

import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.CreditScoreEntity
import com.nivi.app.data.local.entity.HoldingEntity
import com.nivi.app.data.local.entity.HoldingTxnEntity
import com.nivi.app.data.local.entity.NotificationEntity
import com.nivi.app.data.local.entity.SettingEntity
import com.nivi.app.data.remote.Supabase
import com.nivi.app.data.remote.str
import com.nivi.app.data.session.SessionStore
import com.nivi.app.domain.model.AccountType
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.work.Notifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.util.UUID

/**
 * Accounts, credit scores, notifications and settings.
 * The phone writes them first, then sync uploads them. Until the server tables exist
 * (migrations 001 and 002), rows wait on the phone as PENDING and nothing is lost.
 */
class MoneyStore(db: AppDatabase, private val api: Supabase, private val store: SessionStore, private val notifier: Notifier) {
  private val dao = db.localDao()
  private fun book(): UUID? = store.session.value?.bookId?.let(UUID::fromString)
  private fun now() = Clock.System.now()

  /** True once the server has the accounts table, so expenses may carry account_id. */
  @Volatile var serverHasAccounts = false; private set

  fun accounts(): Flow<List<AccountEntity>> = book()?.let(dao::accounts) ?: emptyFlow()
  fun scores(): Flow<List<CreditScoreEntity>> = book()?.let(dao::scores) ?: emptyFlow()
  fun notes(): Flow<List<NotificationEntity>> = book()?.let(dao::notes) ?: emptyFlow()
  fun settings(): Flow<List<SettingEntity>> = book()?.let(dao::settings) ?: emptyFlow()
  fun holdings(): Flow<List<HoldingEntity>> = book()?.let(dao::holdings) ?: emptyFlow()

  suspend fun saveHolding(h: HoldingEntity) = dao.upsertHoldings(listOf(h.copy(bookId = book()!!, updatedAt = now(), syncStatus = SyncStatus.PENDING)))
  /** Returns the holding's payouts, because the server and the phone delete them with it. Undo passes them back. */
  suspend fun deleteHolding(h: HoldingEntity): List<HoldingTxnEntity> {
    val payouts = dao.txnsOf(h.id)
    dao.upsertHoldings(listOf(h.copy(deletedAt = now(), updatedAt = now(), syncStatus = SyncStatus.PENDING)))
    return payouts
  }
  suspend fun restoreHolding(h: HoldingEntity, payouts: List<HoldingTxnEntity> = emptyList()) {
    dao.upsertHoldings(listOf(h.copy(deletedAt = null, updatedAt = now(), syncStatus = SyncStatus.PENDING)))
    dao.upsertTxns(payouts.map { it.copy(deletedAt = null, updatedAt = now(), syncStatus = SyncStatus.PENDING) })
  }

  fun holdingTxns(): Flow<List<HoldingTxnEntity>> = book()?.let(dao::txns) ?: emptyFlow()
  /** Also the Undo of "Not received", so it clears deleted_at. */
  suspend fun markReceived(t: HoldingTxnEntity) {
    // A fast second tap lands before the list redraws. One payout per holding per day is enough.
    if (dao.othersOn(t.holdingId, t.occurredOn, t.id) > 0) return
    dao.upsertTxns(listOf(t.copy(bookId = book()!!, deletedAt = null, updatedAt = now(), syncStatus = SyncStatus.PENDING)))
  }
  suspend fun unmarkReceived(t: HoldingTxnEntity) = dao.upsertTxns(listOf(t.copy(deletedAt = now(), updatedAt = now(), syncStatus = SyncStatus.PENDING)))

  /** The balance is true now, so only later rows change it. For a card, paise is what is owed. */
  suspend fun setBalance(a: AccountEntity, paise: Long) = saveAccount(a.copy(openingBalance = paise, balanceAt = now()))

  suspend fun saveAccount(a: AccountEntity) = dao.upsertAccounts(listOf(a.copy(bookId = book()!!, updatedAt = now(), syncStatus = SyncStatus.PENDING)))
  suspend fun deleteAccount(a: AccountEntity) = dao.upsertAccounts(listOf(a.copy(deletedAt = now(), syncStatus = SyncStatus.PENDING)))

  suspend fun addScore(score: Int, bureau: String, at: Instant, note: String) =
    dao.upsertScores(listOf(CreditScoreEntity(UUID.randomUUID(), book()!!, score, bureau, at, note)))
  suspend fun updateScore(s: CreditScoreEntity) = dao.upsertScores(listOf(s.copy(syncStatus = SyncStatus.PENDING)))
  suspend fun restoreScore(s: CreditScoreEntity) = dao.upsertScores(listOf(s.copy(deletedAt = null, syncStatus = SyncStatus.PENDING)))
  suspend fun deleteScore(s: CreditScoreEntity) = dao.upsertScores(listOf(s.copy(deletedAt = now(), syncStatus = SyncStatus.PENDING)))

  suspend fun setting(key: String): String? = book()?.let { dao.setting(it, key)?.value }
  suspend fun setSetting(key: String, value: String) { book()?.let { dao.upsertSettings(listOf(SettingEntity(it, key, value))) } }

  /** Saves to the bell list and, if asked, also shows a phone notification. */
  suspend fun notify(type: String, title: String, body: String, push: Boolean = false) {
    val b = book() ?: return
    dao.upsertNotes(listOf(NotificationEntity(UUID.randomUUID(), b, type, "{}", null, now(), title, body)))
    if (push) notifier.show(title, body)
  }
  suspend fun markRead(n: NotificationEntity) = dao.upsertNotes(listOf(n.copy(readAt = now(), syncStatus = SyncStatus.PENDING)))
  suspend fun readAll() { book()?.let { dao.readAll(it, now().toEpochMilliseconds()) } }
  suspend fun restoreNote(n: NotificationEntity) = dao.upsertNotes(listOf(n.copy(deletedAt = null, syncStatus = SyncStatus.PENDING)))
  suspend fun deleteNote(n: NotificationEntity) = dao.upsertNotes(listOf(n.copy(deletedAt = now(), syncStatus = SyncStatus.PENDING)))

  /** Rows written on this phone that the server does not have yet. */
  /** Every book, because sign out deletes every book. */
  suspend fun unsentCount(): Int = dao.unsentAll()

  /** Demo mode never talks to the server: pending rows just count as uploaded. */
  suspend fun markAllSynced(b: UUID) {
    dao.accountsWith(b, SyncStatus.PENDING).let { r -> dao.upsertAccounts(r.filter { it.deletedAt == null }.map { it.copy(syncStatus = SyncStatus.SYNCED) }); dao.deleteAccounts(r.filter { it.deletedAt != null }.map { it.id }) }
    dao.scoresWith(b, SyncStatus.PENDING).let { r -> dao.upsertScores(r.filter { it.deletedAt == null }.map { it.copy(syncStatus = SyncStatus.SYNCED) }); dao.deleteScores(r.filter { it.deletedAt != null }.map { it.id }) }
    dao.notesWith(b, SyncStatus.PENDING).let { r -> dao.upsertNotes(r.filter { it.deletedAt == null }.map { it.copy(syncStatus = SyncStatus.SYNCED) }); dao.deleteNotes(r.filter { it.deletedAt != null }.map { it.id }) }
    dao.upsertSettings(dao.settingsWith(b, SyncStatus.PENDING).map { it.copy(syncStatus = SyncStatus.SYNCED) })
    dao.holdingsWith(b, SyncStatus.PENDING).let { r -> dao.upsertHoldings(r.filter { it.deletedAt == null }.map { it.copy(syncStatus = SyncStatus.SYNCED) }); dao.deleteHoldings(r.filter { it.deletedAt != null }.map { it.id }) }
    dao.txnsWith(b, SyncStatus.PENDING).let { r -> dao.upsertTxns(r.filter { it.deletedAt == null }.map { it.copy(syncStatus = SyncStatus.SYNCED) }); dao.deleteTxns(r.filter { it.deletedAt != null }.map { it.id }) }
  }

  /** Each table syncs on its own. A missing server table only skips that table. */
  suspend fun sync(b: UUID) {
    // Each account uploads on its own: one refused row stays waiting and never blocks the others.
    for (a in dao.accountsWith(b, SyncStatus.PENDING)) runCatching {
      push("accounts", listOf(a), { it.id }, { it.deletedAt != null }, { it.json() },
        { dao.upsertAccounts(listOf(it.copy(syncStatus = SyncStatus.SYNCED))) }, dao::deleteAccounts, dao::account)
    }
    // Only a failed read means the server has no accounts table. A refused upload must not, or expenses
    // would upload without their account and lose the link for good.
    serverHasAccounts = runCatching {
      val remote = pull("accounts", b).map { it.toAccount(b) }
      keepRemote(remote, dao.accountsWith(b, SyncStatus.PENDING).map { it.id }, { it.id }, dao::upsertAccounts)
      dao.deleteAccounts(dao.accountsWith(b, SyncStatus.SYNCED).map { it.id } - remote.map { it.id }.toSet())
    }.isSuccess
    runCatching {
      push("credit_scores", dao.scoresWith(b, SyncStatus.PENDING), { it.id }, { it.deletedAt != null }, { it.json() },
        { dao.upsertScores(listOf(it.copy(syncStatus = SyncStatus.SYNCED))) }, dao::deleteScores, dao::score)
      val remote = pull("credit_scores", b).map { it.toScore(b) }
      keepRemote(remote, dao.scoresWith(b, SyncStatus.PENDING).map { it.id }, { it.id }, dao::upsertScores)
      dao.deleteScores(dao.scoresWith(b, SyncStatus.SYNCED).map { it.id } - remote.map { it.id }.toSet())
    }
    runCatching {
      push("holdings", dao.holdingsWith(b, SyncStatus.PENDING), { it.id }, { it.deletedAt != null }, { it.json() },
        { dao.upsertHoldings(listOf(it.copy(syncStatus = SyncStatus.SYNCED))) }, dao::deleteHoldings, dao::holding)
      val remote = pull("holdings", b).map { it.toHolding(b) }
      keepRemote(remote, dao.holdingsWith(b, SyncStatus.PENDING).map { it.id }, { it.id }, dao::upsertHoldings)
      dao.deleteHoldings(dao.holdingsWith(b, SyncStatus.SYNCED).map { it.id } - remote.map { it.id }.toSet())
    }
    // After holdings, so a new holding is on the server before its payouts point at it.
    runCatching {
      push("holding_transactions", dao.txnsWith(b, SyncStatus.PENDING), { it.id }, { it.deletedAt != null }, { it.json() },
        { dao.upsertTxns(listOf(it.copy(syncStatus = SyncStatus.SYNCED))) }, dao::deleteTxns, dao::txn)
      // A payout whose holding is not on the phone would break the foreign key, so it waits for its holding.
      val remote = pull("holding_transactions", b).map { it.toTxn(b) }.filter { dao.holding(it.holdingId) != null }
      keepRemote(remote, dao.txnsWith(b, SyncStatus.PENDING).map { it.id }, { it.id }, dao::upsertTxns)
      dao.deleteTxns(dao.txnsWith(b, SyncStatus.SYNCED).map { it.id } - remote.map { it.id }.toSet())
    }
    runCatching {
      push("notifications", dao.notesWith(b, SyncStatus.PENDING), { it.id }, { it.deletedAt != null }, { it.json() },
        { dao.upsertNotes(listOf(it.copy(syncStatus = SyncStatus.SYNCED))) }, dao::deleteNotes, dao::note)
      val remote = pull("notifications", b).map { it.toNote(b) }
      keepRemote(remote, dao.notesWith(b, SyncStatus.PENDING).map { it.id }, { it.id }, dao::upsertNotes)
      dao.deleteNotes(dao.notesWith(b, SyncStatus.SYNCED).map { it.id } - remote.map { it.id }.toSet())
    }
    runCatching {
      val pending = dao.settingsWith(b, SyncStatus.PENDING)
      if (pending.isNotEmpty()) api.upsert("book_settings", pending.map { buildJsonObject { put("book_id", b.toString()); put("key", it.key); put("value", it.value) } })
      // A value changed during the upload stays waiting.
      dao.upsertSettings(pending.filter { dao.setting(b, it.key) == it }.map { it.copy(syncStatus = SyncStatus.SYNCED) })
      val keep = pending.map { it.key }.toSet()
      dao.upsertSettings(pull("book_settings", b).filter { it.str("key") !in keep }
        .map { SettingEntity(b, it.str("key")!!, it.str("value") ?: "", SyncStatus.SYNCED) })
    }
  }

  private suspend fun <T> push(
    table: String, rows: List<T>, id: (T) -> UUID, gone: (T) -> Boolean, json: (T) -> JsonObject,
    synced: suspend (T) -> Unit, drop: suspend (List<UUID>) -> Unit, current: suspend (UUID) -> T?,
  ) {
    // Each row on its own: a refused row stays waiting and never blocks the rows after it.
    for (r in rows) try {
      // The row may change while it uploads. Then it stays waiting, so the newer version goes up next time.
      // Check then write leaves a gap of a few ms. Use a guarded UPDATE if that ever bites.
      if (gone(r)) { api.delete(table, id(r).toString()); if (current(id(r))?.let(gone) == true) drop(listOf(id(r))) }
      else { api.upsert(table, listOf(json(r))); if (current(id(r)) == r) synced(r) }
    } catch (e: com.nivi.app.data.remote.SessionExpiredException) { throw e } catch (e: Exception) { }
  }

  private suspend fun pull(table: String, b: UUID): List<JsonObject> =
    api.select(table, "select=*&book_id=eq.$b").map { it.jsonObject }.filter { it.str("deleted_at") == null }

  private suspend fun <T> keepRemote(remote: List<T>, pendingIds: List<UUID>, id: (T) -> UUID, upsert: suspend (List<T>) -> Unit) {
    val skip = pendingIds.toSet()
    upsert(remote.filter { id(it) !in skip })
  }

  private fun AccountEntity.json() = buildJsonObject {
    put("id", id.toString()); put("book_id", bookId.toString()); put("name", name); put("type", type.server())
    // The phone's time, so the balance window starts when the account was really made, not when it uploaded.
    put("created_at", createdAt.toString())
    put("currency", currency); put("opening_balance", BigDecimal.valueOf(openingBalance, 2).toPlainString()); put("archived", archived)
    put("bank_name", bankName); put("account_number", number); put("ifsc", ifsc); put("customer_id", customerId)
    put("credit_limit", creditLimit?.let { BigDecimal.valueOf(it, 2).toPlainString() }); put("bill_day", billDay); put("due_day", dueDay)
    // Sent only once set, so account sync keeps working on a server without migration 004.
    balanceAt?.let { put("balance_at", it.toString()) }
  }
  private fun JsonObject.toAccount(b: UUID): AccountEntity {
    val t = time(str("created_at")) ?: now()
    return AccountEntity(
      UUID.fromString(str("id")), b, str("name") ?: "", accountType(str("type")), str("currency") ?: "INR",
      FinanceRepository.paise(str("opening_balance")), str("archived") == "true", t, time(str("updated_at")) ?: t, null, SyncStatus.SYNCED,
      str("bank_name"), str("account_number"), str("ifsc"), str("customer_id"),
      str("credit_limit")?.let(FinanceRepository::paise), str("bill_day")?.toIntOrNull(), str("due_day")?.toIntOrNull(),
      time(str("balance_at")),
    )
  }
  private fun CreditScoreEntity.json() = buildJsonObject {
    put("id", id.toString()); put("book_id", bookId.toString()); put("score", score); put("bureau", bureau)
    put("checked_at", checkedAt.toString()); put("note", note)
  }
  private fun JsonObject.toScore(b: UUID) = CreditScoreEntity(
    UUID.fromString(str("id")), b, str("score")!!.toInt(), str("bureau") ?: "CIBIL", time(str("checked_at")) ?: now(), str("note") ?: "",
    null, SyncStatus.SYNCED,
  )
  private fun HoldingEntity.json() = buildJsonObject {
    put("id", id.toString()); put("book_id", bookId.toString()); put("type", type); put("name", name)
    put("institution", institution); put("reference", reference); put("status", status); put("notes", notes)
    // terms is jsonb on the server, so it goes up as an object, not as text.
    put("terms", runCatching { kotlinx.serialization.json.Json.parseToJsonElement(terms) }.getOrElse { buildJsonObject { } })
    put("created_at", createdAt.toString())
  }
  private fun JsonObject.toHolding(b: UUID) = HoldingEntity(
    UUID.fromString(str("id")), b, str("type") ?: "other", str("name") ?: "", str("institution"), str("reference"),
    str("status") ?: "active", (this["terms"] as? JsonObject)?.toString() ?: "{}", str("notes") ?: "",
    time(str("created_at")) ?: now(), time(str("updated_at")) ?: now(), null, SyncStatus.SYNCED,
  )
  private fun HoldingTxnEntity.json() = buildJsonObject {
    put("id", id.toString()); put("book_id", bookId.toString()); put("holding_id", holdingId.toString()); put("type", type)
    put("occurred_on", occurredOn); put("amount", FinanceRepository.rupees(amount)); put("note", note); put("created_at", createdAt.toString())
  }
  private fun JsonObject.toTxn(b: UUID) = HoldingTxnEntity(
    UUID.fromString(str("id")), b, UUID.fromString(str("holding_id")), str("type") ?: "", str("occurred_on") ?: "",
    FinanceRepository.paise(str("amount")), str("note") ?: "", time(str("created_at")) ?: now(), time(str("updated_at")) ?: now(), null, SyncStatus.SYNCED,
  )
  private fun NotificationEntity.json() = buildJsonObject {
    put("id", id.toString()); put("book_id", bookId.toString()); put("type", type); put("title", title); put("body", body)
    put("read_at", readAt?.toString()); put("created_at", createdAt.toString())
  }
  private fun JsonObject.toNote(b: UUID) = NotificationEntity(
    UUID.fromString(str("id")), b, str("type") ?: "", "{}", time(str("read_at")), time(str("created_at")) ?: now(),
    str("title") ?: "", str("body") ?: "", null, SyncStatus.SYNCED,
  )

  private fun time(s: String?): Instant? = s?.let { Instant.fromEpochMilliseconds(java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli()) }

  // Server names from migration 001: lowercase snake_case of the app's names.
  private fun AccountType.server() = when (this) {
    AccountType.CASH -> "cash"; AccountType.BANK -> "bank"; AccountType.CREDIT_CARD -> "credit_card"
    AccountType.UPI, AccountType.WALLET -> "wallet"; AccountType.OTHER -> "other"
  }
  private fun accountType(s: String?) = when (s) {
    "cash" -> AccountType.CASH; "bank" -> AccountType.BANK; "credit_card" -> AccountType.CREDIT_CARD; "wallet" -> AccountType.WALLET
    else -> AccountType.OTHER
  }
}
