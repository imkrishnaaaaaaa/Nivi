package com.nivi.app.data

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pulls the text out of a CAS PDF the owner picked. The file and password stay in memory only, never saved or sent. */
object CasReader {
  class WrongPassword : Exception("Wrong password")

  suspend fun text(context: Context, uri: Uri, password: String): String = withContext(Dispatchers.IO) {
    PDFBoxResourceLoader.init(context.applicationContext)
    val input = context.contentResolver.openInputStream(uri) ?: error("Could not open the file")
    input.use {
      try { PDDocument.load(it, password).use { doc -> PDFTextStripper().getText(doc) } }
      catch (e: InvalidPasswordException) { throw WrongPassword() }
    }
  }
}
