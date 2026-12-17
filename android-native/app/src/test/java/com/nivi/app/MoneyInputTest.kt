package com.nivi.app

import com.google.common.truth.Truth.assertThat
import com.nivi.app.data.FinanceRepository
import com.nivi.app.ui.screens.toPaise
import com.nivi.app.ui.screens.amountText
import com.nivi.app.ui.screens.limitPaise
import com.nivi.app.ui.screens.cleanAmount
import com.nivi.app.ui.screens.typeKey
import org.junit.Test

class MoneyInputTest {
  private fun type(vararg keys: String) = keys.fold("") { acc, k -> typeKey(acc, k) }

  @Test fun digitsAndDecimal() {
    assertThat(type("4", "5", "0")).isEqualTo("450")
    assertThat(type(".", "5")).isEqualTo("0.5")
    assertThat(type("1", ".", "2", "5", "9")).isEqualTo("1.25")
    assertThat(type("1", ".", ".", "2")).isEqualTo("1.2")
    assertThat(type("0", "7")).isEqualTo("7")
    assertThat(type("1", "2", "back")).isEqualTo("1")
    assertThat(type("back")).isEqualTo("")
    assertThat(type("1", "2", "3", "4", "5", "6", "7", "8")).isEqualTo("1234567")
  }

  @Test fun paise() {
    assertThat(toPaise("450")).isEqualTo(45_000)
    assertThat(toPaise("0.5")).isEqualTo(50)
    assertThat(toPaise("1.25")).isEqualTo(125)
    assertThat(toPaise("")).isEqualTo(0)
    assertThat(toPaise("0.")).isEqualTo(0)
    assertThat(FinanceRepository.paise("1999.99")).isEqualTo(199_999)
    assertThat(FinanceRepository.paise("12")).isEqualTo(1_200)
    assertThat(FinanceRepository.paise(null)).isEqualTo(0)
  }

  @Test fun tags() {
    assertThat(FinanceRepository.tagsFrom("Movie #Weekend with #friends #weekend")).containsExactly("weekend", "friends").inOrder()
    assertThat(FinanceRepository.tagsFrom("no tags")).isEmpty()
  }

  // A limit set on the web with paise must come back the same when budgets are saved on the phone.
  @Test fun budgetLimitKeepsPaise() {
    assertThat(amountText(4_000_050)).isEqualTo("40000.5")
    assertThat(amountText(4_000_000)).isEqualTo("40000")
    assertThat(amountText(null)).isEqualTo("")
    assertThat(limitPaise(amountText(4_000_050))).isEqualTo(4_000_050)
    assertThat(limitPaise("")).isNull()
    assertThat(limitPaise("0")).isNull()
  }

  // Autopay and budgets follow the keypad rule, so "1.999" and 18 digit numbers never get in.
  @Test fun typedAmountsFollowTheKeypadRule() {
    assertThat(cleanAmount("1.999", "1.99")).isEqualTo("1.99")
    assertThat(cleanAmount("123456789012345678", "")).isEqualTo("")
    assertThat(cleanAmount("40000.50", "40000.5")).isEqualTo("40000.50")
  }
}
