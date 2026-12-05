package com.nivi.app

import com.google.common.truth.Truth.assertThat
import com.nivi.app.ui.components.bankLogo
import org.junit.Test

class BankLogoTest {
  @Test fun bankNameFindsTheBank() {
    assertThat(bankLogo("Salary", "HDFC Bank")).isEqualTo("hdfc")
  }

  @Test fun accountNameAloneFindsTheBank() {
    assertThat(bankLogo("SBI savings", null)).isEqualTo("sbi")
    assertThat(bankLogo("Yes Bank card", null)).isEqualTo("yes")
  }

  @Test fun unknownBankHasNoLogo() {
    assertThat(bankLogo("Cash", null)).isNull()
  }
}
