package com.zora.lr

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("zora_lr", MODE_PRIVATE) }
    private var dark = false
    private var accent = Color.rgb(105, 125, 158)
    private var page = 0
    private var drawer = false
    private var clock: TextView? = null
    private var date: TextView? = null
    private var batteryText: TextView? = null
    private var drawerQuery = ""
    private var drawerCategory = "Semua"
    private var root: LinearLayout? = null

    private val tick = object : Runnable {
        override fun run() {
            val now = Date()
            clock?.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            date?.text = SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(now)
            val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
            batteryText?.text = "Baterai  •  ${bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
            handler.postDelayed(this, 15000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = prefs.getBoolean("dark", false)
        refreshAccent()
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            (if (dark) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
        showPage()
    }

    override fun onResume() {
        super.onResume()
        refreshAccent()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    private fun refreshAccent() {
        try {
            if (Build.VERSION.SDK_INT >= 27) {
                val colors = WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                accent = colors?.primaryColor?.toArgb() ?: accent
            }
        } catch (_: Exception) { }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun bg(color: Int, radius: Int = 24, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }
    private fun surface() = if (dark) 0xD9262B35.toInt() else 0xDFFFFFFF.toInt()
    private fun textColor() = if (dark) Color.WHITE else Color.rgb(35, 39, 49)
    private fun muted() = if (dark) 0xFFB7BBC5.toInt() else 0xFF777D89.toInt()
    private fun pageBackground() = GradientDrawable(GradientDrawable.Orientation.TL_BR,
        if (dark) intArrayOf(0xFF151923.toInt(), 0xFF222A38.toInt(), 0xFF171D29.toInt())
        else intArrayOf(tint(accent, .80f), 0xFFF5F5F8.toInt(), tint(accent, .93f)))

    private fun tint(c: Int, amount: Float): Int {
        fun ch(v: Int) = (v * (1f - amount) + 255f * amount).toInt().coerceIn(0,255)
        return Color.rgb(ch(Color.red(c)), ch(Color.green(c)), ch(Color.blue(c)))
    }

    private fun text(value: String, size: Float, color: Int = textColor(), bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun card(pad: Int = 17) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
        background = bg(surface(), 27)
    }

    private fun pill(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 12f; setTextColor(textColor()); gravity = Gravity.CENTER
        setPadding(dp(15), dp(10), dp(15), dp(10)); background = bg(surface(), 30)
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }

    private fun showPage() {
        drawer = false
        val frame = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(21), dp(48), dp(21), dp(16))
            background = pageBackground()
        }
        root = frame
        frame.alpha = 0f
        frame.translationY = dp(12).toFloat()
        frame.animate().alpha(1f).translationY(0f).setDuration(260).start()
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(text("ZORA LR", 13f, muted(), true), LinearLayout.LayoutParams(0, dp(34), 1f))
        top.addView(pill("•••") { showSettings() })
        frame.addView(top)
        if (page == 0) buildHome(frame) else buildWidgets(frame)
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, 0) }
        nav.addView(pill(if (page == 0) "●     ○" else "○     ●") { page = 1 - page; showPage() })
        nav.addView(space(1))
        nav.addView(pill("Semua aplikasi  ↗") { showDrawer() })
        frame.addView(nav)
        setContentView(frame)
    }

    private fun buildHome(frame: LinearLayout) {
        frame.addView(space(23))
        clock = text("09:41", 67f, textColor(), true)
        frame.addView(clock, LinearLayout.LayoutParams(-1, dp(78)))
        date = text("", 14f, muted())
        frame.addView(date)
        frame.addView(space(19))
        val search = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(17), 0, dp(17), 0)
            background = bg(surface(), 25); isClickable = true
            addView(text("⌕", 27f, muted()))
            addView(text("   Cari aplikasi, fitur, dan lainnya", 13f, muted()))
            setOnClickListener { showDrawer() }
        }
        frame.addView(search, LinearLayout.LayoutParams(-1, dp(53)))
        frame.addView(space(18))
        val feature = card()
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        left.addView(text("RUANG ANDA", 10f, muted(), true))
        left.addView(space(5))
        left.addView(text("Hari yang baik.", 21f, textColor(), true))
        left.addView(text("Semua hal penting, dalam satu tempat.", 11f, muted()))
        row.addView(left, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply {
            text = "◌"; textSize = 39f; gravity = Gravity.CENTER
            setTextColor(tint(accent, .12f))
        }, LinearLayout.LayoutParams(dp(55), dp(60)))
        feature.addView(row)
        feature.addView(space(13))
        val info = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        batteryText = text("Baterai  •  --%", 11f, muted())
        info.addView(batteryText, LinearLayout.LayoutParams(0, dp(25), 1f))
        info.addView(text(SimpleDateFormat("EEE", Locale.getDefault()).format(Date()).uppercase(), 10f, muted(), true))
        feature.addView(info)
        frame.addView(feature)
        frame.addView(space(20))
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(text("Aplikasi favorit", 17f, textColor(), true), LinearLayout.LayoutParams(0, dp(30), 1f))
        heading.addView(pill("Edit") { showDrawer() })
        frame.addView(heading)
        frame.addView(space(8))
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        addAppGrid(list, 8, "")
        frame.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        frame.addView(space(8))
        val dock = LinearLayout(this).apply {
            gravity = Gravity.CENTER; background = bg(surface(), 30); setPadding(dp(9), dp(9), dp(9), dp(9))
        }
        val apps = launchableApps().take(4)
        apps.forEach { info ->
            val icon = ImageView(this).apply {
                setImageDrawable(packageManager.getApplicationIcon(info)); scaleType = ImageView.ScaleType.FIT_CENTER
                isClickable = true; setOnClickListener { launch(info) }
            }
            dock.addView(icon, LinearLayout.LayoutParams(0, dp(45), 1f))
        }
        if (apps.isEmpty()) dock.addView(text("Belum ada aplikasi", 12f, muted()))
        frame.addView(dock)
    }

    private fun buildWidgets(frame: LinearLayout) {
        frame.addView(space(17))
        frame.addView(text("Smart space", 30f, textColor(), true))
        frame.addView(text("Widget dan informasi harian", 13f, muted()))
        frame.addView(space(18))
        val music = card(19)
        music.addView(text("MUSIK", 10f, muted(), true))
        music.addView(space(9))
        val musicRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val disc = TextView(this).apply {
            text = "♫"; textSize = 30f; gravity = Gravity.CENTER; setTextColor(textColor())
            background = bg(tint(accent, if (dark) .35f else .65f), 17)
        }
        musicRow.addView(disc, LinearLayout.LayoutParams(dp(55), dp(55)))
        val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(13),0,0,0) }
        details.addView(text("Putar musik", 16f, textColor(), true))
        details.addView(text("Kontrol musik perangkat", 11f, muted()))
        musicRow.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        musicRow.addView(pill("▶") {
            try { startActivity(Intent("android.intent.action.MUSIC_PLAYER")) }
            catch (_: Exception) { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
        })
        music.addView(musicRow); frame.addView(music)
        frame.addView(space(13))
        val cal = card()
        cal.addView(text("KALENDER", 10f, muted(), true))
        cal.addView(space(7))
        cal.addView(text(SimpleDateFormat("d", Locale.getDefault()).format(Date()), 48f, textColor(), true))
        cal.addView(text(SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id","ID")).format(Date()), 13f, muted()))
        frame.addView(cal)
        frame.addView(space(13))
        val weather = card()
        weather.addView(text("CUACA", 10f, muted(), true))
        weather.addView(space(7))
        weather.addView(text("Cuaca lokal", 19f, textColor(), true))
        weather.addView(text("Buka layanan cuaca perangkat untuk kondisi terkini.", 12f, muted()))
        weather.setOnClickListener {
            try { startActivity(Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_WEATHER")) }
            catch (_: Exception) { Toast.makeText(this, "Aplikasi cuaca belum tersedia", Toast.LENGTH_SHORT).show() }
        }
        frame.addView(weather)
        frame.addView(space(13))
        val tips = card()
        tips.addView(text("PERSONALISASI", 10f, muted(), true))
        tips.addView(space(6))
        tips.addView(text("Warna mengikuti wallpaper", 15f, textColor(), true))
        tips.addView(text("ZORA LR menyesuaikan nuansa antarmuka dari wallpaper aktif.", 12f, muted()))
        frame.addView(tips)
        frame.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
    }

    private fun launchableApps(): List<ApplicationInfo> {
        val pm = packageManager
        return try {
            pm.getInstalledApplications(0).filter {
                pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != packageName
            }.sortedBy { pm.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }
        } catch (_: Exception) { emptyList() }
    }

    private fun addAppGrid(parent: LinearLayout, limit: Int, query: String) {
        val apps = launchableApps().filter {
            packageManager.getApplicationLabel(it).toString().contains(query, true)
        }.take(limit)
        if (apps.isEmpty()) {
            parent.addView(text("Tidak ada aplikasi favorit", 12f, muted()))
            return
        }
        val columns = prefs.getInt("grid", 4).coerceIn(4, 6)
        val grid = GridLayout(this).apply { columnCount = columns }
        apps.forEach { info ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(3), dp(7), dp(3), dp(7))
                isClickable = true; isFocusable = true; setOnClickListener { launch(info) }
                setOnLongClickListener {
                    android.app.AlertDialog.Builder(this@MainActivity)
                        .setTitle(packageManager.getApplicationLabel(info))
                        .setItems(arrayOf("Buka aplikasi", "Info aplikasi")) { _, which ->
                            if (which == 0) launch(info) else {
                                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:${info.packageName}")))
                            }
                        }.show()
                    true
                }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(packageManager.getApplicationIcon(info)); scaleType = ImageView.ScaleType.FIT_CENTER
            }
            item.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
            val name = text(packageManager.getApplicationLabel(info).toString(), 10f, textColor())
            name.gravity = Gravity.CENTER; name.maxLines = 1
            name.ellipsize = android.text.TextUtils.TruncateAt.END
            item.addView(name, LinearLayout.LayoutParams(-1, dp(25)))
            grid.addView(item, GridLayout.LayoutParams().apply {
                width = 0; height = dp(82); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        parent.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showDrawer() {
        drawer = true
        val frame = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(48), dp(20), dp(16))
            background = pageBackground()
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(text("Aplikasi", 28f, textColor(), true), LinearLayout.LayoutParams(0, dp(54), 1f))
        header.addView(pill("Tutup") { showPage() })
        frame.addView(header)
        frame.addView(space(12))
        val search = EditText(this).apply {
            hint = "Cari aplikasi"; textSize = 14f; setSingleLine(true)
            setTextColor(textColor()); setHintTextColor(muted()); setPadding(dp(16), 0, dp(16), 0)
            background = bg(surface(), 24)
        }
        frame.addView(search, LinearLayout.LayoutParams(-1, dp(52)))
        frame.addView(space(10))
        val chips = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        listOf("Semua", "Sosial", "Media", "Lainnya").forEach { name ->
            chips.addView(pill(name) { drawerCategory = name; populateDrawer() },
                LinearLayout.LayoutParams(0, dp(39), 1f))
        }
        frame.addView(chips)
        frame.addView(space(8))
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list); frame.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(frame)
        fun update(q: String) {
            list.removeAllViews()
            val apps = launchableApps().filter { info ->
                val name = packageManager.getApplicationLabel(info).toString()
                val match = name.contains(q, true)
                val category = when {
                    info.category == ApplicationInfo.CATEGORY_SOCIAL -> "Sosial"
                    info.category == ApplicationInfo.CATEGORY_VIDEO || info.category == ApplicationInfo.CATEGORY_GAME -> "Media"
                    else -> "Lainnya"
                }
                match && (drawerCategory == "Semua" || category == drawerCategory)
            }
            val columns = prefs.getInt("grid", 4).coerceIn(4, 6)
            val grid = GridLayout(this).apply { columnCount = columns }
            apps.forEach { info ->
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    setPadding(dp(3), dp(8), dp(3), dp(8))
                    setOnClickListener { launch(info) }
                }
                cell.addView(ImageView(this).apply {
                    setImageDrawable(packageManager.getApplicationIcon(info)); scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(dp(47), dp(47)))
                cell.addView(text(packageManager.getApplicationLabel(info).toString(), 10f, textColor()).apply {
                    gravity = Gravity.CENTER; maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(-1, dp(27)))
                grid.addView(cell, GridLayout.LayoutParams().apply {
                    width = 0; height = dp(83); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                })
            }
            list.addView(text("${apps.size} aplikasi", 11f, muted()))
            list.addView(grid)
        }
        update("")
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { update(s?.toString() ?: "") }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun populateDrawer() { if (drawer) showDrawer() }

    private fun showSettings() {
        val frame = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(21), dp(48), dp(21), dp(18))
            background = pageBackground()
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(text("Personalisasi", 25f, textColor(), true), LinearLayout.LayoutParams(0, dp(54), 1f))
        header.addView(pill("Selesai") { showPage() })
        frame.addView(header); frame.addView(space(14))
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        body.addView(setting("Mode tampilan", if (dark) "Gelap aktif" else "Terang aktif") {
            dark = !dark; prefs.edit().putBoolean("dark", dark).apply()
            showSettings()
        })
        body.addView(setting("Warna dinamis", "Mengikuti warna wallpaper") {
            refreshAccent(); Toast.makeText(this, "Warna wallpaper diperbarui", Toast.LENGTH_SHORT).show()
        })
        body.addView(setting("Wallpaper", "Ganti wallpaper perangkat") { openWallpaper() })
        body.addView(setting("Ukuran grid", "${prefs.getInt("grid", 4)} kolom • diterapkan ke layar aplikasi") {
            android.app.AlertDialog.Builder(this).setTitle("Ukuran grid")
                .setItems(arrayOf("4 kolom", "5 kolom", "6 kolom")) { _, which ->
                    prefs.edit().putInt("grid", 4 + which).apply()
                    Toast.makeText(this, "Grid diperbarui", Toast.LENGTH_SHORT).show()
                    showSettings()
                }.show()
        })
        body.addView(setting("Aplikasi Home default", "Jadikan ZORA LR sebagai launcher") {
            try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        })
        body.addView(setting("Pengaturan Android", "Buka pengaturan sistem") {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        })
        body.addView(space(14))
        val about = card()
        about.addView(text("ZORA LR", 19f, textColor(), true))
        about.addView(space(5))
        about.addView(text("Versi 1.1.0  •  OriginOS 7 inspired", 12f, muted()))
        about.addView(text("CREATED BY ZORADEV", 11f, muted(), true))
        body.addView(about)
        frame.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(frame)
    }

    private fun setting(title: String, subtitle: String, action: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(15), dp(17), dp(15))
        background = bg(surface(), 22)
        addView(text(title, 15f, textColor(), true))
        addView(text(subtitle, 12f, muted()))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }

    private fun openWallpaper() {
        try { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
    }

    private fun launch(info: ApplicationInfo) {
        packageManager.getLaunchIntentForPackage(info.packageName)?.let { startActivity(it) }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!drawer) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = ev.x; downY = ev.y }
                MotionEvent.ACTION_UP -> {
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (abs(dx) > dp(90) && abs(dx) > abs(dy) * 1.25f) {
                        page = if (dx < 0) 1 else 0
                        showPage()
                        return true
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }
    private var downX = 0f
    private var downY = 0f

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (drawer) showPage() else if (page != 0) { page = 0; showPage() } else showSettings()
    }
}
