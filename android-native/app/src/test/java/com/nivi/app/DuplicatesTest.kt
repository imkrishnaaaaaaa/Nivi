package com.nivi.app

import com.nivi.app.finance.DupFacts
import com.nivi.app.finance.Duplicates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DuplicatesTest {
  private val transport = UUID.randomUUID()
  private val food = UUID.randomUUID()
  private val upi = UUID.randomUUID()
  private val uber = UUID.randomUUID()
  private val hdfc = UUID.randomUUID()
  private fun at(h: Int, m: Int) = (h * 60L + m) * 60_000

  @Test fun smsAndRoundedManualEntryWarn() {
    val sms = DupFacts(9_763, at(11, 50), transport, upi, null, hdfc)
    val typed = DupFacts(9_800, at(11, 0), transport, upi, uber, null)
    // 35 amount + 21 time + 15 + 10 + 2.5 + 2.5
    assertEquals(86, Duplicates.score(sms, typed))
  }

  @Test fun twoTeasThreeHoursApartDoNotWarn() {
    val a = DupFacts(2_000, at(9, 0), food, upi, null, null)
    val b = DupFacts(2_000, at(12, 0), food, upi, null, null)
    assertTrue(Duplicates.score(a, b) < Duplicates.WARN_AT)
  }

  @Test fun doubleTapWarns() {
    val a = DupFacts(25_000, at(20, 1), food, upi, null, hdfc)
    assertEquals(100, Duplicates.score(a, a.copy(atMs = at(20, 2))))
  }

  @Test fun differentAmountOrDayIsNeverACopy() {
    val a = DupFacts(10_000, at(10, 0), food, upi, null, null)
    assertEquals(0, Duplicates.score(a, a.copy(amountPaise = 20_000)))
    assertEquals(0, Duplicates.score(a, a.copy(atMs = a.atMs + 2 * 86_400_000)))
  }

  @Test fun likelyCopyPicksHighestAboveThreshold() {
    val new = DupFacts(50_000, at(13, 0), food, upi, null, null)
    val far = new.copy(atMs = at(18, 0))
    val near = new.copy(atMs = at(13, 3))
    assertEquals(near, Duplicates.likelyCopy(new, listOf(far, near)) { it }?.first)
    assertNull(Duplicates.likelyCopy(new, listOf(far)) { it })
    assertNotNull(Duplicates.likelyCopy(new, listOf(near)) { it })
  }

  // A ₹500 spend and a ₹500 refund five minutes apart are two different movements of money.
  @Test fun incomeNeverMatchesSpending() {
    val spend = DupFacts(50_000, at(13, 0), food, upi, null, hdfc)
    val refund = DupFacts(50_000, at(13, 5), UUID.randomUUID(), null, null, hdfc, income = true)
    assertEquals(0, Duplicates.score(spend, refund))
  }
}
