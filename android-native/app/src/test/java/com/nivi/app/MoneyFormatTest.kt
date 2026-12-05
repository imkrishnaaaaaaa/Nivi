package com.nivi.app

import com.nivi.app.data.FinanceRepository
import com.nivi.app.ui.components.money
import com.nivi.app.ui.screens.cleanAmount
import org.junit.Assert.assertEquals
import org.junit.Test

/** The money paths that would cost the most if they broke: the server edge, typed input, and display. */
class MoneyFormatTest {
  @Test fun paiseToServerRupees() {
    assertEquals("123.45", FinanceRepository.rupees(12_345))
    assertEquals("0.05", FinanceRepository.rupees(5))
    assertEquals("100000.00", FinanceRepository.rupees(10_000_000))
  }

  // Goes through the real upload builder, since a helper test once passed while every upload sent "₹123".
  @Test fun uploadSendsRupeeNumberNotDisplayText() {
    val t = kotlinx.datetime.Instant.fromEpochMilliseconds(0)
    val e = com.nivi.app.data.local.entity.ExpenseEntity(
      java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), 12_345, com.nivi.app.domain.model.TransactionType.EXPENSE,
      java.util.UUID.randomUUID(), null, null, null, "", emptyList(), t, t, t, null, com.nivi.app.domain.model.SyncStatus.PENDING,
    )
    assertEquals("123.45", FinanceRepository.expenseJson(e, withAccount = true)["amount"]!!.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
  }

  @Test fun serverRupeesToPaise() {
    assertEquals(12_340L, FinanceRepository.paise("123.4"))
    assertEquals(12_345L, FinanceRepository.paise("123.45"))
    assertEquals(0L, FinanceRepository.paise(null))
  }

  @Test fun typedAmountFollowsTheKeypadRule() {
    assertEquals("1.99", cleanAmount("1.99", "1.9"))
    assertEquals("1.99", cleanAmount("1.999", "1.99"))          // a third paise digit is refused
    assertEquals("1234567", cleanAmount("1234567", "123456"))
    assertEquals("1234567", cleanAmount("12345678", "1234567"))  // an 8th rupee digit is refused
    assertEquals("12", cleanAmount("12a", "12"))
  }

  @Test fun displayUsesIndianGrouping() {
    assertEquals("₹1,07,713.59", money(10_771_359))
    assertEquals("₹500", money(50_000))
    assertEquals("-₹20", money(-2_000))
  }
}
