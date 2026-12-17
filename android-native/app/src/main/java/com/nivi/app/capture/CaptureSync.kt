package com.nivi.app.capture

import com.nivi.app.data.local.AppDatabase
import com.nivi.app.data.local.entity.CaptureEventEntity
import com.nivi.app.data.local.entity.CaptureSourceEntity
import com.nivi.app.data.local.entity.MerchantRuleEntity
import com.nivi.app.data.remote.SessionExpiredException
import com.nivi.app.data.remote.Supabase
import com.nivi.app.data.remote.str
import com.nivi.app.domain.model.SyncStatus
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * Sync for captured payments and what the person taught Nivi about them (PRD_PLAN.md 13.12).
 * The message text never leaves the phone: only the parsed amount, merchant and direction go up.
 */
class CaptureSync(private val db: AppDatabase, private val api: Supabase) {
  private val events = db.captureEventDao()
  private val rules = db.captureRuleDao()

  /** Runs before expenses go up, because an expense can point at a capture. Returns how many rows failed. */
  suspend fun push(book: UUID): Int {
    var failed = 0
    suspend fun each(block: suspend () -> Unit) = try { block() } catch (e: SessionExpiredException) { throw e } catch (e: Exception) { failed++ }
    events.unsent(book).forEach { e -> each { api.upsert("capture_events", listOf(json(e))); events.markSynced(e.id, e.status, e.parsed) } }
    rules.rules(book).filter { it.syncStatus != SyncStatus.SYNCED }.forEach { r -> each { api.upsert("merchant_rules", listOf(json(r))); rules.ruleSynced(r.id, r.updatedAt) } }
    rules.sourcesNow(book).filter { it.syncStatus != SyncStatus.SYNCED }.forEach { s -> each { api.upsert("capture_sources", listOf(json(s))); rules.sourceSynced(s.id, s.updatedAt) } }
    return failed
  }

  /** Brings back the last 90 days of drafts and every rule, so a new phone knows what was already decided. */
  suspend fun pull(book: UUID) {
    val b = "book_id=eq.$book"
    val since = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds() - 90L * 24 * 60 * 60 * 1000)
    val remote = api.select("capture_events", "select=*&$b&deleted_at=is.null&created_at=gte.$since&order=created_at.desc&limit=1000").map { it.jsonObject }
    val unsent = events.unsentIds(book).toSet()
    val raw = events.rawTexts(remote.mapNotNull { it.str("id")?.let(UUID::fromString) }).associate { it.id to it.rawText }
    events.upsert(remote.map { j ->
      val id = UUID.fromString(j.str("id"))
      CaptureEventEntity(id, book, raw[id] ?: "", j.str("channel") ?: "sms", j.str("sender"), (j["parsed"] as? JsonObject)?.toString() ?: "{}",
        j.str("confidence")?.toFloatOrNull() ?: 0f, j.str("status") ?: "pending", j.str("dedup_hash") ?: id.toString(),
        time(j.str("created_at")) ?: Clock.System.now(), time(j.str("reviewed_at")), SyncStatus.SYNCED, j.str("note") ?: "")
    }.filter { it.id !in unsent })

    val localRules = rules.rules(book).filter { it.syncStatus != SyncStatus.SYNCED }.map { it.id }.toSet()
    rules.upsertRules(api.select("merchant_rules", "select=*&$b&deleted_at=is.null").map { it.jsonObject }.map { j ->
      MerchantRuleEntity(UUID.fromString(j.str("id")), book, j.str("merchant_pattern")!!, j.str("type"), j.str("category_id")?.let(UUID::fromString),
        j.str("source_id")?.let(UUID::fromString), time(j.str("updated_at")) ?: Clock.System.now(), SyncStatus.SYNCED)
    }.filter { it.id !in localRules })

    val localSources = rules.sourcesNow(book).filter { it.syncStatus != SyncStatus.SYNCED }.map { it.id }.toSet()
    rules.upsertSources(api.select("capture_sources", "select=*&$b&deleted_at=is.null").map { it.jsonObject }.map { j ->
      CaptureSourceEntity(UUID.fromString(j.str("id")), book, j.str("channel")!!, j.str("pattern")!!, j.str("enabled") != "false",
        j.str("account_id")?.let(UUID::fromString), time(j.str("updated_at")) ?: Clock.System.now(), SyncStatus.SYNCED)
    }.filter { it.id !in localSources })
  }

  companion object {
    /** The server row. raw_text is never part of it. */
    fun json(e: CaptureEventEntity): JsonObject = buildJsonObject {
      put("id", e.id.toString()); put("book_id", e.bookId.toString())
      put("channel", e.channel); put("sender", e.sender)
      put("parsed", runCatching { Json.parseToJsonElement(e.parsed).jsonObject }.getOrElse { JsonObject(emptyMap()) })
      put("confidence", e.confidence.coerceIn(0f, 1f)); put("status", e.status); put("note", e.note)
      put("dedup_hash", e.dedupHash); put("created_at", e.createdAt.toString()); put("reviewed_at", e.reviewedAt?.toString())
    }

    fun json(r: MerchantRuleEntity): JsonObject = buildJsonObject {
      put("id", r.id.toString()); put("book_id", r.bookId.toString()); put("merchant_pattern", r.merchantPattern)
      put("type", r.type); put("category_id", r.categoryId?.toString()); put("source_id", r.sourceId?.toString())
      put("updated_at", r.updatedAt.toString())
    }

    fun json(s: CaptureSourceEntity): JsonObject = buildJsonObject {
      put("id", s.id.toString()); put("book_id", s.bookId.toString()); put("channel", s.channel); put("pattern", s.pattern)
      put("enabled", s.enabled); put("account_id", s.accountId?.toString()); put("updated_at", s.updatedAt.toString())
    }

    private fun time(s: String?): Instant? = s?.let { runCatching { Instant.fromEpochMilliseconds(java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli()) }.getOrNull() }
  }
}
