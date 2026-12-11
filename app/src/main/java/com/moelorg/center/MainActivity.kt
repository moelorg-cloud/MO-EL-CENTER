package com.moelorg.center

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 8, 15)
    private val panel = Color.rgb(27, 22, 43)
    private val panel2 = Color.rgb(39, 30, 59)
    private val purple = Color.rgb(139, 92, 246)
    private val yellow = Color.rgb(255, 220, 105)
    private val white = Color.rgb(246, 243, 255)
    private val muted = Color.rgb(170, 161, 190)
    private val prefs by lazy { getSharedPreferences("moel_browser", MODE_PRIVATE) }
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var browserArea: LinearLayout
    private lateinit var address: EditText
    private lateinit var status: TextView
    private lateinit var connectButton: Button
    private lateinit var profileSummary: TextView
    private lateinit var session: GeckoSession
    private var currentUrl = "https://www.google.com"
    private var pendingConnect = false

    private val tunnel = object : Tunnel {
        override fun getName(): String = "MOEL"
        override fun onStateChange(newState: Tunnel.State) {
            runOnUiThread {
                status.text = if (newState == Tunnel.State.UP) "اتصال WireGuard برقرار است" else "اتصال VPN قطع است"
                connectButton.text = if (newState == Tunnel.State.UP) "قطع اتصال" else "اتصال VPN"
            }
        }
    }
    private val backend: GoBackend by lazy { GoBackend(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildInterface()
        updateProfileCaption((prefs.getStringSet("share_profiles", emptySet()) ?: emptySet()).size)
        openBrowser(currentUrl)
        refreshVpnStatus()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(4))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("MO.EL", 21f, true, white))
        brand.addView(text("BROWSER  •  PRIVATE WEB", 8f, true, yellow))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(pill("●  حریم خصوصی", panel2, yellow))
        root.addView(header)

        val vpnCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF30234F.toInt(), panel)).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), 0xFF8061B9.toInt())
            }
            setPadding(dp(10), dp(7), dp(10), dp(7))
            elevation = dp(8).toFloat()
        }
        val vpnHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val vpnTitles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        vpnTitles.addView(text("اتصال امن", 18f, true, white))
        vpnTitles.addView(text("مدیریت تونل و پروفایل‌های VPN", 11f, false, muted))
        vpnHead.addView(vpnTitles, LinearLayout.LayoutParams(0, -2, 1f))
        vpnHead.addView(pill("MO.EL SHIELD", 0xFF49356F.toInt(), yellow))
        vpnCard.addView(vpnHead)
        status = text("برای اتصال، کانفیگ WireGuard وارد کن", 13f, true, white)
        val statusLp = LinearLayout.LayoutParams(-1, -2); statusLp.topMargin = dp(13)
        vpnCard.addView(status, statusLp)
        connectButton = button("اتصال VPN") { connectOrDisconnect() }
        val connectLp = LinearLayout.LayoutParams(-1, dp(48)); connectLp.topMargin = dp(8)
        vpnCard.addView(connectButton, connectLp)
        val vpnLp = LinearLayout.LayoutParams(-1, -2); vpnLp.topMargin = dp(6)
        root.addView(vpnCard, vpnLp)

        val profileCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel2, 17)
            setPadding(dp(9), dp(6), dp(9), dp(6))
            elevation = dp(3).toFloat()
        }
        profileCard.addView(text("پروفایل‌های من", 14f, true, white))
        profileSummary = text("هنوز پروفایلی اضافه نشده است", 10f, false, muted)
        val summaryLp = LinearLayout.LayoutParams(-1, -2); summaryLp.topMargin = dp(5)
        profileCard.addView(profileSummary, summaryLp)
        val profileActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        profileActions.addView(smallButton("＋ لینک / اشتراک") { showProfileImportDialog() },
            LinearLayout.LayoutParams(0, dp(40), 1f))
        val fileLp = LinearLayout.LayoutParams(0, dp(40), 1f); fileLp.marginStart = dp(7)
        profileActions.addView(smallButton("▣ فایل WireGuard") { importConfig() }, fileLp)
        val manageLp = LinearLayout.LayoutParams(0, dp(40), 1f); manageLp.marginStart = dp(7)
        profileActions.addView(smallButton("مدیریت") { showProfileManager() }, manageLp)
        val profileLp = LinearLayout.LayoutParams(-1, -2); profileLp.topMargin = dp(9)
        profileCard.addView(profileActions, profileLp)
        val pcLp = LinearLayout.LayoutParams(-1, -2); pcLp.topMargin = dp(5)
        root.addView(profileCard, pcLp)

        val addressRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        address = EditText(this).apply {
            hint = "جست‌وجو یا واردکردن نشانی وب"
            setSingleLine(true); textSize = 13f
            setTextColor(white); setHintTextColor(0xFFAAA2BC.toInt())
            background = rounded(panel2, 14)
            setPadding(dp(12), 0, dp(12), 0)
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) { navigate(); true } else false
            }
        }
        addressRow.addView(address, LinearLayout.LayoutParams(0, dp(46), 1f))
        val goLp = LinearLayout.LayoutParams(dp(64), dp(46)); goLp.marginStart = dp(7)
        addressRow.addView(button("برو") { navigate() }, goLp)
        val addressLp = LinearLayout.LayoutParams(-1, -2); addressLp.topMargin = dp(5)
        root.addView(addressRow, addressLp)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val controlItems = listOf<Pair<String, () -> Unit>>(
            "‹" to { session.goBack() }, "›" to { session.goForward() },
            "↻" to { session.reload() }, "☆" to { saveBookmark() }, "⌂" to { navigateTo("https://www.google.com") }
        )
        controlItems.forEach { item ->
            val lp = LinearLayout.LayoutParams(0, dp(32), 1f); lp.topMargin = dp(3)
            controls.addView(smallButton(item.first, item.second), lp)
        }
        root.addView(controls)

        browserArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 17)
            clipToOutline = true
            elevation = dp(4).toFloat()
        }
        val browserLp = LinearLayout.LayoutParams(-1, 0, 1f)
        browserLp.topMargin = dp(5); browserLp.bottomMargin = dp(4)
        root.addView(browserArea, browserLp)

        val footer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        footer.addView(text("MO.EL BROWSER", 10f, true, yellow), LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(smallButton("نشانک‌ها") { showUrlList("نشانک‌ها", "bookmarks") },
            LinearLayout.LayoutParams(dp(88), dp(38)))
        val historyLp = LinearLayout.LayoutParams(dp(88), dp(38)); historyLp.marginStart = dp(6)
        footer.addView(smallButton("تاریخچه") { showUrlList("تاریخچه", "history") }, historyLp)
        root.addView(footer)
        setContentView(root)
    }

    private fun pill(label: String, color: Int, textColor: Int) = TextView(this).apply {
        text = label; textSize = 9f; setTextColor(textColor)
        setPadding(dp(10), dp(7), dp(10), dp(7))
        background = rounded(color, 30)
    }

    private fun openBrowser(url: String) {
        browserArea.removeAllViews()
        val view = GeckoView(this)
        session = GeckoSession()
        if (sharedRuntime == null) sharedRuntime = GeckoRuntime.create(this)
        session.open(sharedRuntime!!)
        view.setSession(session)
        browserArea.addView(view, LinearLayout.LayoutParams(-1, -1))
        navigateTo(url)
    }

    private fun navigate() {
        val raw = address.text.toString().trim()
        if (raw.isEmpty()) return
        val target = when {
            raw.startsWith("https://", true) || raw.startsWith("http://", true) -> raw
            raw.contains(" ") || !raw.contains(".") -> "https://www.google.com/search?q=" + android.net.Uri.encode(raw)
            else -> "https://" + raw
        }
        navigateTo(target)
    }

    private fun navigateTo(url: String) {
        currentUrl = url
        if (!::session.isInitialized) return
        address.setText(url)
        session.loadUri(url)
        val history = prefs.getStringSet("history", emptySet())?.toMutableSet() ?: mutableSetOf()
        history.remove(url); history.add(url)
        prefs.edit().putStringSet("history", history.toList().takeLast(100).toSet()).apply()
    }

    private fun saveBookmark() {
        val saved = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()
        saved.add(currentUrl)
        prefs.edit().putStringSet("bookmarks", saved).apply()
        toast("نشانک ذخیره شد")
    }

    private fun showUrlList(title: String, key: String) {
        val items = prefs.getStringSet(key, emptySet())?.toList()?.sortedDescending().orEmpty()
        if (items.isEmpty()) { toast("موردی ذخیره نشده است"); return }
        AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()) { _, which ->
            navigateTo(items[which])
        }.setNegativeButton("بستن", null).show()
    }

    private fun showProfileImportDialog() {
        val input = EditText(this).apply {
            hint = "لینک vless:// یا آدرس اشتراک https://"
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel2, 12)
        }
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
            addView(text("لینک تکی یا URL اشتراک را وارد کن.", 12f, false, muted))
            val lp = LinearLayout.LayoutParams(-1, dp(52)); lp.topMargin = dp(8)
            addView(input, lp)
        }
        AlertDialog.Builder(this).setTitle("افزودن پروفایل VPN").setView(wrap)
            .setPositiveButton("افزودن") { _, _ -> importShareOrSubscription(input.text.toString().trim()) }
            .setNegativeButton("انصراف", null).show()
    }

    private fun importShareOrSubscription(value: String) {
        if (value.isBlank()) return
        if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
            toast("در حال دریافت اشتراک و سرورهای آن…")
            worker.execute {
                try {
                    val parentText = downloadSubscriptionText(value)
                    val parentLines = cleanSubscriptionLines(parentText)
                    val childUrls = parentLines.filter {
                        it.startsWith("https://", true) || it.startsWith("http://", true)
                    }.distinct().take(20)
                    val directNodes = parseShareLines(parentText)
                    val imported = linkedSetOf<String>().apply { addAll(directNodes) }
                    val failures = mutableListOf<String>()
                    childUrls.forEach { child ->
                        try {
                            imported.addAll(parseShareLines(downloadSubscriptionText(child)))
                        } catch (e: Exception) {
                            failures.add(child.substringAfterLast('/').take(50) + ": " + (e.message ?: "خطای دریافت"))
                        }
                    }
                    val title = parentLines.firstOrNull { it.startsWith("#profile-title:", true) }
                        ?.substringAfter(':')?.trim().orEmpty()
                    val interval = parentLines.firstOrNull { it.startsWith("#profile-update-interval:", true) }
                        ?.substringAfter(':')?.trim().orEmpty()
                    val userInfo = parentLines.firstOrNull { it.startsWith("#subscription-userinfo:", true) }
                        ?.substringAfter(':')?.trim().orEmpty()
                    val support = parentLines.firstOrNull { it.startsWith("#support-url:", true) }
                        ?.substringAfter(':')?.trim().orEmpty()
                    runOnUiThread {
                        if (imported.isEmpty()) {
                            toast("اشتراک دریافت شد، اما هیچ سرور قابل‌خواندنی پیدا نشد. لینک‌های فرزند: ${childUrls.size}")
                        } else {
                            val all = (prefs.getStringSet("share_profiles", emptySet()) ?: emptySet()).toMutableSet()
                            all.addAll(imported)
                            prefs.edit()
                                .putStringSet("share_profiles", all)
                                .putString("subscription_url", value)
                                .putString("subscription_title", title)
                                .putString("subscription_interval", interval)
                                .putString("subscription_userinfo", userInfo)
                                .putString("subscription_support", support)
                                .putLong("subscription_last_refresh", System.currentTimeMillis())
                                .apply()
                            updateProfileCaption(all.size)
                            val failureText = if (failures.isEmpty()) "" else "؛ خطای دریافت ${failures.size} منبع"
                            toast("${imported.size} سرور از اشتراک ${if (title.isBlank()) "Hiddify" else title} ذخیره شد$failureText")
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread { toast("دریافت اشتراک ناموفق بود: " + (e.message ?: "خطای شبکه")) }
                }
            }
        } else {
            val found = parseShareLines(value)
            if (found.isEmpty()) { toast("فرمت لینک پشتیبانی‌شده نیست"); return }
            val all = (prefs.getStringSet("share_profiles", emptySet()) ?: emptySet()).toMutableSet()
            all.addAll(found)
            prefs.edit().putStringSet("share_profiles", all).apply()
            updateProfileCaption(all.size)
            toast("پروفایل ذخیره شد؛ اتصال واقعی این پروتکل هنوز فعال نیست")
        }
    }

    private fun downloadSubscriptionText(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Hiddify/2 MO.EL-Browser/1.2")
            setRequestProperty("Accept", "text/plain, */*")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val stream = connection.inputStream
            return stream.bufferedReader(Charsets.UTF_8).use { reader ->
                val out = StringBuilder()
                val buffer = CharArray(4096)
                var total = 0
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 1_000_000) throw IllegalArgumentException("حجم هر منبع بیش از ۱ مگابایت است")
                    out.append(buffer, 0, count)
                }
                out.toString().removePrefix("\uFEFF")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun cleanSubscriptionLines(raw: String): List<String> =
        raw.removePrefix("\uFEFF").lineSequence().map { it.trim() }
            .filter { it.isNotEmpty() }.toList()

    private fun parseShareLines(raw: String): Set<String> {
        val clean = raw.removePrefix("\uFEFF").trim()
        val candidates = linkedSetOf<String>()
        candidates.add(clean)
        val compact = clean.filterNot { it.isWhitespace() }
        if (compact.length > 24 && compact.matches(Regex("^[A-Za-z0-9+/=_-]+$"))) {
            try {
                val flags = android.util.Base64.DEFAULT or android.util.Base64.URL_SAFE
                candidates.add(String(android.util.Base64.decode(compact, flags), Charsets.UTF_8))
            } catch (_: Exception) {
                try {
                    candidates.add(String(android.util.Base64.decode(compact, android.util.Base64.DEFAULT), Charsets.UTF_8))
                } catch (_: Exception) { }
            }
        }
        val schemes = listOf(
            "vless://", "vmess://", "trojan://", "ss://", "ssr://",
            "shadowsocks://", "hysteria2://", "hy2://", "hysteria://",
            "tuic://", "wireguard://", "wg://", "socks://", "socks5://",
            "http://", "https://", "anytls://"
        )
        val found = linkedSetOf<String>()
        candidates.forEach { candidate ->
            candidate.removePrefix("\uFEFF").lineSequence().forEach lineLoop@{ rawLine ->
                val line = rawLine.trim().trim('\u0000')
                if (line.startsWith("#") || line.isBlank()) return@lineLoop
                if (schemes.any { line.startsWith(it, true) } &&
                    !line.startsWith("http://", true) && !line.startsWith("https://", true)) {
                    found.add(line)
                }
            }
        }
        return found
    }

    private fun updateProfileCaption(count: Int) {
        val caption = if (count == 0) "هنوز پروفایلی اضافه نشده است"
            else "$count پروفایل ذخیره شده • VLESS / VMess / Trojan / Shadowsocks / Hysteria2 / TUIC / WireGuard"
        // Refresh the profile card after an import without rebuilding the browser session.
        if (::profileSummary.isInitialized) profileSummary.post { profileSummary.text = caption }
    }

    private fun showProfileManager() {
        val profiles = (prefs.getStringSet("share_profiles", emptySet()) ?: emptySet()).toMutableList()
        val wg = prefs.getString("wg_config", null)
        val rows = mutableListOf<String>()
        if (!wg.isNullOrBlank()) rows.add("WireGuard • فایل کانفیگ")
        profiles.forEach { raw ->
            val type = raw.substringBefore("://").uppercase()
            val host = runCatching { android.net.Uri.parse(raw).host.orEmpty() }.getOrDefault("")
            rows.add(if (host.isBlank()) type else "$type • $host")
        }
        if (rows.isEmpty()) {
            AlertDialog.Builder(this).setTitle("مدیریت پروفایل‌ها")
                .setMessage("هنوز پروفایلی وارد نشده است.")
                .setPositiveButton("باشه", null).show()
            return
        }
        AlertDialog.Builder(this).setTitle("پروفایل‌ها • انتخاب برای جزئیات")
            .setItems(rows.toTypedArray()) { _, index ->
                if (!wg.isNullOrBlank() && index == 0) {
                    AlertDialog.Builder(this).setTitle("WireGuard")
                        .setMessage("فایل WireGuard ذخیره شده است. این تنها پروفایل فعلی با موتور اتصال فعال برنامه است.")
                        .setPositiveButton("باشه", null).show()
                } else {
                    val profileIndex = index - if (!wg.isNullOrBlank()) 1 else 0
                    val raw = profiles.getOrNull(profileIndex) ?: return@setItems
                    AlertDialog.Builder(this).setTitle(rows[index])
                        .setMessage("این لینک شناسایی و ذخیره شده است؛ تا زمان ادغام و آزمون هسته sing-box، اتصال آن فعال نیست.")
                        .setNegativeButton("بستن", null)
                        .setPositiveButton("حذف پروفایل") { _, _ ->
                            val updated = (prefs.getStringSet("share_profiles", emptySet()) ?: emptySet())
                                .toMutableSet().apply { remove(raw) }
                            prefs.edit().putStringSet("share_profiles", updated).apply()
                            updateProfileCaption(updated.size)
                            toast("پروفایل حذف شد")
                        }.show()
                }
            }.setNegativeButton("بستن", null).show()
    }

    private fun importConfig() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, REQUEST_CONFIG)
    }

    @Deprecated("Legacy result callback retained for document-picker compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIG && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val configText = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                Config.parse(configText.byteInputStream())
                prefs.edit().putString("wg_config", configText).apply()
                status.text = "کانفیگ WireGuard ذخیره شد؛ آمادهٔ اتصال"
                toast("کانفیگ معتبر ذخیره شد")
            } catch (e: Exception) {
                toast("فایل کانفیگ معتبر نیست: " + (e.message ?: "خطای نامشخص"))
            }
        } else if (requestCode == REQUEST_VPN && resultCode == RESULT_OK && pendingConnect) {
            pendingConnect = false
            startTunnel()
        } else if (requestCode == REQUEST_VPN) {
            pendingConnect = false
            toast("مجوز VPN داده نشد")
        }
    }

    private fun connectOrDisconnect() {
        worker.execute {
            try {
                val configText = prefs.getString("wg_config", null)
                if (configText.isNullOrBlank()) {
                    val hasProfiles = !(prefs.getStringSet("share_profiles", emptySet()) ?: emptySet()).isEmpty()
                    runOnUiThread {
                        toast(if (hasProfiles) "پروفایل‌ها ذخیره شده‌اند؛ اتصال sing-box هنوز در حال ادغام است"
                            else "ابتدا یک پروفایل VPN یا فایل کانفیگ اضافه کن")
                    }
                    return@execute
                }
                if (backend.getState(tunnel) == Tunnel.State.UP) {
                    backend.setState(tunnel, Tunnel.State.DOWN, null)
                    return@execute
                }
                runOnUiThread {
                    val permission = VpnService.prepare(this)
                    if (permission != null) {
                        pendingConnect = true
                        startActivityForResult(permission, REQUEST_VPN)
                    } else startTunnel()
                }
            } catch (e: Exception) {
                runOnUiThread { toast("خطای بررسی اتصال: " + (e.message ?: "نامشخص")) }
            }
        }
    }

    private fun startTunnel() {
        val configText = prefs.getString("wg_config", null) ?: return
        status.text = "در حال برقراری تونل امن…"
        worker.execute {
            try {
                val config = Config.parse(configText.byteInputStream())
                backend.setState(tunnel, Tunnel.State.UP, config)
                runOnUiThread {
                    status.text = "تونل WireGuard فعال شد"
                    connectButton.text = "قطع اتصال"
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "اتصال برقرار نشد"
                    connectButton.text = "اتصال VPN"
                    toast("خطای WireGuard: " + (e.message ?: "نامشخص"))
                }
            }
        }
    }

    private fun refreshVpnStatus() {
        worker.execute {
            val isUp = try { backend.getState(tunnel) == Tunnel.State.UP } catch (_: Exception) { false }
            runOnUiThread {
                status.text = if (isUp) "اتصال WireGuard برقرار است" else "برای اتصال، کانفیگ WireGuard وارد کن"
                connectButton.text = if (isUp) "قطع اتصال" else "اتصال VPN"
            }
        }
    }

    private fun text(value: String, size: Float, bold: Boolean, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 13f; isAllCaps = false
        setTextColor(Color.WHITE); background = rounded(purple, 13)
        setOnClickListener { action() }
    }

    private fun smallButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 10f; isAllCaps = false
        setTextColor(if (label == "کانفیگ" || label == "افزودن کانفیگ") yellow else white)
        background = rounded(panel2, 11); setPadding(dp(2), 0, dp(2), 0)
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0xFF51436B.toInt())
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        if (::session.isInitialized) try { session.close() } catch (_: Exception) { }
        worker.shutdown()
        super.onDestroy()
    }

    companion object {
        private var sharedRuntime: GeckoRuntime? = null
        private const val REQUEST_CONFIG = 410
        private const val REQUEST_VPN = 411
    }
}
