package com.masjidscreen.test

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.time.Instant
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Collections
import java.util.Locale
import java.util.TimeZone

class MainActivity : Activity() {

    companion object {
        @Volatile
        var visible = false

        // نافذة الإعدادات تبقى مفتوحة 25 دقيقة إذا لم يُضغط حفظ
        const val SETTINGS_MS = 25 * 60 * 1000L
        const val NOTICE_MS = 15 * 1000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: FrameLayout
    private var stage: FrameLayout? = null
    private var design: Design? = null
    private var builtKey = ""
    private var lang = "ar"
    private var font: Typeface? = null

    private val tv = HashMap<String, TextView>()
    private val heads = ArrayList<TextView>()
    private val rowViews = ArrayList<Array<TextView>>()
    private var hl: View? = null
    private var ticker: TextView? = null
    private var prayCover: FrameLayout? = null
    private var prayText: TextView? = null
    private var notice: TextView? = null

    // لوحة الإعدادات (داخل نفس المسرح فتدور مع الشاشة)
    private var panel: FrameLayout? = null
    private var qrView: ImageView? = null
    private var urlText: TextView? = null
    private var cityText: TextView? = null
    private var permText: TextView? = null
    private var btnOrient: TextView? = null
    private var btnBg: TextView? = null
    private var btnPerm: TextView? = null
    private var btnKeep: TextView? = null
    private var firstBtn: TextView? = null
    private var shownUrl = ""
    private var settingsUntil = 0L
    private var noticeUntil = 0L

    private var shift = 0
    private var lastShiftAt = 0L
    private var cacheKey = ""
    private var today: List<PrayerCalc.Entry> = emptyList()
    private var tomorrowFajr = 0L

    private val shifts = listOf(
        0 to 0, 6 to 0, 6 to 6, 0 to 6, -6 to 6, -6 to 0, -6 to -6, 0 to -6, 6 to -6
    )

    private val loop = object : Runnable {
        override fun run() {
            try {
                tick()
            } catch (_: Exception) {
            }
            val now = System.currentTimeMillis()
            handler.postDelayed(this, 1000 - (now % 1000) + 5)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        try {
            startForegroundService(Intent(this, PrayerService::class.java))
        } catch (_: Exception) {
        }
        try {
            font = Typeface.createFromAsset(assets, "fonts/ReemKufi.ttf")
        } catch (_: Exception) {
        }
        root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.BLACK)
            clipChildren = true
        }
        setContentView(root)
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyTransform() }
        Bus.onSaved = { cityChanged -> handler.post { onPhoneSaved(cityChanged) } }
        rebuild()
    }

    override fun onResume() {
        super.onResume()
        visible = true
        hideBars()
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    override fun onPause() {
        visible = false
        handler.removeCallbacks(loop)
        super.onPause()
    }

    override fun onDestroy() {
        Bus.onSaved = null
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    @Suppress("DEPRECATION")
    private fun hideBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    }

    private fun tr(k: String) = T.t(lang, k)

    // ---------------- بناء الشاشة ----------------

    private fun rebuild() {
        lang = Prefs.lang(this)
        val id = Prefs.bg(this)
        val key = id + "|" + Prefs.orient(this) + "|" + lang
        if (key == builtKey && stage != null) return
        builtKey = key
        val panelWasOpen = panel?.visibility == View.VISIBLE
        root.removeAllViews()
        tv.clear(); heads.clear(); rowViews.clear()
        panel = null; shownUrl = ""

        val d = Designs.get(this, id)
        design = d
        val st = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.BLACK)
            pivotX = 0f
            pivotY = 0f
        }
        root.addView(st, FrameLayout.LayoutParams(d.w, d.h, Gravity.TOP or Gravity.LEFT))
        stage = st

        if (d.img != null) {
            try {
                val bmp = assets.open(d.img).use { BitmapFactory.decodeStream(it) }
                val iv = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.FIT_XY
                    setImageBitmap(bmp)
                }
                st.addView(iv, FrameLayout.LayoutParams(d.w, d.h))
            } catch (_: Exception) {
            }
        }

        // تظليل الصلاة القادمة
        val h = View(this).apply { visibility = View.GONE }
        st.addView(h, FrameLayout.LayoutParams(10, 10))
        hl = h

        for (k in listOf("mn", "dt", "clk", "ap", "nxl", "nxv", "nxu")) {
            d.slots[k]?.let {
                // اسم المسجد أكبر من التصميم الأصلي
                val s0 = if (k == "mn") {
                    val nh = it.h * 1.5f
                    Slot(it.x, (it.y - (nh - it.h) / 2f).coerceAtLeast(4f), it.w, nh, it.fs * 1.5f, it.col, it.al, it.sh)
                } else it
                tv[k] = addText(st, s0, autoFit = true)
            }
        }
        for (s in d.heads) heads.add(addText(st, s, autoFit = true))
        for (r in d.rows) rowViews.add(arrayOf(addText(st, r.pn, true), addText(st, r.ad, true), addText(st, r.iq, true)))

        // شريط الإعلانات: في مكان التذييل إن وُجد وإلا أسفل الشاشة
        val mnCol = d.slots["mn"]?.col ?: Color.WHITE
        val fs = d.slots["foot"] ?: Slot(30f, d.h - 62f, d.w - 60f, 56f, 32f, mnCol, "center", true)
        ticker = addText(st, fs, autoFit = false).apply {
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            visibility = View.GONE
        }

        // شاشة أثناء الصلاة
        val pc = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }
        val pt = TextView(this).apply {
            setTextColor(Color.parseColor("#8a7a60"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, if (d.w > d.h) 60f else 54f)
            typeface = font
            gravity = Gravity.CENTER
        }
        pc.addView(pt, FrameLayout.LayoutParams(d.w, d.h))
        st.addView(pc, FrameLayout.LayoutParams(d.w, d.h))
        prayCover = pc
        prayText = pt

        // تنبيه مؤقت (مثل تنبيه ضبط الوقت)
        val nt = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 44f)
            typeface = font
            gravity = Gravity.CENTER
            setPadding(50, 40, 50, 40)
            background = GradientDrawable().apply {
                cornerRadius = 30f
                setColor(Color.parseColor("#EE1a120a"))
                setStroke(4, Color.parseColor("#c9a24a"))
            }
            visibility = View.GONE
        }
        st.addView(nt, FrameLayout.LayoutParams((d.w * 0.86f).toInt(), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        notice = nt

        cacheKey = ""
        applyTransform()
        if (panelWasOpen || !Prefs.hasCity(this)) openSettings(keepTimer = panelWasOpen)
        tick()
    }

    private fun addText(parent: FrameLayout, s: Slot, autoFit: Boolean): TextView {
        val t = TextView(this).apply {
            setTextColor(s.col)
            typeface = font
            includeFontPadding = false
            maxLines = 1
            setTextSize(TypedValue.COMPLEX_UNIT_PX, s.fs)
            val hg = when (s.al) {
                "right", "end" -> Gravity.RIGHT
                "left", "start" -> Gravity.LEFT
                else -> Gravity.CENTER_HORIZONTAL
            }
            gravity = hg or Gravity.CENTER_VERTICAL
            if (s.sh) setShadowLayer(10f, 0f, 3f, Color.parseColor("#BB000000"))
            if (autoFit) {
                val max = s.fs.toInt().coerceAtLeast(12)
                setAutoSizeTextTypeUniformWithConfiguration((max / 3).coerceAtLeast(10), max, 2, TypedValue.COMPLEX_UNIT_PX)
            }
        }
        val lp = FrameLayout.LayoutParams(s.w.toInt().coerceAtLeast(1), s.h.toInt().coerceAtLeast(1), Gravity.TOP or Gravity.LEFT)
        lp.leftMargin = s.x.toInt()
        lp.topMargin = s.y.toInt()
        parent.addView(t, lp)
        return t
    }

    // تكبير التصميم على الشاشة، وتدويره في الوضع الطولي، مع إزاحة خفيفة ضد احتراق الشاشة
    private fun applyTransform() {
        val st = stage ?: return
        val d = design ?: return
        val W = root.width.toFloat()
        val H = root.height.toFloat()
        if (W <= 0f || H <= 0f) return
        val rot = when (Prefs.orient(this)) {
            "portR" -> 90f
            "portL" -> 270f
            else -> 0f
        }
        val ew = if (rot == 0f) d.w.toFloat() else d.h.toFloat()
        val eh = if (rot == 0f) d.h.toFloat() else d.w.toFloat()
        val s = minOf(W / ew, H / eh)
        val (dx, dy) = shifts[shift % shifts.size]
        var tx = (W - ew * s) / 2f
        var ty = (H - eh * s) / 2f
        if (rot == 90f) tx += ew * s
        if (rot == 270f) ty += eh * s
        st.scaleX = s
        st.scaleY = s
        st.rotation = rot
        st.translationX = tx + dx
        st.translationY = ty + dy
    }

    // ---------------- التحديث كل ثانية ----------------

    private fun fmtTime(ms: Long, tz: TimeZone, h12: Boolean): String {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = ms
        var hh = c.get(Calendar.HOUR_OF_DAY)
        if (h12) {
            hh %= 12
            if (hh == 0) hh = 12
        }
        return String.format(Locale.US, "%02d:%02d", hh, c.get(Calendar.MINUTE))
    }

    private fun countdown(ms: Long): Pair<String, String> {
        val sec = ((ms + 999) / 1000).coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) {
            Pair(String.format(Locale.US, "%d:%02d:%02d", h, m, s), tr("u_hms"))
        } else {
            Pair(String.format(Locale.US, "%d:%02d", m, s), tr("u_ms"))
        }
    }

    private val hijriAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val hijriEn = listOf(
        "Muharram", "Safar", "Rabi I", "Rabi II", "Jumada I", "Jumada II",
        "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhul Qadah", "Dhul Hijjah"
    )
    private val gregAr = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val daysAr = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

    private fun dateLine(now: Long, tz: TimeZone): String {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = now
        val ar = lang == "ar"
        val day = if (ar) daysAr[c.get(Calendar.DAY_OF_WEEK) - 1]
        else c.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.ENGLISH) ?: ""
        val greg = if (ar) T.arDigits(c.get(Calendar.DAY_OF_MONTH).toString()) + " " + gregAr[c.get(Calendar.MONTH)] + " " + T.arDigits(c.get(Calendar.YEAR).toString())
        else c.get(Calendar.DAY_OF_MONTH).toString() + " " + (c.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.ENGLISH) ?: "") + " " + c.get(Calendar.YEAR)
        var hij = ""
        try {
            val ld = Instant.ofEpochMilli(now).atZone(ZoneId.of(tz.id)).toLocalDate().plusDays(Prefs.hijriAdj(this).toLong())
            val hd = HijrahChronology.INSTANCE.date(ld)
            val d = hd.get(ChronoField.DAY_OF_MONTH)
            val m = hd.get(ChronoField.MONTH_OF_YEAR)
            val y = hd.get(ChronoField.YEAR_OF_ERA)
            hij = if (ar) T.arDigits(d.toString()) + " " + hijriAr[m - 1] + " " + T.arDigits(y.toString()) + " هـ"
            else d.toString() + " " + hijriEn[m - 1] + " " + y + " AH"
        } catch (_: Exception) {
        }
        val iso = { x: String -> "⁨" + x + "⁩" }
        val parts = listOf(day, hij, greg).filter { it.isNotEmpty() }.map(iso)
        return parts.joinToString("  |  ")
    }

    private fun tick() {
        val now = System.currentTimeMillis()
        val d = design ?: return
        val hasCity = Prefs.hasCity(this)

        // إغلاق الإعدادات بعد 25 دقيقة (إلا قبل اختيار المدينة)
        if (panel?.visibility == View.VISIBLE) {
            if (hasCity && settingsUntil > 0 && now > settingsUntil) closeSettings()
            else refreshPanel()
        }
        if (noticeUntil > 0 && now > noticeUntil) {
            notice?.visibility = View.GONE
            noticeUntil = 0
        }

        // إزاحة ضد احتراق الشاشة كل دقيقتين
        if (now - lastShiftAt > 120000) {
            lastShiftAt = now
            shift++
            applyTransform()
        }

        val city = Prefs.city(this)
        val tz = TimeZone.getTimeZone(city.tz)
        val h12 = Prefs.h12(this)
        val key = city.id + "|" + city.method + "|" + PrayerCalc.dayKey(city, now) + "|" +
            Prefs.offsetIds.joinToString(",") { Prefs.offset(this, it).toString() }
        if (key != cacheKey) {
            cacheKey = key
            today = PrayerCalc.forDay(city, now) { Prefs.offset(this, it) }
            tomorrowFajr = PrayerCalc.forDay(city, now + 86400000L) { Prefs.offset(this, it) }[0].timeMs
        }

        val c = Calendar.getInstance(tz)
        c.timeInMillis = now
        val friday = c.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

        val name = Prefs.name(this)
        tv["mn"]?.text = if (name.isNotEmpty()) name else (tr("default_name") + (if (hasCity) " - " + Prefs.cityName(this) else ""))
        tv["dt"]?.text = dateLine(now, tz)
        tv["clk"]?.text = fmtTime(now, tz, h12)
        tv["ap"]?.text = if (h12) (if (c.get(Calendar.HOUR_OF_DAY) < 12) tr("am") else tr("pm")) else ""

        if (heads.size >= 3) {
            heads[0].text = tr("h_prayer")
            heads[1].text = tr("h_adhan")
            heads[2].text = tr("h_iqama")
        }

        fun iqMin(id: String) = if (id == "dhuhr" && friday) Prefs.iqama(this, "jumua") else Prefs.iqama(this, id)

        for (i in today.indices) {
            if (i >= rowViews.size) break
            val e = today[i]
            val v = rowViews[i]
            val pid = if (e.id == "dhuhr" && friday) "jumua" else e.id
            v[0].text = T.prayer(lang, pid)
            v[1].text = if (hasCity) fmtTime(e.timeMs, tz, h12) else "--:--"
            v[2].text = if (e.id == "sunrise" || !hasCity) "—" else fmtTime(e.timeMs + iqMin(e.id) * 60000L, tz, h12)
            val a = if (e.id == "sunrise") d.sunOp else 1f
            for (x in v) x.alpha = a
        }

        // الحالة: بين الأذان والإقامة، أو أثناء الصلاة، أو انتظار الأذان القادم
        var hlIdx = -1
        var label = ""
        var target = 0L
        var praying = false
        for (i in today.indices) {
            val e = today[i]
            if (e.id == "sunrise") continue
            val q = e.timeMs + iqMin(e.id) * 60000L
            val pid = if (e.id == "dhuhr" && friday) "jumua" else e.id
            if (now >= e.timeMs && now < q) {
                hlIdx = i; label = tr("next_iqama").replace("{p}", T.prayer(lang, pid)); target = q
                break
            }
            val pm = Prefs.prayMin(this)
            if (pm > 0 && now >= q && now < q + pm * 60000L) {
                praying = true
                break
            }
        }
        if (hlIdx < 0 && !praying) {
            for (i in today.indices) {
                val e = today[i]
                if (e.id == "sunrise") continue
                if (e.timeMs > now) {
                    hlIdx = i
                    val pid = if (e.id == "dhuhr" && friday) "jumua" else e.id
                    label = tr("next_adhan").replace("{p}", T.prayer(lang, pid))
                    target = e.timeMs
                    break
                }
            }
            if (hlIdx < 0) {
                hlIdx = 0
                label = tr("next_adhan").replace("{p}", T.prayer(lang, "fajr"))
                target = tomorrowFajr
            }
        }

        if (hasCity && !praying) {
            val cd = countdown(target - now).first
            tv["nxl"]?.text = label
            tv["nxv"]?.text = cd
            tv["nxu"]?.text = ""
        } else {
            tv["nxl"]?.text = ""
            tv["nxv"]?.text = ""
            tv["nxu"]?.text = ""
        }

        val h = hl
        if (h != null) {
            if (hasCity && hlIdx >= 0 && hlIdx < d.rows.size) {
                val r = d.rows[hlIdx].r
                val lp = h.layoutParams as FrameLayout.LayoutParams
                if (lp.leftMargin != r.x.toInt() || lp.topMargin != r.y.toInt() || h.visibility != View.VISIBLE) {
                    lp.width = r.w.toInt(); lp.height = r.h.toInt()
                    lp.leftMargin = r.x.toInt(); lp.topMargin = r.y.toInt()
                    lp.gravity = Gravity.TOP or Gravity.LEFT
                    h.layoutParams = lp
                    h.background = GradientDrawable().apply {
                        cornerRadius = d.curRad
                        setColor(d.curBg)
                        setStroke(3, d.curRing)
                    }
                    h.visibility = View.VISIBLE
                }
            } else {
                h.visibility = View.GONE
            }
        }

        val tk = Prefs.ticker(this)
        ticker?.let {
            if (tk.isEmpty()) {
                it.visibility = View.GONE
            } else {
                if (it.text.toString() != tk) it.text = tk
                it.visibility = View.VISIBLE
                it.isSelected = true
            }
        }

        prayCover?.visibility = if (praying && panel?.visibility != View.VISIBLE) View.VISIBLE else View.GONE
        if (praying) prayText?.text = Prefs.prayMsg(this)
    }

    // ---------------- الإعدادات ----------------

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val open = panel?.visibility == View.VISIBLE
        if (!open) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_SETTINGS -> {
                    openSettings(false)
                    return true
                }
                // زر الرجوع لا يغلق شاشة المسجد
                KeyEvent.KEYCODE_BACK -> return true
            }
        } else {
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                if (Prefs.hasCity(this)) closeSettings()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun btn(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        typeface = font
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, 30f)
        gravity = Gravity.CENTER
        maxLines = 1
        includeFontPadding = true
        setPadding(24, 14, 24, 14)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        val on = GradientDrawable().apply { cornerRadius = 18f; setColor(Color.parseColor("#c9a24a")) }
        val off = GradientDrawable().apply { cornerRadius = 18f; setColor(Color.parseColor("#33ffffff")); setStroke(2, Color.parseColor("#66c9a24a")) }
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), on)
            addState(intArrayOf(), off)
        }
        setOnFocusChangeListener { v, f -> (v as TextView).setTextColor(if (f) Color.parseColor("#14100c") else Color.WHITE) }
        setOnClickListener {
            settingsUntil = System.currentTimeMillis() + SETTINGS_MS
            onClick()
        }
    }

    private fun label(size: Float, color: String): TextView = TextView(this).apply {
        typeface = font
        setTextColor(Color.parseColor(color))
        setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        gravity = Gravity.CENTER
        setPadding(0, 8, 0, 8)
    }

    private fun buildPanel() {
        val st = stage ?: return
        val d = design ?: return
        val land = d.w > d.h
        val p = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F2120d09"))
            isClickable = true
        }
        val dir = if (L.isRtl(lang)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        // عرضي: الباركود في عمود والأزرار في عمود. طولي: كل شيء تحت بعض
        val outer = LinearLayout(this).apply {
            orientation = if (land) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = dir
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = dir
        }
        col.addView(label(66f, "#e0b64e").apply { text = L.app(lang) })
        col.addView(label(40f, "#ffffff").apply { text = tr("scan") })
        col.addView(label(28f, "#cdb98f").apply { text = tr("hint") }, LinearLayout.LayoutParams(if (land) 980 else 960, LinearLayout.LayoutParams.WRAP_CONTENT))
        val q = ImageView(this)
        val qs = if (land) 420 else 480
        col.addView(q, LinearLayout.LayoutParams(qs, qs).apply { topMargin = 12 })
        qrView = q
        val u = label(64f, "#e0b64e").apply { textDirection = View.TEXT_DIRECTION_LTR }
        col.addView(u)
        urlText = u

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = dir
        }
        val ct = label(32f, "#ffffff")
        side.addView(ct, LinearLayout.LayoutParams(if (land) 700 else 960, LinearLayout.LayoutParams.WRAP_CONTENT))
        cityText = ct
        val pt = label(26f, "#7CFFB2")
        side.addView(pt, LinearLayout.LayoutParams(if (land) 700 else 960, LinearLayout.LayoutParams.WRAP_CONTENT))
        permText = pt

        val b1 = btn(tr("btn_city")) { showCityPicker() }
        val b2 = btn("") { cycleOrient() }
        val b3 = btn("") { cycleBg() }
        val b4 = btn(tr("btn_perm")) { openPermission() }
        val b5 = btn(tr("btn_reset")) { askReset() }
        val b6 = btn(tr("btn_back")) { if (Prefs.hasCity(this)) closeSettings() }
        val b7 = btn("") {
            Prefs.saveAll(this, mapOf("keep" to (if (Prefs.keep(this)) "0" else "1")))
            refreshPanel()
        }
        btnKeep = b7
        btnOrient = b2; btnBg = b3; btnPerm = b4; firstBtn = b1
        for (b in listOf(b1, b2, b3, b7, b4, b5, b6)) {
            val lp = LinearLayout.LayoutParams(if (land) 640 else 760, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(0, 7, 0, 7)
            side.addView(b, lp)
        }
        outer.addView(col)
        outer.addView(side, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            if (land) marginStart = 70 else topMargin = 20
        })
        p.addView(outer, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        st.addView(p, FrameLayout.LayoutParams(d.w, d.h))
        p.visibility = View.GONE
        panel = p
    }

    private fun openSettings(keepTimer: Boolean) {
        if (panel == null) buildPanel()
        val p = panel ?: return
        if (!keepTimer || settingsUntil == 0L) settingsUntil = System.currentTimeMillis() + SETTINGS_MS
        p.visibility = View.VISIBLE
        prayCover?.visibility = View.GONE
        shownUrl = ""
        refreshPanel()
        firstBtn?.requestFocus()
    }

    private fun closeSettings() {
        panel?.visibility = View.GONE
        settingsUntil = 0L
    }

    private fun refreshPanel() {
        val ip = localIp()
        val url = if (ip != null) "http://" + ip + ":" + SetupServer.PORT else ""
        if (url != shownUrl) {
            shownUrl = url
            if (url.isNotEmpty()) {
                qrView?.setImageBitmap(makeQr(url, 500))
                urlText?.text = ip + ":" + SetupServer.PORT
            } else {
                qrView?.setImageBitmap(null)
                urlText?.text = tr("no_wifi")
            }
        }
        cityText?.text = if (Prefs.hasCity(this)) tr("city_now").replace("{c}", Prefs.cityName(this) + " - " + Prefs.countryName(this)) else tr("no_city")
        val ok = Settings.canDrawOverlays(this)
        permText?.text = if (ok) tr("perm_ok") else tr("perm_no")
        permText?.setTextColor(if (ok) Color.parseColor("#7CFFB2") else Color.parseColor("#FF8A80"))
        btnPerm?.visibility = if (ok) View.GONE else View.VISIBLE
        btnKeep?.text = tr("btn_keep").replace("{x}", tr(if (Prefs.keep(this)) "on" else "off"))
        btnOrient?.text = tr("btn_orient").replace("{x}", tr("o_" + Prefs.orient(this)))
        btnBg?.text = tr("btn_bg").replace("{x}", Designs.label(lang, Prefs.bg(this)))
    }

    private fun cycleOrient() {
        val list = Prefs.orients
        val next = list[(list.indexOf(Prefs.orient(this)) + 1) % list.size]
        Prefs.saveAll(this, mapOf("orient" to next))
        rebuildKeepingPanel()
    }

    private fun cycleBg() {
        val portrait = Prefs.portrait(this)
        val list = if (portrait) Designs.portraitIds else Designs.landIds
        val next = list[(list.indexOf(Prefs.bg(this)) + 1) % list.size]
        Prefs.saveAll(this, mapOf((if (portrait) "bgP" else "bgL") to next))
        rebuildKeepingPanel()
    }

    private fun rebuildKeepingPanel() {
        rebuild()
        if (panel?.visibility != View.VISIBLE) openSettings(true)
        handler.post { refreshPanel() }
    }

    private fun askReset() {
        AlertDialog.Builder(this)
            .setMessage(tr("reset_q"))
            .setPositiveButton(tr("yes")) { _, _ ->
                Prefs.reset(this)
                builtKey = ""
                rebuild()
            }
            .setNegativeButton(tr("no"), null)
            .show()
    }

    private fun openPermission() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName)))
        } catch (_: Exception) {
        }
    }

    private fun showNotice(text: String) {
        notice?.text = text
        notice?.visibility = View.VISIBLE
        noticeUntil = System.currentTimeMillis() + NOTICE_MS
    }

    // حفظ من الجوال: رجوع فوري لشاشة المسجد
    private fun onPhoneSaved(cityChanged: Boolean) {
        rebuild()
        if (Prefs.hasCity(this)) closeSettings()
        cacheKey = ""
        if (cityChanged) showNotice(tr("time_note"))
        tick()
    }

    private fun showCityPicker() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 12, 24, 12)
        }
        val input = EditText(this).apply {
            hint = L.t(lang, "tv_search_hint")
            setSingleLine(true)
        }
        val status = TextView(this).apply { setPadding(0, 6, 0, 6) }
        val list = ListView(this)
        box.addView(input)
        box.addView(status)
        box.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 600))

        val dlg = AlertDialog.Builder(this)
            .setTitle(L.t(lang, "tv_search_title"))
            .setView(box)
            .setNegativeButton(L.t(lang, "tv_close"), null)
            .create()

        var found: List<Place> = emptyList()
        var seq = 0
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun afterTextChanged(e: Editable?) {
                settingsUntil = System.currentTimeMillis() + SETTINGS_MS
                val q = e?.toString()?.trim() ?: ""
                val my = ++seq
                if (q.length < 2) {
                    list.adapter = null
                    status.text = ""
                    return
                }
                status.text = L.t(lang, "searching")
                Thread {
                    var res: List<Place> = emptyList()
                    try {
                        res = CityDb.search(this@MainActivity, q)
                    } catch (_: Throwable) {
                    }
                    handler.post {
                        if (my != seq) return@post
                        found = res
                        status.text = if (res.isEmpty()) L.t(lang, "nores") else ""
                        val labels = res.map { pl ->
                            val nm = if (lang == "ar" && pl.ar.isNotEmpty()) pl.ar + " (" + pl.name + ")" else pl.name
                            nm + " - " + Locale("", pl.cc).getDisplayCountry(Locale(lang))
                        }
                        list.adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_list_item_1, labels)
                    }
                }.start()
            }
        })
        list.setOnItemClickListener { _, _, pos, _ ->
            val pl = found.getOrNull(pos) ?: return@setOnItemClickListener
            Prefs.saveAll(
                this, mapOf(
                    "c_name" to pl.name, "c_ar" to pl.ar, "c_cc" to pl.cc,
                    "c_lat" to pl.lat.toString(), "c_lng" to pl.lng.toString(), "c_tz" to pl.tz
                )
            )
            dlg.dismiss()
            closeSettings()
            cacheKey = ""
            showNotice(tr("time_note"))
            tick()
        }
        dlg.show()
        input.requestFocus()
    }

    private fun localIp(): String? {
        try {
            for (ni in Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp || ni.isLoopback) continue
                for (a in Collections.list(ni.inetAddresses)) {
                    if (a is Inet4Address && !a.isLoopbackAddress) return a.hostAddress
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun makeQr(content: String, size: Int): Bitmap {
        val m = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val px = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) px[y * size + x] = if (m.get(x, y)) Color.BLACK else Color.WHITE
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.RGB_565)
    }
}

// رسالة من صفحة الجوال إلى الشاشة بعد الحفظ
object Bus {
    @Volatile
    var onSaved: ((Boolean) -> Unit)? = null
}
