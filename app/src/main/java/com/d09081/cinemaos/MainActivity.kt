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
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val purple = Color.rgb(157, 115, 255)
    private val white = Color.rgb(248, 247, 255)
    private val muted = Color.rgb(165, 168, 190)
    private val worker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private lateinit var temp: TextView
    private lateinit var condition: TextView
    private lateinit var weatherIcon: TextView
    private lateinit var apps: LinearLayout
    private lateinit var appsScroll: HorizontalScrollView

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
        window.statusBarColor = Color.rgb(8, 9, 18)
        window.navigationBarColor = Color.rgb(8, 9, 18)
        render()
        handler.post(ticker)
        refreshWeather()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(56), dp(26), dp(56), dp(22))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.rgb(23, 21, 48), Color.rgb(8, 10, 20), Color.rgb(18, 12, 35)))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        logo.addView(label("CINEMAOS", 22f, white, true))
        logo.addView(label("ТВОЙ ТВ. ТВОИ ПРАВИЛА.", 9f, purple, true))
        header.addView(logo, LinearLayout.LayoutParams(dp(220), -2))
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        nav.addView(navItem("⌂  Главная", true))
        nav.addView(navItem("▦  Все приложения", false).apply { setOnClickListener { apps.getChildAt(0)?.requestFocus() } })
        nav.addView(navItem("⚙  Настройки", false).apply { setOnClickListener { toast("Настройки появятся в следующем обновлении") } })
        header.addView(nav, LinearLayout.LayoutParams(0, -2, 1f))
        val time = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        clock = label("--:--", 30f, white, true).apply { gravity = Gravity.END }
        date = label("", 12f, muted, false).apply { gravity = Gravity.END }
        time.addView(clock); time.addView(date)
        header.addView(time, LinearLayout.LayoutParams(dp(210), -2))
        root.addView(header)

        val middle = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(34), dp(22), dp(28), dp(22))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.rgb(65, 44, 112), Color.rgb(31, 31, 59), Color.rgb(24, 27, 44))).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.rgb(86, 69, 133))
            }
        }
        hero.addView(label("ВАШ ВЕЧЕР НАЧИНАЕТСЯ ЗДЕСЬ", 11f, Color.rgb(205, 187, 255), true))
        hero.addView(label("Всё любимое —\nна одном экране", 31f, white, true).apply { setPadding(0, dp(8), 0, dp(8)) })
        hero.addView(label("Фильмы, сериалы и приложения — в одном месте.", 14f, muted, false))
        hero.addView(label("Выбери плитку пультом и нажми OK  →", 12f, Color.rgb(214, 203, 245), true).apply { setPadding(0, dp(17), 0, 0) })
        middle.addView(hero, LinearLayout.LayoutParams(0, dp(218), 1f))

        val weather = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = rounded(Color.rgb(25, 30, 49), 24, Color.rgb(58, 64, 96))
        }
        weather.addView(label("ПОГОДА • БЕЛГОРОД", 11f, muted, true))
        weatherIcon = label("☀", 36f, Color.rgb(255, 207, 117), true).apply { gravity = Gravity.CENTER }
        temp = label("Загрузка…", 28f, white, true).apply { gravity = Gravity.CENTER }
        condition = label("Получаем погоду", 12f, muted, false).apply { gravity = Gravity.CENTER }
        weather.addView(weatherIcon, LinearLayout.LayoutParams(-1, dp(50)))
        weather.addView(temp); weather.addView(condition)
        val weatherLp = LinearLayout.LayoutParams(dp(238), dp(218)); weatherLp.leftMargin = dp(18)
        middle.addView(weather, weatherLp)
        val middleLp = LinearLayout.LayoutParams(-1, -2); middleLp.topMargin = dp(25)
        root.addView(middle, middleLp)

        val section = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        section.addView(label("Мои приложения", 22f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(label("Управление пультом  •  OK — открыть", 11f, muted, false))
        val sectionLp = LinearLayout.LayoutParams(-1, -2); sectionLp.topMargin = dp(23); sectionLp.bottomMargin = dp(10)
        root.addView(section, sectionLp)

        appsScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(3), dp(5), dp(3), dp(8)) }
        apps = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        appsScroll.addView(apps)
        root.addView(appsScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        fillApps()

        val footer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        footer.addView(label("●  CINEMAOS", 10f, purple, true), LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(label("Домашний экран  •  Белгород", 10f, muted, false))
        val footerLp = LinearLayout.LayoutParams(-1, -2); footerLp.topMargin = dp(8)
        root.addView(footer, footerLp)
        setContentView(root)
    }

    private fun navItem(title: String, active: Boolean) = label(title, 12f, if (active) white else muted, true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(15), dp(10), dp(15), dp(10))
        background = rounded(if (active) Color.rgb(60, 47, 94) else Color.TRANSPARENT, 18, if (active) purple else Color.TRANSPARENT)
        isFocusable = true; isClickable = true
        setOnFocusChangeListener { v, focus -> v.background = rounded(if (focus || active) Color.rgb(60, 47, 94) else Color.TRANSPARENT, 18, if (focus || active) purple else Color.TRANSPARENT) }
    }

    private fun fillApps() {
        apps.removeAllViews()
        val pm = packageManager
        val found = LinkedHashMap<String, android.content.pm.ResolveInfo>()
        val queries = listOf(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER))
        queries.forEach { q ->
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(q, PackageManager.MATCH_ALL).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg != packageName) found.putIfAbsent(pkg, info)
            }
        }
        val list = found.values.sortedBy { it.loadLabel(pm).toString().lowercase(Locale.getDefault()) }
        if (list.isEmpty()) { apps.addView(label("Приложения не найдены", 16f, muted, false)); return }
        list.forEachIndexed { index, info ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(12), dp(13), dp(12), dp(10))
                background = rounded(Color.rgb(25, 28, 45), 20, Color.rgb(44, 48, 72))
                isFocusable = true; isFocusableInTouchMode = true; isClickable = true
                setOnFocusChangeListener { v, focus ->
                    v.background = rounded(if (focus) Color.rgb(60, 46, 93) else Color.rgb(25, 28, 45), 20, if (focus) purple else Color.rgb(44, 48, 72))
                    v.scaleX = if (focus) 1.06f else 1f; v.scaleY = if (focus) 1.06f else 1f
                }
                setOnClickListener {
                    val launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName)
                        ?: Intent(Intent.ACTION_MAIN).setClassName(info.activityInfo.packageName, info.activityInfo.name)
                    try { startActivity(launch) } catch (_: Exception) { toast("Не удалось открыть приложение") }
                }
            }
            tile.addView(ImageView(this).apply { setImageDrawable(info.loadIcon(pm)); scaleType = ImageView.ScaleType.FIT_CENTER }, LinearLayout.LayoutParams(dp(58), dp(58)))
            tile.addView(label(info.loadLabel(pm).toString(), 13f, white, true).apply {
                gravity = Gravity.CENTER; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(0, dp(9), 0, 0)
            }, LinearLayout.LayoutParams(-1, dp(40)))
            val lp = LinearLayout.LayoutParams(dp(150), dp(138)); if (index > 0) lp.leftMargin = dp(14)
            apps.addView(tile, lp)
            if (index == 0) tile.requestFocus()
        }
    }

    private fun refreshWeather() {
        worker.execute {
            var t = "--°"; var desc = "Нет соединения"; var icon = "☁"
            try {
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=50.5956&longitude=36.5873&current=temperature_2m,weather_code,wind_speed_10m&timezone=Europe%2FMoscow")
                val c = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 7000; readTimeout = 7000 }
                val current = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONObject("current")
                c.disconnect()
                t = "\${current.getDouble("temperature_2m").toInt()}°"
                val pair = weatherText(current.getInt("weather_code"))
                desc = "\${pair.first}  •  ветер \${current.getDouble("wind_speed_10m").toInt()} км/ч"
                icon = pair.second
            } catch (_: Exception) { }
            runOnUiThread { if (!isFinishing) { temp.text = t; condition.text = desc; weatherIcon.text = icon } }
        }
    }

    private fun weatherText(code: Int): Pair<String, String> = when (code) {
        0 -> "Ясно" to "☀"
        1, 2 -> "Малооблачно" to "🌤"
        3 -> "Облачно" to "☁"
        45, 48 -> "Туман" to "🌫"
        51, 53, 55, 56, 57 -> "Морось" to "🌦"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Дождь" to "🌧"
        71, 73, 75, 77, 85, 86 -> "Снег" to "❄"
        95, 96, 99 -> "Гроза" to "⛈"
        else -> "Погода сейчас" to "☁"
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        includeFontPadding = true
    }

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
}