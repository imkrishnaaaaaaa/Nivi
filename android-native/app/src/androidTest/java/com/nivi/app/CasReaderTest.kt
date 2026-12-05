package com.nivi.app

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nivi.app.data.CasReader
import com.nivi.app.finance.Cas
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.math.BigDecimal

/** A real statement holds the owner's PAN, so this builds a password locked PDF with made-up lines instead. */
@RunWith(AndroidJUnit4::class)
class CasReaderTest {
  private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

  private fun lockedPdf(password: String): Uri {
    PDFBoxResourceLoader.init(ctx)
    val f = File(ctx.cacheDir, "cas-test.pdf")
    PDDocument().use { doc ->
      val page = PDPage(); doc.addPage(page)
      PDPageContentStream(doc, page).use { cs ->
        cs.beginText(); cs.setFont(PDType1Font.HELVETICA, 10f); cs.newLineAtOffset(40f, 750f)
        listOf(
          "B205DGZ-Axis Bluechip Fund - Direct Growth - ISIN: INF846K01DP8(Advisor: DIRECT) Registrar : KFINTECH",
          "Closing Unit Balance: 1,092.110 NAV on 30-Nov-2026: INR 58.21 Total Cost Value: 60,000.00",
        ).forEach { cs.showText(it); cs.newLineAtOffset(0f, -14f) }
        cs.endText()
      }
      // AES 256, like the statements CAMS and KFintech send.
      doc.protect(StandardProtectionPolicy(password, password, AccessPermission()).apply { encryptionKeyLength = 256 })
      doc.save(f)
    }
    return Uri.fromFile(f)
  }

  @Test fun readsLockedStatement() = runBlocking {
    val s = Cas.parse(CasReader.text(ctx, lockedPdf("abc123"), "abc123"))
    assertEquals(BigDecimal("1092.110"), s.funds.single().units)
    assertEquals(6_000_000L, s.funds.single().costPaise)
  }

  @Test fun wrongPasswordSaysSo() = runBlocking {
    val uri = lockedPdf("abc123")
    val e = runCatching { CasReader.text(ctx, uri, "nope") }.exceptionOrNull()
    assertTrue("got $e", e is CasReader.WrongPassword)
  }
}
