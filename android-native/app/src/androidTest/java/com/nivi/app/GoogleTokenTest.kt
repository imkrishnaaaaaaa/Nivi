package com.nivi.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nivi.app.data.remote.Supabase
import com.nivi.app.data.session.SessionStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class GoogleTokenTest {
  private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

  @Test fun nonceHashIsSha256HexOfTheRawValue() {
    // Google puts the hash in its token. Supabase hashes the raw value the same way and compares.
    val (raw, hashed) = Supabase(SessionStore(ctx)).newNonce()
    val expect = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
    assertEquals(expect, hashed)
  }

  @Test fun googleTokenGoesToSupabaseWithTheRawNonce() = runBlocking {
    var url = ""
    var body = ""
    val engine = MockEngine { req ->
      url = req.url.toString()
      body = (req.body as TextContent).text
      respond(
        """{"access_token":"a","refresh_token":"r","expires_in":3600,"user":{"id":"u1","email":"o@example.com","app_metadata":{"provider":"google"}}}""",
        HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"),
      )
    }
    val s = Supabase(SessionStore(ctx), engine).signInWithGoogleIdToken("google-token", "raw-nonce")
    val sent = Json.parseToJsonElement(body).jsonObject
    assertEquals(true, url.endsWith("/auth/v1/token?grant_type=id_token"))
    assertEquals("google", sent["provider"]!!.jsonPrimitive.content)
    assertEquals("google-token", sent["id_token"]!!.jsonPrimitive.content)
    assertEquals("raw-nonce", sent["nonce"]!!.jsonPrimitive.content)
    assertEquals("google", s.provider)
  }
}
