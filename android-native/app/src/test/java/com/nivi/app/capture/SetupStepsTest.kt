package com.nivi.app.capture

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

class SetupStepsTest {
  private val none = HelperStatus(installed = false)

  @Test fun missingHelperStartsWithGettingIt() {
    val s = SetupSteps.steps("Google", 34, none)
    assertThat(s.first()).contains("Get Nivi Capture")
    assertThat(s.any { "Play Protect" in it }).isTrue()
  }

  @Test fun restrictedSettingsOnlyOnAndroid13AndNewer() {
    assertThat(SetupSteps.steps("Google", 33, none).any { "restricted settings" in it }).isTrue()
    assertThat(SetupSteps.steps("Google", 32, none).any { "restricted settings" in it }).isFalse()
  }

  @Test fun batteryStepsOnBrandsThatStopBackgroundApps() {
    assertThat(SetupSteps.steps("Xiaomi", 34, none).any { "Autostart" in it }).isTrue()
    assertThat(SetupSteps.steps("realme", 34, none).any { "Autostart" in it }).isTrue()
    assertThat(SetupSteps.steps("Google", 34, none).any { "Autostart" in it }).isFalse()
  }

  @Test fun doneStepsAreLeftOut() {
    val ready = HelperStatus(installed = true, readable = true, sms = true, notifications = true)
    assertThat(SetupSteps.steps("Google", 34, ready)).isEmpty()
    val noSms = ready.copy(sms = false)
    assertThat(SetupSteps.steps("Google", 34, noSms)).containsExactly("Open Nivi Capture and tap Allow SMS.")
  }

  @Test fun differentKeyIsExplained() {
    val wrongKey = HelperStatus(installed = true, readable = false)
    assertThat(SetupSteps.steps("Google", 34, wrongKey).first()).contains("same release")
  }

  // The helper decides what it watches before Nivi sends a list, so both lists must name the same apps.
  @Test fun everyAppTheHelperWatchesHasAName() {
    val helper = File("../capture/src/main/java/com/nivi/capture/CaptureFilter.kt").readText()
    val pkgs = Regex("\"([a-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+)\"").findAll(helper.substringAfter("DEFAULT_APPS").substringBefore(")\n")).map { it.groupValues[1] }.toSet()
    assertThat(pkgs).isNotEmpty()
    assertThat(PaymentApps.all.map { it.first }.toSet()).isEqualTo(pkgs)
  }
}
