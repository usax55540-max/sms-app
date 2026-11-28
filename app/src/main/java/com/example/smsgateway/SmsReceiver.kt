package com.example.smsgateway

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(i)
        if (msgs.isNullOrEmpty()) return
        val sender = msgs[0].originatingAddress ?: ""
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        if (Config.ONLY_SENDER.isNotEmpty() &&
            !sender.uppercase().contains(Config.ONLY_SENDER.uppercase())) return
        val pending = goAsync()
        Thread {
            try {
                val json = JSONObject().put("sender", sender).put("body", body).toString()
                for (attempt in 1..2) {
                    try {
                        val conn = URL(Config.SERVER_URL + "/device/sms").openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.doOutput = true
                        conn.connectTimeout = 25000
                        conn.readTimeout = 25000
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.setRequestProperty("X-Device-Token", Config.DEVICE_TOKEN)
                        conn.outputStream.use { it.write(json.toByteArray()) }
                        val code = conn.responseCode
                        conn.disconnect()
                        if (code == 200) break
                    } catch (e: Exception) {
                    }
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
