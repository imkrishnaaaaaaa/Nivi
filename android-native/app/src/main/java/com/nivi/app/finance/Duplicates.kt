package com.nivi.app.finance

import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** The fields that decide whether two expenses are the same spend. Null means not known. */
data class DupFacts(
  val amountPaise: Long,
  val atMs: Long,
  val categoryId: UUID?,
  val modeId: UUID?,
  val sourceId: UUID?,
  val accountId: UUID?,
  val income: Boolean = false,
)

/**
 * Scores how likely two expenses are one spend logged twice, from 0 to 100.
 * Each fact has a weight. A bank SMS says 97.63 at 11:50, a person types 98 at 11:00,
 * so amount and time give partial credit instead of needing an exact match.
 */
object Duplicates {
  const val WARN_AT = 75

  private const val W_AMOUNT = 35.0
  private const val W_TIME = 30.0
  private const val W_CATEGORY = 15.0
  private const val W_MODE = 10.0
  private const val W_SOURCE = 5.0
  private const val W_ACCOUNT = 5.0

  fun score(a: DupFacts, b: DupFacts): Int {
    val amount = amountMatch(a.amountPaise, b.amountPaise)
    val time = timeMatch(abs(a.atMs - b.atMs) / 60_000)
    // Different amounts or different days are never the same spend. Money in never copies money out.
    if (amount == 0.0 || time == 0.0 || a.income != b.income) return 0
    val total = W_AMOUNT * amount + W_TIME * time +
      W_CATEGORY * fieldMatch(a.categoryId, b.categoryId) + W_MODE * fieldMatch(a.modeId, b.modeId) +
      W_SOURCE * fieldMatch(a.sourceId, b.sourceId) + W_ACCOUNT * fieldMatch(a.accountId, b.accountId)
    return total.roundToInt()
  }

  /** The closest earlier expense that scores at or above WARN_AT, with its score. */
  fun <T> likelyCopy(new: DupFacts, existing: List<T>, facts: (T) -> DupFacts): Pair<T, Int>? =
    existing.map { it to score(new, facts(it)) }.filter { it.second >= WARN_AT }.maxByOrNull { it.second }

  // Within 1 rupee or 1 percent covers rounding (97.63 typed as 98). Within 5 percent is a weak match.
  internal fun amountMatch(a: Long, b: Long): Double {
    val diff = abs(a - b)
    val big = max(abs(a), abs(b)).coerceAtLeast(1)
    return when {
      diff <= 100 || diff * 100 <= big -> 1.0
      diff * 100 <= big * 5 -> 0.5
      else -> 0.0
    }
  }

  // People often round the time they type (11:00 for 11:50), so an hour still counts a lot.
  internal fun timeMatch(minutes: Long): Double = when {
    minutes <= 5 -> 1.0
    minutes <= 30 -> 0.85
    minutes <= 60 -> 0.7
    minutes <= 120 -> 0.3
    minutes <= 360 -> 0.1
    minutes <= 1440 -> 0.05
    else -> 0.0
  }

  // One side unknown gets half credit: an SMS often knows the account but not the shop.
  internal fun fieldMatch(a: UUID?, b: UUID?): Double = when {
    a == b -> 1.0
    a == null || b == null -> 0.5
    else -> 0.0
  }
}
