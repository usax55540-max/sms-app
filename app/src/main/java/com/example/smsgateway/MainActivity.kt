package com.example.smsgateway

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    lateinit var status: TextView
    lateinit var server: TextView

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    fun smsOk() = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val gold = Color.parseColor("#D4AF37")
        val card = GradientDrawable().apply {
            setColor(Color.parseColor("#17171F")); cornerRadius = dp(18).toFloat()
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B0B10"))
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        val logo = ImageView(this).apply { setImageResource(R.drawable.ic_logo) }
        root.addView(logo, LinearLayout.LayoutParams(dp(96), dp(96)))
        root.addView(TextView(this).apply {
            text = "GATEWAY X"; textSize = 30f; setTextColor(gold)
            setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Payment verifier"; setTextColor(Color.GRAY); gravity = Gravity.CENTER
        })
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = card
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }
        status = TextView(this).apply { textSize = 18f; setTypeface(null, Typeface.BOLD) }
        server = TextView(this).apply { setTextColor(Color.GRAY); text = "Server: check nahi kiya" }
        box.addView(status)
        box.addView(server)
        root.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(28) })
        val btn = Button(this).apply {
            text = "Server check karo"; isAllCaps = false; setTextColor(Color.BLACK)
            background = GradientDrawable().apply { setColor(gold); cornerRadius = dp(12).toFloat() }
            setOnClickListener { checkServer() }
        }
        root.addView(btn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        setContentView(root)
        if (!smsOk()) requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 1)
    }

    override fun onResume() {
        super.onResume()
        if (smsOk()) {
            status.text = "ACTIVE - SMS verify chalu"
            status.setTextColor(Color.parseColor("#2E9E5B"))
        } else {
            status.text = "SMS permission chahiye"
            status.setTextColor(Color.parseColor("#C0392B"))
        }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(rc, p, r)
        onResume()
    }

    fun checkServer() {
        server.text = "Server check ho raha hai..."
        Thread {
            val msg = try {
                val c = URL(Config.SERVER_URL + "/health").openConnection() as HttpURLConnection
                c.connectTimeout = 60000; c.readTimeout = 60000
                if (c.responseCode == 200) "Server: ONLINE" else "Server: error " + c.responseCode
            } catch (e: Exception) {
                "Server: offline (" + (e.message ?: "") + ")"
            }
            runOnUiThread { server.text = msg }
        }.start()
    }
}
