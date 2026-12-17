package com.nivi.app.capture

import android.content.Context
import com.nivi.app.data.FinanceRepository
import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.local.entity.CaptureEventEntity
import com.nivi.app.data.local.entity.CaptureSourceEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.data.local.entity.MerchantRuleEntity
import com.nivi.app.data.session.SessionStore
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.Clock
import java.util.UUID

/** What the review list does with a draft: confirm it, skip it, and learn from the answer. */
class Captures(
  private val ctx: Context,
  private val db: AppDatabase,
  private val store: SessionStore,
  private val finance: FinanceRepository,
) {
  private val events = db.captureEventDao()
  private val rules = db.captureRuleDao()
  private fun book(): UUID? = store.session.value?.bookId?.let(UUID::fromString)

  fun pending(): Flow<List<CaptureEventEntity>> = book()?.let(events::pending) ?: emptyFlow()
  fun sources(): Flow<List<CaptureSourceEntity>> = book()?.let(rules::sources) ?: emptyFlow()

  /** What the person answered last time, by merchant, so the next draft from there is filled in. */
  suspend fun learned(): Map<String, MerchantRuleEntity> = book()?.let { b -> rules.rules(b).associateBy { it.merchantPattern } } ?: emptyMap()

  /** The account confirmed for each app, for app alerts that name no account. */
  suspend fun appAccounts(): Map<String, UUID> = book()?.let { b ->
    rules.sourcesNow(b).filter { it.accountId != null }.associate { it.pattern to it.accountId!! }
  } ?: emptyMap()

  /**
   * Saves the draft as a real row and marks it confirmed. Paid back is income kept out of income totals,
   * under its own category, because it is a friend returning money, not earnings.
   */
  suspend fun confirm(d: Draft, type: TransactionType, paidBack: Boolean, categoryId: UUID?, accountId: UUID?, toAccountId: UUID? = null): UUID {
    val amount = d.amount ?: error("No amount")
    val at = kotlinx.datetime.Instant.fromEpochMilliseconds(d.at)
    val note = d.party.orEmpty()
    val id = when {
      type == TransactionType.TRANSFER -> finance.saveMove(null, accountId ?: error("Pick the account it left"), toAccountId ?: error("Pick the account it went to"), amount, note, at, d.id)
      paidBack -> finance.saveExpense(null, amount, finance.ensureCategory(PAID_BACK, "income"), null, null, note, at, accountId,
        extraTags = listOf(PAID_BACK_TAG), type = TransactionType.INCOME, captureEventId = d.id)
      else -> finance.saveExpense(null, amount, categoryId ?: error("Pick a category"), null, null, note, at, accountId, type = type, captureEventId = d.id)
    }
    saved(d, type, if (paidBack) null else categoryId, accountId, if (paidBack) "Paid back" else "")
    return id
  }

  /** After a save from the edit sheet or the Confirm button: close the draft and remember the answer. */
  suspend fun saved(d: Draft, type: TransactionType, categoryId: UUID?, accountId: UUID?, note: String = "") {
    val b = book() ?: return
    val now = Clock.System.now()
    events.getById(d.id)?.let { events.update(it.copy(status = "confirmed", reviewedAt = now, note = note, syncStatus = SyncStatus.PENDING)) }
    val party = d.party?.let(Drafts::merchantKey)
    if (party != null && categoryId != null && type != TransactionType.TRANSFER) {
      rules.upsertRules(listOf(MerchantRuleEntity(UUID.nameUUIDFromBytes("$b|merchant|$party".toByteArray()), b, party, type.name.lowercase(), categoryId, null, now)))
    }
    // An app alert rarely names the account, so the one picked now is the guess next time.
    if (d.channel == "notification" && d.sender != null && accountId != null && d.last4 == null) {
      val old = rules.sourcesNow(b).firstOrNull { it.channel == "notification" && it.pattern == d.sender }
      rules.upsertSources(listOf(CaptureSourceEntity(CaptureSourceEntity.idFor(b, "notification", d.sender), b, "notification", d.sender,
        old?.enabled ?: true, accountId, now)))
    }
    finance.syncInBackground()
  }

  suspend fun skip(id: UUID) {
    events.getById(id)?.let { events.update(it.copy(status = "rejected", reviewedAt = Clock.System.now(), syncStatus = SyncStatus.PENDING)) }
    finance.syncInBackground()
  }

  /** Undo for Skip: the draft goes back to the list. */
  suspend fun unskip(id: UUID) {
    events.getById(id)?.let { events.update(it.copy(status = "pending", reviewedAt = null, syncStatus = SyncStatus.PENDING)) }
  }

  /** Switches one app on or off, here, on the server at the next sync, and in the helper at once. */
  suspend fun setWatched(pkg: String, on: Boolean) {
    val b = book() ?: return
    val old = rules.sourcesNow(b).firstOrNull { it.channel == "notification" && it.pattern == pkg }
    rules.upsertSources(listOf(CaptureSourceEntity(CaptureSourceEntity.idFor(b, "notification", pkg), b, "notification", pkg, on, old?.accountId, Clock.System.now())))
    pushWatchList()
    finance.syncInBackground()
  }

  /** Sends the list to the helper. Apps never switched keep the default: on. */
  suspend fun pushWatchList() {
    val b = book() ?: return
    val saved = rules.sourcesNow(b).filter { it.channel == "notification" }.associate { it.pattern to it.enabled }
    Helper.writeWatchList(ctx, PaymentApps.all.associate { (pkg, _) -> pkg to (saved[pkg] ?: true) } + saved)
  }

  companion object {
    const val PAID_BACK = "Paid back"
    const val PAID_BACK_TAG = "paidback"

    /** True for money a friend returned. It changes the balance but is not earnings. */
    fun isPaidBack(e: ExpenseEntity) = e.type == TransactionType.INCOME && PAID_BACK_TAG in e.tags
  }
}
