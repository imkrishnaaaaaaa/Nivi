package com.nivi.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Keeps bank and payment SMS. A long SMS arrives in parts, so parts from one sender are joined first. */
class SmsCaptureReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
    val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
    parts.groupBy { it.originatingAddress.orEmpty() }.forEach { (sender, msgs) ->
      val body = msgs.joinToString("") { it.messageBody.orEmpty() }
      if (CaptureFilter.keepSms(sender, body)) CaptureStore.save(context, "sms", sender, null, body, msgs.first().timestampMillis)
    }
  }
}
