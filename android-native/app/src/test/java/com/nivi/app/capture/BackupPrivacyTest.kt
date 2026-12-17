package com.nivi.app.capture

import com.google.common.truth.Truth.assertThat
import com.nivi.app.data.Backup
import org.junit.Test

// The backup lands in the public Downloads folder, where other apps can read it. Message text must not.
class BackupPrivacyTest {
  @Test fun messageTextIsLeftOut() {
    assertThat(Backup.kept("raw_text")).isFalse()
    assertThat(Backup.kept("amount")).isTrue()
  }

  @Test fun serverCopyHasNoMessageText() {
    val e = toCaptureEvent(java.util.UUID.randomUUID(), "sms", "VM-HDFCBK", null, "Rs 120 debited from A/c XX1234 to SWIGGY", 1_765_999_000_000)
    val row = CaptureSync.json(e)
    assertThat(row.keys).doesNotContain("raw_text")
    assertThat(row.toString()).doesNotContain("debited")
    assertThat(row.keys).containsAtLeast("channel", "parsed", "dedup_hash", "status")
  }
}
