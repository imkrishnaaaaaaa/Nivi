package com.nivi.app.finance

import com.nivi.app.data.FinanceRepository
import com.nivi.app.data.local.entity.ExpenseEntity
import java.util.UUID

/** Rules for categories, subcategories, methods and tags, kept free of Android so they are easy to test. */
object Catalog {
  // A fixed list, so "Card" and "Credit Card" can never both appear again.
  val METHODS = listOf("UPI", "Card", "Cash", "Net banking", "Wallet")

  /** Most used first. sortedByDescending is stable, so ties keep their saved order. */
  fun <T> byUse(items: List<T>, id: (T) -> UUID, uses: Map<UUID, Int>): List<T> = items.sortedByDescending { uses[id(it)] ?: 0 }

  fun mergeTags(noteTags: Collection<String>, picked: Collection<String>): List<String> =
    (picked + noteTags).map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()

  /** Tags to keep on edit. Note tags are read again from the new note, so removing #x from the note removes x. */
  fun keptTags(old: List<String>, oldNotes: String): List<String> = old - FinanceRepository.tagsFrom(oldNotes).toSet()

  /**
   * Chips to offer. The web app also saves the category, method and note words as tags,
   * so only tags the owner typed as #tag count as real choices.
   */
  fun tagChoices(expenses: List<ExpenseEntity>, limit: Int = 6): List<String> {
    val base = listOf("online", "offline")
    val typed = expenses.flatMap { FinanceRepository.tagsFrom(it.notes).filter { t -> t in it.tags } }
    return base + typed.filter { it !in base }.groupingBy { it }.eachCount().entries
      .sortedByDescending { it.value }.take(limit).map { it.key }
  }

  /**
   * taken maps each existing lowercase name to its parent category, or null for a top level name.
   * Subcategory names are unique in the whole book on the server, so a clash in another category counts too.
   */
  fun nameProblem(name: String, taken: Map<String, String?>, self: String? = null): String? {
    val n = name.trim()
    if (n.isEmpty()) return "Enter a name"
    if (self != null && n.equals(self.trim(), ignoreCase = true)) return null
    if (n.lowercase() !in taken) return null
    return taken[n.lowercase()]?.let { "Already used in $it" } ?: "Already exists"
  }

  private val SUGGEST = mapOf(
    "transport" to listOf("Cab", "Fuel", "Metro", "Bus", "Train", "Flight"),
    "food" to listOf("Delivery", "Eat out", "Snacks"),
    "groceries" to listOf("Store", "Quick delivery"),
    "shopping" to listOf("Clothes", "Electronics", "Home"),
    "bills" to listOf("Rent", "Electricity", "Mobile recharge", "Internet"),
    "health" to listOf("Medicine", "Doctor", "Gym"),
    "entertainment" to listOf("Movies", "Subscriptions", "Events"),
  )

  val INCOME_SOURCES = listOf("Salary", "Freelance", "Business", "Interest", "Dividends", "Refund", "Cashback", "Rent received", "Gift", "Other")

  /** Names are unique per book on the server, so a name a spending category already uses is skipped. */
  fun incomeDefaults(taken: Collection<String>): List<String> {
    val used = taken.map { it.lowercase() }.toSet()
    return INCOME_SOURCES.filter { it.lowercase() !in used }
  }

  fun suggestions(category: String, taken: Collection<String>): List<String> {
    val used = taken.map { it.lowercase() }.toSet()
    return SUGGEST[category.trim().lowercase()].orEmpty().filter { it.lowercase() !in used }
  }
}
