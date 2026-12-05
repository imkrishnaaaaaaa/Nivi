package com.nivi.app

import com.nivi.app.finance.Nav
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class NavTest {
  private val file = """
Scheme Code;ISIN Div Payout/ ISIN Growth;ISIN Div Reinvestment;Scheme Name;Net Asset Value;Date

Open Ended Schemes(Equity Scheme - Large Cap Fund)

Axis Mutual Fund

120465;INF846K01EW2;-;Axis Large Cap Fund - Direct Plan - Growth;62.4100;01-Dec-2026
120466;INF846K01EX0;-;Axis Large Cap Fund - Direct Plan - IDCW;N.A.;01-Dec-2026
120467;INF846K01EY8;-;Axis Bluechip Old;12.0000;not-a-date
118989;INF209K01YY7;-;Aditya Birla Sun Life Flexi Cap Fund - Direct - Growth;1834.2200;28-Nov-2026
""".trimIndent()

  @Test fun parsesOneFundLine() {
    val f = Nav.parse(file)["120465"]!!
    assertEquals("Axis Large Cap Fund - Direct Plan - Growth", f.name)
    assertEquals(BigDecimal("62.4100"), f.nav)
    assertEquals(LocalDate.of(2026, 12, 1), f.date)
  }

  @Test fun parsesNewFormatWithPlanAndOption() {
    // AMFI's live layout on 2026-12-02: Plan and Option sit before the NAV.
    val f = Nav.parse("""
Scheme Code;ISIN Div Payout/ ISIN Growth;ISIN Div Reinvestment;Scheme Name;Plan;Option;Net Asset Value;Date
135762;INF846K01WO1;-;Axis Children's Fund;Direct Plan;Growth Option;31.7673;01-Dec-2026
""".trimIndent())["135762"]!!
    assertEquals("Axis Children's Fund - Direct Plan - Growth Option", f.name)
    assertEquals(BigDecimal("31.7673"), f.nav)
    assertEquals(LocalDate.of(2026, 12, 1), f.date)
  }

  @Test fun skipsHeadersAndBadLines() {
    assertEquals(setOf("120465", "118989"), Nav.parse(file).keys)
  }

  @Test fun searchNeedsEveryWord() {
    val funds = Nav.parse(file).values
    assertEquals(listOf("120465"), Nav.search(funds, "axis GROWTH").map { it.code })
    assertEquals(emptyList<String>(), Nav.search(funds, "axis flexi").map { it.code })
    assertEquals(emptyList<String>(), Nav.search(funds, "  ").map { it.code })
  }
}
