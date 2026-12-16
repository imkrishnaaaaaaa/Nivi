package com.nivi.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nivi.app.data.FinanceRepository
import com.nivi.app.data.MoneyStore
import com.nivi.app.data.SyncState
import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.local.entity.BookEntity
import com.nivi.app.data.local.entity.CreditScoreEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.data.remote.Supabase
import com.nivi.app.data.session.Session
import com.nivi.app.data.session.SessionStore
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import com.nivi.app.work.Notifier
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Runs the real sync code against a small in-memory copy of the Supabase REST API.
 * Demo mode never talks to a server, so these are the only checks of the upload and pull paths.
 */
@RunWith(AndroidJUnit4::class)
class SyncTest {
  /** Tables of rows, plus rules that refuse a row the way Postgres would. */
  class FakeServer {
    val tables = mutableMapOf<String, MutableList<JsonObject>>()
    var refuse: (table: String, row: JsonObject) -> HttpStatusCode? = { _, _ -> null }
    /** Runs while a delete request is on its way, to act out a tap that lands mid-upload. */
    var onDelete: (table: String) -> Unit = {}
    fun rows(t: String) = tables.getOrPut(t) { mutableListOf() }

    private fun eqFilters(params: List<Pair<String, String>>) =
      params.filter { it.second.startsWith("eq.") }.map { it.first to it.second.removePrefix("eq.") }
    private fun JsonObject.matches(f: List<Pair<String, String>>) = f.all { (k, v) -> (this[k] as? JsonPrimitive)?.content == v }

    val engine = MockEngine { req ->
      val path = req.url.encodedPath
      val json = headersOf(HttpHeaders.ContentType, "application/json")
      if (!path.startsWith("/rest/v1/")) return@MockEngine respond("{}", HttpStatusCode.OK, json)
      val table = path.removePrefix("/rest/v1/")
      val params = req.url.parameters.entries().flatMap { e -> e.value.map { e.key to it } }
      val f = eqFilters(params)
      val body = (req.body as? TextContent)?.text
      when (req.method) {
        HttpMethod.Get -> {
          val offset = params.firstOrNull { it.first == "offset" }?.second?.toInt() ?: 0
          val out = if (offset > 0) emptyList() else rows(table).filter { it.matches(f) }
          respond(JsonArray(out).toString(), HttpStatusCode.OK, json)
        }
        HttpMethod.Post -> {
          val incoming = Json.parseToJsonElement(body!!) as JsonArray
          for (r in incoming.map { it.jsonObject }) {
            refuse(table, r)?.let { return@MockEngine respond("""{"message":"refused"}""", it, json) }
          }
          for (r in incoming.map { it.jsonObject }) {
            rows(table).removeAll { it["id"] == r["id"] }; rows(table) += r
          }
          respond(incoming.toString(), HttpStatusCode.Created, json)
        }
        HttpMethod.Patch -> {
          val change = Json.parseToJsonElement(body!!).jsonObject
          val list = rows(table)
          list.indices.filter { list[it].matches(f) }.forEach { i -> list[i] = JsonObject(list[i] + change) }
          respond("", HttpStatusCode.NoContent)
        }
        HttpMethod.Delete -> { onDelete(table); rows(table).removeAll { it.matches(f) }; respond("", HttpStatusCode.NoContent) }
        else -> respond("", HttpStatusCode.MethodNotAllowed)
      }
    }
  }

  private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
  private lateinit var db: AppDatabase
  private lateinit var server: FakeServer
  private lateinit var store: SessionStore
  private lateinit var money: MoneyStore
  private lateinit var repo: FinanceRepository
  private lateinit var scope: CoroutineScope
  private val book = UUID.randomUUID()
  private val food = UUID.randomUUID()

  @Before fun setUp() {
    db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
    server = FakeServer()
    store = SessionStore(ctx)
    store.save(Session("token", "refresh", Long.MAX_VALUE / 2, UUID.randomUUID().toString(), "test@example.com", bookId = book.toString()))
    val api = Supabase(store, server.engine)
    money = MoneyStore(db, api, store, Notifier(ctx))
    // A cancelled scope never starts the background sync a save asks for, so each test runs sync itself.
    scope = CoroutineScope(kotlinx.coroutines.Job().also { it.cancel() })
    repo = FinanceRepository(db, api, store, scope, money)
    server.rows("categories") += cat(food, "Food")
    // Postgres refuses text in a numeric column, and a row whose category is gone.
    server.refuse = { t, r ->
      when {
        t == "expenses" && r["amount"]!!.jsonPrimitive.content.toBigDecimalOrNull() == null -> HttpStatusCode.BadRequest
        t == "expenses" && server.rows("categories").none { it["id"] == r["category_id"] } -> HttpStatusCode.Conflict
        else -> null
      }
    }
    runBlocking { repo.sync() }
  }

  @After fun tearDown() { scope.cancel(); store.save(null); db.close() }

  private fun cat(id: UUID, name: String) = JsonObject(mapOf(
    "id" to JsonPrimitive(id.toString()), "book_id" to JsonPrimitive(book.toString()), "name" to JsonPrimitive(name),
    "sort" to JsonPrimitive(0), "kind" to JsonPrimitive("expense"),
  ))

  private suspend fun spend(paise: Long, note: String = "", category: UUID = food): UUID {
    val id = UUID.randomUUID()
    repo.saveExpense(id, paise, category, null, null, note, Clock.System.now())
    return id
  }

  private suspend fun status(id: UUID) = db.mirrorDao().expense(id)!!.syncStatus

  @Test fun uploadSendsAmountAsNumber() = runBlocking {
    val id = spend(12_345)
    repo.sync()
    assertEquals("123.45", server.rows("expenses").single()["amount"]!!.jsonPrimitive.content)
    assertEquals(SyncStatus.SYNCED, status(id))
  }

  @Test fun oneRefusedExpenseDoesNotStopTheOthers() = runBlocking {
    val old = server.refuse
    server.refuse = { t, r -> if (r["notes"]?.jsonPrimitive?.content == "bad") HttpStatusCode.BadRequest else old(t, r) }
    val bad = spend(100, "bad")
    val good = spend(200, "good")
    repo.sync()
    assertEquals(SyncStatus.FAILED, status(bad))
    assertEquals(SyncStatus.SYNCED, status(good))
    assertEquals(SyncState.Failed("1 expense could not upload"), repo.syncState.value)
  }

  @Test fun categoryDeletedOnWebDoesNotStopSync() = runBlocking {
    val health = UUID.randomUUID()
    server.rows("categories") += cat(health, "Health")
    repo.sync()
    server.rows("categories").removeAll { it["id"]!!.jsonPrimitive.content == health.toString() }
    val id = spend(500, category = health)
    repo.sync()
    assertEquals(SyncStatus.FAILED, status(id))
    assertEquals(SyncState.Failed("1 expense could not upload"), repo.syncState.value)
  }

  @Test fun webDeleteRemovesSyncedRowFromPhone() = runBlocking {
    val id = spend(700)
    repo.sync()
    server.rows("expenses").clear()
    repo.sync()
    assertEquals(null, db.mirrorDao().expense(id))
  }

  private fun onServer(table: String, id: UUID) = server.rows(table).any { it["id"]?.jsonPrimitive?.content == id.toString() }

  @Test fun undoBeforeUploadKeepsExpense() = runBlocking {
    val id = spend(700)
    repo.sync()
    val e = db.mirrorDao().expense(id)!!
    repo.deleteExpense(id)
    repo.restoreExpense(e)
    repo.sync()
    assertTrue(onServer("expenses", id))
    assertEquals(SyncStatus.SYNCED, status(id))
    assertEquals(null, db.mirrorDao().expense(id)!!.deletedAt)
  }

  @Test fun undoAfterServerDeleteUploadsExpenseAgain() = runBlocking {
    val id = spend(700)
    repo.sync()
    val e = db.mirrorDao().expense(id)!!
    repo.deleteExpense(id)
    repo.sync()
    assertEquals(false, onServer("expenses", id))
    repo.restoreExpense(e)
    repo.sync()
    assertTrue(onServer("expenses", id))
    assertEquals(SyncStatus.SYNCED, status(id))
    // A later pull must not take it away again.
    repo.sync()
    assertEquals(null, db.mirrorDao().expense(id)!!.deletedAt)
  }

  @Test fun undoDuringDeleteUploadKeepsExpense() = runBlocking {
    val id = spend(700)
    repo.sync()
    val e = db.mirrorDao().expense(id)!!
    repo.deleteExpense(id)
    server.onDelete = { t -> if (t == "expenses") runBlocking { repo.restoreExpense(e) } }
    repo.sync()
    server.onDelete = {}
    assertEquals(null, db.mirrorDao().expense(id)!!.deletedAt)
    repo.sync()
    assertTrue(onServer("expenses", id))
    assertEquals(SyncStatus.SYNCED, status(id))
  }

  @Test fun undoAfterServerDeleteUploadsScoreAgain() = runBlocking {
    money.addScore(760, "CIBIL", Clock.System.now(), "")
    repo.sync()
    val s = db.localDao().scoresWith(book, SyncStatus.SYNCED).single()
    money.deleteScore(s)
    repo.sync()
    assertEquals(false, onServer("credit_scores", s.id))
    money.restoreScore(s)
    repo.sync()
    repo.sync()
    assertTrue(onServer("credit_scores", s.id))
    assertEquals(null, db.localDao().score(s.id)!!.deletedAt)
  }

  @Test fun undoAfterServerDeleteUploadsNoteAgain() = runBlocking {
    money.notify("budget", "Food at 80%", "You have spent 80% of Food")
    repo.sync()
    val n = db.localDao().notesWith(book, SyncStatus.SYNCED).single()
    money.deleteNote(n)
    repo.sync()
    assertEquals(false, onServer("notifications", n.id))
    money.restoreNote(n)
    repo.sync()
    repo.sync()
    assertTrue(onServer("notifications", n.id))
    assertEquals(null, db.localDao().note(n.id)!!.deletedAt)
  }

  @Test fun ownPayoutListUploadsAndComesBack() = runBlocking {
    val now = Clock.System.now()
    val plan = com.nivi.app.finance.Holdings.planJson(listOf(com.nivi.app.finance.Holdings.PlanRow(java.time.LocalDate.of(2026, 6, 30), 0, 270_000)))
    val h = com.nivi.app.data.local.entity.HoldingEntity(UUID.randomUUID(), book, "bond", "Muthoot", createdAt = now, updatedAt = now,
      terms = JsonObject(mapOf("payouts" to plan)).toString())
    money.saveHolding(h)
    repo.sync()
    db.localDao().deleteHoldings(listOf(h.id))
    repo.sync()
    val back = Json.parseToJsonElement(db.localDao().holding(h.id)!!.terms).jsonObject
    assertEquals(plan, back["payouts"])
  }

  @Test fun oneRefusedScoreDoesNotStopTheOthers() = runBlocking {
    server.refuse = { t, r -> if (t == "credit_scores" && r["score"]!!.jsonPrimitive.content == "900") HttpStatusCode.BadRequest else null }
    val now = Clock.System.now()
    db.localDao().upsertScores(listOf(
      CreditScoreEntity(UUID.fromString("00000000-0000-0000-0000-000000000001"), book, 900, "CIBIL", now),
      CreditScoreEntity(UUID.fromString("00000000-0000-0000-0000-000000000002"), book, 750, "CIBIL", now),
    ))
    repo.sync()
    assertEquals(listOf("750"), server.rows("credit_scores").map { it["score"]!!.jsonPrimitive.content })
  }

  @Test fun holdingUploadsTermsAsObjectAndComesBack() = runBlocking {
    val now = Clock.System.now()
    val id = UUID.randomUUID()
    money.saveHolding(com.nivi.app.data.local.entity.HoldingEntity(id, book, "fd", "HDFC FD", terms = """{"principal":10000000}""", createdAt = now, updatedAt = now))
    repo.sync()
    val row = server.rows("holdings").single()
    assertEquals("10000000", row["terms"]!!.jsonObject["principal"]!!.jsonPrimitive.content)
    assertEquals("""{"principal":10000000}""", db.localDao().holding(id)!!.terms)
    assertEquals(SyncStatus.SYNCED, db.localDao().holding(id)!!.syncStatus)
  }

  @Test fun receivedPayoutUploadsAmountAsNumber() = runBlocking {
    val now = Clock.System.now()
    val h = com.nivi.app.data.local.entity.HoldingEntity(UUID.randomUUID(), book, "fd", "HDFC FD", createdAt = now, updatedAt = now)
    money.saveHolding(h)
    val t = com.nivi.app.data.local.entity.HoldingTxnEntity(UUID.randomUUID(), book, h.id, "interest_payout", "2026-04-01", 187_500, createdAt = now, updatedAt = now)
    money.markReceived(t)
    repo.sync()
    val row = server.rows("holding_transactions").single()
    assertEquals("1875.00", row["amount"]!!.jsonPrimitive.content)
    assertEquals("2026-04-01", row["occurred_on"]!!.jsonPrimitive.content)
    assertEquals(SyncStatus.SYNCED, db.localDao().txn(t.id)!!.syncStatus)
    // Not received: the row leaves the server and then the phone.
    money.unmarkReceived(db.localDao().txn(t.id)!!)
    repo.sync()
    assertEquals(0, server.rows("holding_transactions").size)
    assertEquals(null, db.localDao().txn(t.id))
  }

  @Test fun undoHoldingDeleteBringsPayoutsBack() = runBlocking {
    val now = Clock.System.now()
    val h = com.nivi.app.data.local.entity.HoldingEntity(UUID.randomUUID(), book, "fd", "HDFC FD", createdAt = now, updatedAt = now)
    money.saveHolding(h)
    val t = com.nivi.app.data.local.entity.HoldingTxnEntity(UUID.randomUUID(), book, h.id, "interest_payout", "2026-04-01", 187_500, createdAt = now, updatedAt = now)
    money.markReceived(t)
    repo.sync()
    val payouts = money.deleteHolding(db.localDao().holding(h.id)!!)
    repo.sync()
    // The real server deletes a holding's payouts with it (003 cascade). The fake one does not, so do it here.
    server.rows("holding_transactions").clear()
    money.restoreHolding(db.localDao().holding(h.id) ?: h, payouts)
    repo.sync()
    assertEquals(1, server.rows("holding_transactions").size)
    assertEquals(null, db.localDao().txn(t.id)!!.deletedAt)
  }

  @Test fun sameDayMarkedTwiceSavesOnce() = runBlocking {
    val now = Clock.System.now()
    val h = com.nivi.app.data.local.entity.HoldingEntity(UUID.randomUUID(), book, "fd", "HDFC FD", createdAt = now, updatedAt = now)
    money.saveHolding(h)
    repeat(2) {
      money.markReceived(com.nivi.app.data.local.entity.HoldingTxnEntity(UUID.randomUUID(), book, h.id, "interest_payout", "2026-04-01", 187_500, createdAt = now, updatedAt = now))
    }
    assertEquals(1, db.localDao().txnsWith(book, SyncStatus.PENDING).size)
  }

  @Test fun editDuringUploadIsKept() = runBlocking {
    val id = UUID.randomUUID()
    val first = CreditScoreEntity(id, book, 700, "CIBIL", Clock.System.now())
    db.localDao().upsertScores(listOf(first))
    // The user edits the note while the first version is on its way up.
    server.refuse = { t, _ -> if (t == "credit_scores") runBlocking { db.localDao().upsertScores(listOf(first.copy(note = "after"))) }; null }
    repo.sync()
    val now = db.localDao().scoresWith(book, SyncStatus.PENDING).single()
    assertEquals("after", now.note)
  }

  @Test fun unsentRowsInAnotherBookAreCountedAndUploaded() = runBlocking {
    val other = UUID.randomUUID()
    val now = Clock.System.now()
    db.mirrorDao().upsertBooks(listOf(BookEntity(other, UUID.randomUUID(), "Trip", now, now, null)))
    db.mirrorDao().upsertExpenses(listOf(ExpenseEntity(UUID.randomUUID(), other, 900, TransactionType.EXPENSE, food, null, null, null, "", emptyList(), now, now, now, null, SyncStatus.PENDING)))
    // Sign out deletes every book's rows, so its warning must count every book's unsent rows.
    val old = server.refuse
    server.refuse = { t, r -> if (r["book_id"]?.jsonPrimitive?.content == other.toString()) HttpStatusCode.ServiceUnavailable else old(t, r) }
    assertEquals(1, repo.unsentCount())
    server.refuse = old
    repo.sync()
    assertEquals(1, server.rows("expenses").size)
  }
}
