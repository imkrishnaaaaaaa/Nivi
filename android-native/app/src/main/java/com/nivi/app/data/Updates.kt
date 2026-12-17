package com.nivi.app.data

import android.content.Context
import com.nivi.app.BuildConfig
import com.nivi.app.data.remote.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.net.HttpURLConnection
import java.net.URL

/** helperVersion and helperUrl name the capture helper in the same release, when it has one. */
data class Release(val version: String, val apkUrl: String, val notes: String, val helperVersion: String? = null, val helperUrl: String? = null)

/** Finds a newer Nivi on the GitHub releases page. The app is installed from there, not from a store. */
object Updates {
  // Public repo, so no token is needed. GitHub allows 60 calls an hour per phone without one, far above a few a day.
  private const val LATEST = "https://api.github.com/repos/imkrishnaaaaaaa/Nivi/releases/latest"
  private val json = Json { ignoreUnknownKeys = true }
  private val version = Regex("""v?(\d+)\.(\d+)\.(\d+)""")

  /** Null when the reply is broken or the release has no APK yet (the build attaches it a few minutes later). */
  fun parse(text: String): Release? {
    val o = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
    val tag = o.str("tag_name") ?: return null
    val assets = (o["assets"] as? JsonArray).orEmpty().map { it.jsonObject }
    val helper = assets.firstOrNull { it.str("name").orEmpty().startsWith("Nivi-Capture") && it.str("name").orEmpty().endsWith(".apk") }
    val apk = assets
      // Releases also carry the capture helper, which must never be offered as the Nivi update.
      .firstOrNull { val n = it.str("name").orEmpty(); n.endsWith(".apk") && !n.startsWith("Nivi-Capture") }
      ?.str("browser_download_url") ?: return null
    val helperVersion = helper?.str("name")?.let { version.find(it)?.value?.removePrefix("v") }
    return Release(tag.removePrefix("v"), apk, notes(o.str("body").orEmpty()), helperVersion, helper?.str("browser_download_url"))
  }

  // GitHub's made-up notes end in a changelog link and name the author of each line. Only the change itself helps here.
  private fun notes(body: String) = body.lines().map { it.trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") && "Full Changelog" !in it }
    .map { it.removePrefix("* ").removePrefix("- ").replace(Regex(""" by @\S+ in https?://\S+$"""), "") }
    .take(3).joinToString("\n")

  fun isNewer(latest: String, current: String): Boolean {
    val a = parts(latest) ?: return false
    val b = parts(current) ?: return false
    return a.zip(b).firstOrNull { (x, y) -> x != y }?.let { (x, y) -> x > y } ?: false
  }

  private fun parts(v: String) = version.matchEntire(v.trim())?.groupValues?.drop(1)?.map(String::toInt)

  /** The saved release when it is newer than this app, else null. */
  fun pending(saved: Release?, current: String = BuildConfig.VERSION_NAME): Release? =
    saved?.takeIf { isNewer(it.version, current) }

  private fun prefs(ctx: Context) = ctx.getSharedPreferences("updates", Context.MODE_PRIVATE)

  fun saved(ctx: Context): Release? = prefs(ctx).let { p ->
    val v = p.getString("version", null) ?: return null
    Release(v, p.getString("apk", null) ?: return null, p.getString("notes", "")!!, p.getString("helper_version", null), p.getString("helper_url", null))
  }

  fun checkedAt(ctx: Context): Long = prefs(ctx).getLong("checked_at", 0)

  /** Asks GitHub for the newest release and saves it. Returns it, or throws when offline or GitHub is down. */
  suspend fun check(ctx: Context): Release? = withContext(Dispatchers.IO) {
    val c = URL(LATEST).openConnection() as HttpURLConnection
    c.connectTimeout = 15_000; c.readTimeout = 15_000
    c.setRequestProperty("Accept", "application/vnd.github+json")
    c.setRequestProperty("User-Agent", "Nivi-Android")
    try {
      // 404 means the repo has no release yet. That is a fine answer, not an error.
      val text = when (c.responseCode) {
        200 -> c.inputStream.bufferedReader().readText()
        404 -> ""
        else -> throw java.io.IOException("GitHub answered ${c.responseCode}")
      }
      val r = parse(text)
      prefs(ctx).edit().apply {
        putLong("checked_at", System.currentTimeMillis())
        if (r != null) putString("version", r.version).putString("apk", r.apkUrl).putString("notes", r.notes)
          .putString("helper_version", r.helperVersion).putString("helper_url", r.helperUrl)
      }.apply()
      r
    } finally { c.disconnect() }
  }

  // Each version is announced once. It is marked only after the notice really showed,
  // so a version found before notifications were allowed is still announced later.
  fun announced(ctx: Context, r: Release) = prefs(ctx).getString("notified", null) == r.version
  fun markAnnounced(ctx: Context, r: Release) = prefs(ctx).edit().putString("notified", r.version).apply()
}
