package com.nivi.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nivi.app.data.Backup
import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.local.entity.BookEntity
import com.nivi.app.data.local.entity.CategoryEntity
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class BackupTest {
  @Test fun dumpHoldsEveryTableAndRow() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build()
    val t = Instant.fromEpochMilliseconds(0)
    val book = UUID.randomUUID()
    db.mirrorDao().upsertBooks(listOf(BookEntity(book, UUID.randomUUID(), "Personal", t, t, null)))
    db.mirrorDao().upsertCategories(listOf(CategoryEntity(UUID.randomUUID(), book, "Food", null, 0, t, t, null)))

    val tables = Json.parseToJsonElement(Backup.dump(db)).jsonObject["tables"]!!.jsonObject

    assertEquals("Food", tables["categories"]!!.jsonArray.single().jsonObject["name"]!!.jsonPrimitive.content)
    assertEquals(1, tables["books"]!!.jsonArray.size)
    // Room's own bookkeeping is not user data.
    assertFalse("room_master_table" in tables)
    db.close()
  }
}
