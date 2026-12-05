package com.nivi.app.finance

import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.AccountType
import com.nivi.app.domain.model.TransactionType
import java.util.UUID

object Balances {
  /**
   * Paise in the account now, or owed on it for a credit card.
   * Only rows on or after the moment the starting balance was true count, so old expenses never pull it down.
   */
  fun of(account: AccountEntity, rows: List<ExpenseEntity>): Long {
    val since = (account.balanceAt ?: account.createdAt).toEpochMilliseconds()
    var change = 0L
    for (r in rows) {
      if (r.deletedAt != null || r.spentAt.toEpochMilliseconds() < since) continue
      when (r.type) {
        TransactionType.INCOME -> if (r.accountId == account.id) change += r.amount
        TransactionType.EXPENSE -> if (r.accountId == account.id) change -= r.amount
        TransactionType.TRANSFER -> {
          if (r.accountId == account.id) change -= r.amount
          if (r.toAccountId == account.id) change += r.amount
        }
      }
    }
    // A card's number is what is owed: spending raises it, a bill paid into it lowers it.
    return if (account.type == AccountType.CREDIT_CARD) account.openingBalance - change else account.openingBalance + change
  }

  fun moveProblem(from: UUID?, to: UUID?): String? = when {
    from == null -> "Pick where the money came from"
    to == null -> "Pick where it went"
    from == to -> "Pick two different accounts"
    else -> null
  }

  /** Positive when the wallet holds less than the app shows, so that much spending was never logged. */
  fun countGap(shown: Long, counted: Long): Long = shown - counted
}
