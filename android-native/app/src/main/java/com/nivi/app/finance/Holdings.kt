package com.nivi.app.finance

import com.nivi.app.finance.InvestmentMath.Payout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * What a holding is worth and when it pays, worked out from its terms each time. Nothing projected is stored.
 * Terms come from a JSON field that the web or an old app version may fill differently, so every key is optional.
 */
object Holdings {
  /** server is the value of holdings.type in migration 003. */
  enum class Kind(val server: String, val label: String) {
    FD("fd", "Fixed deposit"), RD("rd", "Recurring deposit"), BOND("bond", "Bond"), MF("mutual_fund", "Mutual fund SIP");
    companion object { fun of(server: String?) = entries.firstOrNull { it.server == server } }
  }

  /**
   * invested and value in paise. value is the amount at maturity, or the current value for a fund.
   * steps is a fund's money put in so far after each SIP date, for the growth chart.
   */
  data class View(
    val invested: Long, val value: Long, val schedule: List<Payout>, val next: Payout?, val nextSip: LocalDate? = null,
    val gain: Long? = null, val yearlyReturn: Double? = null, val steps: List<Pair<LocalDate, Long>> = emptyList(),
  )

  /**
   * All funds' money put in, added up on every SIP date. A fund with no SIP dates has no history,
   * so it counts in full from the first date.
   */
  fun fundPath(funds: List<View>): List<Pair<LocalDate, Long>> =
    funds.flatMap { v -> v.steps.map { it.first } }.distinct().sorted().map { d ->
      d to funds.sumOf { v -> if (v.steps.isEmpty()) v.invested else v.steps.lastOrNull { !it.first.isAfter(d) }?.second ?: 0L }
    }

  /** A payout the owner marked as received, from holding_transactions. */
  data class Received(val id: java.util.UUID, val date: LocalDate, val amountPaise: Long)
  /** One line of the payout list. received is null while it is only projected. */
  data class Row(val date: LocalDate, val amountPaise: Long, val received: Received?)

  /** A real payout within 7 days of a projected one replaces it. Real payouts far from any date still show. */
  fun rows(schedule: List<Payout>, real: List<Received>): List<Row> {
    val left = real.toMutableList()
    val hits = arrayOfNulls<Received>(schedule.size)
    fun gap(p: Payout, r: Received) = kotlin.math.abs(ChronoUnit.DAYS.between(p.date, r.date))
    // Same date first, so a payout marked from this list never moves to a neighbour a few days away.
    schedule.forEachIndexed { i, p -> left.firstOrNull { it.date == p.date }?.let { hits[i] = it; left.remove(it) } }
    schedule.forEachIndexed { i, p ->
      if (hits[i] == null) left.filter { gap(p, it) <= 7 }.minByOrNull { gap(p, it) }?.let { hits[i] = it; left.remove(it) }
    }
    val out = schedule.mapIndexed { i, p -> hits[i]?.let { Row(it.date, it.amountPaise, it) } ?: Row(p.date, p.interestPaise + p.principalPaise, null) }
    return (out + left.map { Row(it.date, it.amountPaise, it) }).sortedBy { it.date }
  }

  /**
   * One payout in the owner's own list, for bonds and FDs that do not pay the textbook way.
   * interestPaise null means worked out by the app: the usual interest for one period,
   * cut down in step with the principal already paid back.
   */
  data class PlanRow(val date: LocalDate, val principalPaise: Long, val interestPaise: Long?)

  /** The owner's list from terms, or null when there is none and the calculated list applies. */
  fun readPlan(t: JsonObject): List<PlanRow>? = (t["payouts"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { e ->
    val o = e as? JsonObject ?: return@mapNotNull null
    val date = o.date("date") ?: return@mapNotNull null
    val principal = (o["principal"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
    PlanRow(date, principal, (o["interest"] as? JsonPrimitive)?.longOrNull)
  }

  fun planJson(rows: List<PlanRow>) = kotlinx.serialization.json.JsonArray(rows.sortedBy { it.date }.map { r ->
    JsonObject(buildMap {
      put("date", JsonPrimitive(r.date.toString())); put("principal", JsonPrimitive(r.principalPaise))
      r.interestPaise?.let { put("interest", JsonPrimitive(it)) }
    })
  })

  /** The calculated list as a starting point for editing, every interest left to the app. */
  fun startPlan(schedule: List<Payout>) = schedule.map { PlanRow(it.date, it.principalPaise, null) }

  /** Why the list can not be saved, or null when it can. One payout a day, since a day is how a received payout is matched. */
  fun planProblem(rows: List<PlanRow>): String? {
    if (rows.isEmpty()) return "Add a payout, or reset to the calculated list."
    val twice = rows.groupBy { it.date }.entries.firstOrNull { it.value.size > 1 }?.key ?: return null
    return "Two payouts are on ${twice.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy"))}. Keep one."
  }

  /** perPeriod is one period's interest on the full principal. Each auto row earns it on what is still owed before that row. */
  fun planned(rows: List<PlanRow>, perPeriod: Long, principal: Long): List<Payout> {
    var paidBack = 0L
    return rows.sortedBy { it.date }.map { r ->
      val left = (principal - paidBack).coerceAtLeast(0)
      val interest = r.interestPaise ?: if (principal <= 0) perPeriod else
        java.math.BigDecimal(perPeriod).multiply(java.math.BigDecimal(left))
          .divide(java.math.BigDecimal(principal), 0, java.math.RoundingMode.HALF_EVEN).toLong()
      paidBack += r.principalPaise
      Payout(r.date, interest, r.principalPaise)
    }
  }

  private fun JsonObject.long(k: String) = (this[k] as? JsonPrimitive)?.longOrNull ?: 0L
  private fun JsonObject.int(k: String, default: Int = 0) = (this[k] as? JsonPrimitive)?.intOrNull ?: default
  private fun JsonObject.date(k: String) = (this[k] as? JsonPrimitive)?.content?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

  fun view(kind: Kind, t: JsonObject, today: LocalDate, nav: java.math.BigDecimal? = null): View {
    val schedule: List<Payout>
    val invested: Long
    var value: Long
    var nextSip: LocalDate? = null
    var gain: Long? = null
    var yearly: Double? = null
    var steps: List<Pair<LocalDate, Long>> = emptyList()
    val plan = readPlan(t)
    // The owner's own list wins over the calculated one. Its auto interest builds on the calculated period.
    fun own(calc: List<Payout>) = plan?.let { planned(it, calc.firstOrNull()?.interestPaise ?: 0, calc.sumOf { p -> p.principalPaise }) } ?: calc
    when (kind) {
      Kind.FD -> {
        invested = t.long("principal")
        val start = t.date("start_date"); val end = t.date("maturity_date")
        val perYear = t.int("payout_per_year")
        schedule = own(when {
          start == null || end == null || invested <= 0 -> emptyList()
          perYear in listOf(1, 2, 4, 12) -> InvestmentMath.fdPayouts(invested, t.int("rate_bps"), perYear, start, end)
          else -> {
            val atEnd = InvestmentMath.fdMaturity(invested, t.int("rate_bps"), t.int("compounding", 4), start, end)
            listOf(Payout(end, atEnd - invested, invested))
          }
        })
        value = invested + schedule.sumOf { it.interestPaise }
      }
      Kind.RD -> {
        val each = t.long("instalment"); val months = t.int("months"); val start = t.date("start_date")
        val paid = if (start == null) 0 else (ChronoUnit.MONTHS.between(start, today) + 1).coerceIn(0, months.toLong()).toInt()
        invested = each * paid
        schedule = own(if (start == null || months <= 0 || each <= 0) emptyList() else {
          val atEnd = InvestmentMath.rdMaturity(each, t.int("rate_bps"), months)
          listOf(Payout(start.plusMonths(months.toLong()), atEnd - each * months, each * months))
        })
        value = schedule.sumOf { it.interestPaise + it.principalPaise }
      }
      Kind.BOND -> {
        val face = t.long("face_value"); val units = t.int("units"); val perYear = t.int("coupon_per_year", 12)
        val first = t.date("first_coupon_date"); val end = t.date("maturity_date")
        invested = t.long("purchase_price").takeIf { it > 0 } ?: (face * units)
        schedule = own(if (first == null || end == null || face <= 0 || units <= 0 || perYear !in listOf(1, 2, 4, 12)) emptyList()
          else InvestmentMath.bondPayouts(face, units, t.int("coupon_bps"), perYear, first, end))
        value = schedule.sumOf { it.interestPaise + it.principalPaise }
      }
      Kind.MF -> {
        val each = t.long("sip_amount"); val start = t.date("sip_start_date")
        // Count from the start each time, so a 31st start day does not drift to the 28th after February.
        val debits = if (start == null || each <= 0) emptyList()
          else generateSequence(0L) { it + 1 }.map { start.plusMonths(it) }.takeWhile { !it.isAfter(today) }.toList()
        invested = t.long("invested_before") + each * debits.size
        steps = debits.mapIndexed { i, d -> d to t.long("invested_before") + each * (i + 1) }
        if (start != null && each > 0) nextSip = start.plusMonths(debits.size.toLong())
        schedule = emptyList()
        // Units times today's NAV first, then the value the owner typed, then what went in.
        // SIPs after the units were typed bought units we do not know, so they count at cost.
        val units = t.long("units_micro"); val unitsOn = t.date("units_on")
        val fromUnits = if (units > 0 && nav != null) java.math.BigDecimal.valueOf(units, 6).multiply(nav).movePointRight(2)
          .setScale(0, java.math.RoundingMode.HALF_EVEN).toLong() + each * debits.count { unitsOn != null && it.isAfter(unitsOn) } else 0L
        val typed = t.long("current_value")
        value = fromUnits.takeIf { it > 0 } ?: typed.takeIf { it > 0 } ?: invested
        // With neither a price nor a typed value, value is only a stand-in, so there is no gain to show.
        gain = if (fromUnits > 0 || typed > 0) value - invested else null
        // Under a year, a yearly rate turns small gains into silly numbers. Money put in before the SIP has
        // no dates, so a rate from the SIP debits alone would be wrong.
        if (gain != null && debits.isNotEmpty() && ChronoUnit.DAYS.between(debits.first(), today) >= 365 && t.long("invested_before") == 0L)
          yearly = InvestmentMath.xirr(debits.map { it to -each } + (today to value))
      }
    }
    return View(invested, value, schedule, schedule.firstOrNull { !it.date.isBefore(today) }, nextSip, gain, yearly, steps)
  }
}
