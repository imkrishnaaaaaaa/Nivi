package com.nivi.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.nivi

// Brand colour, short letters and logo file name per bank or wallet. The logo images are the banks'
// trademarks, so they live in a private Supabase bucket, never in this public repo.
// First keyword found in the account or bank name wins.
private class Brand(val keys: List<String>, val color: Long, val letters: String, val logo: String)

private val BRANDS = listOf(
  Brand(listOf("hdfc"), 0xFF004C8F, "HD", "hdfc"),
  Brand(listOf("icici"), 0xFFAE282E, "IC", "icici"),
  Brand(listOf("sbi", "state bank"), 0xFF22409A, "SBI", "sbi"),
  Brand(listOf("axis"), 0xFF97144D, "AX", "axis"),
  Brand(listOf("kotak"), 0xFFED1C24, "KO", "kotak"),
  Brand(listOf("idfc"), 0xFF9C1D26, "ID", "idfc"),
  Brand(listOf("yes bank"), 0xFF0060AE, "YES", "yes"),
  Brand(listOf("indusind"), 0xFF8B1A1A, "IN", "indusind"),
  Brand(listOf("pnb", "punjab national"), 0xFFA20A3A, "PNB", "pnb"),
  Brand(listOf("bank of baroda", "bob"), 0xFFF15A22, "BOB", "bob"),
  Brand(listOf("canara"), 0xFF0072BC, "CA", "canara"),
  Brand(listOf("union bank"), 0xFFE31E24, "UB", "union"),
  Brand(listOf("federal"), 0xFF004B8D, "FE", "federal"),
  Brand(listOf("rbl"), 0xFF21409A, "RBL", "rbl"),
  Brand(listOf("au small", "au bank"), 0xFF6D2077, "AU", "au"),
  Brand(listOf("paytm"), 0xFF00BAF2, "PT", "paytm"),
  Brand(listOf("phonepe"), 0xFF5F259F, "PE", "phonepe"),
  Brand(listOf("amazon"), 0xFFFF9900, "AP", "amazon"),
  Brand(listOf("gpay", "google pay"), 0xFF4285F4, "G", "gpay"),
  Brand(listOf("mobikwik"), 0xFF232C65, "MK", "mobikwik"),
  Brand(listOf("onecard"), 0xFF111111, "1C", "onecard"),
)

/** Every logo file name, so the logo cache knows what to fetch. */
val BANK_LOGOS: List<String> = BRANDS.map { it.logo }

private fun brandOf(name: String, bankName: String?): Brand? {
  val hay = "${bankName ?: ""} $name".lowercase()
  return BRANDS.firstOrNull { b -> b.keys.any { hay.contains(it) } }
}

/** The logo file name for an account, or null when the name matches no known bank. */
fun bankLogo(name: String, bankName: String?): String? = brandOf(name, bankName)?.logo

/** The bank's brand colour for an account, or null when the name matches no known bank. */
fun bankColor(name: String, bankName: String?): Color? = brandOf(name, bankName)?.let { Color(it.color) }

/** Round badge for an account: the bank's logo once downloaded, else its colour and letters, else the account's first letters. */
@Composable
fun BankBadge(name: String, bankName: String?, size: Dp = 40.dp, modifier: Modifier = Modifier) {
  val c = nivi
  val brand = brandOf(name, bankName)
  val logos by NiviApplication.instance.container.logos.logos.collectAsStateWithLifecycle()
  val logo = brand?.let { logos[it.logo] }
  if (logo != null) {
    // The ring keeps a white logo from melting into a white page.
    Image(logo, null, modifier.size(size).clip(CircleShape).border(1.dp, c.line, CircleShape), contentScale = ContentScale.Crop)
    return
  }
  val bg = brand?.let { Color(it.color) } ?: c.brandTint
  // Picks white or near-black letters, whichever has more contrast on the brand colour (WCAG formula).
  val l = bg.luminance()
  val fg = when { brand == null -> c.brand; (l + 0.05f) / 0.05f > 1.05f / (l + 0.05f) -> Color(0xFF111111); else -> Color.White }
  val letters = brand?.letters ?: name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase().ifEmpty { "?" }
  Box(modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
    Text(letters, style = if (letters.length > 2) NiviType.micro else NiviType.caption, color = fg)
  }
}
