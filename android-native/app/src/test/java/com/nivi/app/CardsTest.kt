package com.nivi.app

import com.nivi.app.finance.Cards
import com.nivi.app.finance.Cards.Benefits
import com.nivi.app.finance.Cards.Milestone
import com.nivi.app.finance.Cards.Reward
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class CardsTest {
  private val today = LocalDate.of(2026, 12, 2)

  @Test fun badTextReadsAsEmpty() {
    assertEquals(Benefits(), Cards.parse("not json"))
    assertEquals(Benefits(), Cards.parse(null))
    // A field the app does not know yet, from the web or a newer app, must not break reading.
    assertEquals(500, Cards.parse("""{"baseBps":500,"future":"x"}""").baseBps)
  }

  @Test fun writeThenParseKeepsEverything() {
    val b = Benefits("rupay", 100, listOf(Reward("Swiggy", 500)), 4200, 25, 50_000, 10_000_000, 3, 2, 1, "2026-Q4",
      listOf(Milestone(5_000_000, "Voucher 1,000")))
    assertEquals(b, Cards.parse(Cards.write(b)))
  }

  @Test fun cardYearStartsOnRenewal() {
    assertEquals(LocalDate.of(2026, 3, 1), Cards.yearStart(3, today))
    assertEquals(LocalDate.of(2026, 3, 1), Cards.yearStart(3, LocalDate.of(2027, 2, 28)))
    assertEquals(LocalDate.of(2027, 3, 1), Cards.yearStart(3, LocalDate.of(2027, 3, 1)))
  }

  @Test fun feeWaiverShowsWhatIsLeft() {
    val w = Cards.waiver(Benefits(fee = 50_000, waiverSpend = 10_000_000, renewalMonth = 3), 8_000_000, today)!!
    assertEquals(2_000_000, w.left)
    assertEquals(LocalDate.of(2027, 2, 28), w.by)
  }

  @Test fun feeWaivedWhenTargetMet() {
    assertEquals(0L, Cards.waiver(Benefits(fee = 50_000, waiverSpend = 10_000_000, renewalMonth = 3), 12_000_000, today)!!.left)
    // No fee or no target: nothing to show.
    assertNull(Cards.waiver(Benefits(fee = 0, waiverSpend = 10_000_000, renewalMonth = 3), 0, today))
    assertNull(Cards.waiver(Benefits(fee = 50_000, waiverSpend = 0, renewalMonth = 3), 0, today))
  }

  @Test fun bestCardPicksHighestRate() {
    val a = UUID.randomUUID(); val b = UUID.randomUUID()
    val cards = listOf(a to Benefits(baseBps = 100, rewards = listOf(Reward("swiggy", 500))), b to Benefits(baseBps = 150))
    assertEquals(a to 500, Cards.best(cards, "Food Swiggy order"))
    assertEquals(b to 150, Cards.best(cards, "Fuel"))
  }

  @Test fun noTipWithoutBenefits() {
    assertNull(Cards.best(listOf(UUID.randomUUID() to Benefits()), "Food"))
    assertNull(Cards.best(emptyList(), "Food"))
  }

  @Test fun loungeResetsEachQuarter() {
    val b = Benefits(loungePerQuarter = 2, loungeUsed = 1, loungeQuarter = "2026-Q4")
    assertEquals(1, Cards.loungeUsed(b, today))
    assertEquals(0, Cards.loungeUsed(b, LocalDate.of(2027, 1, 1)))
    assertEquals("2027-Q1", Cards.quarter(LocalDate.of(2027, 3, 31)))
  }

  @Test fun nextMilestoneIsFirstNotReached() {
    val b = Benefits(milestones = listOf(Milestone(10_000_000, "Big"), Milestone(5_000_000, "Small")))
    assertEquals(Milestone(10_000_000, "Big") to 4_000_000L, Cards.nextMilestone(b, 6_000_000))
    assertNull(Cards.nextMilestone(b, 10_000_000))
  }
}
