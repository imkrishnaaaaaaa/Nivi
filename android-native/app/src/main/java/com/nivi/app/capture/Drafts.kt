package com.nivi.app.capture

import com.nivi.app.automation.sms.Direction
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.CaptureEventEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.TransactionType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.UUID

/** One captured payment as the review list shows it. Amounts in paise, times in epoch millis. */
data class Draft(
  val id: UUID,
  val channel: String,
  val sender: String?,
  val amount: Long?,
  val direction: Direction,
  val party: String?,
  val last4: String?,
  val at: Long,
  val confidence: Float,
  val raw: String,
)

object Drafts {
  // A bank SMS and the app alert for the same payment arrive within a few minutes of each other.
  private const val TWIN_MS = 10 * 60_000L
  private const val DAY_MS = 24 * 60 * 60_000L

  fun of(e: CaptureEventEntity): Draft {
    val p = runCatching { Json.parseToJsonElement(e.parsed).jsonObject }.getOrElse { JsonObject(emptyMap()) }
    fun s(k: String) = p[k]?.jsonPrimitive?.content
    return Draft(
      e.id, e.channel, e.sender, p["amount"]?.jsonPrimitive?.longOrNull,
      runCatching { Direction.valueOf(s("direction")!!) }.getOrDefault(Direction.UNKNOWN),
      s("merchant"), s("last4"), p["posted_at"]?.jsonPrimitive?.longOrNull ?: e.createdAt.toEpochMilliseconds(),
      e.confidence, e.rawText,
    )
  }

  /** The parsed column for a draft, after a merge changed it. */
  fun parsed(d: Draft): String = buildJsonObject {
    d.amount?.let { put("amount", it) }
    d.party?.let { put("merchant", it) }
    d.last4?.let { put("last4", it) }
    put("direction", d.direction.name)
    put("posted_at", d.at)
  }.toString()

  /** Without an amount and a direction nothing can be saved, so the review list shows the raw text instead. */
  fun readable(d: Draft) = d.amount != null && d.direction != Direction.UNKNOWN

  /** The other half of the same payment: same amount and direction, from the other channel, within 10 minutes. */
  fun twin(d: Draft, others: List<Draft>): Draft? = others.firstOrNull {
    it.id != d.id && it.channel != d.channel && it.amount != null && it.amount == d.amount &&
      it.direction == d.direction && kotlin.math.abs(it.at - d.at) <= TWIN_MS
  }

  /** One draft from both halves. The SMS names the account, the app names the other person or shop. */
  fun merged(kept: Draft, other: Draft): Draft {
    val sms = if (kept.channel == "sms") kept else other
    val app = if (kept.channel == "sms") other else kept
    return kept.copy(last4 = sms.last4 ?: app.last4, party = app.party ?: sms.party, confidence = maxOf(kept.confidence, other.confidence))
  }

  /**
   * An expense the person probably typed in by hand for this payment. Rows made from captures are left out,
   * because twins were already merged, so a second capture of the same amount is a second payment.
   */
  fun alreadyLogged(d: Draft, accountId: UUID?, expenses: List<ExpenseEntity>): ExpenseEntity? {
    val type = when (d.direction) { Direction.DEBIT -> TransactionType.EXPENSE; Direction.CREDIT -> TransactionType.INCOME; else -> return null }
    return expenses.firstOrNull {
      it.deletedAt == null && it.captureEventId == null && it.type == type && it.amount == d.amount &&
        kotlin.math.abs(it.spentAt.toEpochMilliseconds() - d.at) <= DAY_MS &&
        (accountId == null || it.accountId == null || it.accountId == accountId)
    }
  }

  /** The account whose number ends in these digits, else the account last confirmed for this app. */
  fun account(last4: String?, accounts: List<AccountEntity>, appAccount: UUID?): UUID? =
    last4?.let { l -> accounts.firstOrNull { a -> a.number?.filter(Char::isDigit)?.endsWith(l) == true }?.id } ?: appAccount

  fun merchantKey(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")
}
