package com.nivi.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nivi.app.R

// The app chrome is black, white and grey only. Colour lives in content: bank logos, category icons, charts.
@Immutable
data class NiviColors(
  val bg: Color, val surface: Color, val surface2: Color, val surface3: Color,
  val line: Color, val lineStrong: Color,
  val text1: Color, val text2: Color, val text3: Color,
  /** The ink colour for primary actions, selected states and links. Black in light mode, white in dark mode. */
  val brand: Color, val brandStrong: Color, val brandTint: Color, val onBrand: Color,
  /** Warnings are ink too. Screens mark them with bold text and an icon, not a colour. */
  val danger: Color, val dangerTint: Color, val warning: Color, val info: Color,
  /** Content colour for chart lines and fills, the one place colour is allowed besides logos and category icons. */
  val chartFrom: Color, val chartTo: Color,
  val isDark: Boolean,
)

// Every text colour passes 4.5 to 1 on bg and all three surfaces (WCAG AA).
val DarkColors = NiviColors(
  bg = Color(0xFF000000), surface = Color(0xFF141416), surface2 = Color(0xFF1E1E21), surface3 = Color(0xFF2A2A2E),
  line = Color.White.copy(alpha = 0.08f), lineStrong = Color.White.copy(alpha = 0.16f),
  text1 = Color(0xFFF5F5F7), text2 = Color(0xFFA8A8AE), text3 = Color(0xFF97979D),
  brand = Color(0xFFF5F5F7), brandStrong = Color.White, brandTint = Color.White.copy(alpha = 0.10f), onBrand = Color.Black,
  danger = Color(0xFFF5F5F7), dangerTint = Color.White.copy(alpha = 0.10f), warning = Color(0xFFF5F5F7), info = Color(0xFFA8A8AE),
  chartFrom = Color(0xFF6E9BFF), chartTo = Color(0xFFB98CFF),
  isDark = true,
)

val LightColors = NiviColors(
  bg = Color.White, surface = Color(0xFFF4F4F5), surface2 = Color(0xFFEAEAEC), surface3 = Color(0xFFE0E0E3),
  line = Color.Black.copy(alpha = 0.07f), lineStrong = Color.Black.copy(alpha = 0.14f),
  text1 = Color(0xFF0A0A0A), text2 = Color(0xFF48484E), text3 = Color(0xFF5E5E65),
  brand = Color(0xFF0A0A0A), brandStrong = Color.Black, brandTint = Color.Black.copy(alpha = 0.06f), onBrand = Color.White,
  danger = Color(0xFF0A0A0A), dangerTint = Color.Black.copy(alpha = 0.06f), warning = Color(0xFF0A0A0A), info = Color(0xFF48484E),
  chartFrom = Color(0xFF2F6BFF), chartTo = Color(0xFF8A4DFF),
  isDark = false,
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variable(res: Int, w: Int) = Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
// Nunito: rounded and friendly. Its digits all have the same width, so amounts do not jump as they change.
val Display = FontFamily(variable(R.font.nunito, 700), variable(R.font.nunito, 800))
val Body = FontFamily(variable(R.font.nunito, 500), variable(R.font.nunito, 600), variable(R.font.nunito, 700))

// Three sizes per screen at most: display for money, title, body. Caption for small meta text.
// Nunito is light at 400, so body text starts at 500.
object NiviType {
  private const val TNUM = "tnum"
  val hero = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 40.sp, lineHeight = 46.sp, fontFeatureSettings = TNUM, letterSpacing = (-0.6).sp)
  val amount = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 28.sp, lineHeight = 34.sp, fontFeatureSettings = TNUM, letterSpacing = (-0.3).sp)
  /** Page titles at the top of each tab, big and bold like Apple's large titles. */
  val headline = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp)
  /** Titles of bottom sheets and big panels. Page titles use headline, small popups use title. */
  val sheetTitle = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp)
  val title = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 18.sp, lineHeight = 24.sp)
  val body = TextStyle(fontFamily = Body, fontWeight = FontWeight(500), fontSize = 15.sp, lineHeight = 21.sp)
  val bodyStrong = body.copy(fontWeight = FontWeight(700))
  val money = TextStyle(fontFamily = Display, fontWeight = FontWeight(700), fontSize = 15.sp, lineHeight = 21.sp, fontFeatureSettings = TNUM)
  val caption = TextStyle(fontFamily = Body, fontWeight = FontWeight(600), fontSize = 13.sp, lineHeight = 17.sp)
  /** Tab labels, chart axis labels, badges. The smallest text in the app. */
  val micro = TextStyle(fontFamily = Body, fontWeight = FontWeight(600), fontSize = 11.sp, lineHeight = 14.sp)
  /** The amount being typed on the Add screen. */
  val entry = TextStyle(fontFamily = Display, fontWeight = FontWeight(800), fontSize = 44.sp, lineHeight = 50.sp, fontFeatureSettings = TNUM, letterSpacing = (-0.6).sp)
  /** Number keys on the keypad. */
  val keypad = TextStyle(fontFamily = Display, fontWeight = FontWeight(700), fontSize = 23.sp, lineHeight = 28.sp, fontFeatureSettings = TNUM)
}

// Material parts (dialogs, date and time pickers, text buttons) read MaterialTheme, not NiviType.
// Same sizes as Material, brand fonts, and the app's own styles where they overlap.
private val base = androidx.compose.material3.Typography()
private val MaterialType = androidx.compose.material3.Typography(
  displayLarge = base.displayLarge.copy(fontFamily = Display), displayMedium = base.displayMedium.copy(fontFamily = Display),
  displaySmall = base.displaySmall.copy(fontFamily = Display), headlineLarge = base.headlineLarge.copy(fontFamily = Display),
  headlineMedium = base.headlineMedium.copy(fontFamily = Display), headlineSmall = base.headlineSmall.copy(fontFamily = Display),
  titleLarge = NiviType.title, titleMedium = base.titleMedium.copy(fontFamily = Body), titleSmall = base.titleSmall.copy(fontFamily = Body),
  bodyLarge = NiviType.body, bodyMedium = base.bodyMedium.copy(fontFamily = Body), bodySmall = base.bodySmall.copy(fontFamily = Body),
  labelLarge = NiviType.bodyStrong, labelMedium = base.labelMedium.copy(fontFamily = Body), labelSmall = base.labelSmall.copy(fontFamily = Body),
)
private val MaterialShapes = androidx.compose.material3.Shapes(
  extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), small = androidx.compose.foundation.shape.RoundedCornerShape(Radius.control),
  medium = androidx.compose.foundation.shape.RoundedCornerShape(Radius.card), large = androidx.compose.foundation.shape.RoundedCornerShape(Radius.card),
  extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(Radius.sheet),
)

object Space { val xs = 4.dp; val sm = 8.dp; val md = 12.dp; val lg = 16.dp; val xl = 24.dp; val xxl = 32.dp; val xxxl = 48.dp }
object Radius { val card = 24.dp; val sheet = 32.dp; val control = 18.dp }

object Motion {
  // Ease-out cubic. Gentler than a quint curve, so things glide to a stop instead of snapping.
  val EaseOut = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
  // Press feedback stays quick, so a tap never feels late.
  const val PRESS = 150
  const val SMALL = 260
  const val PAGE = 360
  // Damping 0.95 settles with no visible wobble. Lower stiffness means a slower, softer glide.
  fun <T> pill() = spring<T>(dampingRatio = 0.95f, stiffness = 380f)
  fun <T> press() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
  /** A small overshoot for things that pop in, like the splash tiles. Use it for big moments only. */
  fun <T> bounce() = spring<T>(dampingRatio = 0.65f, stiffness = 300f)
}

/**
 * True when the phone's "Remove animations" setting is on. Compose then ends every animation at once,
 * so long sequences like the splash are skipped instead of flashing by.
 */
@Composable
fun reducedMotion(): Boolean {
  val ctx = androidx.compose.ui.platform.LocalContext.current
  return androidx.compose.runtime.remember {
    android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
  }
}

val LocalNivi = staticCompositionLocalOf { DarkColors }

enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Composable
fun NiviTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
  val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
  val c = if (dark) DarkColors else LightColors
  val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = c.brand, onPrimary = c.onBrand, background = c.bg, onBackground = c.text1,
    surface = c.surface, onSurface = c.text1, surfaceVariant = c.surface2, onSurfaceVariant = c.text2,
    surfaceContainerLow = c.surface, surfaceContainer = c.surface, surfaceContainerHigh = c.surface2,
    outline = c.lineStrong, outlineVariant = c.line, error = c.danger,
  )
  CompositionLocalProvider(LocalNivi provides c) {
    MaterialTheme(colorScheme = scheme, typography = MaterialType, shapes = MaterialShapes, content = content)
  }
}

val nivi: NiviColors @Composable get() = LocalNivi.current

/** One line that shrinks to fit instead of wrapping, for amounts in narrow columns at large text sizes. */
@androidx.compose.runtime.Composable
fun FitText(text: String, style: androidx.compose.ui.text.TextStyle, color: androidx.compose.ui.graphics.Color, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
  // The style's size is the ceiling, so normal text sizes look exactly like a plain Text. The floor is low
  // because the phone's text size setting scales it too: at 2x, 9 sp shows about as big as 18 sp.
  androidx.compose.foundation.text.BasicText(text, modifier, style.copy(color = color), maxLines = 1,
    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize))
}
