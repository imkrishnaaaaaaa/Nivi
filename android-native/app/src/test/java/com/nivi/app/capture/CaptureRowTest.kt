package com.nivi.app.capture

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import java.util.UUID

class CaptureRowTest {
  private val book = UUID.fromString("00000000-0000-0000-0000-000000000001")
  private val at = 1_765_999_000_000L

  @Test fun bankSmsBecomesAPendingDebit() {
    val e = toCaptureEvent(book, "sms", "VM-HDFCBK", null, "Rs 120.00 debited from A/c XX1234 to SWIGGY", at)
    val p = Json.parseToJsonElement(e.parsed).jsonObject
    assertThat(p["amount"]!!.jsonPrimitive.content).isEqualTo("12000")
    assertThat(p["direction"]!!.jsonPrimitive.content).isEqualTo("DEBIT")
    assertThat(e.status).isEqualTo("pending")
    assertThat(e.channel).isEqualTo("sms")
    assertThat(e.bookId).isEqualTo(book)
    assertThat(e.dedupHash).hasLength(64)
    assertThat(e.createdAt).isEqualTo(Instant.fromEpochMilliseconds(at))
  }

  @Test fun phonePeNotificationBecomesAPendingCredit() {
    val e = toCaptureEvent(book, "notification", "com.phonepe.app", "PhonePe", "Received ₹250 from Ravi", at)
    val p = Json.parseToJsonElement(e.parsed).jsonObject
    assertThat(p["amount"]!!.jsonPrimitive.content).isEqualTo("25000")
    assertThat(p["direction"]!!.jsonPrimitive.content).isEqualTo("CREDIT")
    assertThat(e.channel).isEqualTo("notification")
    assertThat(e.rawText).contains("Received ₹250 from Ravi")
  }

  @Test fun theSameMessageTwiceHasTheSameHash() {
    val a = toCaptureEvent(book, "sms", "VM-HDFCBK", null, "Rs 5 debited from A/c XX1234", at)
    val b = toCaptureEvent(book, "sms", "VM-HDFCBK", null, "Rs 5 debited from A/c XX1234", at)
    assertThat(a.dedupHash).isEqualTo(b.dedupHash)
    assertThat(a.id).isNotEqualTo(b.id)
  }
}
