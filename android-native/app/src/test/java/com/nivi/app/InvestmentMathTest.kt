package com.nivi.app

import com.google.common.truth.Truth.assertThat
import com.nivi.app.finance.InvestmentMath
import org.junit.Test
import java.time.LocalDate

class InvestmentMathTest {
  private val d = LocalDate.of(2026, 1, 1)

  @Test fun fdQuarterlyOneYear() {
    // PRD_PLAN.md 13.8: 1,00,000 at 7.5% quarterly for 1 year = 1,07,713.59
    assertThat(InvestmentMath.fdMaturity(10_000_000, 750, 4, d, d.plusDays(365))).isEqualTo(10_771_359)
  }

  @Test fun fdShortTenureIsSimpleInterest() {
    // 90 days at 6%: 1,00,000 x 0.06 x 90 / 365 = 1,479.45
    assertThat(InvestmentMath.fdMaturity(10_000_000, 600, 4, d, d.plusDays(90))).isEqualTo(10_147_945)
  }

  @Test fun fdQuarterlyPayout() {
    val rows = InvestmentMath.fdPayouts(10_000_000, 750, 4, d, d.plusYears(1))
    assertThat(rows).hasSize(4)
    assertThat(rows.map { it.interestPaise }.distinct()).containsExactly(187_500L)
    assertThat(rows.last().principalPaise).isEqualTo(10_000_000)
    assertThat(rows.first().date).isEqualTo(LocalDate.of(2026, 4, 1))
  }

  @Test fun bondMonthlyCoupon() {
    // 10 units of 10,000 face at 10.5% monthly = 875 per month, principal back at maturity
    val rows = InvestmentMath.bondPayouts(1_000_000, 10, 1050, 12, LocalDate.of(2026, 2, 15), LocalDate.of(2027, 1, 15))
    assertThat(rows).hasSize(12)
    assertThat(rows.first().interestPaise).isEqualTo(87_500)
    assertThat(rows.last().principalPaise).isEqualTo(10_000_000)
  }

  @Test fun bondEndsOnMaturityEvenOffCycle() {
    val rows = InvestmentMath.bondPayouts(1_000_000, 1, 900, 4, LocalDate.of(2026, 3, 31), LocalDate.of(2026, 11, 10))
    assertThat(rows.last().date).isEqualTo(LocalDate.of(2026, 11, 10))
    assertThat(rows.last().principalPaise).isEqualTo(1_000_000)
  }

  @Test fun monthEndCouponNextToMaturityIsOnePayout() {
    // 30 Jun plus 9 months is 30 Mar, one day before a 31 Mar maturity. That is the last coupon, not an extra one.
    val rows = InvestmentMath.bondPayouts(1_000_000, 10, 1200, 4, LocalDate.of(2026, 6, 30), LocalDate.of(2027, 3, 31))
    assertThat(rows.map { it.date.toString() }).containsExactly("2026-06-30", "2026-09-30", "2026-12-30", "2027-03-31").inOrder()
    assertThat(rows.last().principalPaise).isEqualTo(10_000_000)
  }

  @Test fun rdGrowsAboveDeposits() {
    val v = InvestmentMath.rdMaturity(500_000, 700, 12)
    assertThat(v).isGreaterThan(6_000_000)
    assertThat(v).isLessThan(6_300_000)
  }

  @Test fun xirrTenPercent() {
    val r = InvestmentMath.xirr(listOf(d to -10_000_000L, d.plusDays(365) to 11_000_000L))!!
    assertThat(r).isWithin(1e-6).of(0.10)
  }

  @Test fun xirrNeedsInAndOut() {
    assertThat(InvestmentMath.xirr(listOf(d to -100L))).isNull()
    assertThat(InvestmentMath.zeroRateFd()).isEqualTo(10_000_000)
  }

  private fun InvestmentMath.zeroRateFd() = fdMaturity(10_000_000, 0, 4, d, d.plusYears(2))

  @Test fun payoutDatesDoNotDriftAtMonthEnd() {
    val dates = InvestmentMath.fdPayouts(10_000_000, 750, 12, java.time.LocalDate.of(2025, 1, 31), java.time.LocalDate.of(2025, 5, 31)).map { it.date }
    assertThat(dates.map { it.toString() }).containsExactly("2025-02-28", "2025-03-31", "2025-04-30", "2025-05-31").inOrder()
  }
}
