package com.example.smsgateway

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    val BG = Color.parseColor("#0B0B10")
    val CARD = Color.parseColor("#17171F")
    val GOLD = Color.parseColor("#D4AF37")
    val GREEN = Color.parseColor("#2E9E5B")
    val RED = Color.parseColor("#C0392B")
    lateinit var p: SharedPreferences
    var logo: ImageView? = null

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    fun box(c: Int, r: Int = 16) = GradientDrawable().apply {
        setColor(c)
        cornerRadius = dp(r).toFloat()
    }

    fun tv(t: String, s: Float = 14f, c: Int = Color.WHITE, b: Boolean = false) = TextView(this).apply {
        text = t
        textSize = s
        setTextColor(c)
        if (b) setTypeface(null, Typeface.BOLD)
    }

    fun btn(t: String, c: Int, f: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        background = box(c, 12)
        setTextColor(if (c == GOLD) Color.BLACK else Color.WHITE)
        setOnClickListener { f() }
    }

    fun edit(h: String, v: String, pass: Boolean = false) = EditText(this).apply {
        hint = h
        setHintTextColor(Color.GRAY)
        setTextColor(Color.WHITE)
        setText(v)
        background = box(CARD, 12)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setSingleLine()
        if (pass) inputType = 129
    }

    fun col() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(40), dp(20), dp(20))
        setBackgroundColor(BG)
    }

    fun add(parent: LinearLayout, v: View, top: Int = 12) {
        parent.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    }

    fun api(method: String, path: String, body: String? = null, cb: (Int, JSONObject) -> Unit) {
        Thread {
            var code = 0
            var js: JSONObject
            try {
                val c = URL((p.getString("url", "") ?: "") + path).openConnection() as HttpURLConnection
                c.requestMethod = method
                c.connectTimeout = 60000
                c.readTimeout = 60000
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("X-Owner-Token", p.getString("otok", "") ?: "")
                if (body != null) {
                    c.doOutput = true
                    c.outputStream.use { it.write(body.toByteArray()) }
                }
                code = c.responseCode
                val s = (if (code < 400) c.inputStream else c.errorStream).bufferedReader().readText()
                js = JSONObject(s)
            } catch (e: Exception) {
                js = JSONObject().put("error", e.message ?: "error")
            }
            runOnUiThread { cb(code, js) }
        }.start()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = getSharedPreferences("cfg", MODE_PRIVATE)
        if ((p.getString("otok", "") ?: "").isEmpty()) showLogin() else showDash()
    }

    fun showLogin() {
        val l = col()
        l.gravity = Gravity.CENTER_VERTICAL
        add(l, tv("GATEWAY X", 32f, GOLD, true).apply { gravity = Gravity.CENTER })
        add(l, tv("Owner Panel", 14f, Color.GRAY).apply { gravity = Gravity.CENTER }, 4)
        val url = edit("Server URL (https://...)", p.getString("url", "") ?: "")
        val pw = edit("Owner Password (ADMIN_PASSWORD)", "", true)
        val tok = edit("Device Token (SMS ke liye)", p.getString("tok", "") ?: "")
        add(l, url, 32)
        add(l, pw)
        add(l, tok)
        val loginBtn = btn("LOGIN", GOLD) {
            p.edit()
                .putString("url", url.text.toString().trim().trimEnd('/'))
                .putString("tok", tok.text.toString().trim())
                .apply()
            api("POST", "/owner/login", JSONObject().put("password", pw.text.toString()).toString()) { code, j ->
                if (code == 200) {
                    p.edit().putString("otok", j.getString("token")).apply()
                    requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 1)
                    showDash()
                } else {
                    Toast.makeText(this, j.optString("error", "login fail"), Toast.LENGTH_LONG).show()
                }
            }
        }
        add(l, loginBtn, 20)
        setContentView(l)
    }

    fun loadLogo(iv: ImageView) {
        val f = File(filesDir, "logo.png")
        if (f.exists()) iv.setImageBitmap(BitmapFactory.decodeFile(f.path))
        else iv.setImageResource(R.drawable.ic_logo)
    }

    fun showTest() {
        val l = col()
        l.setPadding(dp(8), dp(24), dp(8), dp(8))
        add(l, btn("< Back", CARD) { showDash() }, 0)
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.setBackgroundColor(BG)
        wv.loadUrl((p.getString("url", "") ?: "") + "/pay?amt=1&note=Test")
        l.addView(wv, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(l)
    }

    fun showDash() {
        val root = col()
        val sv = ScrollView(this)
        sv.setBackgroundColor(BG)
        sv.addView(root)

        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        val lg = ImageView(this)
        lg.background = box(CARD, 12)
        loadLogo(lg)
        logo = lg
        head.addView(lg, LinearLayout.LayoutParams(dp(52), dp(52)))
        head.addView(tv("  GATEWAY X", 24f, GOLD, true))
        root.addView(head)

        fun statRow(t1: String, t2: String): Pair<TextView, TextView> {
            val row = LinearLayout(this)
            fun card(t: String): TextView {
                val c = LinearLayout(this)
                c.orientation = LinearLayout.VERTICAL
                c.background = box(CARD)
                c.setPadding(dp(16), dp(14), dp(16), dp(14))
                c.addView(tv(t, 12f, Color.GRAY))
                val v = tv("-", 22f, GOLD, true)
                c.addView(v)
                val lp = LinearLayout.LayoutParams(0, -2, 1f)
                lp.setMargins(dp(4), 0, dp(4), 0)
                row.addView(c, lp)
                return v
            }
            val a = card(t1)
            val b2 = card(t2)
            add(root, row, 14)
            return Pair(a, b2)
        }

        val (vTotal, vAmt) = statRow("TOTAL ORDERS", "TOTAL PAYMENTS")
        val (vPaid, vPend) = statRow("SUCCESS", "PENDING")
        val (vSms, vKey) = statRow("SMS RECEIVED", "API KEY")

        var load: () -> Unit = {}

        add(root, btn("TEST GATEWAY (Rs 1)", GOLD) { showTest() }, 16)

        // API key card
        val kc = LinearLayout(this)
        kc.orientation = LinearLayout.VERTICAL
        kc.background = box(CARD)
        kc.setPadding(dp(16), dp(14), dp(16), dp(14))
        kc.addView(tv("API KEY", 12f, Color.GRAY))
        val keyTv = tv("-", 13f, Color.WHITE)
        keyTv.setTextIsSelectable(true)
        kc.addView(keyTv)
        val kr = LinearLayout(this)
        kr.addView(btn("Generate", GREEN) {
            api("POST", "/owner/key/new", "{}") { _, j ->
                Toast.makeText(this, if (j.has("key")) "Nayi key ban gayi" else j.optString("error"), Toast.LENGTH_SHORT).show()
                load()
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        kr.addView(btn("Copy", CARD) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("key", keyTv.text.toString()))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, -2, 1f))
        kr.addView(btn("Revoke", RED) {
            AlertDialog.Builder(this).setMessage("Key revoke karni hai? Website ka payment check band ho jayega.")
                .setPositiveButton("Haan") { _, _ ->
                    api("POST", "/owner/key/revoke", "{}") { _, _ -> load() }
                }
                .setNegativeButton("Nahi", null).show()
        }, LinearLayout.LayoutParams(0, -2, 1f))
        kc.addView(kr)
        add(root, kc, 14)

        // UPI card
        val uc = LinearLayout(this)
        uc.orientation = LinearLayout.VERTICAL
        uc.background = box(CARD)
        uc.setPadding(dp(16), dp(14), dp(16), dp(14))
        uc.addView(tv("UPI ID (QR isi se banega)", 12f, Color.GRAY))
        val upiEt = edit("name@bank", "")
        uc.addView(upiEt)
        uc.addView(btn("Save UPI", GOLD) {
            api("POST", "/owner/upi", JSONObject().put("upi", upiEt.text.toString().trim()).toString()) { _, j ->
                Toast.makeText(this, if (j.has("upi")) "UPI save ho gayi" else j.optString("error"), Toast.LENGTH_LONG).show()
            }
        })
        add(root, uc, 14)

        val bar = LinearLayout(this)
        bar.addView(btn("Refresh", GOLD) { load() }, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(btn("Logo", CARD) {
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 7)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(btn("Logout", RED) {
            p.edit().remove("otok").apply()
            showLogin()
        }, LinearLayout.LayoutParams(0, -2, 1f))
        add(root, bar, 14)

        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        add(root, list, 8)
        setContentView(sv)

        fun act(id: String, a: String) {
            AlertDialog.Builder(this)
                .setMessage("Pehle bank me payment check kar lo. $a karna hai?")
                .setPositiveButton("Haan") { _, _ ->
                    api("POST", "/owner/order/$id/$a", "{}") { _, _ -> load() }
                }
                .setNegativeButton("Nahi", null)
                .show()
        }

        load = {
            api("GET", "/owner/stats") { code, j ->
                if (code == 401) {
                    p.edit().remove("otok").apply()
                    showLogin()
                } else if (code != 200) {
                    Toast.makeText(this, j.optString("error", "error"), Toast.LENGTH_LONG).show()
                } else {
                    vTotal.text = j.getInt("total").toString()
                    vAmt.text = "Rs " + String.format("%.2f", j.getDouble("amount"))
                    vPaid.text = j.getInt("paid").toString()
                    vPend.text = j.getInt("pending").toString()
                    vSms.text = j.getInt("sms").toString()
                    val k = j.optString("key", "")
                    vKey.text = if (k.isEmpty()) "NONE" else "ACTIVE"
                    keyTv.text = if (k.isEmpty()) "Koi key nahi. Generate dabao." else k
                    if (upiEt.text.toString().isEmpty()) upiEt.setText(j.optString("upi", ""))
                    list.removeAllViews()
                    val arr = j.getJSONArray("orders")
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val st = o.getString("status")
                        val id = o.getString("order_id")
                        val c = LinearLayout(this)
                        c.orientation = LinearLayout.VERTICAL
                        c.background = box(CARD)
                        c.setPadding(dp(16), dp(12), dp(16), dp(12))
                        val stColor = when (st) {
                            "paid" -> GREEN
                            "pending" -> GOLD
                            "rejected" -> RED
                            else -> Color.GRAY
                        }
                        c.addView(tv("Rs " + String.format("%.2f", o.getDouble("amount")) + "   " + st.uppercase(), 16f, stColor, true))
                        c.addView(tv(id, 11f, Color.GRAY))
                        if (st == "pending" || st == "expired") {
                            val r = LinearLayout(this)
                            r.addView(btn("Approve", GREEN) { act(id, "approve") }, LinearLayout.LayoutParams(0, -2, 1f))
                            r.addView(btn("Reject", RED) { act(id, "reject") }, LinearLayout.LayoutParams(0, -2, 1f))
                            c.addView(r)
                        }
                        add(list, c, 8)
                    }
                }
            }
        }
        load()
    }

    override fun onActivityResult(rc: Int, res: Int, data: Intent?) {
        super.onActivityResult(rc, res, data)
        if (rc == 7 && res == RESULT_OK && data?.data != null) {
            try {
                val o = BitmapFactory.Options()
                o.inSampleSize = 4
                val bmp = contentResolver.openInputStream(data.data!!).use {
                    BitmapFactory.decodeStream(it, null, o)
                }
                File(filesDir, "logo.png").outputStream().use {
                    bmp!!.compress(Bitmap.CompressFormat.PNG, 90, it)
                }
                logo?.let { loadLogo(it) }
            } catch (e: Exception) {
                Toast.makeText(this, "Photo nahi lag payi", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
