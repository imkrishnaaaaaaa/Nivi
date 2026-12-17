package com.nivi.capture

/**
 * Decides which messages the helper keeps. It never reads amounts or names out of them, Nivi does that,
 * so a better reader ships with a normal Nivi update.
 */
object CaptureFilter {

  // Same words Nivi's SMS reader drops. An OTP often names an amount too, but it is never a payment.
  private val otp = Regex("\\b(otp|one time password|verification code)\\b", RegexOption.IGNORE_CASE)
  // A rupee sign, Rs or INR right before a digit. The word boundary stops "hours 5" or "Mrs 5" matching.
  private val amount = Regex("(?:\u20B9|\\bRs\\.?|\\bINR)\\s*\\d", RegexOption.IGNORE_CASE)

  /**
   * Payment and bank apps watched until Nivi sends its own list. Package names are from the Play Store
   * and must be checked on a real phone before each new one is trusted.
   */
  val DEFAULT_APPS: Set<String> = setOf(
    // Payment apps
    "com.phonepe.app", "com.google.android.apps.nbu.paisa.user", "net.one97.paytm",
    "in.amazon.mShop.android.shopping", "com.dreamplug.androidapp", "in.org.npci.upiapp", "com.mobikwik_new",
    // Bank apps
    "com.sbi.lotusintouch", "com.snapwork.hdfc", "com.csam.icici.bank.imobile", "com.axis.mobile",
    "com.msf.kbank.mobile", "com.bankofbaroda.mconnect", "com.Version1", "com.canarabank.mobility",
    "com.infrasoft.uboi", "com.idfcfirstbank.optimus", "com.fss.indus", "com.yesbank", "com.fedmobile",
  )

  /** Banks and apps send from letter ids like "VM-HDFCBK". People send from phone numbers, which are never kept. */
  fun isBusinessSender(sender: String): Boolean {
    val s = sender.trim().removePrefix("+")
    if (s.isEmpty() || s.all { it.isDigit() }) return false
    return s.count { it.isLetter() } >= 3
  }

  fun looksLikeOtp(text: String): Boolean = otp.containsMatchIn(text)

  fun hasAmount(text: String): Boolean = amount.containsMatchIn(text)

  fun keepSms(sender: String, body: String): Boolean =
    isBusinessSender(sender) && !looksLikeOtp(body) && hasAmount(body)

  fun keepNotification(pkg: String, text: String, watched: Set<String>): Boolean =
    pkg in watched && !looksLikeOtp(text) && hasAmount(text)
}
