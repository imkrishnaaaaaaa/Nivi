package com.nivi.app

import com.nivi.app.finance.Cas
import com.nivi.app.finance.Nav
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * The statement text below is made up. Its labels follow the patterns of casparser 1.4.1 (MIT), an open source
 * reader of real CAMS and KFintech statements, because a real statement holds the owner's PAN and money.
 */
class CasTest {
  private val text = """
Consolidated Account Statement
01-Apr-2026 To 30-Nov-2026
Axis Mutual Fund
Folio No: 91012345678 / 0 PAN: ABCDE1234F KYC: OK PAN: OK
B205DGZ-Axis Bluechip Fund - Direct Growth - ISIN: INF846K01DP8(Advisor: DIRECT) Registrar :
KFINTECH
Opening Unit Balance: 1,000.000
10-Apr-2026 Purchase - Systematic 5,000.00 92.110 54.284 1,092.110
Closing Unit Balance: 1,092.110 NAV on 30-Nov-2026: INR 58.21 Total Cost Value: 60,000.00 Market Value on 30-Nov-2026: INR 63,571.72
Parag Parikh Mutual Fund
Folio No: 12345 / 1 PAN: ABCDE1234F KYC: OK PAN: OK
PP001ZG-Parag Parikh Flexi Cap Fund - Direct Plan - Growth - ISIN: INF879O01027(Advisor: DIRECT) Registrar : CAMS
Closing Unit Balance: 800.000 NAV on 30-Nov-2026: INR 97.4443 Total Cost Value: 70,000.00
Folio No: 67890 / 2 PAN: ABCDE1234F KYC: OK PAN: OK
PP001ZG-Parag Parikh Flexi Cap Fund - Direct Plan - Growth - ISIN: INF879O01027(Advisor: DIRECT) Registrar : CAMS
Closing Unit Balance: 200.500 NAV on 30-Nov-2026: INR 97.4443 Total Cost Value: 18,000.50
Old Fund - ISIN: INF000X01011 Registrar : CAMS
Closing Unit Balance: 0.000 NAV on 30-Nov-2026: INR 10.00 Total Cost Value: 0.00
""".trimIndent()

  @Test fun readsUnitsCostAndDate() {
    val s = Cas.parse(text)
    assertEquals(LocalDate.of(2026, 11, 30), s.asOf)
    val axis = s.funds.first { it.isin == "INF846K01DP8" }
    assertEquals(BigDecimal("1092.110"), axis.units)
    assertEquals(6_000_000L, axis.costPaise)
  }

  @Test fun sameFundInTwoFoliosAddsUp() {
    val pp = Cas.parse(text).funds.single { it.isin == "INF879O01027" }
    assertEquals(0, BigDecimal("1000.500").compareTo(pp.units))
    assertEquals(8_800_050L, pp.costPaise)
  }

  @Test fun soldOutFundIsLeftOut() {
    assertEquals(listOf("INF846K01DP8", "INF879O01027"), Cas.parse(text).funds.map { it.isin })
  }

  @Test fun notACasGivesNothing() {
    val s = Cas.parse("Hello, this is a bank statement with no funds.")
    assertEquals(0, s.funds.size)
    assertNull(s.asOf)
  }

  private val nav = Nav.parse("""
122639;INF879O01027;-;Parag Parikh Flexi Cap Fund;Direct Plan;Growth;97.4443;01-Dec-2026
120465;INF846K01DP8;INF846K01DQ6;Axis Bluechip Fund;Direct Plan;Growth;58.2100;01-Dec-2026
""".trimIndent())

  @Test fun navKeepsIsins() {
    assertEquals(listOf("INF846K01DP8", "INF846K01DQ6"), nav["120465"]!!.isins)
  }

  @Test fun matchUpdatesHeldFundAndAddsNewOne() {
    val held = UUID.randomUUID()
    val terms = JsonObject(mapOf("scheme_code" to JsonPrimitive("122639"), "sip_amount" to JsonPrimitive(500_000)))
    val m = Cas.match(Cas.parse(text), nav.values, listOf(held to terms))
    assertEquals(held, m.single { it.fund.isin == "INF879O01027" }.holdingId)
    val axis = m.single { it.fund.isin == "INF846K01DP8" }
    assertNull(axis.holdingId)
    assertEquals("120465", axis.code)
    assertEquals("Axis Bluechip Fund - Direct Plan - Growth", axis.name)
  }

  @Test fun newTermsKeepOldKeysAndSetUnits() {
    val s = Cas.parse(text)
    val pp = Cas.match(s, nav.values, emptyList()).single { it.fund.isin == "INF879O01027" }
    val old = JsonObject(mapOf("sip_amount" to JsonPrimitive(500_000)))
    val t = Cas.terms(old, pp, s.asOf!!, newHolding = false)
    assertEquals("500000", t["sip_amount"]!!.jsonPrimitive.content)
    assertEquals("1000500000", t["units_micro"]!!.jsonPrimitive.content)
    assertEquals("2026-11-30", t["units_on"]!!.jsonPrimitive.content)
    assertEquals("122639", t["scheme_code"]!!.jsonPrimitive.content)
    // An existing SIP already counts what went in, so cost is only set on a new holding.
    assertNull(t["invested_before"])
    assertEquals("8800050", Cas.terms(JsonObject(emptyMap()), pp, s.asOf!!, newHolding = true)["invested_before"]!!.jsonPrimitive.content)
  }

  @Test fun importedFundWithNoSipShowsCostAndGain() {
    val s = Cas.parse(text)
    val axis = Cas.match(s, nav.values, emptyList()).single { it.fund.isin == "INF846K01DP8" }
    val t = Cas.terms(JsonObject(emptyMap()), axis, s.asOf!!, newHolding = true)
    val v = com.nivi.app.finance.Holdings.view(com.nivi.app.finance.Holdings.Kind.MF, t, LocalDate.of(2026, 12, 2), BigDecimal("58.21"))
    assertEquals(6_000_000L, v.invested)
    // 1092.110 units x 58.21 = 63,571.72
    assertEquals(6_357_172L, v.value)
    assertEquals(357_172L, v.gain)
    assertNull(v.nextSip)
    assertNull(v.yearlyReturn)
  }
}
