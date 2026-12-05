package com.nivi.app.finance

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

/**
 * What a credit card gives back, typed by the owner. One JSON value per card in book_settings, key card:<account id>.
 * Money is paise and rates are basis points (500 = 5%). No free API has Indian card benefits, so nothing is built in.
 */
object Cards {
  /** what is matched against the category, subcategory and note, any case. */
  @Serializable data class Reward(val what: String, val bps: Int)
  @Serializable data class Milestone(val spend: Long, val reward: String)

  @Serializable data class Benefits(
    val network: String = "",
    val baseBps: Int = 0,
    val rewards: List<Reward> = emptyList(),
    val points: Long = 0,
    val pointPaise: Long = 0,
    val fee: Long = 0,
    val waiverSpend: Long = 0,
    /** 1 to 12. The card year, fee and milestones run from the 1st of this month. */
    val renewalMonth: Int = 1,
    val loungePerQuarter: Int = 0,
    val loungeUsed: Int = 0,
    /** Quarter the used count belongs to, like 2026-Q4. Another quarter means 0 used. */
    val loungeQuarter: String = "",
    val milestones: List<Milestone> = emptyList(),
  )

  data class Waiver(val left: Long, val by: LocalDate)

  // Unknown keys are skipped, so a newer app or the web can add fields without breaking this one.
  private val json = Json { ignoreUnknownKeys = true }

  fun key(id: UUID) = "card:$id"
  fun parse(text: String?): Benefits = runCatching { json.decodeFromString<Benefits>(text!!) }.getOrElse { Benefits() }
  fun write(b: Benefits): String = json.encodeToString(Benefits.serializer(), b)

  fun yearStart(renewalMonth: Int, today: LocalDate): LocalDate {
    val start = LocalDate.of(today.year, renewalMonth.coerceIn(1, 12), 1)
    return if (start.isAfter(today)) start.minusYears(1) else start
  }

  /** How much more to spend before the card year ends to skip the fee. left is 0 once met. Null with no fee or target. */
  fun waiver(b: Benefits, yearSpend: Long, today: LocalDate): Waiver? {
    if (b.fee <= 0 || b.waiverSpend <= 0) return null
    return Waiver((b.waiverSpend - yearSpend).coerceAtLeast(0), yearStart(b.renewalMonth, today).plusYears(1).minusDays(1))
  }

  fun rate(b: Benefits, text: String): Int =
    (b.rewards.filter { it.what.isNotBlank() && text.contains(it.what.trim(), ignoreCase = true) }.map { it.bps } + b.baseBps).max()

  /** The card that pays back most on this spend, with its rate. Null when no card pays anything. */
  fun best(cards: List<Pair<UUID, Benefits>>, text: String): Pair<UUID, Int>? =
    cards.map { (id, b) -> id to rate(b, text) }.filter { it.second > 0 }.maxByOrNull { it.second }

  fun quarter(d: LocalDate) = "${d.year}-Q${(d.monthValue - 1) / 3 + 1}"
  fun loungeUsed(b: Benefits, today: LocalDate) = if (b.loungeQuarter == quarter(today)) b.loungeUsed else 0

  /** The smallest milestone not reached yet, and how much more spend it needs. */
  fun nextMilestone(b: Benefits, yearSpend: Long): Pair<Milestone, Long>? =
    b.milestones.sortedBy { it.spend }.firstOrNull { it.spend > yearSpend }?.let { it to it.spend - yearSpend }
}
