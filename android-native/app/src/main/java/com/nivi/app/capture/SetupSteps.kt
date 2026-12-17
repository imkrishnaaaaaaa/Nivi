package com.nivi.app.capture

/** The steps still left before capture works on this phone. Read from the phone itself, never asked. */
object SetupSteps {
  // Brands known to stop apps in the background unless they are allowed to start on their own.
  private val strictBrands = setOf("xiaomi", "redmi", "poco", "oppo", "vivo", "realme", "oneplus", "iqoo", "huawei", "honor", "tecno", "infinix", "itel")

  fun strict(brand: String) = brand.lowercase().trim() in strictBrands

  fun steps(brand: String, sdk: Int, s: HelperStatus): List<String> = buildList {
    if (!s.installed) {
      add("Get Nivi Capture from the same GitHub release as Nivi, the file named Nivi-Capture.")
      add("If the phone refuses to install it, open Play Store, tap your picture, then Play Protect, then the gear, and turn off \"Scan apps with Play Protect\". Install, then turn it back on.")
    } else if (!s.readable) {
      add("This Nivi Capture was signed with another key. Remove it and install the one from the same release as this Nivi.")
      return@buildList
    }
    if (!s.sms) add("Open Nivi Capture and tap Allow SMS.")
    if (!s.notifications) {
      if (sdk >= 33) add("Open Settings, Apps, Nivi Capture. Tap the three dots at the top and choose \"Allow restricted settings\".")
      add("Back in Nivi Capture, tap \"Open notification access\" and switch on Nivi Capture.")
    }
    if (isNotEmpty() && strict(brand)) {
      add("On this phone, also open Settings, Apps, Nivi Capture: turn on Autostart and set Battery to \"No restrictions\", or it stops catching payments after a while.")
    }
  }
}
