package com.nivi.app.finance

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Reads the text of a detailed CAMS or KFintech Consolidated Account Statement (CAS).
 * Each fund block names its ISIN, then "Closing Unit Balance" and "Total Cost Value". The labels follow
 * casparser (MIT), an open source reader of real statements. The summary CAS is a table, which plain PDF
 * text scrambles, so only the detailed one is supported.
 */
object Cas {
  data class Fund(val isin: String, val units: BigDecimal, val costPaise: Long)
  data class Statement(val asOf: LocalDate?, val funds: List<Fund>)
  /** code and name come from the AMFI file. code is null when the ISIN is not in it. holdingId is set when already held. */
  data class Match(val fund: Fund, val code: String?, val name: String, val holdingId: UUID?)

  private val token = Regex(
    """\b(INF[0-9A-Z]{8}\d)\b|Closing\s+Unit\s+Balance\s*:?\s*([\d,.]+)|Total\s+Cost\s+Value\s*:?\s*([\d,.]+)|NAV\s+on\s+(\d{2}-[A-Za-z]{3}-\d{4})""",
    RegexOption.IGNORE_CASE,
  )
  private val day = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
  private fun num(s: String) = s.replace(",", "").trimEnd('.').toBigDecimalOrNull() ?: BigDecimal.ZERO

  fun parse(text: String): Statement {
    var isin: String? = null
    var asOf: LocalDate? = null
    val units = linkedMapOf<String, BigDecimal>()
    val cost = mutableMapOf<String, Long>()
    // Read in order: a balance or cost belongs to the last ISIN above it. One fund in two folios adds up.
    for (m in token.findAll(text)) {
      val g = m.groupValues
      when {
        g[1].isNotEmpty() -> isin = g[1].uppercase()
        g[2].isNotEmpty() -> isin?.let { units[it] = (units[it] ?: BigDecimal.ZERO) + num(g[2]) }
        g[3].isNotEmpty() -> isin?.let { cost[it] = (cost[it] ?: 0L) + num(g[3]).movePointRight(2).setScale(0, RoundingMode.HALF_EVEN).toLong() }
        else -> runCatching { LocalDate.parse(g[4].replaceFirstChar(Char::uppercase), day) }.getOrNull()
          ?.let { if (asOf == null || it.isAfter(asOf)) asOf = it }
      }
    }
    // A closing balance of 0 means the fund was sold, so there is nothing to track.
    return Statement(asOf, units.filter { it.value.signum() > 0 }.map { (k, v) -> Fund(k, v, cost[k] ?: 0L) })
  }

  fun match(s: Statement, navFunds: Collection<Nav.Fund>, holdings: List<Pair<UUID, JsonObject>>): List<Match> {
    val byIsin = navFunds.flatMap { f -> f.isins.map { it to f } }.toMap()
    return s.funds.map { f ->
      val n = byIsin[f.isin]
      val held = n?.let { nf -> holdings.firstOrNull { (_, t) -> (t["scheme_code"] as? JsonPrimitive)?.content == nf.code }?.first }
      Match(f, n?.code, n?.name ?: f.isin, held)
    }
  }

  /** Old terms with the statement's units on top. Units are true on the statement date (Holdings.view counts later SIPs at cost). */
  fun terms(old: JsonObject, m: Match, asOf: LocalDate, newHolding: Boolean): JsonObject = JsonObject(old + buildMap {
    m.code?.let { put("scheme_code", JsonPrimitive(it)) }
    put("units_micro", JsonPrimitive(m.fund.units.movePointRight(6).setScale(0, RoundingMode.DOWN).toLong()))
    put("units_on", JsonPrimitive(asOf.toString()))
    // An existing SIP already counts what went in. A new holding has no SIP, so the statement's cost is what went in.
    if (newHolding && m.fund.costPaise > 0) put("invested_before", JsonPrimitive(m.fund.costPaise))
  })
}
