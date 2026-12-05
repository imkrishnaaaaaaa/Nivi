package com.nivi.app.ui.components

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Baby
import com.composables.icons.lucide.Banknote
import com.composables.icons.lucide.Car
import com.composables.icons.lucide.Clapperboard
import com.composables.icons.lucide.Coffee
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Fuel
import com.composables.icons.lucide.Gift
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.PawPrint
import com.composables.icons.lucide.Plane
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.Shirt
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.Tv
import com.composables.icons.lucide.Utensils
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.Zap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nivi.app.ui.theme.nivi

// Same picks the retired web app used for the 8 default categories.
private val EXACT = mapOf(
  "food" to Lucide.Utensils, "transport" to Lucide.Car, "shopping" to Lucide.ShoppingBag,
  "bills" to Lucide.ReceiptText, "health" to Lucide.HeartPulse, "entertainment" to Lucide.Clapperboard,
  "groceries" to Lucide.ShoppingCart, "others" to Lucide.Wallet,
)

// Categories the user adds later are matched by a word in their name. First match wins.
private val WORDS = listOf(
  listOf("rent", "house", "home") to Lucide.House,
  listOf("fuel", "petrol", "diesel") to Lucide.Fuel,
  listOf("travel", "flight", "trip", "holiday") to Lucide.Plane,
  listOf("cab", "uber", "ola", "auto", "metro", "bus", "train") to Lucide.Car,
  listOf("coffee", "tea", "chai", "cafe", "snack") to Lucide.Coffee,
  listOf("food", "dining", "restaurant", "lunch", "dinner", "swiggy", "zomato") to Lucide.Utensils,
  listOf("grocer", "vegetable", "kirana") to Lucide.ShoppingCart,
  listOf("movie", "film", "netflix", "entertain", "game") to Lucide.Clapperboard,
  listOf("subscription", "ott", "prime", "spotify") to Lucide.Tv,
  listOf("electric", "power", "water", "gas", "utility", "utilities") to Lucide.Zap,
  listOf("mobile", "recharge", "phone", "internet", "wifi", "broadband") to Lucide.Smartphone,
  listOf("medical", "medicine", "doctor", "pharma", "hospital", "health") to Lucide.HeartPulse,
  listOf("gym", "fitness", "sport", "yoga") to Lucide.Dumbbell,
  listOf("salon", "spa", "beauty", "grooming", "personal") to Lucide.Sparkles,
  listOf("cloth", "fashion", "apparel", "shoe") to Lucide.Shirt,
  listOf("education", "school", "college", "course", "book", "fees") to Lucide.GraduationCap,
  listOf("gift", "donation", "charity") to Lucide.Gift,
  listOf("kid", "child", "baby") to Lucide.Baby,
  listOf("pet", "dog", "cat") to Lucide.PawPrint,
  listOf("insurance", "policy") to Lucide.Shield,
  listOf("sip", "invest", "mutual", "stock", "fd", "rd", "bond") to Lucide.TrendingUp,
  listOf("emi", "loan", "bank", "card bill") to Lucide.Landmark,
  listOf("bill", "tax") to Lucide.ReceiptText,
  listOf("shop", "amazon", "flipkart", "myntra") to Lucide.ShoppingBag,
)

fun categoryIcon(name: String?): ImageVector {
  val n = name?.trim()?.lowercase() ?: return Lucide.Banknote
  EXACT[n]?.let { return it }
  // Short keys like "fd" or "rd" must match a whole word, or "card" and "Birthday" would match them.
  val parts = n.split(Regex("[^a-z0-9]+")).toSet()
  return WORDS.firstOrNull { (words, _) -> words.any { if (it.length <= 3) it in parts else n.contains(it) } }?.second ?: Lucide.Banknote
}

/** Round badge with the category icon, used in expense lists. */
@Composable
fun CategoryBadge(name: String?, size: Dp = 40.dp, modifier: Modifier = Modifier) {
  val c = nivi
  Box(modifier.size(size).clip(CircleShape).background(c.brandTint), contentAlignment = Alignment.Center) {
    Icon(categoryIcon(name), contentDescription = name, tint = c.brand, modifier = Modifier.size(size * 0.5f))
  }
}
