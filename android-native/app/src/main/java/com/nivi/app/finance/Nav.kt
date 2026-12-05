package com.nivi.app.finance

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Reads AMFI's daily NAVAll.txt. A fund line is code;isin;isin;name;nav;date, or with plan;option after the name
 * (the layout on 2026-12-02). NAV and date are always the last two parts. Every other line is skipped.
 */
object Nav {
  /** isins are the fund's ISIN codes (growth and reinvest), used to match a CAS statement. */
  data class Fund(val code: String, val name: String, val nav: BigDecimal, val date: LocalDate, val isins: List<String> = emptyList())

  // AMFI writes dates like 01-Dec-2026. English month names, whatever the phone's language.
  private val day = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)

  fun parse(text: String): Map<String, Fund> = text.lineSequence().mapNotNull { line ->
    val p = line.split(';')
    if (p.size < 6) return@mapNotNull null
    val nav = p[p.size - 2].trim().toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return@mapNotNull null
    val date = runCatching { LocalDate.parse(p.last().trim(), day) }.getOrNull() ?: return@mapNotNull null
    // Plan and option tell Direct from Regular and Growth from IDCW, so they join the name.
    Fund(p[0].trim(), p.subList(3, p.size - 2).map { it.trim() }.filter { it.isNotEmpty() && it != "-" }.joinToString(" - "), nav, date,
      listOf(p[1], p[2]).map { it.trim() }.filter { it.length == 12 })
  }.associateBy { it.code }

  /** Every word of the query must appear in the name, any case. */
  fun search(funds: Collection<Fund>, query: String, limit: Int = 5): List<Fund> {
    val words = query.split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    // Runs on every key over about 14,000 funds, so it compares in place instead of copying each name.
    return funds.asSequence().filter { f -> words.all { f.name.contains(it, ignoreCase = true) } }.take(limit).toList()
  }
}
