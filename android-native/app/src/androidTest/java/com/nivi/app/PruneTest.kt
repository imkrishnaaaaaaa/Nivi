package com.nivi.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.local.entity.BookEntity
import com.nivi.app.data.local.entity.CategoryEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** A sync cleanup must skip what it cannot delete, not stop the whole sync. */
@RunWith(AndroidJUnit4::class)
class PruneTest {
  @Test fun pruneKeepsCategoryAnUnsentExpenseStillUses() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build()
    val dao = db.mirrorDao()
    val t = Instant.fromEpochMilliseconds(0)
    val book = UUID.randomUUID()
    val kept = UUID.randomUUID()
    val goneOnWeb = UUID.randomUUID()
    val unused = UUID.randomUUID()
    dao.upsertBooks(listOf(BookEntity(book, UUID.randomUUID(), "Personal", t, t, null)))
    dao.upsertCategories(listOf(kept, goneOnWeb, unused).map { CategoryEntity(it, book, it.toString(), null, 0, t, t, null) })
    // Logged offline in a category the web deleted meanwhile, so its upload failed.
    dao.upsertExpenses(listOf(ExpenseEntity(UUID.randomUUID(), book, 15_000, TransactionType.EXPENSE, goneOnWeb, null, null, null, "", emptyList(), t, t, t, null, SyncStatus.FAILED)))

    dao.pruneCategories(book, listOf(kept))

    assertEquals(setOf(kept, goneOnWeb), dao.categories(book).first().map { it.id }.toSet())
    db.close()
  }
}
