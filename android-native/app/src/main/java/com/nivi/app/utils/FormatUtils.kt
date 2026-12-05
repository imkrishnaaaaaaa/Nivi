package com.nivi.app.utils

// Helper to format paise to rupees string
fun formatPaiseToRupees(paise: Long): String {
  val rupees = paise / 100
  val paiseRemainder = paise % 100
  return String.format(java.util.Locale.getDefault(), "%d.%02d", rupees, paiseRemainder)
}