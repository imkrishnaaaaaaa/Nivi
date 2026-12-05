package com.nivi.app

import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import com.nivi.app.finance.Catalog
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class CatalogTest {
  private fun expense(tags: List<String>, notes: String): ExpenseEntity {
    val t = Instant.fromEpochMilliseconds(0)
    return ExpenseEntity(UUID.randomUUID(), UUID.randomUUID(), 100, TransactionType.EXPENSE, UUID.randomUUID(), null, null, null, notes, tags, t, t, t, null, SyncStatus.SYNCED)
  }

  @Test fun byUseOrdersMostUsedFirstAndKeepsTies() {
    val a = UUID.randomUUID(); val b = UUID.randomUUID(); val c = UUID.randomUUID()
    assertEquals(listOf(b, a, c), Catalog.byUse(listOf(a, b, c), { it }, mapOf(a to 1, b to 5, c to 1)))
  }

  @Test fun mergeTagsLowercasesAndDedupes() {
    assertEquals(listOf("online", "weekend"), Catalog.mergeTags(listOf("weekend"), listOf("Online", "weekend", " ")))
  }

  @Test fun keptTagsDropsOldNoteTagsOnly() {
    assertEquals(listOf("online", "upi"), Catalog.keptTags(listOf("online", "upi", "weekend"), "Movie #weekend"))
  }

  @Test fun tagChoicesShowsTypedHashtagsOnly() {
    val list = listOf(expense(listOf("upi", "trip"), "Goa #trip"), expense(listOf("upi", "trip"), "Goa #trip"), expense(listOf("food"), "lunch"))
    assertEquals(listOf("online", "offline", "trip"), Catalog.tagChoices(list))
  }

  @Test fun nameProblemChecksWholeBookForSubcategories() {
    assertEquals("Already used in Transport", Catalog.nameProblem("Others", mapOf("others" to "Transport")))
  }

  @Test fun nameProblemAllowsSameNameOnRename() {
    val taken = mapOf("cab" to "Transport")
    assertNull(Catalog.nameProblem("Cab", taken, self = "Cab"))
    assertEquals("Enter a name", Catalog.nameProblem("  ", taken))
  }

  @Test fun suggestionsSkipTakenNames() {
    assertEquals("Fuel", Catalog.suggestions("Transport", listOf("cab")).first())
  }
}
