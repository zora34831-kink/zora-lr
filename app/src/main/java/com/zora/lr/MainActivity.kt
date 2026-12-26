package com.zora.lr

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat

class MainActivity : Activity() {
    private var accent = Color.rgb(105, 125, 158)
    private val handler = Handler(Looper.getMainLooper())
    private var clockView: TextView? = null
    private var dateView: TextView? = null
    private var drawerOpen = false
    private val clockTick = object : Runnable {
        override fun run() {
            val now = Date()
            clockView?.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            dateView?.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        refreshAccent()
        showHome()
    }
    override fun onResume() {
        super.onResume()
        refreshAccent()
        handler.removeCallbacks(clockTick)
        handler.post(clockTick)
    }
    override fun onPause() {
        handler.removeCallbacks(clockTick)
        super.onPause()
    }
    private fun refreshAccent() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val colors = WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                accent = colors?.primaryColor?.toArgb() ?: accent
            }
        } catch (_: Exception) { }
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 26) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun blend(color: Int, amount: Float): Int {
        fun c(value: Int) = (value * (1f - amount) + 255f * amount).toInt().coerceIn(0, 255)
        return Color.rgb(c(Color.red(color)), c(Color.green(color)), c(Color.blue(color)))
    }
    private fun base() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(54), dp(22), dp(18))
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(blend(accent, .84f), Color.rgb(247, 247, 250), blend(accent, .94f)))
    }
    private fun label(value: String, size: Float, color: Int = Color.BLACK, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }
    private fun gap(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }
    private fun pill(value: String, action: () -> Unit) = TextView(this).apply {
        text = value; textSize = 13f; setTextColor(Color.rgb(48, 52, 62))
        gravity = Gravity.CENTER; setPadding(dp(17), 0, dp(17), 0)
        background = rounded(0xEFFFFFFF.toInt(), 24)
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }
    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(16), dp(17), dp(16))
        background = rounded(0xBFFFFFFF.toInt(), 25)
    }
    private fun showHome() {
        drawerOpen = false
        val root = base()
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(label("ZORA LR", 14f, Color.DKGRAY, true), LinearLayout.LayoutParams(0, dp(34), 1f))
        top.addView(pill("⚙") { showSettings() }, LinearLayout.LayoutParams(dp(48), dp(42)))
        root.addView(top)
        root.addView(gap(24))
        clockView = label("", 66f, Color.rgb(31, 34, 42), true)
        root.addView(clockView, LinearLayout.LayoutParams(-1, dp(76)))
        dateView = label("", 15f, Color.rgb(75, 78, 88))
        root.addView(dateView)
        root.addView(gap(22))
        val search = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(17), 0, dp(17), 0)
            background = rounded(0xEFFFFFFF.toInt(), 24)
            addView(label("⌕", 26f, Color.DKGRAY)); addView(label("   Cari aplikasi", 14f, Color.GRAY))
            isClickable = true; setOnClickListener { showDrawer() }
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(gap(22))
        val shortcuts = panel()
        shortcuts.addView(label("Ruang pintas", 15f, Color.DKGRAY, true))
        shortcuts.addView(gap(12))
        val quick = LinearLayout(this).apply { gravity = Gravity.CENTER }
        quick.addView(quickTile("Aplikasi", "▦") { showDrawer() }, LinearLayout.LayoutParams(0, dp(82), 1f))
        quick.addView(quickTile("Wallpaper", "◐") { openWallpaperPicker() }, LinearLayout.LayoutParams(0, dp(82), 1f))
        quick.addView(quickTile("Pengaturan", "⚙") { showSettings() }, LinearLayout.LayoutParams(0, dp(82), 1f))
        shortcuts.addView(quick); root.addView(shortcuts); root.addView(gap(20))
        root.addView(label("Aplikasi favorit", 17f, Color.rgb(55, 58, 67), true))
        root.addView(gap(8))
        val scroll = ScrollView(this)
        val favorites = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(favorites); addAppsGrid(favorites, null, 8)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val footer = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        footer.addView(pill("Semua aplikasi  →") { showDrawer() }); root.addView(footer)
        setContentView(root); clockTick.run()
    }
    private fun quickTile(title: String, symbol: String, action: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        isClickable = true; isFocusable = true
        addView(label(symbol, 25f, Color.rgb(68, 82, 112)), LinearLayout.LayoutParams(-2, dp(38)))
        addView(label(title, 11f, Color.DKGRAY)); setOnClickListener { action() }
    }
    private fun addAppsGrid(parent: LinearLayout, query: String?, limit: Int) {
        val pm = packageManager
        val apps = try {
            pm.getInstalledApplications(0).filter { info ->
                pm.getLaunchIntentForPackage(info.packageName) != null &&
                    pm.getApplicationLabel(info).toString().contains(query ?: "", true)
            }.sortedBy { pm.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }.take(limit)
        } catch (_: Exception) { emptyList() }
        if (apps.isEmpty()) { parent.addView(label("Aplikasi tidak ditemukan", 13f, Color.GRAY)); return }
        val grid = GridLayout(this).apply { columnCount = 4; useDefaultMargins = false }
        apps.forEach { info ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(3), dp(7), dp(3), dp(7))
                isClickable = true; isFocusable = true; setOnClickListener { launch(info) }
            }
            val icon = ImageView(this).apply { setImageDrawable(pm.getApplicationIcon(info)); scaleType = ImageView.ScaleType.FIT_CENTER }
            item.addView(icon, LinearLayout.LayoutParams(dp(47), dp(47)))
            val name = label(pm.getApplicationLabel(info).toString(), 10.5f, Color.DKGRAY)
            name.gravity = Gravity.CENTER; name.maxLines = 1; name.ellipsize = android.text.TextUtils.TruncateAt.END
            item.addView(name, LinearLayout.LayoutParams(-1, dp(27)))
            grid.addView(item, GridLayout.LayoutParams().apply {
                width = 0; height = dp(82); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        parent.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }
    private fun showDrawer() {
        drawerOpen = true
        val root = base()
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("Semua aplikasi", 23f, Color.BLACK, true), LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(pill("Tutup") { showHome() }); root.addView(header); root.addView(gap(12))
        val input = EditText(this).apply {
            hint = "Cari aplikasi"; textSize = 14f; setSingleLine(true)
            setTextColor(Color.DKGRAY); setHintTextColor(Color.GRAY); setPadding(dp(16), 0, dp(16), 0)
            background = rounded(0xEFFFFFFF.toInt(), 22)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, dp(52))); root.addView(gap(12))
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        fun populate(q: String?) { list.removeAllViews(); addAppsGrid(list, q, 500) }
        populate(null)
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { populate(s?.toString()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        setContentView(root); input.requestFocus()
    }
    private fun showSettings() {
        val root = base()
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("Pengaturan ZORA LR", 21f, Color.BLACK, true), LinearLayout.LayoutParams(0, dp(54), 1f))
        header.addView(pill("Selesai") { showHome() }); root.addView(header); root.addView(gap(16))
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        body.addView(settingRow("Tampilan", "Warna mengikuti wallpaper") { refreshAccent(); showSettings() })
        body.addView(settingRow("Wallpaper", "Ubah wallpaper perangkat") { openWallpaperPicker() })
        body.addView(settingRow("Aplikasi default", "Atur ZORA LR sebagai Home") {
            try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        })
        body.addView(settingRow("Pengaturan sistem", "Buka pengaturan Android") { startActivity(Intent(Settings.ACTION_SETTINGS)) })
        body.addView(gap(18))
        val about = panel()
        about.addView(label("Tentang", 15f, Color.DKGRAY, true)); about.addView(gap(8))
        about.addView(label("ZORA LR  •  Versi 1.0.0", 13f, Color.DKGRAY))
        about.addView(label("OriginOS-inspired launcher", 12f, Color.GRAY))
        about.addView(label("CREATED BY ZORADEV", 11f, Color.GRAY, true))
        body.addView(about); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }
    private fun settingRow(title: String, subtitle: String, action: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(15), dp(17), dp(15))
        background = rounded(0xDFFFFFFF.toInt(), 22)
        addView(label(title, 15f, Color.rgb(45, 48, 57), true))
        addView(label(subtitle, 12f, Color.GRAY))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }
    private fun openWallpaperPicker() {
        try { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
    }
    private fun launch(info: ApplicationInfo) {
        packageManager.getLaunchIntentForPackage(info.packageName)?.let { startActivity(it) }
    }
    @Deprecated("Deprecated in Android")
    override fun onBackPressed() { showHome() }
}
