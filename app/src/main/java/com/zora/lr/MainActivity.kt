package com.zora.lr

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var clock: TextView
    private var accent = Color.rgb(92, 112, 150)
    private var drawerOpen = false
    private var page = 0
    private var downX = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        readWallpaperAccent()
        showHome()
    }

    private fun readWallpaperAccent() {
        try {
            val colors = WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            accent = colors?.primaryColor?.toArgb() ?: accent
        } catch (_: Exception) { }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 28): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun text(value: String, size: Float, color: Int = Color.BLACK, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun base(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(54), dp(22), dp(20))
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(lighten(accent, 0.88f), Color.rgb(246, 247, 250), lighten(accent, 0.96f)))
    }

    private fun lighten(color: Int, amount: Float): Int {
        fun blend(channel: Int) = (channel * (1f - amount) + 255f * amount).toInt().coerceIn(0, 255)
        return Color.rgb(blend(Color.red(color)), blend(Color.green(color)), blend(Color.blue(color)))
    }

    private fun showHome() {
        drawerOpen = false
        root = base()
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(text("ZORA", 14f, Color.DKGRAY, true), LinearLayout.LayoutParams(0, dp(34), 1f))
        top.addView(text(SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()), 13f, Color.DKGRAY))
        root.addView(top)
        root.addView(space(30))
        clock = text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), 64f, Color.rgb(30,32,38), true)
        root.addView(clock, LinearLayout.LayoutParams(-1, dp(76)))
        root.addView(text(SimpleDateFormat("EEEE", Locale.getDefault()).format(Date()), 17f, Color.DKGRAY))
        root.addView(space(22))
        val search = TextView(this).apply {
            text = "⌕     Cari aplikasi"; textSize = 15f; setTextColor(Color.DKGRAY)
            setPadding(dp(18), 0, dp(18), 0); background = rounded(0xCCFFFFFF.toInt(), 24)
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { showDrawer() }
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(54)))
        root.addView(space(24))
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        if (page == 0) addSuggestedApps() else addAllApps(content, query = null, limit = 8)
        val footer = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        footer.addView(actionPill("Semua aplikasi") { showDrawer() })
        footer.addView(spaceHorizontal(12))
        footer.addView(actionPill("Wallpaper") {
            try { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) } catch (_: Exception) { }
        })
        root.addView(footer)
        root.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) downX = event.x
            if (event.action == MotionEvent.ACTION_UP) {
                val delta = event.x - downX
                if (kotlin.math.abs(delta) > dp(70)) { page = if (delta < 0) 1 else 0; showHome(); true } else false
            } else true
        }
        setContentView(root)
    }

    private fun addSuggestedApps() {
        content.addView(text("Aplikasi", 18f, Color.DKGRAY, true))
        content.addView(space(12))
        addAllApps(content, null, 8)
    }

    private fun addAllApps(parent: LinearLayout, query: String?, limit: Int) {
        val pm = packageManager
        val apps = try {
            pm.getInstalledApplications(0).filter {
                pm.getLaunchIntentForPackage(it.packageName) != null &&
                    (query.isNullOrBlank() || pm.getApplicationLabel(it).toString().contains(query, true))
            }.sortedBy { pm.getApplicationLabel(it).toString().lowercase() }.take(limit)
        } catch (_: Exception) { emptyList() }
        val grid = android.widget.GridLayout(this).apply { columnCount = 4; useDefaultMargins = false }
        apps.forEach { info ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                setOnClickListener { launch(info) }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(pm.getApplicationIcon(info)); scaleType = ImageView.ScaleType.FIT_CENTER
            }
            item.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
            val label = text(pm.getApplicationLabel(info).toString(), 10.5f, Color.DKGRAY)
            label.gravity = Gravity.CENTER; label.maxLines = 1; label.ellipsize = android.text.TextUtils.TruncateAt.END
            item.addView(label, LinearLayout.LayoutParams(-1, dp(28)))
            grid.addView(item, android.widget.GridLayout.LayoutParams().apply {
                width = 0; height = dp(82); columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
            })
        }
        parent.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showDrawer() {
        drawerOpen = true
        val panel = base()
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(text("Semua aplikasi", 24f, Color.BLACK, true), LinearLayout.LayoutParams(0, dp(54), 1f))
        header.addView(actionPill("Tutup") { showHome() })
        panel.addView(header)
        val input = EditText(this).apply {
            hint = "Cari aplikasi"; textSize = 15f; singleLine = true
            setPadding(dp(16), 0, dp(16), 0); background = rounded(0xCCFFFFFF.toInt(), 22)
        }
        panel.addView(input, LinearLayout.LayoutParams(-1, dp(52)))
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        panel.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        fun populate(q: String?) { list.removeAllViews(); addAllApps(list, q, 300) }
        populate(null)
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { populate(s?.toString()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        setContentView(panel)
    }

    private fun launch(info: ApplicationInfo) {
        packageManager.getLaunchIntentForPackage(info.packageName)?.let { startActivity(it) }
    }

    private fun actionPill(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.DKGRAY); gravity = Gravity.CENTER
        setPadding(dp(16), 0, dp(16), 0); background = rounded(0xDFFFFFFF.toInt(), 24)
        setOnClickListener { action() }
    }
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun spaceHorizontal(w: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(w), 1) }
}
