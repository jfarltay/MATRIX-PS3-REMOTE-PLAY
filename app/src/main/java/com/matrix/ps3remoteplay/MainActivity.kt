package com.matrix.ps3remoteplay

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.net.wifi.WifiManager
import android.content.Context
import java.net.InetAddress

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var address: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 12, 22)
        window.navigationBarColor = Color.rgb(8, 12, 22)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 28)
            setBackgroundColor(Color.rgb(8, 12, 22))
        }
        fun label(value: String, size: Float, color: Int = Color.WHITE) =
            TextView(this).apply { text = value; textSize = size; setTextColor(color) }
        root.addView(label("MATRIX", 34f).apply { setTextColor(Color.rgb(0, 220, 190)) })
        root.addView(label("PS3 REMOTE PLAY", 18f))
        root.addView(label("نسخة التطوير 0.1.0", 13f, Color.LTGRAY))
        root.addView(label("اتصل بنفس شبكة Wi-Fi الخاصة بجهاز PS3.", 16f).apply {
            setPadding(0, 42, 0, 12)
        })
        address = EditText(this).apply {
            hint = "عنوان PS3 مثل 192.168.1.20"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        root.addView(address, LinearLayout.LayoutParams(-1, -2))
        val check = Button(this).apply {
            text = "فحص الاتصال المحلي"
            setOnClickListener { checkNetwork() }
        }
        root.addView(check)
        status = label("الحالة: بانتظار الفحص", 14f, Color.rgb(255, 200, 90)).apply {
            setPadding(0, 20, 0, 12)
        }
        root.addView(status)
        root.addView(label(
            "تنبيه: استقبال بث PS3 والتسجيل غير مفعّلين بعد. تسجيل الجهاز مع PS3 وفك تشفير/ترميز الفيديو ما زالا قيد التطوير؛ هذه النسخة لا تدّعي أنها Remote Play مكتمل.",
            14f, Color.LTGRAY
        ))
        setContentView(root)
    }

    private fun checkNetwork() {
        val ip = address.text.toString().trim()
        if (ip.isBlank()) {
            status.text = "اكتب عنوان IP لجهاز PS3 أولاً."
            return
        }
        try {
            val parsed = InetAddress.getByName(ip)
            if (!parsed.hostAddress.equals(ip)) {
                status.text = "اكتب عنوان IPv4 صحيحاً."
                return
            }
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val local = wifi.connectionInfo.ipAddress
            val localIp = listOf(0, 8, 16, 24).joinToString(".") { ((local shr it) and 255).toString() }
            status.text = if (localIp != "0.0.0.0") {
                "الهاتف على Wi-Fi بعنوان $localIp. تم التحقق من صيغة عنوان PS3؛ لم يتم إنشاء جلسة بث."
            } else {
                "الهاتف غير متصل بشبكة Wi-Fi حالياً."
            }
        } catch (_: Exception) {
            status.text = "عنوان IP غير صالح."
        }
    }
}
