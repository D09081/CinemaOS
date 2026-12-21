package com.d09081.cinemaos

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 10, 18)
    private val panel = Color.rgb(24, 25, 40)
    private val accent = Color.rgb(151, 105, 255)
    private val white = Color.rgb(246, 245, 255)
    private val muted = Color.rgb(157, 157, 180)
    private lateinit var clock: TextView
    private lateinit var appsRow: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            val now = Date()
            clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) +
                "\n" + SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(now)
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(54), dp(28), dp(54), dp(28))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("CINEMA", 14f, accent, true))
        brand.addView(label("OS", 34f, white, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        clock = label("", 21f, white, true).apply {
            gravity = Gravity.END
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        header.addView(clock)
        root.addView(header)

        val greeting = label("ТВОЁ ПРОСТРАНСТВО РАЗВЛЕЧЕНИЙ", 12f, muted, true)
        greeting.setPadding(0, dp(22), 0, dp(12))
        root.addView(greeting)

        val title = label("Продолжить просмотр", 25f, white, true)
        root.addView(title)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(16))
            background = rounded(panel, 22)
        }
        val heroText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heroText.addView(label("ДОБРО ПОЖАЛОВАТЬ ДОМОЙ", 11f, accent, true))
        heroText.addView(label("Твой телевизор. Твои правила.", 22f, white, true).apply {
            setPadding(0, dp(6), 0, dp(4))
        })
        heroText.addView(label("Выбирай приложение и погружайся в просмотр.", 13f, muted, false))
        hero.addView(heroText, LinearLayout.LayoutParams(0, -2, 1f))
        val mark = label("▶", 34f, accent, true).apply { gravity = Gravity.CENTER }
        hero.addView(mark, LinearLayout.LayoutParams(dp(76), dp(76)))
        val heroParams = LinearLayout.LayoutParams(-1, dp(132))
        heroParams.topMargin = dp(12)
        root.addView(hero, heroParams)

        val appsTitle = label("Приложения", 22f, white, true)
        appsTitle.setPadding(0, dp(22), 0, dp(10))
        root.addView(appsTitle)

        val scroll = ScrollView(this).apply { isFillViewport = false; clipToPadding = false }
        appsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        scroll.addView(appsRow)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        populateApps()

        val footer = label("CINEMAOS  •  BETA 0.1.0", 10f, muted, true)
        footer.gravity = Gravity.END
        footer.setPadding(0, dp(10), 0, 0)
        root.addView(footer)
        setContentView(root)
    }

    private fun populateApps() {
        appsRow.removeAllViews()
        val pm = packageManager
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        val found = LinkedHashMap<String, android.content.pm.ResolveInfo>()
        intents.forEach { intent ->
            try {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).forEach { info ->
                    val pkg = info.activityInfo?.packageName ?: return@forEach
                    if (pkg != packageName) found.putIfAbsent(pkg, info)
                }
            } catch (_: Exception) { }
        }
        val apps = found.values.sortedBy { it.loadLabel(pm).toString().lowercase(Locale.getDefault()) }
        if (apps.isEmpty()) {
            appsRow.addView(label("Не удалось получить список приложений.", 16f, muted, false))
            return
        }
        apps.forEachIndexed { index, info ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(14), dp(10), dp(12))
                background = rounded(panel, 18)
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                setOnFocusChangeListener { v, focused ->
                    v.background = rounded(if (focused) Color.rgb(48, 39, 75) else panel, 18, if (focused) accent else Color.TRANSPARENT)
                    v.scaleX = if (focused) 1.04f else 1f
                    v.scaleY = if (focused) 1.04f else 1f
                }
                setOnClickListener {
                    val launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName)
                    if (launch != null) try { startActivity(launch) } catch (_: Exception) { }
                }
            }
            val icon = ImageView(this).apply {
                try { setImageDrawable(info.loadIcon(pm)) } catch (_: Exception) { }
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(54), dp(54)))
            val name = label(info.loadLabel(pm).toString(), 12f, white, true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(10), 0, 0)
            }
            tile.addView(name, LinearLayout.LayoutParams(-1, dp(38)))
            val params = LinearLayout.LayoutParams(dp(142), dp(132))
            if (index > 0) params.leftMargin = dp(12)
            appsRow.addView(tile, params)
            if (index == 0) tile.requestFocus()
        }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
            includeFontPadding = true
        }

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(2), stroke)
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
