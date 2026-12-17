package com.nivi.app.capture

import com.google.common.truth.Truth.assertThat
import com.nivi.app.automation.sms.Direction
import com.nivi.app.automation.sms.SmsParser
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.AccountType
import com.nivi.app.domain.model.TransactionType
import kotlinx.datetime.Instant
import org.junit.Test
import java.util.UUID

class DraftsTest {
  private val book = UUID.fromString("00000000-0000-0000-0000-000000000001")
  private val t = 1_765_999_000_000L
  private val min = 60_000L

  private fun draft(channel: String, amount: Long?, dir: Direction, at: Long, party: String? = null, last4: String? = null) =
    Draft(UUID.randomUUID(), channel, "x", amount, dir, party, last4, at, 0.8f, "")

  private fun expense(amount: Long, at: Long, type: TransactionType = TransactionType.EXPENSE, account: UUID? = null, capture: UUID? = null) =
    ExpenseEntity(UUID.randomUUID(), book, amount, type, UUID.randomUUID(), null, null, account, "", emptyList(),
      Instant.fromEpochMilliseconds(at), Instant.fromEpochMilliseconds(at), Instant.fromEpochMilliseconds(at), null, captureEventId = capture)

  private fun account(number: String?) = AccountEntity(UUID.randomUUID(), book, "A", AccountType.BANK, "INR", 0, false,
    Instant.fromEpochMilliseconds(t), Instant.fromEpochMilliseconds(t), null, number = number)

  @Test fun readsLastFourDigitsOfTheAccount() {
    assertThat(SmsParser.parse("VM-HDFCBK", "Rs 120.00 debited from A/c XX1234 to SWIGGY").last4).isEqualTo("1234")
    assertThat(SmsParser.parse("VM-ICICIB", "INR 349 spent on Card ending 4321 at ZOMATO").last4).isEqualTo("4321")
    assertThat(SmsParser.parse("com.phonepe.app", "Paid ₹42 to Chai Point").last4).isNull()
  }

  @Test fun notificationNameStopsBeforeSuccessfully() {
    assertThat(SmsParser.parse("com.phonepe.app", "₹500 sent to Ravi Kumar successfully").merchant).isEqualTo("Ravi Kumar")
  }

  @Test fun eventBecomesDraft() {
    val e = toCaptureEvent(book, "sms", "VM-HDFCBK", null, "Rs 120.00 debited from A/c XX1234 to SWIGGY", t)
    val d = Drafts.of(e)
    assertThat(d.amount).isEqualTo(12000)
    assertThat(d.direction).isEqualTo(Direction.DEBIT)
    assertThat(d.party).isEqualTo("SWIGGY")
    assertThat(d.last4).isEqualTo("1234")
    assertThat(d.at).isEqualTo(t)
    assertThat(Drafts.readable(d)).isTrue()
  }

  @Test fun noAmountOrNoDirectionIsUnreadable() {
    assertThat(Drafts.readable(draft("notification", null, Direction.DEBIT, t))).isFalse()
    assertThat(Drafts.readable(draft("notification", 100, Direction.UNKNOWN, t))).isFalse()
  }

  @Test fun bankSmsAndAppAlertForOnePaymentAreTwins() {
    val sms = draft("sms", 4200, Direction.DEBIT, t, last4 = "1234")
    val app = draft("notification", 4200, Direction.DEBIT, t + 5 * min, party = "Chai Point")
    assertThat(Drafts.twin(app, listOf(sms))).isEqualTo(sms)
    assertThat(Drafts.twin(app.copy(at = t + 11 * min), listOf(sms))).isNull()
    assertThat(Drafts.twin(app.copy(direction = Direction.CREDIT), listOf(sms))).isNull()
    assertThat(Drafts.twin(app.copy(amount = 4300), listOf(sms))).isNull()
    // Two app alerts are two payments, like two chai on one morning.
    assertThat(Drafts.twin(app, listOf(sms.copy(channel = "notification")))).isNull()
  }

  @Test fun mergeTakesAccountFromSmsAndNameFromApp() {
    val sms = draft("sms", 4200, Direction.DEBIT, t, party = "UPI-12345", last4 = "1234")
    val app = draft("notification", 4200, Direction.DEBIT, t + min, party = "Chai Point")
    val m = Drafts.merged(sms, app)
    assertThat(m.id).isEqualTo(sms.id)
    assertThat(m.last4).isEqualTo("1234")
    assertThat(m.party).isEqualTo("Chai Point")
  }

  @Test fun sameAmountLoggedByHandIsProbablyAlreadyLogged() {
    val d = draft("notification", 4200, Direction.DEBIT, t)
    val byHand = expense(4200, t - 3 * 60 * min)
    assertThat(Drafts.alreadyLogged(d, null, listOf(byHand))).isEqualTo(byHand)
    assertThat(Drafts.alreadyLogged(d, null, listOf(expense(4200, t - 25 * 60 * min)))).isNull()
    assertThat(Drafts.alreadyLogged(d, null, listOf(expense(4200, t, TransactionType.INCOME)))).isNull()
  }

  @Test fun anExpenseMadeFromACaptureIsNotACopy() {
    val d = draft("notification", 4200, Direction.DEBIT, t)
    assertThat(Drafts.alreadyLogged(d, null, listOf(expense(4200, t - min, capture = UUID.randomUUID())))).isNull()
  }

  @Test fun differentKnownAccountsAreNotACopy() {
    val d = draft("sms", 4200, Direction.DEBIT, t)
    val a = UUID.randomUUID()
    assertThat(Drafts.alreadyLogged(d, a, listOf(expense(4200, t, account = UUID.randomUUID())))).isNull()
    assertThat(Drafts.alreadyLogged(d, a, listOf(expense(4200, t, account = a)))).isNotNull()
    assertThat(Drafts.alreadyLogged(d, a, listOf(expense(4200, t, account = null)))).isNotNull()
  }

  @Test fun moneyInMatchesIncome() {
    val d = draft("notification", 25000, Direction.CREDIT, t)
    assertThat(Drafts.alreadyLogged(d, null, listOf(expense(25000, t, TransactionType.INCOME)))).isNotNull()
  }

  @Test fun accountFromLastFourElseTheAppsAccount() {
    val hdfc = account("50100012341234")
    val other = account(null)
    assertThat(Drafts.account("1234", listOf(other, hdfc), null)).isEqualTo(hdfc.id)
    assertThat(Drafts.account("9999", listOf(other, hdfc), other.id)).isEqualTo(other.id)
    assertThat(Drafts.account(null, listOf(hdfc), null)).isNull()
  }

  @Test fun merchantKeyIgnoresCaseAndSpaces() {
    assertThat(Drafts.merchantKey("  Chai   POINT ")).isEqualTo("chai point")
  }
}
