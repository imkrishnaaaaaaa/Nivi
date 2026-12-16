package com.nivi.app.finance

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.pow

/**
 * Pure investment math. Money is Long paise, rates are basis points (750 = 7.50%).
 * Results are projections. A real payout saved by the user always wins over these numbers.
 */
object InvestmentMath {
  private val MC = MathContext.DECIMAL64

  data class Payout(val date: LocalDate, val interestPaise: Long, val principalPaise: Long = 0)

  private fun rate(bps: Int): BigDecimal = BigDecimal(bps).divide(BigDecimal(10_000), MC)
  private fun paise(v: BigDecimal): Long = v.setScale(0, RoundingMode.HALF_EVEN).longValueExact()

  /**
   * FD maturity for cumulative deposits. timesPerYear: 4 = quarterly (most Indian banks).
   * Tenure under 181 days uses simple interest on days / 365, which is common bank practice.
   */
  fun fdMaturity(principal: Long, rateBps: Int, timesPerYear: Int, start: LocalDate, maturity: LocalDate): Long {
    val days = ChronoUnit.DAYS.between(start, maturity)
    val p = BigDecimal(principal)
    if (days < 181 || timesPerYear <= 0) {
      return paise(p + p * rate(rateBps) * BigDecimal(days) / BigDecimal(365))
    }
    val years = days / 365.0
    val factor = (1 + rateBps / 10_000.0 / timesPerYear).pow(timesPerYear * years)
    return paise(p * BigDecimal(factor, MC))
  }

  /** FD that pays interest out every period. Last row also returns the principal. */
  fun fdPayouts(principal: Long, rateBps: Int, timesPerYear: Int, start: LocalDate, maturity: LocalDate): List<Payout> {
    val each = paise(BigDecimal(principal) * rate(rateBps) / BigDecimal(timesPerYear))
    val step = 12L / timesPerYear
    // Count from the start each time: chaining plusMonths drifts at month ends (Jan 31, Feb 28, Mar 28).
    val dates = generateSequence(1L) { it + 1 }.map { start.plusMonths(step * it) }.takeWhile { !it.isAfter(maturity) }.toList()
    if (dates.isEmpty()) return listOf(Payout(maturity, fdMaturity(principal, rateBps, 0, start, maturity) - principal, principal))
    return dates.mapIndexed { i, d -> Payout(d, each, if (i == dates.lastIndex) principal else 0) }
  }

  /** RD: each monthly instalment compounds quarterly until maturity. */
  fun rdMaturity(instalment: Long, rateBps: Int, months: Int): Long {
    val r = rateBps / 10_000.0 / 4
    var total = BigDecimal.ZERO
    for (m in months downTo 1) {
      total += BigDecimal(instalment) * BigDecimal((1 + r).pow(4 * m / 12.0), MC)
    }
    return paise(total)
  }

  /** Bond coupons from the first coupon date, every 12 / perYear months, principal at maturity. */
  fun bondPayouts(faceValue: Long, units: Int, couponBps: Int, perYear: Int, firstCoupon: LocalDate, maturity: LocalDate): List<Payout> {
    val face = BigDecimal(faceValue) * BigDecimal(units)
    val each = paise(face * rate(couponBps) / BigDecimal(perYear))
    val step = 12L / perYear
    val dates = generateSequence(0L) { it + 1 }.map { firstCoupon.plusMonths(step * it) }.takeWhile { !it.isAfter(maturity) }.toMutableList()
    // A month-end start drifts (30 Jun + 9 months is 30 Mar). A coupon a few days before maturity is the last one, moved to maturity.
    if (dates.lastOrNull()?.let { java.time.temporal.ChronoUnit.DAYS.between(it, maturity) in 1..7 } == true) dates[dates.lastIndex] = maturity
    if (dates.lastOrNull() != maturity) dates += maturity
    return dates.mapIndexed { i, d -> Payout(d, each, if (i == dates.lastIndex) paise(face) else 0) }
  }

  /** Yearly return over uneven cash flows. Money out is negative, money in (or current value) is positive. */
  fun xirr(flows: List<Pair<LocalDate, Long>>): Double? {
    if (flows.size < 2 || flows.none { it.second < 0 } || flows.none { it.second > 0 }) return null
    val t0 = flows.minOf { it.first }
    val ts = flows.map { ChronoUnit.DAYS.between(t0, it.first) / 365.0 to it.second.toDouble() }
    fun npv(r: Double) = ts.sumOf { (t, v) -> v / (1 + r).pow(t) }
    // Bisection is slower than Newton but never diverges, and 200 steps is plenty here.
    var lo = -0.99; var hi = 10.0
    if (npv(lo) * npv(hi) > 0) return null
    repeat(200) {
      val mid = (lo + hi) / 2
      if (npv(lo) * npv(mid) <= 0) hi = mid else lo = mid
      if (abs(hi - lo) < 1e-9) return mid
    }
    return (lo + hi) / 2
  }
}
