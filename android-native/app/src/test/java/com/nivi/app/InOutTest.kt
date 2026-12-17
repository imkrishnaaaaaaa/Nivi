package com.nivi.app

import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import com.nivi.app.finance.Catalog
import com.nivi.app.finance.InOut
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

class InOutTest {
  private val zone = ZoneId.of("Asia/Kolkata")
  private val nov = YearMonth.of(2026, 11)
  private fun row(paise: Long, type: TransactionType, day: Int = 10): ExpenseEntity {
    val t = Instant.fromEpochMilliseconds(nov.atDay(day).atStartOfDay(zone).plusHours(12).toInstant().toEpochMilli())
    return ExpenseEntity(UUID.randomUUID(), UUID.randomUUID(), paise, type, UUID.randomUUID(), null, null, null, "", emptyList(), t, t, t, null, SyncStatus.SYNCED)
  }

  @Test fun monthsSplitsInAndOut() {
    val m = InOut.months(listOf(row(5_000_000, TransactionType.INCOME), row(3_000_000, TransactionType.EXPENSE)), nov, 6, zone).last()
    assertEquals(nov, m.month)
    assertEquals(5_000_000, m.inPaise)
    assertEquals(3_000_000, m.outPaise)
    assertEquals(2_000_000, m.saved)
    assertEquals(40, m.rate)
  }

  // A friend paying back is money in, but not earnings, so the savings rate does not jump.
  @Test fun paidBackIsNotIncome() {
    val back = row(50_000, TransactionType.INCOME).copy(tags = listOf("paidback"))
    val m = InOut.months(listOf(row(5_000_000, TransactionType.INCOME), back), nov, 6, zone).last()
    assertEquals(5_000_000, m.inPaise)
  }

  @Test fun transfersCountNowhere() {
    val m = InOut.months(listOf(row(900_000, TransactionType.TRANSFER)), nov, 6, zone).last()
    assertEquals(0, m.inPaise)
    assertEquals(0, m.outPaise)
  }

  @Test fun savingsRateNullWithoutIncome() {
    val list = InOut.months(listOf(row(100_000, TransactionType.EXPENSE)), nov, 6, zone)
    assertEquals(6, list.size)
    assertEquals(nov.minusMonths(5), list.first().month)
    assertNull(list.last().rate)
  }

  @Test fun incomeDefaultsSkipTakenNames() {
    val names = Catalog.incomeDefaults(listOf("other", "GIFT"))
    assertEquals(8, names.size)
    assertEquals("Salary", names.first())
  }
}
