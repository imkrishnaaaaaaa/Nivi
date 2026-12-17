package com.nivi.capture

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CaptureFilterTest {

  @Test fun businessSendersAreLettersNotPhoneNumbers() {
    assertThat(CaptureFilter.isBusinessSender("VM-HDFCBK")).isTrue()
    assertThat(CaptureFilter.isBusinessSender("AX-PHONPE")).isTrue()
    assertThat(CaptureFilter.isBusinessSender("HDFCBK")).isTrue()
    assertThat(CaptureFilter.isBusinessSender("+919876543210")).isFalse()
    assertThat(CaptureFilter.isBusinessSender("9876543210")).isFalse()
    assertThat(CaptureFilter.isBusinessSender("09876543210")).isFalse()
    assertThat(CaptureFilter.isBusinessSender("")).isFalse()
  }

  @Test fun keepsABankDebitSms() {
    assertThat(CaptureFilter.keepSms("VM-HDFCBK", "Rs 120.00 debited from A/c XX1234 to SWIGGY")).isTrue()
  }

  @Test fun dropsOtpEvenWithAnAmount() {
    assertThat(CaptureFilter.keepSms("VM-HDFCBK", "123456 is your OTP for Rs 500")).isFalse()
    assertThat(CaptureFilter.keepSms("VM-HDFCBK", "Your one time password for INR 99 is 4411")).isFalse()
    assertThat(CaptureFilter.keepSms("VM-HDFCBK", "Verification code 1234 for Rs.10")).isFalse()
  }

  @Test fun dropsPersonalNumbersEvenWhenTheyLookLikeABank() {
    assertThat(CaptureFilter.keepSms("+919876543210", "Rs 500 debited from A/c XX1234")).isFalse()
  }

  @Test fun dropsMessagesWithNoAmount() {
    assertThat(CaptureFilter.keepSms("VM-HDFCBK", "Your statement is ready")).isFalse()
  }

  @Test fun keepsNotificationsOnlyFromWatchedApps() {
    assertThat(CaptureFilter.keepNotification("com.phonepe.app", "Received ₹250 from Ravi", CaptureFilter.DEFAULT_APPS)).isTrue()
    assertThat(CaptureFilter.keepNotification("com.whatsapp", "Received ₹250 from Ravi", CaptureFilter.DEFAULT_APPS)).isFalse()
    assertThat(CaptureFilter.keepNotification("com.phonepe.app", "Your OTP is 1234 for ₹250", CaptureFilter.DEFAULT_APPS)).isFalse()
    assertThat(CaptureFilter.keepNotification("com.phonepe.app", "Recharge offers for you", CaptureFilter.DEFAULT_APPS)).isFalse()
  }

  @Test fun findsAmountsInEveryCommonForm() {
    assertThat(CaptureFilter.hasAmount("₹1,234.50 paid")).isTrue()
    assertThat(CaptureFilter.hasAmount("Rs.99 spent")).isTrue()
    assertThat(CaptureFilter.hasAmount("INR 10 debited")).isTrue()
    assertThat(CaptureFilter.hasAmount("Rs 5")).isTrue()
    assertThat(CaptureFilter.hasAmount("Open for 5 hours 5 days")).isFalse()
    assertThat(CaptureFilter.hasAmount("Mrs 5 called")).isFalse()
  }
}
