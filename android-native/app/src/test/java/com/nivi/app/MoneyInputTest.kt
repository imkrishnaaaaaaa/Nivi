package com.nivi.app

import com.google.common.truth.Truth.assertThat
import com.nivi.app.data.FinanceRepository
import com.nivi.app.ui.screens.toPaise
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
}
