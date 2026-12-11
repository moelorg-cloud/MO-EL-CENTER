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
import java.io.StringReader
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 8, 15)
    private val panel = Color.rgb(27, 22, 43)
    private val panel2 = Color.rgb(39, 30, 59)
    private val purple = Color.rgb(139, 92, 246)
    private val yellow = Color.rgb(255, 220, 105)
    private val white = Color.rgb(246, 243, 255)
    private val prefs by lazy { getSharedPreferences("moel_browser", MODE_PRIVATE) }
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var browserArea: LinearLayout
    private lateinit var address: EditText
    private lateinit var status: TextView
    private lateinit var connectButton: Button
    private lateinit var session: GeckoSession
    private var runtime: GeckoRuntime? = null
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
        openBrowser(currentUrl)
        refreshVpnStatus()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(8))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(text("MO.EL", 23f, true, white))
        header.addView(text("  BROWSER", 12f, true, yellow))
        root.addView(header)

        val vpnCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 18)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        status = text("برای اتصال، کانفیگ WireGuard وارد کن", 13f, false, white)
        connectButton = button("اتصال VPN") { connectOrDisconnect() }
        vpnCard.addView(status)
        vpnCard.addView(connectButton)
        val vpnLp = LinearLayout.LayoutParams(-1, -2); vpnLp.topMargin = dp(12)
        root.addView(vpnCard, vpnLp)

        val addressRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        address = EditText(this).apply {
            hint = "آدرس سایت یا عبارت جست‌وجو"
            setSingleLine(true); textSize = 14f
            setTextColor(white); setHintTextColor(0xFFAAA2BC.toInt())
            background = rounded(panel2, 14)
            setPadding(dp(12), 0, dp(12), 0)
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) { navigate(); true } else false
            }
        }
        addressRow.addView(address, LinearLayout.LayoutParams(0, dp(48), 1f))
        val goLp = LinearLayout.LayoutParams(dp(64), dp(48)); goLp.marginStart = dp(7)
        addressRow.addView(button("برو") { navigate() }, goLp)
        val addressLp = LinearLayout.LayoutParams(-1, -2); addressLp.topMargin = dp(10)
        root.addView(addressRow, addressLp)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val controlItems = listOf<Pair<String, () -> Unit>>(
            "بازگشت" to { if (session.canGoBack) session.goBack() },
            "جلو" to { if (session.canGoForward) session.goForward() },
            "تازه‌سازی" to { session.reload() },
            "نشانک" to { saveBookmark() },
            "کانفیگ" to { importConfig() }
        )
        controlItems.forEach { item ->
            controls.addView(smallButton(item.first, item.second), LinearLayout.LayoutParams(0, dp(42), 1f))
        }
        val controlsLp = LinearLayout.LayoutParams(-1, -2); controlsLp.topMargin = dp(7)
        root.addView(controls, controlsLp)

        browserArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 16)
            clipToOutline = true
        }
        val browserLp = LinearLayout.LayoutParams(-1, 0, 1f)
        browserLp.topMargin = dp(9); browserLp.bottomMargin = dp(8)
        root.addView(browserArea, browserLp)

        val footer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val footerItems = listOf<Pair<String, () -> Unit>>(
            "خانه" to { navigateTo("https://www.google.com") },
            "نشانک‌ها" to { showUrlList("نشانک‌ها", "bookmarks") },
            "تاریخچه" to { showUrlList("تاریخچه", "history") },
            "افزودن کانفیگ" to { importConfig() }
        )
        footerItems.forEach { item ->
            footer.addView(smallButton(item.first, item.second), LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        root.addView(footer)
        setContentView(root)
    }

    private fun openBrowser(url: String) {
        browserArea.removeAllViews()
        val view = GeckoView(this)
        session = GeckoSession()
        if (runtime == null) runtime = GeckoRuntime.create(this)
        session.open(runtime!!)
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
        prefs.edit().putStringSet("history", history.takeLast(100).toSet()).apply()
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
                Config.parse(StringReader(configText))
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
                    runOnUiThread { toast("اول فایل کانفیگ WireGuard را وارد کن") }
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
                val config = Config.parse(StringReader(configText))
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
        private const val REQUEST_CONFIG = 410
        private const val REQUEST_VPN = 411
    }
}
