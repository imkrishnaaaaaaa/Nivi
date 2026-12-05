package com.nivi.app

import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.AccountType
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import com.nivi.app.finance.Balances
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class BalancesTest {
  private val day = 86_400_000L
  private val start = Instant.fromEpochMilliseconds(10 * day)
  private val cash = account(AccountType.CASH, 50_000)
  private val hdfc = account(AccountType.BANK, 4_000_000)
  private val card = account(AccountType.CREDIT_CARD, 100_000)

  private fun account(type: AccountType, opening: Long) =
    AccountEntity(UUID.randomUUID(), UUID.randomUUID(), type.name, type, "INR", opening, false, start, start, null, SyncStatus.SYNCED, balanceAt = start)

  private fun row(paise: Long, type: TransactionType, from: UUID?, to: UUID? = null, dayNo: Long = 11): ExpenseEntity {
    val t = Instant.fromEpochMilliseconds(dayNo * day)
    return ExpenseEntity(UUID.randomUUID(), UUID.randomUUID(), paise, type, UUID.randomUUID(), null, null, from, "", emptyList(), t, t, t, null, SyncStatus.SYNCED, toAccountId = to)
  }

  @Test fun cashGoesUpWithMoveInDownWithSpend() {
    val rows = listOf(row(200_000, TransactionType.TRANSFER, hdfc.id, cash.id), row(15_000, TransactionType.EXPENSE, cash.id))
    assertEquals(235_000, Balances.of(cash, rows))
    assertEquals(3_800_000, Balances.of(hdfc, rows))
  }

  @Test fun rowsBeforeBalanceDateIgnored() {
    assertEquals(50_000, Balances.of(cash, listOf(row(15_000, TransactionType.EXPENSE, cash.id, dayNo = 9))))
  }

  @Test fun cardOwedGoesUpWithSpendDownWithBill() {
    val rows = listOf(row(30_000, TransactionType.EXPENSE, card.id), row(100_000, TransactionType.TRANSFER, hdfc.id, card.id))
    assertEquals(30_000, Balances.of(card, rows))
  }

  @Test fun incomeRaisesBank() {
    assertEquals(4_500_000, Balances.of(hdfc, listOf(row(500_000, TransactionType.INCOME, hdfc.id))))
  }

  @Test fun moveNeedsTwoAccounts() {
    val a = UUID.randomUUID()
    assertEquals("Pick where the money came from", Balances.moveProblem(null, a))
    assertEquals("Pick where it went", Balances.moveProblem(a, null))
    assertEquals("Pick two different accounts", Balances.moveProblem(a, a))
    assertNull(Balances.moveProblem(a, UUID.randomUUID()))
  }

  @Test fun countGapPositiveWhenMissing() {
    assertEquals(4_000, Balances.countGap(shown = 235_000, counted = 231_000))
    assertEquals(-1_000, Balances.countGap(shown = 235_000, counted = 236_000))
  }
}
