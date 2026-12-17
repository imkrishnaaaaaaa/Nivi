package com.nivi.app.finance

import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.TransactionType
import java.time.YearMonth
import java.time.ZoneId

data class MonthInOut(val month: YearMonth, val inPaise: Long, val outPaise: Long) {
  val saved: Long get() = inPaise - outPaise
  /** Share of income kept. Null with no income, so the screen never shows a made up percent. */
  val rate: Int? get() = if (inPaise == 0L) null else (saved * 100 / inPaise).toInt()
}

/** Income that is earnings. Money a friend paid back (tag "paidback") moves the balance but is left out. */
fun isEarning(e: ExpenseEntity) = e.type == TransactionType.INCOME && "paidback" !in e.tags

object InOut {
  /** The last `count` months, oldest first. Transfers move money between own accounts, so they count nowhere. */
  fun months(rows: List<ExpenseEntity>, last: YearMonth, count: Int = 6, zone: ZoneId): List<MonthInOut> {
    val byMonth = rows.groupBy { YearMonth.from(java.time.Instant.ofEpochMilli(it.spentAt.toEpochMilliseconds()).atZone(zone)) }
    return (count - 1 downTo 0).map { back ->
      val m = last.minusMonths(back.toLong())
      val list = byMonth[m].orEmpty()
      MonthInOut(m, list.filter(::isEarning).sumOf { it.amount }, list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount })
    }
  }
}
