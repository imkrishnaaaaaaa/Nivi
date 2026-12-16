package com.nivi.app

import com.nivi.app.finance.Holdings
import com.nivi.app.finance.Holdings.Kind
import com.nivi.app.finance.Holdings.PlanRow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PayoutPlanTest {
  private val today = LocalDate.of(2026, 3, 10)
  private fun d(s: String) = LocalDate.parse(s)
  // 10 units of 10,000 at 12% a year, paid each quarter: 3,000 a quarter, 1,00,000 back at maturity.
  private val bond = mapOf(
    "face_value" to JsonPrimitive(1_000_000), "units" to JsonPrimitive(10), "coupon_bps" to JsonPrimitive(1200),
    "coupon_per_year" to JsonPrimitive(4), "first_coupon_date" to JsonPrimitive("2026-06-30"), "maturity_date" to JsonPrimitive("2027-03-31"),
  )
  private fun withPlan(rows: List<PlanRow>) = JsonObject(bond + ("payouts" to Holdings.planJson(rows)))

  @Test fun noSavedListUsesTheCalculatedOne() {
    assertNull(Holdings.readPlan(JsonObject(bond)))
    assertEquals(4, Holdings.view(Kind.BOND, JsonObject(bond), today).schedule.size)
  }

  @Test fun startingListMatchesTheCalculatedOne() {
    val calc = Holdings.view(Kind.BOND, JsonObject(bond), today).schedule
    val v = Holdings.view(Kind.BOND, withPlan(Holdings.startPlan(calc)), today)
    assertEquals(calc, v.schedule)
  }

  @Test fun typedAmountsAreKeptAsTyped() {
    val v = Holdings.view(Kind.BOND, withPlan(listOf(
      PlanRow(d("2026-06-30"), 0, 270_000), PlanRow(d("2027-03-31"), 10_000_000, 300_000),
    )), today)
    assertEquals(listOf(270_000L, 300_000), v.schedule.map { it.interestPaise })
    assertEquals(10_570_000, v.value)
  }

  @Test fun principalPaidBackEarlyLowersLaterAutoInterest() {
    // Half the principal comes back in September, so the two quarters after it pay half the interest.
    val v = Holdings.view(Kind.BOND, withPlan(listOf(
      PlanRow(d("2026-06-30"), 0, null), PlanRow(d("2026-09-30"), 5_000_000, null),
      PlanRow(d("2026-12-31"), 0, null), PlanRow(d("2027-03-31"), 5_000_000, null),
    )), today)
    assertEquals(listOf(300_000L, 300_000, 150_000, 150_000), v.schedule.map { it.interestPaise })
    assertEquals(listOf(0L, 5_000_000, 0, 5_000_000), v.schedule.map { it.principalPaise })
  }

  @Test fun typedInterestIsNeverRecalculated() {
    val v = Holdings.view(Kind.BOND, withPlan(listOf(
      PlanRow(d("2026-06-30"), 5_000_000, null), PlanRow(d("2026-09-30"), 0, 280_000), PlanRow(d("2026-12-31"), 5_000_000, null),
    )), today)
    assertEquals(listOf(300_000L, 280_000, 150_000), v.schedule.map { it.interestPaise })
  }

  @Test fun rowsAreUsedInDateOrder() {
    val v = Holdings.view(Kind.BOND, withPlan(listOf(
      PlanRow(d("2026-12-31"), 0, null), PlanRow(d("2026-06-30"), 5_000_000, null),
    )), today)
    assertEquals(listOf(d("2026-06-30"), d("2026-12-31")), v.schedule.map { it.date })
    assertEquals(listOf(300_000L, 150_000), v.schedule.map { it.interestPaise })
  }

  @Test fun nextPayoutComesFromTheSavedList() {
    val v = Holdings.view(Kind.BOND, withPlan(listOf(PlanRow(d("2026-02-01"), 0, 100), PlanRow(d("2026-04-15"), 0, 200))), today)
    assertEquals(d("2026-04-15"), v.next!!.date)
  }

  @Test fun fdWithSavedListCountsItsInterest() {
    val fd = JsonObject(mapOf(
      "principal" to JsonPrimitive(10_000_000), "rate_bps" to JsonPrimitive(750), "payout_per_year" to JsonPrimitive(4),
      "start_date" to JsonPrimitive("2026-01-01"), "maturity_date" to JsonPrimitive("2027-01-01"),
      "payouts" to Holdings.planJson(listOf(PlanRow(d("2026-04-01"), 0, 168_750), PlanRow(d("2027-01-01"), 10_000_000, null))),
    ))
    val v = Holdings.view(Kind.FD, fd, today)
    assertEquals(listOf(168_750L, 187_500), v.schedule.map { it.interestPaise })
    assertEquals(10_000_000 + 168_750 + 187_500, v.value)
  }

  @Test fun savedListSurvivesAJsonRoundTrip() {
    val rows = listOf(PlanRow(d("2026-06-30"), 0, 270_000), PlanRow(d("2027-03-31"), 10_000_000, null))
    assertEquals(rows, Holdings.readPlan(withPlan(rows)))
  }

  @Test fun brokenSavedRowsAreSkipped() {
    val t = JsonObject(bond + ("payouts" to kotlinx.serialization.json.Json.parseToJsonElement(
      """[{"date":"bad","principal":0},{"date":"2026-06-30","principal":"x"},5,{"date":"2026-09-30","principal":0,"interest":100}]""")))
    assertEquals(listOf(PlanRow(d("2026-09-30"), 0, 100)), Holdings.readPlan(t))
  }

  @Test fun sameDateTwiceIsRefused() {
    assertEquals("Two payouts are on 30 Jun 2026. Keep one.",
      Holdings.planProblem(listOf(PlanRow(d("2026-06-30"), 0, 1), PlanRow(d("2026-06-30"), 0, 2))))
  }

  @Test fun emptyListIsRefused() {
    assertEquals("Add a payout, or reset to the calculated list.", Holdings.planProblem(emptyList()))
    assertNull(Holdings.planProblem(listOf(PlanRow(d("2026-06-30"), 0, null))))
  }
}
