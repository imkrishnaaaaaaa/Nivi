package com.nivi.app.capture

import com.nivi.app.automation.sms.SmsParser
import com.nivi.app.automation.sms.generateDedupHash
import com.nivi.app.data.local.entity.CaptureEventEntity
import kotlinx.datetime.Instant
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * One message from the capture helper as a pending capture event. The time is when the message arrived,
 * not when Nivi read it, because that is when the payment happened.
 */
fun toCaptureEvent(bookId: UUID, channel: String, sender: String, title: String?, body: String, postedAt: Long): CaptureEventEntity {
  // A notification may put the amount in its title, so both are read together.
  val text = listOfNotNull(title?.takeIf { it.isNotBlank() }, body).joinToString(" ")
  val p = SmsParser.parse(sender, text)
  val parsed = buildJsonObject {
    p.amount?.let { put("amount", it) }
    p.merchant?.let { put("merchant", it) }
    p.date?.let { put("date", it) }
    p.last4?.let { put("last4", it) }
    put("direction", p.direction.name)
    put("posted_at", postedAt)
  }
  return CaptureEventEntity(
    id = UUID.randomUUID(), bookId = bookId, rawText = text, channel = channel, sender = sender,
    parsed = parsed.toString(), confidence = p.confidence, status = "pending",
    dedupHash = generateDedupHash(channel, sender, text, postedAt),
    createdAt = Instant.fromEpochMilliseconds(postedAt), reviewedAt = null,
  )
}
