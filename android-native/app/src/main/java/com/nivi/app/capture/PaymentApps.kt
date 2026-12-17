package com.nivi.app.capture

/** The apps the capture helper watches, by package, with the name Settings shows. Same list as the helper's default. */
object PaymentApps {
  val all: List<Pair<String, String>> = listOf(
    "com.phonepe.app" to "PhonePe",
    "com.google.android.apps.nbu.paisa.user" to "Google Pay",
    "net.one97.paytm" to "Paytm",
    "in.amazon.mShop.android.shopping" to "Amazon Pay",
    "com.dreamplug.androidapp" to "CRED",
    "in.org.npci.upiapp" to "BHIM",
    "com.mobikwik_new" to "MobiKwik",
    "com.sbi.lotusintouch" to "SBI YONO",
    "com.snapwork.hdfc" to "HDFC Bank",
    "com.csam.icici.bank.imobile" to "ICICI iMobile",
    "com.axis.mobile" to "Axis Bank",
    "com.msf.kbank.mobile" to "Kotak Bank",
    "com.bankofbaroda.mconnect" to "Bank of Baroda",
    "com.Version1" to "PNB ONE",
    "com.canarabank.mobility" to "Canara Bank",
    "com.infrasoft.uboi" to "Union Bank",
    "com.idfcfirstbank.optimus" to "IDFC First",
    "com.fss.indus" to "IndusInd",
    "com.yesbank" to "Yes Bank",
    "com.fedmobile" to "Federal Bank",
  )

  fun name(pkg: String?): String? = all.firstOrNull { it.first == pkg }?.second
}
