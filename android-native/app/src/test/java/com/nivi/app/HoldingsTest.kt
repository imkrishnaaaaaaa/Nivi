package com.nivi.app

import com.nivi.app.finance.Holdings
import com.nivi.app.finance.Holdings.Kind
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HoldingsTest {
  private fun terms(vararg p: Pair<String, Any>) = JsonObject(p.associate { (k, v) -> k to if (v is Number) JsonPrimitive(v) else JsonPrimitive(v.toString()) })
  private val today = LocalDate.of(2026, 3, 10)

  @Test fun fdCumulativeMatchesWorkedExample() {
    // 1,00,000 at 7.5% quarterly for one year is 1,07,713.59 (PRD 13.8).
    val v = Holdings.view(Kind.FD, terms("principal" to 10_000_000, "rate_bps" to 750, "compounding" to 4, "payout_per_year" to 0,
      "start_date" to "2026-01-01", "maturity_date" to "2027-01-01"), today)
    assertEquals(10_000_000, v.invested)
    assertEquals(10_771_359, v.value)
    assertEquals(LocalDate.of(2027, 1, 1), v.next!!.date)
  }

  @Test fun fdQuarterlyPayoutPaysEachQuarter() {
    val v = Holdings.view(Kind.FD, terms("principal" to 10_000_000, "rate_bps" to 750, "compounding" to 4, "payout_per_year" to 4,
      "start_date" to "2026-01-01", "maturity_date" to "2027-01-01"), today)
    assertEquals(listOf(187_500L, 187_500, 187_500, 187_500), v.schedule.map { it.interestPaise })
    assertEquals(LocalDate.of(2026, 4, 1), v.next!!.date)
    assertEquals(10_750_000, v.value)
  }

  @Test fun bondMonthlyCouponMatchesWorkedExample() {
    val v = Holdings.view(Kind.BOND, terms("face_value" to 1_000_000, "units" to 10, "coupon_bps" to 1050, "coupon_per_year" to 12,
      "first_coupon_date" to "2026-04-01", "maturity_date" to "2027-03-01", "purchase_price" to 9_900_000), today)
    assertEquals(87_500, v.schedule.first().interestPaise)
    assertEquals(9_900_000, v.invested)
  }

  @Test fun sipCountsDebitsUpToToday() {
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 500_000, "sip_day" to 5, "sip_start_date" to "2026-01-05", "current_value" to 1_600_000), today)
    assertEquals(1_500_000, v.invested)
    assertEquals(1_600_000, v.value)
    assertEquals(LocalDate.of(2026, 4, 5), v.nextSip)
  }

  @Test fun missingTermsShowZeroInsteadOfCrashing() {
    val v = Holdings.view(Kind.FD, JsonObject(emptyMap()), today)
    assertEquals(0, v.invested)
    assertNull(v.next)
  }

  private val q = Holdings.view(Kind.FD, terms("principal" to 10_000_000, "rate_bps" to 750, "payout_per_year" to 4,
    "start_date" to "2026-01-01", "maturity_date" to "2027-01-01"), today).schedule
  private fun got(day: String, paise: Long = 187_500) = Holdings.Received(java.util.UUID.randomUUID(), LocalDate.parse(day), paise)

  @Test fun receivedReplacesProjectedWithin7Days() {
    val r = Holdings.rows(q, listOf(got("2026-04-05")))
    assertEquals(4, r.size)
    assertEquals(LocalDate.of(2026, 4, 5), r[0].date)
    assertEquals(true, r[0].received != null)
  }

  @Test fun receivedFarFromScheduleStillListed() {
    val r = Holdings.rows(q, listOf(got("2026-05-20", 5_000)))
    assertEquals(5, r.size)
    assertEquals(1, r.count { it.received != null })
  }

  @Test fun eachReceivedRowUsedOnce() {
    val r = Holdings.rows(q, listOf(got("2026-04-01"), got("2026-04-02")))
    assertEquals(5, r.size)
    assertEquals(2, r.count { it.received != null })
  }

  @Test fun fundValueIsUnitsTimesNav() {
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 100_000, "sip_start_date" to "2026-03-01", "units_micro" to 12_500_000), today, java.math.BigDecimal("100.0000"))
    assertEquals(125_000, v.value)
  }

  @Test fun unitsWithoutNavFallsBack() {
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 100_000, "sip_start_date" to "2026-03-01", "units_micro" to 12_500_000), today, null)
    assertEquals(100_000, v.value)
    // No price and no typed value: the value is only a stand-in, so no gain is shown.
    assertNull(v.gain)
  }

  @Test fun fundGainAndReturn() {
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 500_000, "sip_start_date" to "2025-03-10", "current_value" to 7_000_000), today)
    assertEquals(7_000_000 - v.invested, v.gain)
    assertEquals(true, (v.yearlyReturn ?: 0.0) > 0.0)
  }

  @Test fun sipAfterUnitsDateAddsAtCost() {
    // 100 units x 50 = 5,000. The Feb and Mar SIPs came after the units were typed, so they count at cost.
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 100_000, "sip_start_date" to "2025-06-01", "units_micro" to 100_000_000,
      "units_on" to "2026-01-15"), today, java.math.BigDecimal("50"))
    assertEquals(700_000, v.value)
  }

  @Test fun exactDateMatchWinsOverNearer() {
    // A bond's last coupon and its maturity 5 days apart. Only the maturity was received.
    val s = listOf(com.nivi.app.finance.InvestmentMath.Payout(LocalDate.of(2026, 12, 5), 87_500),
      com.nivi.app.finance.InvestmentMath.Payout(LocalDate.of(2026, 12, 10), 87_500, 10_000_000))
    val r = Holdings.rows(s, listOf(got("2026-12-10", 10_087_500)))
    assertEquals(2, r.size)
    assertNull(r[0].received)
    assertEquals(true, r[1].received != null)
  }

  @Test fun returnHiddenUnderAYear() {
    // 3 months in, a yearly rate blows small gains up into silly numbers.
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 500_000, "sip_start_date" to "2025-12-10", "current_value" to 2_100_000), today)
    assertEquals(100_000L, v.gain)
    assertNull(v.yearlyReturn)
  }

  @Test fun sipStepsAddEachDebitOnTopOfMoneyPutInBefore() {
    val v = Holdings.view(Kind.MF, terms("sip_amount" to 100_000, "sip_start_date" to "2026-01-05", "invested_before" to 200_000), today)
    assertEquals(listOf(LocalDate.of(2026, 1, 5) to 300_000L, LocalDate.of(2026, 2, 5) to 400_000L, LocalDate.of(2026, 3, 5) to 500_000L), v.steps)
  }

  @Test fun fundPathAddsFundsTogetherByDate() {
    val a = Holdings.View(0, 0, emptyList(), null, steps = listOf(LocalDate.of(2026, 1, 5) to 100L, LocalDate.of(2026, 2, 5) to 200L))
    val b = Holdings.View(0, 0, emptyList(), null, steps = listOf(LocalDate.of(2026, 1, 20) to 50L))
    assertEquals(listOf(LocalDate.of(2026, 1, 5) to 100L, LocalDate.of(2026, 1, 20) to 150L, LocalDate.of(2026, 2, 5) to 250L), Holdings.fundPath(listOf(a, b)))
  }

  @Test fun fundPathCountsAFundWithNoSipFromTheStart() {
    val a = Holdings.View(100, 0, emptyList(), null, steps = listOf(LocalDate.of(2026, 1, 5) to 100L))
    val c = Holdings.View(500, 0, emptyList(), null)
    assertEquals(listOf(LocalDate.of(2026, 1, 5) to 600L), Holdings.fundPath(listOf(a, c)))
  }
}
