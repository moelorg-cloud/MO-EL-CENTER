package com.moelorg.center

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 9, 16)
    private val panel = Color.rgb(27, 23, 40)
    private val purple = Color.rgb(145, 91, 255)
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private val prefs by lazy { getSharedPreferences("moel_center", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        showHome()
    }

    private fun shell(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(10))
            setBackgroundColor(bg)
        }
        root.addView(label("MO.EL CENTER  •  $title", 19f, true, Color.WHITE))
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER }
        listOf("خانه", "مرورگر", "کانفیگ", "ابزارها").forEachIndexed { index, titleText ->
            val b = Button(this).apply {
                text = titleText; textSize = 11f; setTextColor(Color.WHITE)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel))
                setOnClickListener { when (index) { 0 -> showHome(); 1 -> showBrowser(); 2 -> showProfiles(); else -> showTools() } }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        root.addView(nav)
        setContentView(root)
    }

    private fun showHome() {
        shell("داشبورد")
        val intro = card()
        intro.addView(label("یک مرکز برای همه ابزارها", 21f, true, Color.WHITE))
        intro.addView(label("مرورگر داخلی • مدیریت کانفیگ • ابزارهای اینترنت", 13f, false, 0xFFC9C0D6.toInt()))
        content.addView(intro)
        val state = card()
        state.addView(label("اتصال امن", 18f, true, Color.WHITE))
        state.addView(label("زیرساخت مدیریت پروفایل آماده‌سازی شده است. موتور واقعی VPN هنوز باید اضافه و آزمایش شود.", 13f, false, 0xFFFFB8C2.toInt()))
        val count = (prefs.getString("profiles", "") ?: "").lines().count { it.isNotBlank() }
        state.addView(label("پروفایل ذخیره‌شده: $count", 13f, false, Color.WHITE))
        content.addView(state)
        content.addView(action("رفتن به مرورگر") { showBrowser() })
        content.addView(action("افزودن کانفیگ") { showProfiles() })
        content.addView(action("دانلود و نصب برنامه‌ها") { showTools() })
    }

    private fun showBrowser() {
        shell("مرورگر داخلی")
        val address = EditText(this).apply {
            hint = "آدرس سایت را وارد کن"
            setSingleLine(true); setTextColor(Color.WHITE); setHintTextColor(0xFFAAA2B8.toInt())
            background = rounded(panel, 12); setPadding(dp(12), dp(8), dp(12), dp(8))
            setText("https://")
        }
        content.addView(address)
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
        content.addView(action("باز کردن صفحه") {
            val raw = address.text.toString().trim()
            if (raw.isNotEmpty()) web.loadUrl(if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw")
        })
        content.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun showProfiles() {
        shell("مدیریت کانفیگ")
        content.addView(label("ورود دستی متن یا لینک کانفیگ", 16f, true, Color.WHITE))
        val name = EditText(this).apply { hint = "نام پروفایل"; setTextColor(Color.WHITE); setHintTextColor(0xFFAAA2B8.toInt()) }
        val value = EditText(this).apply {
            hint = "متن یا لینک کانفیگ را اینجا بچسبان"
            minLines = 5; gravity = Gravity.TOP
            setTextColor(Color.WHITE); setHintTextColor(0xFFAAA2B8.toInt())
        }
        content.addView(name); content.addView(value)
        content.addView(action("ذخیره پروفایل") {
            val n = name.text.toString().trim()
            val v = value.text.toString().trim()
            if (n.isEmpty() || v.isEmpty()) toast("نام و کانفیگ را وارد کن")
            else {
                val encoded = android.util.Base64.encodeToString((n + "\n" + v).toByteArray(), android.util.Base64.NO_WRAP)
                val old = prefs.getString("profiles", "") ?: ""
                prefs.edit().putString("profiles", (old.lines().filter { it.isNotBlank() } + encoded).joinToString("\n")).apply()
                name.text.clear(); value.text.clear()
                toast("پروفایل ذخیره شد")
                showProfiles()
            }
        })
        content.addView(action("مشاهده و مدیریت پروفایل‌ها") {
            val entries = (prefs.getString("profiles", "") ?: "").lines().filter { it.isNotBlank() }
            if (entries.isEmpty()) toast("پروفایلی ذخیره نشده")
            else {
                val decoded = entries.map { String(android.util.Base64.decode(it, android.util.Base64.DEFAULT)) }
                val titles = decoded.mapIndexed { index, item -> "${index + 1}. ${item.substringBefore("\n")}" }
                AlertDialog.Builder(this).setTitle("پروفایل‌ها").setItems(titles.toTypedArray()) { _, which ->
                    AlertDialog.Builder(this).setTitle(decoded[which].substringBefore("\n"))
                        .setMessage(decoded[which].substringAfter("\n"))
                        .setPositiveButton("بستن", null)
                        .setNegativeButton("حذف") { _, _ ->
                            val updated = entries.toMutableList().also { it.removeAt(which) }
                            prefs.edit().putString("profiles", updated.joinToString("\n")).apply()
                            showProfiles()
                        }.show()
                }.setNegativeButton("تمام", null).show()
            }
        })
        content.addView(label("در این نسخه کانفیگ‌ها ذخیره و مدیریت می‌شوند؛ اجرای پروتکل‌ها پس از افزودن موتورهای واقعی فعال می‌شود.", 12f, false, 0xFFFFB8C2.toInt()))
    }

    private fun showTools() {
        shell("ابزارها")
        content.addView(label("دانلود و نصب برنامه‌ها", 20f, true, Color.WHITE))
        content.addView(label("در مرحله بعد صف دانلود، مدیریت فایل، بررسی APK و باز کردن نصب‌کننده رسمی اندروید با تأیید کاربر اضافه می‌شود.", 14f, false, 0xFFCEC7D9.toInt()))
        content.addView(action("بررسی مجوز VPN اندروید") {
            val request = VpnService.prepare(this)
            if (request != null) startActivityForResult(request, 701) else toast("مجوز VPN قبلاً داده شده است")
        })
        content.addView(label("مجوز VPN به‌تنهایی تونل واقعی ایجاد نمی‌کند؛ موتور اتصال باید جداگانه ادغام شود.", 12f, false, 0xFFFFB8C2.toInt()))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(15), dp(14), dp(15), dp(14))
        background = rounded(panel, 18)
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(14); layoutParams = lp
    }

    private fun label(value: String, size: Float, bold: Boolean, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(5), 0, dp(5))
    }

    private fun action(title: String, fn: () -> Unit) = Button(this).apply {
        text = title; textSize = 13f; setTextColor(Color.WHITE)
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(purple))
        setOnClickListener { fn() }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(9); layoutParams = lp
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), 0xFF51436B.toInt())
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
}
