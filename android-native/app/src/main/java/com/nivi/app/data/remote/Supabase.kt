package com.nivi.app.data.remote

import android.net.Uri
import com.nivi.app.BuildConfig
import com.nivi.app.data.session.Session
import com.nivi.app.data.session.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

open class SupabaseException(message: String, val status: Int = 0) : Exception(message)

/** The refresh token no longer works. The user must sign in again. Phone data is kept. */
class SessionExpiredException : SupabaseException("Your sign-in expired. Sign in again. Nothing on this phone was deleted.", 401)

// Talks to Supabase Auth and the REST API with the signed-in user's token, so row level security applies.
// Tests pass a fake engine, so sync runs against an in-memory server.
class Supabase(private val store: SessionStore, engine: io.ktor.client.engine.HttpClientEngine = OkHttp.create()) {
  private val base = BuildConfig.SUPABASE_URL
  private val anon = BuildConfig.SUPABASE_ANON_KEY
  private val http = HttpClient(engine)
  val json = Json { ignoreUnknownKeys = true }

  // The owner adds this address to the Supabase redirect allow list (Authentication, URL Configuration).
  val redirect = "com.nivi.app://auth/callback"

  // Each emailed or browser link carries a challenge. Only this phone holds the matching verifier.
  private fun newChallenge(): String {
    val verifier = ByteArray(48).also { SecureRandom().nextBytes(it) }.b64()
    store.pkceVerifier = verifier
    return MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()).b64()
  }

  fun googleSignInUrl(): Uri {
    store.recoveryPending = false
    val challenge = newChallenge()
    return Uri.parse("$base/auth/v1/authorize").buildUpon()
      .appendQueryParameter("provider", "google")
      .appendQueryParameter("redirect_to", redirect)
      .appendQueryParameter("code_challenge", challenge)
      .appendQueryParameter("code_challenge_method", "s256")
      .build()
  }

  /** Google gets the hashed value and puts it in its token. Supabase gets the plain one and checks they match. */
  fun newNonce(): Pair<String, String> {
    val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }.b64()
    val hashed = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
    return raw to hashed
  }

  /** Signs in with the token from the phone's own Google account sheet, so no browser page opens. */
  suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String): Session =
    tokenCall("id_token", buildJsonObject { put("provider", "google"); put("id_token", idToken); put("nonce", rawNonce) })

  suspend fun exchangeCode(code: String): Session {
    val verifier = store.pkceVerifier ?: throw SupabaseException("Sign-in expired. Try again.")
    val body = buildJsonObject { put("auth_code", code); put("code_verifier", verifier) }
    return tokenCall("pkce", body).also { store.pkceVerifier = null }
  }

  suspend fun signInWithPassword(email: String, password: String): Session =
    tokenCall("password", buildJsonObject { put("email", email.trim()); put("password", password) })

  /** Returns a session when the project signs people in at once, or null when they must confirm their email first. */
  suspend fun signUp(email: String, password: String): Session? {
    val res = http.post("$base/auth/v1/signup?redirect_to=$redirect") {
      header("apikey", anon); contentType(ContentType.Application.Json)
      setBody(buildJsonObject {
        put("email", email.trim()); put("password", password)
        put("code_challenge", newChallenge()); put("code_challenge_method", "s256")
      }.toString())
    }
    val o = json.parseToJsonElement(authOk(res)).jsonObject
    return if (o.str("access_token") != null) sessionFrom(o) else null
  }

  suspend fun sendPasswordReset(email: String) {
    val res = http.post("$base/auth/v1/recover?redirect_to=$redirect") {
      header("apikey", anon); contentType(ContentType.Application.Json)
      setBody(buildJsonObject { put("email", email.trim()); put("code_challenge", newChallenge()); put("code_challenge_method", "s256") }.toString())
    }
    authOk(res)
    store.recoveryPending = true
  }

  /** Ends the session on the server too. Best effort: sign out still works offline. */
  suspend fun logout(accessToken: String) {
    runCatching { http.post("$base/auth/v1/logout") { header("apikey", anon); header("Authorization", "Bearer $accessToken") } }
    store.pkceVerifier = null
  }

  suspend fun updatePassword(password: String) {
    val res = http.put("$base/auth/v1/user") {
      auth(); contentType(ContentType.Application.Json)
      setBody(buildJsonObject { put("password", password) }.toString())
    }
    authOk(res)
  }

  // Turns Supabase's error codes into sentences a person can act on.
  private suspend fun authOk(res: HttpResponse): String {
    val text = res.bodyAsText()
    if (res.status.isSuccess()) return text
    val o = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
    val code = o?.str("error_code") ?: o?.str("error")
    val msg = o?.str("msg") ?: o?.str("error_description") ?: o?.str("message")
    throw SupabaseException(status = res.status.value, message = when (code) {
      "invalid_credentials", "invalid_grant" -> "Email or password is wrong."
      "email_not_confirmed" -> "Confirm your email first. Open the link we sent you."
      "user_already_exists", "email_exists" -> "This email already has an account. Sign in, or reset the password."
      "weak_password" -> msg ?: "Pick a longer password."
      "over_email_send_rate_limit", "over_request_rate_limit" -> "Too many tries. Wait a minute and try again."
      else -> msg ?: "Something went wrong (${res.status.value}). Try again."
    })
  }

  private suspend fun refresh(s: Session): Session =
    tokenCall("refresh_token", buildJsonObject { put("refresh_token", s.refreshToken) }).copy(bookId = s.bookId)

  private suspend fun tokenCall(grant: String, body: JsonObject): Session {
    val res = http.post("$base/auth/v1/token?grant_type=$grant") {
      header("apikey", anon); contentType(ContentType.Application.Json); setBody(body.toString())
    }
    val o = json.parseToJsonElement(authOk(res)).jsonObject
    return sessionFrom(o)
  }

  private fun sessionFrom(o: JsonObject): Session {
    val user = o["user"]!!.jsonObject
    val meta = user["user_metadata"] as? JsonObject
    return Session(
      accessToken = o.str("access_token")!!,
      refreshToken = o.str("refresh_token")!!,
      expiresAtMs = System.currentTimeMillis() + (o["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600) * 1000,
      userId = user.str("id")!!,
      email = user.str("email") ?: "",
      name = meta?.str("full_name") ?: meta?.str("name"),
      avatarUrl = meta?.str("avatar_url"),
      provider = (user["app_metadata"] as? JsonObject)?.str("provider"),
    )
  }

  private suspend fun token(): String {
    var s = store.session.value ?: throw SupabaseException("Not signed in")
    if (System.currentTimeMillis() > s.expiresAtMs - 60_000) {
      s = try { refresh(s) } catch (e: SupabaseException) {
        // 400 or 401 on refresh means the token is dead. Other errors (no internet, 5xx) may pass.
        if (e.status == 400 || e.status == 401) throw SessionExpiredException() else throw e
      }
      store.save(s)
    }
    return s.accessToken
  }

  private suspend fun HttpRequestBuilder.auth() {
    header("apikey", anon)
    header("Authorization", "Bearer ${token()}")
  }

  suspend fun select(table: String, query: String): JsonArray {
    val res = http.get("$base/rest/v1/$table?$query") { auth() }
    return json.parseToJsonElement(res.ok()) as JsonArray
  }

  // Insert or update by primary key.
  suspend fun upsert(table: String, rows: List<JsonObject>): JsonArray {
    val res = http.post("$base/rest/v1/$table") {
      auth(); contentType(ContentType.Application.Json)
      header("Prefer", "resolution=merge-duplicates,return=representation")
      setBody(JsonArray(rows).toString())
    }
    return json.parseToJsonElement(res.ok()) as JsonArray
  }

  suspend fun delete(table: String, id: String) {
    http.delete("$base/rest/v1/$table?id=eq.$id") { auth() }.ok()
  }

  // Changes only the given columns on every row the filter matches.
  suspend fun patch(table: String, filter: String, body: JsonObject) {
    http.patch("$base/rest/v1/$table?$filter") {
      auth(); contentType(ContentType.Application.Json)
      setBody(body.toString())
    }.ok()
  }

  /** A file from a private Storage bucket, or null when it is not there or not allowed. Network and server errors throw. */
  suspend fun download(path: String): ByteArray? {
    val res = http.get("$base/storage/v1/object/authenticated/$path") { auth() }
    if (res.status.value in 400..499) return null
    if (!res.status.isSuccess()) throw SupabaseException("Server said ${res.status.value}", res.status.value)
    return res.readRawBytes()
  }

  private suspend fun HttpResponse.ok(): String {
    val t = bodyAsText()
    if (!status.isSuccess()) throw SupabaseException("Server said ${status.value}: ${t.take(200)}", status.value)
    return t
  }

  private fun ByteArray.b64() = Base64.encodeToString(this, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
}

fun JsonObject.str(k: String): String? = (this[k] as? JsonElement)?.let { if (it is kotlinx.serialization.json.JsonNull) null else it.jsonPrimitive.content }
