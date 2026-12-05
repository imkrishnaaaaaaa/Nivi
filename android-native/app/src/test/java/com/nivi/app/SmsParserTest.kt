package com.nivi.app

import com.nivi.app.automation.sms.SmsParser
import com.nivi.app.automation.sms.generateDedupHash
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SmsParserTest {

  @Test
  fun testHdfcSmsParsing() {
    val sender = "HDFCBK"
    val body = "INR 500.00 debited from your A/c XX1234 on 15/01/2024 at SWIGGY BANGALORE. Avl Bal: INR 10,000.00"

    val result = SmsParser.parse(sender, body)

    assertNotNull(result.amount)
    assertEquals(50000L, result.amount!!) // 500.00 * 100 = 50000 paise
    assertTrue(result.confidence > 0.5f)
  }

  @Test
  fun testGpaySmsParsing() {
    val sender = "GPay"
    val body = "You paid ₹250.00 to Zomato via Google Pay. Transaction ID: 1234567890"

    val result = SmsParser.parse(sender, body)

    assertNotNull(result.amount)
    assertEquals(25000L, result.amount!!)
    assertNotNull(result.merchant)
    assertTrue(result.merchant!!.contains("Zomato"))
  }

  @Test
  fun testPhonePeSmsParsing() {
    val sender = "PHONEPE"
    val body = "Rs. 1500.00 sent to Amazon Pay via PhonePe. Ref: 9876543210"

    val result = SmsParser.parse(sender, body)

    assertNotNull(result.amount)
    assertEquals(150000L, result.amount!!)
  }

  @Test
  fun testGenericAmountExtraction() {
    val sender = "UNKNOWN"
    val body = "Your account was charged Rs. 100.50 for Netflix subscription"

    val result = SmsParser.parse(sender, body)

    assertNotNull(result.amount)
    assertEquals(10050L, result.amount!!)
    // Low confidence for unknown sender
    assertTrue(result.confidence < 0.5f)
  }

  @Test
  fun testNoAmountReturnsNull() {
    val sender = "HDFCBK"
    val body = "Welcome to HDFC Bank! Your account is now active."

    val result = SmsParser.parse(sender, body)

    assertNull(result.amount)
    assertEquals(0f, result.confidence, 0.001f)
  }

  @Test
  fun testDedupHashGeneration() {
    val hash1 = generateDedupHash("sms", "HDFCBK", "INR 500 at Swiggy", 1705320000000)
    val hash2 = generateDedupHash("sms", "HDFCBK", "INR 500 at Swiggy", 1705320059000) // Same minute
    val hash3 = generateDedupHash("sms", "HDFCBK", "INR 500 at Swiggy", 1705320060000) // Next minute

    assertEquals(hash1, hash2)
    assertNotEquals(hash1, hash3)
  }

  @Test
  fun debitAndCreditAreTold() {
    assertEquals(com.nivi.app.automation.sms.Direction.DEBIT,
      SmsParser.parse("HDFCBK", "INR 500.00 debited from your A/c XX1234 at SWIGGY. Avl Bal: INR 10,000.00 Cr").direction)
    assertEquals(com.nivi.app.automation.sms.Direction.CREDIT,
      SmsParser.parse("HDFCBK", "Rs 85,000.00 credited to A/c XX1234 by SALARY ACME LTD").direction)
  }

  @Test
  fun otpIsNotAnExpense() {
    assertNull(SmsParser.parse("HDFCBK", "123456 is your OTP for a purchase of Rs 2,000 at AMAZON").amount)
  }

  @Test
  fun rsInsideAWordIsNotAnAmount() {
    assertNull(SmsParser.parse("HDFCBK", "Branch open for 5 hours 5 days a week").amount)
  }

  @Test
  fun paiseAreExact() {
    assertEquals(29L, SmsParser.parse("HDFCBK", "Rs 0.29 debited").amount)
  }

  @Test
  fun merchantFromCommonBankFormats() {
    assertEquals("SWIGGY BANGALORE", SmsParser.parse("HDFCBK", "INR 500.00 debited from your A/c XX1234 on 15/01/2024 at SWIGGY BANGALORE. Avl Bal: INR 10,000.00").merchant)
    assertEquals("Zomato", SmsParser.parse("GPay", "You paid ₹250.00 to Zomato via Google Pay. Transaction ID: 1234567890").merchant)
    assertEquals("Amazon Pay", SmsParser.parse("PHONEPE", "Rs. 1500.00 sent to Amazon Pay via PhonePe. Ref: 9876543210").merchant)
  }

  @Test
  fun promoMessagesAreSkipped() {
    assertNull(SmsParser.parse("AXISBK", "Get cashback of Rs 500 on your next purchase. Shop now!").amount)
    assertNull(SmsParser.parse("HDFCBK", "Pre-approved loan of Rs 2,00,000 for you. Apply now").amount)
    assertNull(SmsParser.parse("AMAZON", "Win vouchers worth Rs 1,000. Limited period offer").amount)
    // A real debit that mentions cashback still counts, because it names the card.
    assertNotNull(SmsParser.parse("ICICIB", "Rs 799 spent on ICICI card XX4321 at AMAZON. Cashback of Rs 40 credited later").amount)
  }

  @Test
  fun dedupHashIsStablePerMinuteAndDiffersByText() {
    // 1,200,000 ms and 1,230,000 ms are both in minute 20.
    val a = generateDedupHash("sms", "HDFCBK", "Rs 10 debited", 1_200_000)
    assertEquals(a, generateDedupHash("sms", "HDFCBK", "Rs 10 debited", 1_230_000))
    assertNotEquals(a, generateDedupHash("sms", "HDFCBK", "Rs 11 debited", 1_200_000))
    assertNotEquals(a, generateDedupHash("sms", "HDFCBK", "Rs 10 debited", 1_260_000))
  }
}
