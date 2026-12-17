package com.nivi.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.data.local.entity.BudgetEntity
import com.nivi.app.data.local.entity.CategoryEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.data.local.entity.PaymentModeEntity
import com.nivi.app.data.local.entity.SourceEntity
import com.nivi.app.domain.model.TransactionType
import kotlinx.datetime.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Immutable
data class BookData(
  val expenses: List<ExpenseEntity>,
  val categories: List<CategoryEntity>,
  val sources: List<SourceEntity>,
  val modes: List<PaymentModeEntity>,
  val budgets: List<BudgetEntity>,
  val accounts: List<com.nivi.app.data.local.entity.AccountEntity> = emptyList(),
  // False until the first read from the phone database, so screens do not claim "no expenses" while loading.
  val loaded: Boolean = true,
  // Sources of money in, like Salary. Kept apart so spending pickers and budgets never offer them.
  val incomeCategories: List<CategoryEntity> = emptyList(),
  // The hidden "Move" category that move rows need on the server. Never shown in a picker.
  val moveCategories: List<CategoryEntity> = emptyList(),
) {
  private val catById = (categories + incomeCategories + moveCategories).associateBy { it.id }
  private val srcById = sources.associateBy { it.id }
  private val modeById = modes.associateBy { it.id }
  fun category(id: UUID?) = id?.let(catById::get)
  fun source(id: UUID?) = id?.let(srcById::get)
  fun mode(id: UUID?) = id?.let(modeById::get)
  private val acctById = accounts.associateBy { it.id }
  fun account(id: UUID?) = id?.let(acctById::get)
  val spending = expenses.filter { it.type == TransactionType.EXPENSE }
  val income = expenses.filter { com.nivi.app.finance.isEarning(it) }
  val moves = expenses.filter { it.type == TransactionType.TRANSFER }
  val overallBudget = budgets.firstOrNull { it.categoryId == null }?.monthlyLimit
}

@Composable
fun rememberBookData(bookId: String?): BookData {
  val f = NiviApplication.instance.container.finance
  val e = remember(bookId) { f.expenses() }
  val c = remember(bookId) { f.categories() }
  val s = remember(bookId) { f.sources() }
  val m = remember(bookId) { f.modes() }
  val b = remember(bookId) { f.budgets() }
  val a = remember(bookId) { NiviApplication.instance.container.money.accounts() }
  val ex by e.collectAsStateWithLifecycle(null)
  val ca by c.collectAsStateWithLifecycle(emptyList())
  val so by s.collectAsStateWithLifecycle(emptyList())
  val mo by m.collectAsStateWithLifecycle(emptyList())
  val bu by b.collectAsStateWithLifecycle(emptyList())
  val ac by a.collectAsStateWithLifecycle(null)
  val byKind = ca.groupBy { it.kind }
  return BookData(ex ?: emptyList(), byKind["expense"].orEmpty(), so, mo, bu, ac ?: emptyList(), loaded = ex != null && ac != null,
    incomeCategories = byKind["income"].orEmpty(), moveCategories = byKind["transfer"].orEmpty())
}

val zone: ZoneId = ZoneId.systemDefault()
fun Instant.localDate(): LocalDate = java.time.Instant.ofEpochMilli(toEpochMilliseconds()).atZone(zone).toLocalDate()
fun LocalDate.startInstant(): Instant = Instant.fromEpochMilliseconds(atStartOfDay(zone).toInstant().toEpochMilli())

fun dayLabel(d: LocalDate): String {
  val today = LocalDate.now(zone)
  return when (d) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> d.format(java.time.format.DateTimeFormatter.ofPattern(if (d.year == today.year) "d MMM" else "d MMM yyyy"))
  }
}
