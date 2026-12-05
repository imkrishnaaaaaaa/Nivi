package com.nivi.app

import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import com.nivi.app.ui.screens.Range
import com.nivi.app.ui.screens.SearchFilters
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class SearchFiltersTest {
  private val food = UUID.randomUUID(); private val travel = UUID.randomUUID(); private val hdfc = UUID.randomUUID()
  private val today = LocalDate.of(2026, 11, 26)
  private fun expense(paise: Long, cat: UUID, acct: UUID? = null): ExpenseEntity {
    val t = Instant.fromEpochMilliseconds(0)
    return ExpenseEntity(UUID.randomUUID(), UUID.randomUUID(), paise, TransactionType.EXPENSE, cat, null, null, acct, "", emptyList(), t, t, t, null, SyncStatus.SYNCED)
  }

  @Test fun defaultsShowThisMonthOnly() {
    val f = SearchFilters()
    assertTrue(f.matches(expense(100, food), today.withDayOfMonth(1), today))
    assertFalse(f.matches(expense(100, food), today.minusMonths(1), today))
    assertEquals(0, f.active)
  }

  @Test fun customRangeIncludesBothEnds() {
    val f = SearchFilters(range = Range.CUSTOM, from = LocalDate.of(2026, 10, 1), to = LocalDate.of(2026, 10, 31))
    assertTrue(f.matches(expense(100, food), LocalDate.of(2026, 10, 1), today))
    assertTrue(f.matches(expense(100, food), LocalDate.of(2026, 10, 31), today))
    assertFalse(f.matches(expense(100, food), LocalDate.of(2026, 11, 1), today))
  }

  @Test fun pickedSetsAreAnyOfAndCombineWithAmount() {
    val f = SearchFilters(range = Range.ALL, categories = setOf(food, travel), accounts = setOf(hdfc), minPaise = 10_000, maxPaise = 50_000)
    assertTrue(f.matches(expense(20_000, travel, hdfc), today, today))
    assertFalse(f.matches(expense(20_000, travel, null), today, today))   // account not picked
    assertFalse(f.matches(expense(60_000, food, hdfc), today, today))     // above the max
    assertEquals(4, f.active)
  }
}
