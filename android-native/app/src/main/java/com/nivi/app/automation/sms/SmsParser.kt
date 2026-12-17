package com.nivi.app.automation.sms

import java.security.MessageDigest

/**
 * Parses a bank or UPI SMS into a possible expense entry.
 * Returns a SmsParseResult with amount in paise (Long?), merchant, and confidence.
 */
object SmsParser {

  // Word boundary before Rs and INR, so "hours 5" is not read as "rs 5".
  private val amountRegex = Regex("(?:\\bRs\\.?|\\bINR|\\u20B9)\\s*([0-9,]+(?:\\.[0-9]+)?)", RegexOption.IGNORE_CASE)
  private val otpRegex = Regex("\\b(otp|one time password|verification code)\\b", RegexOption.IGNORE_CASE)
  private val debitRegex = Regex("\\b(debited|spent|paid|sent|withdrawn|purchase|dr)\\b", RegexOption.IGNORE_CASE)
  private val creditRegex = Regex("\\b(credited|received|deposited|refund(ed)?|cr)\\b", RegexOption.IGNORE_CASE)
  // Word boundaries stop "from your A/c" matching inside words like "into". "at" and "to" name the shop,
  // so they are tried before "from", which usually names the user's own account.
  private val merchantAtTo = Regex("\\b(?:at|to|paid to)\\s+([A-Za-z0-9][A-Za-z0-9 &'.-]*)", RegexOption.IGNORE_CASE)
  private val merchantFrom = Regex("\\b(?:from|@)\\s+([A-Za-z0-9][A-Za-z0-9 &'.-]*)", RegexOption.IGNORE_CASE)
  // A real bank SMS names the account or card. Offers do not, even when they say "purchase".
  private val accountHint = Regex("\\b(a/?c|acct|account|card|ending|xx\\d{2,}|upi|vpa|ref|txn)\\b|\\*{2,}\\d{2,}|x{2,}\\d{2,}", RegexOption.IGNORE_CASE)
  private val promoRegex = Regex("\\b(cashback|offer|win|voucher|coupon|discount|reward|get up to|on your next|apply now|pre-approved|limited period)\\b", RegexOption.IGNORE_CASE)
  private val dateRegex = Regex("(\\d{2}/\\d{2}/\\d{4})")
  // "A/c XX1234", "Card ending 4321", "**1234". Matched against the last digits of the person's own accounts.
  private val last4Regex = Regex("(?:x{2,}|\\*{2,}|ending\\s*(?:in\\s*)?|a/?c\\s*(?:no\\.?\\s*)?)(\\d{3,4})\\b", RegexOption.IGNORE_CASE)

  private val knownSenders = listOf(
    "HDFC", "ICICI", "SBI", "AXIS", "KOTAK", "IDFC", "INDUSIND",
    "YES", "RBL", "FEDERAL", "GPAY", "GOOGLEPAY", "PHONEPE", "PAYTM",
    "AMAZONPAY", "UPI"
  )

  fun parse(sender: String, body: String): SmsParseResult {
    val isKnownSender = knownSenders.any { sender.uppercase().contains(it) }
    // OTP messages carry amounts too ("OTP for Rs 500"), but they are not spends.
    if (otpRegex.containsMatchIn(body)) return SmsParseResult(amount = null, merchant = null, date = null, confidence = 0f)
    if (promoRegex.containsMatchIn(body) && !accountHint.containsMatchIn(body)) return SmsParseResult(amount = null, merchant = null, date = null, confidence = 0f)

    val amountPaise = extractAmount(body)
    if (amountPaise == null) {
      return SmsParseResult(amount = null, merchant = null, date = null, confidence = 0f)
    }

    val merchant = extractMerchant(body)
    val date = dateRegex.find(body)?.groupValues?.get(1)
    // Known bank/UPI sender is trustworthy. Unknown sender is a guess.
    val confidence = if (isKnownSender) 0.8f else 0.3f

    val last4 = last4Regex.find(body)?.groupValues?.get(1)
    return SmsParseResult(amount = amountPaise, merchant = merchant, date = date, confidence = confidence, direction = direction(body), last4 = last4)
  }

  // The word that comes first wins, so "debited ... Cr balance" stays a debit.
  private fun direction(body: String): Direction {
    val d = debitRegex.find(body)?.range?.first
    val c = creditRegex.find(body)?.range?.first
    return when {
      d == null && c == null -> Direction.UNKNOWN
      c == null -> Direction.DEBIT
      d == null -> Direction.CREDIT
      d < c -> Direction.DEBIT
      else -> Direction.CREDIT
    }
  }

  private fun extractAmount(body: String): Long? {
    val match = amountRegex.find(body) ?: return null
    val raw = match.groupValues[1].replace(",", "")
    // BigDecimal, not Double, so 0.29 becomes exactly 29 paise.
    return raw.toBigDecimalOrNull()?.movePointRight(2)?.setScale(0, java.math.RoundingMode.HALF_EVEN)?.toLong()
  }

  private fun extractMerchant(body: String): String? {
    val match = merchantAtTo.find(body) ?: merchantFrom.find(body) ?: return null
    var merchant = match.groupValues[1].trim()
    // Stop where the message moves on: a sentence end, "via", "on <date>", "ref", "avl bal".
    val lower = merchant.lowercase()
    val stopIndex = (listOf(". ", " via ", " transaction ", " on ", " ref", " avl", " upi", " info", " successfully", " using").map { lower.indexOf(it) } +
      (if (lower.endsWith(".")) listOf(lower.length - 1) else emptyList())).filter { it > 0 }.minOrNull()
    if (stopIndex != null) merchant = merchant.substring(0, stopIndex)
    return merchant.trim().takeIf { it.isNotBlank() }
  }
}

data class SmsParseResult(
  val amount: Long?,
  val merchant: String?,
  val date: String?,
  val confidence: Float,
  val direction: Direction = Direction.UNKNOWN,
  val last4: String? = null,
)

/** Money out of the account, money in, or not said in the message. */
enum class Direction { DEBIT, CREDIT, UNKNOWN }

/**
 * Deduplication hash. Same sender + text + minute -> same hash.
 * Prevents the same SMS from being captured twice.
 */
fun generateDedupHash(source: String, sender: String, text: String, timestampMillis: Long): String {
  val input = "$source|$sender|$text|${timestampMillis / 60000}"
  return MessageDigest.getInstance("SHA-256")
    .digest(input.toByteArray())
    .joinToString("") { "%02x".format(it) }
}
