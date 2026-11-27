package com.example.smsgateway

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = getSharedPreferences("cfg", MODE_PRIVATE)
        val url = EditText(this).apply {
            hint = "Server URL (https://...)"
            setText(p.getString("url", ""))
        }
        val tok = EditText(this).apply {
            hint = "Device Token"
            setText(p.getString("tok", ""))
        }
        val btn = Button(this).apply {
            text = "Save & Allow SMS"
            setOnClickListener {
                p.edit()
                    .putString("url", url.text.toString().trim().trimEnd('/'))
                    .putString("tok", tok.text.toString().trim())
                    .apply()
                requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 1)
                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show()
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(url)
            addView(tok)
            addView(btn)
        })
    }
}
