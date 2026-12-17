package com.nivi.app.data

import android.content.Context
import com.nivi.app.finance.Nav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/** Fund prices from AMFI's public daily file. Offline or a bad file only means no prices, never a crash. */
class NavStore(context: Context) {
  private val file = File(context.filesDir, "nav.txt")
  private val lock = Mutex()
  private val _funds = MutableStateFlow<Map<String, Nav.Fund>>(emptyMap())
  val funds: StateFlow<Map<String, Nav.Fund>> = _funds
  private val _downloading = MutableStateFlow(false)
  /** True while the daily file downloads, so a screen waiting on it can say so. */
  val downloading: StateFlow<Boolean> = _downloading

  /** Reads the copy on the phone, then downloads a new one if it is a day old. Safe to call often. */
  suspend fun refresh() = lock.withLock {
    withContext(Dispatchers.IO) {
      runCatching {
        if (_funds.value.isEmpty() && file.exists()) _funds.value = Nav.parse(file.readText())
        if (System.currentTimeMillis() - file.lastModified() < DAY) return@runCatching
        _downloading.value = true
        val text = try {
          URL(URL_NAV).openConnection().apply { connectTimeout = 15_000; readTimeout = 30_000 }
            .getInputStream().bufferedReader().use { it.readText() }
        } finally { _downloading.value = false }
        val parsed = Nav.parse(text)
        // An empty or broken download must not replace a good copy.
        if (parsed.isEmpty()) return@runCatching
        File(file.path + ".part").apply { writeText(text); renameTo(file) }
        _funds.value = parsed
      }
    }
  }

  private companion object {
    const val URL_NAV = "https://www.amfiindia.com/spages/NAVAll.txt"
    const val DAY = 24 * 60 * 60 * 1000L
  }
}
