package com.matrix.ps3remoteplay

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.content.Context
import android.net.wifi.WifiManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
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
        val lockedStep = card()
        lockedStep.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(text("🔒", 25f, Color.rgb(255, 194, 90), true))
            addView(text("الخطوة الثانية: تفعيل الربط", 17f, white, true).apply {
                setPadding(dp(9), 0, 0, 0)
            })
            addView(text("مقفلة", 11f, Color.rgb(255, 194, 90), true).apply {
                setPadding(dp(8), 0, 0, 0)
            })
        })
        lockedStep.addView(text("أدخل رمز Mobile Phone الظاهر حالياً على شاشة PS3. كل محاولة تسجيل جديدة تقبل الرمز الجديد؛ لا يوجد رمز ثابت محفوظ داخل التطبيق.", 14f, cyan, true))
        lockedStep.addView(text("تنبيه: فحص المصدر الحالي يؤكد أن تشفير طلب /sce/premo/regist ما زال ينقصه سياق IV موثّق. لذلك لن نرسل طلباً تخمينياً أو نعرض نجاح اقتران غير حقيقي.", 12f, muted))
        pinInput = EditText(this).apply {
            hint = "رمز PS3 — 8 أرقام"
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
            textSize = 18f
            gravity = Gravity.CENTER
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(android.text.InputFilter.LengthFilter(8))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        lockedStep.addView(pinInput, matchWrap())
        lockedStep.addView(Button(this).apply {
            text = "التحقق من صيغة رمز PS3"
            setOnClickListener { validateRegistrationCode() }
        }, matchWrap())
        networkCard.addView(lockedStep)
        pairingStatus = text("حالة الربط: لم يبدأ التسجيل — أدخل الرمز الحالي للتحقق من صيغته", 12f, muted)
        networkCard.addView(pairingStatus)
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
            "🔒 الخطوة الثانية: تفعيل الربط برمز 8 أرقام — مقفلة حتى اكتمال طريقة التسجيل",
            "✓ التحقق من أن الجهازين على نفس الشبكة الفرعية",
            "✓ لوحة قياس FPS والدقة والتأخير (تنتظر بيانات البث)",
            "✓ خيارات جودة وFPS مستهدفة",
            "… تسجيل PREMO: غير متاح حالياً — قيمة سياق التشفير المطلوبة غير محسومة",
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
        status.text = if (targetIp == null) "جارٍ اكتشاف PS3 عبر Wi-Fi..." else "جارٍ فحص $targetIp عبر Wi-Fi..."
        worker.execute {
            val results = LinkedHashMap<String, String>()
            val diagnostics = ArrayList<String>()
            var sent = 0
            var received = 0
            var invalid = 0
            var wifiIp = "غير معروف"
            var wifiNetwork: Network? = null
            try {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                wifiNetwork = cm.allNetworks.firstOrNull { network ->
                    cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                }
                val lp = wifiNetwork?.let { cm.getLinkProperties(it) }
                wifiIp = lp?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.address?.hostAddress ?: "غير معروف"
                if (wifiNetwork == null) {
                    diagnostics.add("أندرويد لم يعثر على شبكة Wi-Fi متصلة؛ افحص اتصال الهاتف بالراوتر.")
                } else {
                    diagnostics.add("واجهة Wi-Fi: $wifiIp")
                }

                val targets = LinkedHashSet<InetAddress>()
                if (targetIp != null) {
                    targets.add(InetAddress.getByName(targetIp))
                } else {
                    // First try limited and directed broadcasts, then unicast SRCH probes.
                    // Unicast probes help on routers/APs that suppress broadcast replies.
                    targets.add(InetAddress.getByName("255.255.255.255"))
                    for (iface in Collections.list(NetworkInterface.getNetworkInterfaces())) {
                        if (!iface.isUp || iface.isLoopback) continue
                        for (entry in iface.interfaceAddresses) {
                            val addr = entry.address
                            if (addr !is Inet4Address || addr.isLoopbackAddress || addr.isLinkLocalAddress) continue
                            val prefix = entry.networkPrefixLength.toInt()
                            if (prefix !in 1..30) continue
                            entry.broadcast?.let { targets.add(it) }

                            // Only probe small local IPv4 networks (/24 through /30).
                            // Avoid sweeping large office/public subnets.
                            if (prefix in 24..30) {
                                val raw = addr.address
                                val ipNumber = ((raw[0].toLong() and 255) shl 24) or
                                    ((raw[1].toLong() and 255) shl 16) or
                                    ((raw[2].toLong() and 255) shl 8) or
                                    (raw[3].toLong() and 255)
                                val hostBits = 32 - prefix
                                val hostMask = (1L shl hostBits) - 1L
                                val networkBase = ipNumber and hostMask.inv()
                                val firstHost = networkBase + 1L
                                val lastHost = (networkBase or hostMask) - 1L
                                var candidate = firstHost
                                while (candidate <= lastHost && targets.size < 520) {
                                    if (candidate != ipNumber) {
                                        val bytes = byteArrayOf(
                                            (candidate shr 24).toByte(),
                                            (candidate shr 16).toByte(),
                                            (candidate shr 8).toByte(),
                                            candidate.toByte()
                                        )
                                        targets.add(InetAddress.getByAddress(bytes))
                                    }
                                    candidate++
                                }
                            } else {
                                diagnostics.add("الشبكة /$prefix كبيرة؛ تم تجاوز فحص العناوين الفردية لتجنب مسح واسع.")
                            }
                        }
                    }
                }

                val socket = DatagramSocket(null)
                try {
                    socket.reuseAddress = true
                    socket.bind(InetSocketAddress(0))
                    socket.broadcast = true
                    socket.soTimeout = 300
                    // Force discovery traffic through the Wi-Fi network, not mobile data/VPN.
                    wifiNetwork?.bindSocket(socket)
                    val request = byteArrayOf(0x53, 0x52, 0x43, 0x48)
                    for (destination in targets) {
                        try {
                            socket.send(DatagramPacket(request, request.size, destination, 9293))
                            sent++
                        } catch (e: Exception) {
                            diagnostics.add("تعذر الإرسال إلى ${destination.hostAddress}: ${e.message}")
                        }
                    }

                    val deadline = System.currentTimeMillis() + 4500
                    while (System.currentTimeMillis() < deadline) {
                        val buffer = ByteArray(512)
                        val packet = DatagramPacket(buffer, buffer.size)
                        try {
                            socket.receive(packet)
                            received++
                            val magic = if (packet.length >= 4) String(packet.data, packet.offset, 4, Charsets.US_ASCII) else "قصير"
                            if (packet.length >= 156 && magic == "RESP") {
                                val ip = packet.address.hostAddress ?: continue
                                val mac = packet.data.copyOfRange(10, 16).joinToString(":") { "%02X".format(it.toInt() and 255) }
                                val nickname = String(packet.data, 16, 128, Charsets.US_ASCII).trimEnd('\u0000').ifBlank { "PS3" }
                                results[ip] = "$nickname | MAC: $mac | رد PREMO صحيح"
                            } else {
                                invalid++
                                if (diagnostics.size < 8) diagnostics.add("وصل UDP من ${packet.address.hostAddress}: طول ${packet.length}، الترويسة $magic")
                            }
                        } catch (_: SocketTimeoutException) {
                            // Continue listening until the overall deadline.
                        }
                    }
                } finally {
                    socket.close()
                }

                if (targetIp != null && results.isEmpty()) {
                    val tcp = try {
                        Socket().use { s ->
                            wifiNetwork?.bindSocket(s)
                            s.connect(InetSocketAddress(targetIp, 9293), 1800)
                        }
                        true
                    } catch (_: Exception) { false }
                    if (tcp) results[targetIp] = "TCP 9293 مفتوح؛ هذا ليس إثباتاً لهوية PS3."
                }

                if (targetIp == null && results.isEmpty() && received == 0) {
                    diagnostics.add("لم يصل أي رد UDP بعد إرسال $sent طلباً. هذا يرجّح أن PS3 لا يرد على الاكتشاف من الشبكة الحالية أو أن بث UDP محجوب.")
                } else if (received > 0 && results.isEmpty()) {
                    diagnostics.add("وصلت $received حزمة UDP لكن لم تطابق RESP المتوقعة؛ راجع أطوال الحزم والترويسات أعلاه.")
                }
            } catch (e: Exception) {
                diagnostics.add("خطأ شبكة: ${e.javaClass.simpleName}: ${e.message ?: "غير معروف"}")
            }
            runOnUiThread {
                if (results.isEmpty()) {
                    status.text = "لم يتم تأكيد PS3.\n" +
                        "Wi-Fi: $wifiIp | طلبات مرسلة: $sent | حزم مستلمة: $received | ردود غير مطابقة: $invalid\n" +
                        diagnostics.joinToString("\n")
                } else {
                    val firstIp = results.keys.first()
                    ipInput.setText(firstIp)
                    videoState.text = "تم العثور على ${results.size} عنوان/خدمة — لم يبدأ بث الفيديو"
                    status.text = "نتائج الاكتشاف:\n" +
                        results.entries.joinToString("\n") { (ip, info) -> "$ip — $info" } +
                        "\n\nWi-Fi: $wifiIp | UDP مرسل: $sent | مستلم: $received"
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
            val dhcpIp = dhcp.ipAddress
            @Suppress("DEPRECATION")
            val dhcpMask = dhcp.netmask
            var localIp = if (dhcpIp != 0) intToIp(dhcpIp) else "غير معروف"
            var mask = if (dhcpMask != 0) intToIp(dhcpMask) else "غير معروف"
            var sameSubnet = false
            try {
                for (iface in Collections.list(NetworkInterface.getNetworkInterfaces())) {
                    if (!iface.isUp || iface.isLoopback) continue
                    val name = iface.name.lowercase()
                    if (!name.startsWith("wlan") && !name.startsWith("wifi")) continue
                    for (entry in iface.interfaceAddresses) {
                        val addr = entry.address
                        if (addr !is Inet4Address) continue
                        localIp = addr.hostAddress ?: localIp
                        val prefix = entry.networkPrefixLength.toInt().coerceIn(1, 32)
                        val localBytes = addr.address
                        val bits = prefix
                        var matches = true
                        for (i in 0..3) {
                            val remaining = (bits - i * 8).coerceIn(0, 8)
                            val byteMask = if (remaining == 0) 0 else (0xff shl (8 - remaining)) and 0xff
                            if ((localBytes[i].toInt() and 255 and byteMask) != (target[i].toInt() and 255 and byteMask)) matches = false
                        }
                        if (matches) {
                            sameSubnet = true
                            val maskBytes = ByteArray(4) { i ->
                                val remaining = (bits - i * 8).coerceIn(0, 8)
                                (if (remaining == 0) 0 else (0xff shl (8 - remaining)) and 0xff).toByte()
                            }
                            mask = maskBytes.joinToString(".") { (it.toInt() and 255).toString() }
                        }
                    }
                }
            } catch (_: Exception) { }
            if (!sameSubnet && dhcpIp != 0 && dhcpMask != 0) {
                val localBytes = intToBytes(dhcpIp)
                val maskBytes = intToBytes(dhcpMask)
                sameSubnet = (0..3).all { (localBytes[it].toInt() and maskBytes[it].toInt()) == (target[it].toInt() and maskBytes[it].toInt()) }
            }
            val ping = try { InetAddress.getByAddress(target).isReachable(1200) } catch (_: Exception) { false }
            runOnUiThread {
                networkValue.text = if (localIp == "غير معروف") "الهاتف غير متصل بـ Wi-Fi أو تعذّر قراءة عنوان IPv4."
                    else "IP الهاتف: $localIp   •   قناع الشبكة: $mask"
                when {
                    localIp == "غير معروف" -> status.text = "تعذّر قراءة شبكة Wi-Fi أو عنوان IPv4."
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
    private fun longToIp(value: Long): String = listOf(24, 16, 8, 0).joinToString(".") { shift -> ((value shr shift) and 255L).toString() }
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
