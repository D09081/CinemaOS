package com.d09081.cinemaos

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val white = Color.rgb(250, 249, 255)
    private val muted = Color.rgb(211, 207, 231)
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private lateinit var dock: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            val now = Date()
            clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            date.text = SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(now).replaceFirstChar { it.uppercase() }
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        render()
        handler.post(ticker)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun render() {
        val root = FrameLayout(this)
        root.addView(CinematicBackdrop(this), FrameLayout.LayoutParams(-1, -1))

        val shade = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x35050818, 0x08050818, 0x55050818.toInt(), 0x99050818.toInt()))
        }
        root.addView(shade, FrameLayout.LayoutParams(-1, -1))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(64), dp(34), dp(64), dp(34))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP or Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("CINEMAOS", 18f, white, true))
        brand.addView(text("YOUR HOME CINEMA", 9f, 0xFFD4C8FF.toInt(), true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        val timeBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        clock = text("--:--", 38f, white, false).apply { gravity = Gravity.END }
        date = text("", 12f, muted, false).apply { gravity = Gravity.END }
        timeBox.addView(clock)
        timeBox.addView(date)
        header.addView(timeBox)
        content.addView(header)

        val spacer = View(this)
        content.addView(spacer, LinearLayout.LayoutParams(1, 0, 1f))

        val hint = text("ВАШ ВЕЧЕР. ВАШ ВЫБОР.", 11f, 0xFFE7DFFF.toInt(), true)
        hint.letterSpacing = 0.18f
        content.addView(hint)

        val title = text("Просто включи\nи наслаждайся.", 34f, white, true)
        title.setShadowLayer(dp(18).toFloat(), 0f, dp(3).toFloat(), 0x99000000.toInt())
        val titleLp = LinearLayout.LayoutParams(-1, -2)
        titleLp.topMargin = dp(8)
        content.addView(title, titleLp)

        val subtitle = text("Всё любимое — в одном месте", 14f, muted, false)
        val subLp = LinearLayout.LayoutParams(-1, -2)
        subLp.topMargin = dp(8)
        content.addView(subtitle, subLp)

        val dockShell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = glassBackground()
            elevation = dp(8).toFloat()
        }
        val dockTitle = text("ПРИЛОЖЕНИЯ", 9f, 0xFFD8D0F0.toInt(), true)
        dockTitle.letterSpacing = 0.16f
        dockTitle.setPadding(dp(8), 0, 0, dp(8))
        dockShell.addView(dockTitle)
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            descendantFocusability = ViewGroupFocusability.AFTER_DESCENDANTS
        }
        dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        scroll.addView(dock)
        dockShell.addView(scroll, LinearLayout.LayoutParams(-1, dp(92)))
        val dockLp = LinearLayout.LayoutParams(-1, -2)
        dockLp.topMargin = dp(26)
        content.addView(dockShell, dockLp)

        val footer = text("OK  ОТКРЫТЬ     •     BACK  НАЗАД", 9f, 0xBFE7E1F7.toInt(), true)
        footer.gravity = Gravity.CENTER
        val footLp = LinearLayout.LayoutParams(-1, -2)
        footLp.topMargin = dp(12)
        content.addView(footer, footLp)

        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        fillApps()
    }

    private object ViewGroupFocusability { const val AFTER_DESCENDANTS = 0x40000 }

    private fun fillApps() {
        dock.removeAllViews()
        val pm = packageManager
        val found = LinkedHashMap<String, android.content.pm.ResolveInfo>()
        val queries = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        queries.forEach { query ->
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(query, PackageManager.MATCH_ALL).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg != packageName) found.putIfAbsent(pkg, info)
            }
        }
        val apps = found.values.sortedBy { it.loadLabel(pm).toString().lowercase(Locale.getDefault()) }
        if (apps.isEmpty()) {
            dock.addView(text("Приложения не найдены", 13f, white, false))
            return
        }
        apps.forEachIndexed { index, info ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(16), dp(8))
                background = rounded(0x22FFFFFF, 16, 0x35FFFFFF)
                isFocusable = true
                isClickable = true
                setOnFocusChangeListener { view, focus ->
                    view.background = rounded(if (focus) 0x55A78BFF else 0x22FFFFFF, 16, if (focus) 0xFFD4C2FF.toInt() else 0x35FFFFFF)
                    view.scaleX = if (focus) 1.04f else 1f
                    view.scaleY = if (focus) 1.04f else 1f
                }
                setOnClickListener {
                    val launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName)
                        ?: Intent(Intent.ACTION_MAIN).setClassName(info.activityInfo.packageName, info.activityInfo.name)
                    try { startActivity(launch) } catch (_: Exception) {
                        android.widget.Toast.makeText(this@MainActivity, "Не удалось открыть приложение", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            tile.addView(ImageView(this).apply {
                setImageDrawable(info.loadIcon(pm))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(42), dp(42)))
            val name = text(info.loadLabel(pm).toString(), 12f, white, true)
            name.maxLines = 1
            name.setPadding(dp(10), 0, 0, 0)
            tile.addView(name)
            val lp = LinearLayout.LayoutParams(-2, dp(64))
            if (index > 0) lp.leftMargin = dp(9)
            dock.addView(tile, lp)
            if (index == 0) tile.requestFocus()
        }
    }

    private fun glassBackground() = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(0x66FFFFFF, 0x24FFFFFF, 0x18FFFFFF)
    ).apply {
        cornerRadius = dp(23).toFloat()
        setStroke(dp(1), 0x66FFFFFF)
    }

    private fun rounded(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        includeFontPadding = true
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class CinematicBackdrop(context: android.content.Context) : View(context) {
        private val sky = Paint(Paint.ANTI_ALIAS_FLAG)
        private val mountain = Paint(Paint.ANTI_ALIAS_FLAG)
        private val lake = Paint(Paint.ANTI_ALIAS_FLAG)
        private val star = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            canvas.drawColor(Color.rgb(8, 10, 28))
            sky.shader = LinearGradient(0f, 0f, 0f, h * .72f,
                intArrayOf(Color.rgb(22, 18, 65), Color.rgb(75, 38, 112), Color.rgb(18, 24, 58)),
                null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, sky)
            sky.shader = RadialGradient(w * .25f, h * .47f, w * .55f,
                intArrayOf(0x88C05AFF.toInt(), 0x226B48C8, 0x006B48C8), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h * .8f, sky)
            sky.shader = null

            star.color = 0x99E8DFFF.toInt()
            for (i in 0..54) {
                val x = ((i * 1973L % 10000L) / 10000f) * w
                val y = ((i * 7919L % 10000L) / 10000f) * h * .43f
                canvas.drawCircle(x, y, if (i % 7 == 0) 1.8f else 1f, star)
            }

            val sunX = w * .28f
            val sunY = h * .49f
            sky.shader = RadialGradient(sunX, sunY, h * .19f,
                intArrayOf(0xB6F28DFF.toInt(), 0x44C05AFF, 0x00C05AFF), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(sunX, sunY, h * .19f, sky)
            sky.shader = null
            star.color = 0xFFFFC5F5.toInt()
            canvas.drawCircle(sunX, sunY, h * .025f, star)

            mountain.color = Color.rgb(20, 20, 55)
            path.reset()
            path.moveTo(0f, h * .64f)
            path.cubicTo(w*.14f,h*.48f,w*.20f,h*.56f,w*.34f,h*.62f)
            path.lineTo(w*.49f,h*.43f); path.lineTo(w*.56f,h*.53f)
            path.lineTo(w*.74f,h*.31f); path.lineTo(w*.82f,h*.48f)
            path.lineTo(w,h*.38f); path.lineTo(w,h); path.lineTo(0f,h); path.close()
            canvas.drawPath(path, mountain)

            mountain.shader = LinearGradient(0f,h*.43f,w*.6f,h*.8f,
                intArrayOf(Color.rgb(49,35,94),Color.rgb(16,23,54)),null,Shader.TileMode.CLAMP)
            path.reset()
            path.moveTo(0f,h*.72f); path.lineTo(w*.17f,h*.59f); path.lineTo(w*.29f,h*.68f)
            path.lineTo(w*.50f,h*.52f); path.lineTo(w*.67f,h*.65f); path.lineTo(w*.84f,h*.49f)
            path.lineTo(w,h*.59f); path.lineTo(w,h); path.lineTo(0f,h); path.close()
            canvas.drawPath(path,mountain); mountain.shader=null

            lake.shader = LinearGradient(0f,h*.63f,0f,h,
                intArrayOf(Color.rgb(42,31,91),Color.rgb(8,13,35)),null,Shader.TileMode.CLAMP)
            canvas.drawRect(0f,h*.63f,w,h,lake); lake.shader=null
            val reflection = Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0x44D77BFF; strokeWidth=2f }
            for (i in 0..20) {
                val y=h*(.68f+i*.014f)
                val half=(w*.04f)+(i*7f)
                canvas.drawLine(sunX-half,y,sunX+half,y,reflection)
            }
            val vignette = Paint(Paint.ANTI_ALIAS_FLAG)
            vignette.shader = RadialGradient(w*.5f,h*.48f,w*.75f,
                intArrayOf(0x00000000,0x22000000,0x99000000),floatArrayOf(.35f,.72f,1f),Shader.TileMode.CLAMP)
            canvas.drawRect(0f,0f,w,h,vignette)
        }
    }
}
