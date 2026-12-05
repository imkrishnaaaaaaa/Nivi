package com.nivi.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nivi.app.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The phone may hold rows not yet uploaded, so every version bump must keep them. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
  private val name = "migration-test.db"

  @get:Rule
  val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

  @Test fun migrate2To3KeepsRowsAndAddsKind() {
    helper.createDatabase(name, 2).use { db ->
      db.execSQL("INSERT INTO books (id, user_id, name, created_at, updated_at, sync_status) VALUES ('b1', 'u1', 'Personal', 0, 0, 'SYNCED')")
      db.execSQL("INSERT INTO categories (id, book_id, name, sort, created_at, updated_at, sync_status) VALUES ('c1', 'b1', 'Food', 0, 0, 0, 'SYNCED')")
    }
    helper.runMigrationsAndValidate(name, 3, true).use { db ->
      db.query("SELECT name, kind FROM categories").use { c ->
        c.moveToFirst()
        assertEquals("Food", c.getString(0))
        assertEquals("expense", c.getString(1))
      }
    }
  }

  @Test fun migrate3To4KeepsRows() {
    helper.createDatabase(name, 3).use { db ->
      db.execSQL("INSERT INTO books (id, user_id, name, created_at, updated_at, sync_status) VALUES ('b1', 'u1', 'Personal', 0, 0, 'SYNCED')")
      db.execSQL("INSERT INTO categories (id, book_id, name, sort, created_at, updated_at, sync_status, kind) VALUES ('c1', 'b1', 'Food', 0, 0, 0, 'SYNCED', 'expense')")
      db.execSQL("INSERT INTO expenses (id, book_id, amount, type, category_id, notes, tags, spent_at, created_at, updated_at, sync_status) VALUES ('e1', 'b1', 15000, 'EXPENSE', 'c1', 'chai', '[]', 0, 0, 0, 'PENDING')")
    }
    helper.runMigrationsAndValidate(name, 4, true).use { db ->
      db.query("SELECT amount, sync_status, to_account_id FROM expenses").use { c ->
        c.moveToFirst()
        assertEquals(15000, c.getInt(0))
        assertEquals("PENDING", c.getString(1))
        assertEquals(true, c.isNull(2))
      }
    }
  }

  @Test fun migrate4To5KeepsRowsAndAddsHoldings() {
    helper.createDatabase(name, 4).use { db ->
      db.execSQL("INSERT INTO books (id, user_id, name, created_at, updated_at, sync_status) VALUES ('b1', 'u1', 'Personal', 0, 0, 'SYNCED')")
      db.execSQL("INSERT INTO categories (id, book_id, name, sort, created_at, updated_at, sync_status, kind) VALUES ('c1', 'b1', 'Food', 0, 0, 0, 'SYNCED', 'expense')")
      db.execSQL("INSERT INTO expenses (id, book_id, amount, type, category_id, notes, tags, spent_at, created_at, updated_at, sync_status) VALUES ('e1', 'b1', 15000, 'EXPENSE', 'c1', 'chai', '[]', 0, 0, 0, 'PENDING')")
    }
    helper.runMigrationsAndValidate(name, 5, true).use { db ->
      db.query("SELECT COUNT(*) FROM expenses").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
      db.query("SELECT COUNT(*) FROM holdings").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }
  }

  @Test fun migrate5To6KeepsRows() {
    helper.createDatabase(name, 5).use { db ->
      db.execSQL("INSERT INTO books (id, user_id, name, created_at, updated_at, sync_status) VALUES ('b1', 'u1', 'Personal', 0, 0, 'SYNCED')")
      db.execSQL("INSERT INTO holdings (id, book_id, type, name, status, terms, notes, created_at, updated_at, sync_status) VALUES ('h1', 'b1', 'fd', 'HDFC FD', 'active', '{}', '', 0, 0, 'PENDING')")
    }
    helper.runMigrationsAndValidate(name, 6, true).use { db ->
      db.query("SELECT name, sync_status FROM holdings").use { c -> c.moveToFirst(); assertEquals("HDFC FD", c.getString(0)); assertEquals("PENDING", c.getString(1)) }
      db.query("SELECT COUNT(*) FROM holding_transactions").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }
  }
}
