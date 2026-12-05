package com.nivi.app.data.session

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Session(
  val accessToken: String,
  val refreshToken: String,
  val expiresAtMs: Long,
  val userId: String,
  val email: String,
  val name: String? = null,
  val avatarUrl: String? = null,
  val bookId: String? = null,
  // "google" or "email", from Supabase's app_metadata. Null for sessions saved before this field existed.
  val provider: String? = null,
)

// Tokens live in app-private storage. Move to the Android Keystore if the app ever handles more than one user.
class SessionStore(context: Context) {
  private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
  private val json = Json { ignoreUnknownKeys = true }
  private val _session = MutableStateFlow(read())
  val session: StateFlow<Session?> = _session

  private fun read(): Session? = prefs.getString("s", null)?.let {
    runCatching { json.decodeFromString(Session.serializer(), it) }.getOrNull()
  }

  fun save(s: Session?) {
    prefs.edit().apply { if (s == null) remove("s") else putString("s", json.encodeToString(Session.serializer(), s)) }.apply()
    _session.value = s
  }

  // The user whose data is on this phone after their session expired. A different user wipes it first.
  var lastUserId: String?
    get() = prefs.getString("last_user", null)
    set(v) { prefs.edit().putString("last_user", v).apply() }

  // Set when a reset link was asked for on this phone, so the link opens the "new password" screen.
  var recoveryPending: Boolean
    get() = prefs.getBoolean("recovery", false)
    set(v) { prefs.edit().putBoolean("recovery", v).apply() }

  var pkceVerifier: String?
    get() = prefs.getString("pkce", null)
    set(v) { prefs.edit().putString("pkce", v).apply() }
}
