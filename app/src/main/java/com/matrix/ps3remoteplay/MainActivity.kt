package com.matrix.ps3remoteplay

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.content.Context
import android.net.wifi.WifiManager
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.InetAddress
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.NetworkInterface
import java.net.Inet4Address
import java.util.Collections
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var ipInput: EditText
    private lateinit var pinInput: EditText
    private lateinit var pairingStatus: TextView
    private lateinit var networkValue: TextView
    private lateinit var videoState: TextView
    private lateinit var fpsValue: TextView
    private lateinit var resolutionValue: TextView
    private lateinit var latencyValue: TextView
    private lateinit var qualityValue: TextView
    private lateinit var fpsTargetValue: TextView
    private var selectedQuality = "تلقائي"
    private var selectedFps = "60 FPS"

    private val bg = Color.rgb(7, 11, 20)
    private val panel = Color.rgb(17, 25, 40)
    private val cyan = Color.rgb(0, 225, 200)
    private val muted = Color.rgb(155, 170, 190)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(28))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply { addView(page) }

        page.addView(text("MATRIX", 32f, cyan, true))
        page.addView(text("PS3 REMOTE PLAY", 15f, white, true))
        page.addView(text("NETWORK STREAMING • DEVELOPMENT BUILD 0.2", 10f, muted))
        page.addView(space(18))

        val networkCard = card()
        networkCard.addView(text("ربط جهاز PS3", 19f, white, true))
        networkCard.addView(text("خلّي الهاتف والـ PS3 على نفس شبكة Wi-Fi. عنوان جهازك المحفوظ: 192.168.0.200.", 13f, muted))
        networkCard.addView(instructionCard("1", "🎮 شلون أطلع IP جهاز PS3؟", "من XMB افتح Settings ← Network Settings ← Settings and Connection Status List ← IP Address.", "عنوان جهازك: 192.168.0.200"))
        ipInput = EditText(this).apply {
            hint = "192.168.0.200"
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
            textSize = 16f
            setPadding(dp(12), dp(10), dp(12), dp(10))
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        ipInput.setText("192.168.0.200")
        networkCard.addView(ipInput, matchWrap())
        val check = Button(this).apply {
            text = "فحص الشبكة وعنوان PS3"
            setOnClickListener { checkNetwork() }
        }
        networkCard.addView(check, matchWrap())
        val discover = Button(this).apply {
            text = "اكتشاف PS3 تلقائياً على الشبكة"
            setOnClickListener { discoverPs3(null) }
        }
        networkCard.addView(discover, matchWrap())
        val discoverIp = Button(this).apply {
            text = "اكتشاف PS3 بعنوان IP المدخل"
            setOnClickListener { discoverPs3(ipInput.text.toString().trim()) }
        }
        networkCard.addView(discoverIp, matchWrap())
        val probe = Button(this).apply {
            text = "فحص منفذ جلسة PREMO (TCP 9293)"
            setOnClickListener { probePremoPort(ipInput.text.toString().trim()) }
        }
        networkCard.addView(probe, matchWrap())
        networkValue = text("الشبكة: لم يتم الفحص", 13f, muted)
        networkCard.addView(networkValue)
        status = text("الحالة: بانتظار عنوان IP", 13f, Color.rgb(255, 194, 90), true)
        networkCard.addView(status)
        networkCard.addView(space(12))
        networkCard.addView(text("الطريقة الثانية: رمز تسجيل Remote Play", 16f, cyan, true))
        networkCard.addView(instructionCard("2", "🔢 شلون أطلع رمز التسجيل؟", "على PS3 افتح Settings ← Remote Play Settings ← Register Device. تظهر شاشة زرقاء فيها رمز من 8 أرقام ووقت متبقٍ.", "أدخل الرمز الظاهر على جهازك أنت؛ لا تستخدم رمزاً قديماً."))
        networkCard.addView(text("أدخل الرمز المؤقت الظاهر على PS3 لفحص الصيغة محلياً فقط. التطبيق لا يرسل الرمز إلى الجهاز حالياً، ولا يبدأ الاقتران؛ لا تشارك الرمز مع أي شخص.", 12f, muted))
        pinInput = EditText(this).apply {
            hint = "رمز التسجيل - 8 أرقام"
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
            textSize = 18f
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        networkCard.addView(pinInput, matchWrap())
        val register = Button(this).apply {
            text = "فحص صيغة الرمز فقط"
            setOnClickListener { validateRegistrationCode() }
        }
        networkCard.addView(register, matchWrap())
        pairingStatus = text("حالة التسجيل: لم يبدأ", 12f, muted)
        networkCard.addView(pairingStatus)
        networkCard.addView(text("ملاحظة: لا تتصل بنقطة وصول أو تغيّر إعدادات الشبكة اعتماداً على هذه الشاشة. الاقتران الفعلي غير منفذ بعد.", 11f, muted))
        page.addView(networkCard)

        page.addView(space(14))
        page.addView(text("شاشة اللعب", 19f, white, true))
        val videoCard = card()
        videoCard.gravity = Gravity.CENTER
        videoCard.minimumHeight = dp(190)
        videoCard.addView(text("▶", 42f, cyan, true).apply { gravity = Gravity.CENTER })
        videoState = text("لا يوجد بث فيديو متصل", 15f, white, true).apply { gravity = Gravity.CENTER }
        videoCard.addView(videoState)
        videoCard.addView(text("تظهر صورة PS3 هنا بعد اكتمال التسجيل وإنشاء جلسة البث وفك ترميز الفيديو.", 12f, muted).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
        })
        page.addView(videoCard)

        page.addView(space(14))
        page.addView(text("مراقبة الأداء", 19f, white, true))
        val metrics = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val m1 = metric("FPS الفعلي", "—")
        val m2 = metric("الدقة الفعلية", "—")
        val m3 = metric("التأخير", "—")
        fpsValue = m1.second
        resolutionValue = m2.second
        latencyValue = m3.second
        metrics.addView(m1.first, LinearLayout.LayoutParams(0, dp(88), 1f).apply { marginEnd = dp(6) })
        metrics.addView(m2.first, LinearLayout.LayoutParams(0, dp(88), 1f).apply { marginEnd = dp(6) })
        metrics.addView(m3.first, LinearLayout.LayoutParams(0, dp(88), 1f))
        page.addView(metrics)

        page.addView(space(14))
        page.addView(text("إعدادات جودة البث المطلوبة", 19f, white, true))
        val settings = card()
        settings.addView(text("الدقة المستهدفة", 14f, muted, true))
        qualityValue = text("الوضع المختار: $selectedQuality", 13f, cyan)
        settings.addView(qualityValue)
        settings.addView(choiceRow(listOf("تلقائي", "720p", "1080p"), true))
        settings.addView(space(8))
        settings.addView(text("معدل الإطارات المستهدف", 14f, muted, true))
        fpsTargetValue = text("الهدف المختار: $selectedFps", 13f, cyan)
        settings.addView(fpsTargetValue)
        settings.addView(choiceRow(listOf("30 FPS", "60 FPS", "120 FPS"), false))
        settings.addView(text("هذه اختيارات مستهدفة للواجهة فقط؛ لا تغيّر بث PS3 فعلياً قبل اكتمال بروتوكول الاتصال وفك الترميز.", 11f, muted))
        page.addView(settings)

        page.addView(space(14))
        page.addView(text("ميزات التطبيق", 18f, white, true))
        val features = card()
        listOf(
            "✓ إدخال IP وفحص الشبكة المحلية",
            "✓ فحص محلي لصيغة الرمز (8 أرقام) دون إرساله",
            "✓ التحقق من أن الجهازين على نفس الشبكة الفرعية",
            "✓ لوحة قياس FPS والدقة والتأخير (تنتظر بيانات البث)",
            "✓ خيارات جودة وFPS مستهدفة",
            "… إرسال طلب التسجيل المشفّر: متوقف — قيمة سياق IV ذات 8 بايت غير محسومة",
            "… استقبال الفيديو والصوت والتحكم والتسجيل: غير مفعّل بعد"
        ).forEach { features.addView(text(it, 12f, if (it.startsWith("✓")) cyan else muted)) }
        page.addView(features)
        page.addView(space(12))
        page.addView(text("مهم: نجاح فحص الشبكة لا يعني أن شاشة PS3 بدأت بالبث. يلزم إكمال تسجيل الجهاز وبروتوكول PREMO وفك تشفير الفيديو؛ لن نعرض FPS أو دقة وهمية.", 12f, Color.rgb(255, 194, 90)))

        setContentView(scroll)
    }

    private fun instructionCard(number: String, heading: String, steps: String, example: String): LinearLayout {
        val guide = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(10, 39, 55))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val badge = TextView(this).apply {
            text = number
            textSize = 19f
            setTextColor(bg)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setBackgroundColor(cyan)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
        }
        top.addView(badge)
        top.addView(text(heading, 15f, white, true).apply { setPadding(dp(10), 0, 0, 0) })
        guide.addView(top)
        guide.addView(text(steps, 12f, white))
        guide.addView(text(example, 12f, cyan, true))
        return guide
    }

    private fun probePremoPort(ip: String) {
        if (parseIpv4(ip) == null) {
            status.text = "اكتب عنوان IP صحيحاً أولاً."
            return
        }
        status.text = "جارٍ فحص منفذ PREMO..."
        worker.execute {
            val result = try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, 9293), 1800)
                    "منفذ TCP 9293 مفتوح على $ip. هذا يؤكد الوصول لخدمة PREMO فقط، وليس اكتمال الاقتران أو جلسة الفيديو."
                }
            } catch (e: Exception) {
                "تعذّر فتح TCP 9293 على $ip: ${e.message ?: "لا يوجد رد"}"
            }
            runOnUiThread { status.text = result }
        }
    }

    private fun discoverPs3(targetIp: String?) {
        if (targetIp != null && parseIpv4(targetIp) == null) {
            status.text = "عنوان IP غير صحيح. اكتب IPv4 مثل 192.168.1.20"
            return
        }
        status.text = if (targetIp == null) "جارٍ اكتشاف أجهزة PS3 على شبكة Wi-Fi الحالية..." else "جارٍ فحص العنوان $targetIp..."
        worker.execute {
            val results = LinkedHashMap<String, String>()
            var diagnostic = ""
            try {
                val socket = DatagramSocket()
                socket.broadcast = true
                socket.soTimeout = 350
                val srch = byteArrayOf(0x53, 0x52, 0x43, 0x48)
                val targets = LinkedHashSet<InetAddress>()
                if (targetIp != null) {
                    targets.add(InetAddress.getByName(targetIp))
                } else {
                    targets.add(InetAddress.getByName("255.255.255.255"))
                    for (iface in Collections.list(NetworkInterface.getNetworkInterfaces())) {
                        if (!iface.isUp || iface.isLoopback) continue
                        for (entry in iface.interfaceAddresses) {
                            if (entry.address is Inet4Address) entry.broadcast?.let { targets.add(it) }
                        }
                    }
                }
                for (destination in targets) {
                    socket.send(DatagramPacket(srch, srch.size, destination, 9293))
                }
                val deadline = System.currentTimeMillis() + 3500
                while (System.currentTimeMillis() < deadline) {
                    val buffer = ByteArray(256)
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                        if (packet.length >= 156 && String(buffer, 0, 4, Charsets.US_ASCII) == "RESP") {
                            val ip = packet.address.hostAddress ?: continue
                            val mac = buffer.copyOfRange(10, 16).joinToString(":") { "%02X".format(it.toInt() and 255) }
                            val nickname = String(buffer, 16, 128, Charsets.US_ASCII).trimEnd('\u0000').ifBlank { "PS3" }
                            results[ip] = "$nickname | MAC: $mac | اكتشاف PREMO"
                        }
                    } catch (_: SocketTimeoutException) { }
                }
                socket.close()

                if (targetIp != null && results.isEmpty()) {
                    val tcp = try {
                        Socket().use { it.connect(InetSocketAddress(targetIp, 9293), 1800) }
                        true
                    } catch (_: Exception) { false }
                    if (tcp) results[targetIp] = "خدمة TCP 9293 مفتوحة — لم يصل رد PREMO UDP"
                }

                if (targetIp == null && results.isEmpty()) {
                    val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                    @Suppress("DEPRECATION")
                    val dhcp = wifi.dhcpInfo
                    val local = dhcp.ipAddress
                    val mask = dhcp.netmask
                    if (local != 0 && mask != 0) {
                        val base = local and mask
                        val broadcast = base or mask.inv()
                        val hostCount = (broadcast.toLong() - base.toLong()).coerceAtLeast(0)
                        if (hostCount in 2..256) {
                            val pool = Executors.newFixedThreadPool(32)
                            try {
                                val tasks = (1L until hostCount).map { offset ->
                                    pool.submit<String?> {
                                        val candidate = intToIp((base.toLong() + offset).toInt())
                                        if (candidate == intToIp(local)) return@submit null
                                        try {
                                            Socket().use { it.connect(InetSocketAddress(candidate, 9293), 450) }
                                            candidate
                                        } catch (_: Exception) { null }
                                    }
                                }
                                tasks.forEach { task -> task.get()?.let { results[it] = "منفذ TCP 9293 مفتوح — يحتاج تأكيد PREMO" } }
                            } finally {
                                pool.shutdownNow()
                            }
                        } else {
                            diagnostic = "نطاق الشبكة أكبر من حد الفحص التلقائي؛ جرّب IP الجهاز مباشرة."
                        }
                    } else {
                        diagnostic = "الهاتف غير متصل بشبكة Wi-Fi أو تعذّر قراءة نطاق الشبكة."
                    }
                }
            } catch (e: Exception) {
                diagnostic = "تعذّر الاكتشاف: ${e.javaClass.simpleName}: ${e.message ?: "خطأ شبكة"}"
            }
            runOnUiThread {
                if (results.isEmpty()) {
                    status.text = diagnostic.ifBlank { "لم يتم العثور على PS3. تأكد أن الجهازين على نفس شبكة Wi-Fi وأن عزل الأجهزة متوقف." }
                } else {
                    val firstIp = results.keys.first()
                    ipInput.setText(firstIp)
                    videoState.text = "تم العثور على ${results.size} عنوان/خدمة — لم يبدأ بث الفيديو"
                    status.text = "نتائج البحث على الشبكة الحالية:\n" + results.entries.joinToString("\n") { (ip, info) -> "$ip — $info" } +
                        "\n\nملاحظة: رد PREMO يؤكد اكتشاف PS3؛ فتح TCP وحده لا يثبت أنه PS3."
                }
            }
        }
    }

    private fun validateRegistrationCode() {
        val pin = pinInput.text.toString().trim()
        pairingStatus.text = when {
            pin.length != 8 || pin.any { !it.isDigit() } -> "أدخل الرمز المؤقت كاملاً: 8 أرقام."
            else -> "الصيغة صحيحة محلياً فقط. لم يُرسل الرمز ولم تبدأ عملية التسجيل؛ طلب PREMO مشفّر ويتطلب قيمة سياق 8 بايت لم تُحسم بعد."
        }
    }

    private fun checkNetwork() {
        val target = parseIpv4(ipInput.text.toString().trim())
        if (target == null) {
            status.text = "اكتب IPv4 صحيحاً، مثال 192.168.1.20"
            return
        }
        status.text = "جارٍ فحص الشبكة..."
        worker.execute {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val dhcp = wifi.dhcpInfo
            @Suppress("DEPRECATION")
            val ipInt = dhcp.ipAddress
            val maskInt = dhcp.netmask
            val localIp = intToIp(ipInt)
            val mask = intToIp(maskInt)
            val localBytes = intToBytes(ipInt)
            val maskBytes = intToBytes(maskInt)
            val sameSubnet = ipInt != 0 && (0..3).all { (localBytes[it].toInt() and maskBytes[it].toInt()) == (target[it].toInt() and maskBytes[it].toInt()) }
            val ping = try { InetAddress.getByAddress(target).isReachable(1200) } catch (_: Exception) { false }
            runOnUiThread {
                networkValue.text = if (ipInt == 0) "الهاتف غير متصل بـ Wi-Fi أو تعذّر قراءة إعدادات DHCP."
                    else "IP الهاتف: $localIp   •   قناع الشبكة: $mask"
                when {
                    ipInt == 0 -> status.text = "تعذّر قراءة شبكة Wi-Fi."
                    sameSubnet && ping -> status.text = "العنوان ضمن نفس الشبكة والجهاز يرد على فحص الوصول. هذا ليس اتصال بث."
                    sameSubnet -> status.text = "العنوان ضمن نفس الشبكة. PS3 لم يرد على فحص الوصول؛ قد يمنع ICMP."
                    else -> status.text = "عنوان PS3 ليس ضمن نفس الشبكة الفرعية للهاتف."
                }
            }
        }
    }

    private fun parseIpv4(value: String): ByteArray? {
        val parts = value.split(".")
        if (parts.size != 4) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        if (nums.any { it !in 0..255 }) return null
        return ByteArray(4) { nums[it].toByte() }
    }

    private fun intToBytes(value: Int) = byteArrayOf(value.toByte(), (value shr 8).toByte(), (value shr 16).toByte(), (value shr 24).toByte())
    private fun intToIp(value: Int): String = intToBytes(value).joinToString(".") { (it.toInt() and 255).toString() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(5), 0, dp(5))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setBackgroundColor(panel)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    private fun metric(label: String, value: String): Pair<LinearLayout, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            setBackgroundColor(panel)
        }
        box.addView(text(label, 11f, muted))
        val number = text(value, 22f, cyan, true)
        box.addView(number)
        return Pair(box, number)
    }

    private fun choiceRow(options: List<String>, quality: Boolean): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        options.forEach { option ->
            val button = Button(this).apply {
                text = option
                textSize = 10f
                setOnClickListener {
                    if (quality) {
                        selectedQuality = option
                        qualityValue.text = "الوضع المختار: $selectedQuality"
                    } else {
                        selectedFps = option
                        fpsTargetValue.text = "الهدف المختار: $selectedFps"
                    }
                }
            }
            row.addView(button, LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                marginEnd = dp(3)
            })
        }
        return row
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
