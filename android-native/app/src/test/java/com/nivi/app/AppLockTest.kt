package com.nivi.app

import com.nivi.app.ui.shell.AppLock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
  private val now = 1_000_000L

  @Test fun freshStartLocks() {
    assertTrue(AppLock.shouldLock(enabled = true, available = true, hiddenAtMs = null, nowMs = now))
  }

  @Test fun backAfterOneMinuteLocks() {
    assertTrue(AppLock.shouldLock(enabled = true, available = true, hiddenAtMs = now - 60_000, nowMs = now))
  }

  @Test fun backWithinOneMinuteStaysOpen() {
    assertFalse(AppLock.shouldLock(enabled = true, available = true, hiddenAtMs = now - 59_999, nowMs = now))
  }

  @Test fun switchedOffNeverLocks() {
    assertFalse(AppLock.shouldLock(enabled = false, available = true, hiddenAtMs = null, nowMs = now))
  }

  @Test fun phoneWithoutScreenLockNeverLocks() {
    // Locking with nothing to unlock with would shut the owner out of the app.
    assertFalse(AppLock.shouldLock(enabled = true, available = false, hiddenAtMs = null, nowMs = now))
  }
}
