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
        const val NOTICE_MS = 10 * 1000L
        const val NIGHT_PAUSE_MS = 10 * 60 * 1000L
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
    private var btnLang: TextView? = null
    private var btnFont: TextView? = null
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
        0 to 0, 15 to 0, 15 to 15, 0 to 15, -15 to 15, -15 to 0, -15 to -15, 0 to -15, 15 to -15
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
        Tz.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        try {
            startForegroundService(Intent(this, PrayerService::class.java))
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
        if (!intent.getBooleanExtra("auto", false)) hintOnResume = true
    }

    override fun onResume() {
        super.onResume()
        visible = true
        if (hintOnResume) {
            hintOnResume = false
            if (Prefs.hasCity(this) && panel?.visibility != View.VISIBLE) {
                handler.postDelayed({ showNotice(tr("reset_hint"), 5000L) }, 300)
            }
        }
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
        font = Fonts.typeface(this)
        val key = id + "|" + Prefs.orient(this) + "|" + lang + "|" + Fonts.current(this) + "|" + Prefs.str(this, "col_ad") + Prefs.str(this, "col_iq")
        if (key == builtKey && stage != null) return
        builtKey = key
        tickerAnim?.cancel()
        mnBase = null
        clkBase = null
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

        // شريط اسم المسجد العريض: خلفية فاتحة بإطار وخط داخلي رفيع
        d.ban?.let { b ->
            val outer = GradientDrawable().apply {
                cornerRadius = b.rad
                setColor(b.bg)
                setStroke(5, b.line)
            }
            val inner = GradientDrawable().apply {
                cornerRadius = (b.rad - 8f).coerceAtLeast(4f)
                setColor(Color.TRANSPARENT)
                setStroke(2, (b.line and 0x00FFFFFF) or 0x99000000.toInt())
            }
            val ld = android.graphics.drawable.LayerDrawable(arrayOf<android.graphics.drawable.Drawable>(outer, inner)).apply { setLayerInset(1, 12, 12, 12, 12) }
            val bv = View(this).apply { background = ld }
            st.addView(bv, FrameLayout.LayoutParams(b.w.toInt(), b.h.toInt(), Gravity.TOP or Gravity.LEFT).apply {
                leftMargin = b.x.toInt(); topMargin = b.y.toInt()
            })
        }

        // تظليل الصلاة القادمة
        val h = View(this).apply { visibility = View.GONE }
        st.addView(h, FrameLayout.LayoutParams(10, 10))
        hl = h

        for (k in listOf("mn", "dt", "clk", "ap", "nxl", "nxv", "nxu")) {
            // داخل الشريط العريض يأخذ الاسم مكانه كما هو بدون تكبير
            val f = if (k == "mn" && d.ban != null) 1f else growBy[k] ?: 1f
            d.slots[k]?.let {
                // الاسم والتاريخ يكبران بعيدًا عن بعضهما حتى لا يتداخلا
                val dateBelow = (d.slots["dt"]?.y ?: 9999f) >= (d.slots["mn"]?.y ?: 0f)
                val dir = when (k) {
                    "mn" -> if (dateBelow) -1 else 1
                    "dt" -> if (dateBelow) 1 else -1
                    else -> 0
                }
                var sl = grow(it, f, dir)
                val other = if (k == "mn") d.slots["dt"] else null
                if (other != null) {
                    val o = grow(other, growBy["dt"] ?: 1f, -dir)
                    if (dateBelow && sl.y + sl.h > o.y - 4f) {
                        val nh = (o.y - 4f - sl.y).coerceAtLeast(it.h * 0.8f)
                        sl = Slot(sl.x, sl.y, sl.w, nh, sl.fs * nh / sl.h, sl.col, sl.al, sl.sh)
                    } else if (!dateBelow && sl.y < o.y + o.h + 4f) {
                        val top = o.y + o.h + 4f
                        val nh = (sl.y + sl.h - top).coerceAtLeast(it.h * 0.8f)
                        sl = Slot(sl.x, top, sl.w, nh, sl.fs * nh / sl.h, sl.col, sl.al, sl.sh)
                    }
                }
                // الاسم لا يدخل على الساعة أبدًا
                val ck = d.slots["clk"]
                if (k == "mn" && ck != null && sl.x < ck.x + ck.w && ck.x < sl.x + sl.w) {
                    // فراغ أكبر للخطوط التي لها ذيول طويلة (الرقعة، الأميري)
                    val gap = maxOf(6f, ck.fs * 0.08f)
                    if (ck.y >= it.y && sl.y + sl.h > ck.y - gap) {
                        val nh = (ck.y - gap - sl.y).coerceAtLeast(40f)
                        sl = Slot(sl.x, sl.y, sl.w, nh, sl.fs * nh / sl.h, sl.col, sl.al, sl.sh)
                    } else if (ck.y < it.y && sl.y < ck.y + ck.h + 6f) {
                        val top = ck.y + ck.h + 6f
                        val nh = (sl.y + sl.h - top).coerceAtLeast(40f)
                        sl = Slot(sl.x, top, sl.w, nh, sl.fs * nh / sl.h, sl.col, sl.al, sl.sh)
                    }
                }
                tv[k] = addText(st, sl, autoFit = true)
            }
        }
        for (s in d.heads) heads.add(addText(st, grow(s, 1.4f), autoFit = true))
        for (r in d.rows) rowViews.add(arrayOf(addText(st, r.pn, true), addText(st, r.ad, true), addText(st, r.iq, true)))
        val ca = Prefs.color(this, "col_ad")
        val ci = Prefs.color(this, "col_iq")
        for (v in rowViews) {
            if (ca != null) v[1].setTextColor(ca)
            if (ci != null) v[2].setTextColor(ci)
        }

        // شريط الإعلانات: شريط متحرك أسفل الشاشة بخلفية داكنة
        val bandH = if (d.w > d.h) 84 else 96
        val band = FrameLayout(this).apply {
            clipChildren = true
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6120d09"))
                setStroke(3, Color.parseColor("#c9a24a"))
            }
            visibility = View.GONE
        }
        st.addView(band, FrameLayout.LayoutParams(d.w + 6, bandH, Gravity.TOP or Gravity.LEFT).apply {
            leftMargin = -3
            // مرفوع عن الحافة: بعض التلفزيونات تقص أطراف الصورة (Overscan) + إزاحة حماية الشاشة
            topMargin = when (d.id) {
                // في هذين التصميمين يقع الشريط فوق العدّاد، فله مكان خاص
                "N1" -> 1503
                "PA" -> 24
                else -> d.h - bandH - maxOf(30, (d.h * 0.045f).toInt())
            }
        })
        ticker = TextView(this).apply {
            typeface = font
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, bandH * 0.52f)
            setSingleLine(true)
            includeFontPadding = false
            gravity = Gravity.CENTER_VERTICAL
        }
        band.addView(ticker, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, bandH, Gravity.TOP or Gravity.LEFT))
        tickerBand = band
        tickerText = ""

        // الشعار
        val lgv = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
        }
        st.addView(lgv, FrameLayout.LayoutParams(10, 10, Gravity.TOP or Gravity.LEFT))
        logoView = lgv

        // صورة المعرض
        val phv = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }
        st.addView(phv, FrameLayout.LayoutParams(d.w, d.h))
        photoView = phv
        reloadMedia()

        // شاشة الإعلانات وأثناء الصلاة والأذكار والليل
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
        pt.setPadding(60, 40, 60, 40)
        pt.maxLines = 12
        pc.addView(pt, FrameLayout.LayoutParams(d.w, d.h))
        // لوحة الأذكار بعد الصلاة (صورة: طولية للشاشة الطولية وعرضية للعرضية)
        val av = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
            try {
                assets.open(if (d.w > d.h) "adhkar_h.jpg" else "adhkar_v.jpg").use { setImageBitmap(android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 })) }
            } catch (_: Exception) {
            }
        }
        pc.addView(av, FrameLayout.LayoutParams(d.w, d.h))
        adhkarView = av
        // أذكار الصباح والمساء: خلفية بالعنوان + كل ذكر 30 ثانية بخط كبير
        val land = d.w > d.h
        val zb = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_XY; visibility = View.GONE }
        pc.addView(zb, FrameLayout.LayoutParams(d.w, d.h))
        val amiri = try { Typeface.createFromAsset(assets, "fonts/Amiri-Bold.ttf") } catch (_: Exception) { font }
        val zt = TextView(this).apply {
            typeface = amiri
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            visibility = View.GONE
        }
        val zw = d.w - (if (land) 160 else 100)
        val zh = if (land) 780 else 1380
        pc.addView(zt, FrameLayout.LayoutParams(zw, zh, Gravity.TOP or Gravity.LEFT).apply { leftMargin = (d.w - zw) / 2; topMargin = if (land) 240 else 430 })
        zt.setAutoSizeTextTypeUniformWithConfiguration(24, if (land) 92 else 96, 2, TypedValue.COMPLEX_UNIT_PX)
        val zn = TextView(this).apply {
            typeface = font
            setTextColor(Color.parseColor("#8a7a60"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, if (land) 38f else 44f)
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        pc.addView(zn, FrameLayout.LayoutParams(d.w, 70, Gravity.TOP or Gravity.LEFT).apply { topMargin = if (land) 120 else 250 })
        dkBg = zb; dkText = zt; dkNum = zn; dkShown = ""
        st.addView(pc, FrameLayout.LayoutParams(d.w, d.h))
        prayCover = pc
        prayText = pt

        // تنبيه مؤقت (مثل تنبيه ضبط الوقت)
        val nt = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, if (d.w > d.h) 30f else 28f)
            typeface = font
            gravity = Gravity.CENTER
            setPadding(30, 18, 30, 18)
            background = GradientDrawable().apply {
                cornerRadius = 30f
                setColor(Color.parseColor("#EE1a120a"))
                setStroke(4, Color.parseColor("#c9a24a"))
            }
            visibility = View.GONE
        }
        st.addView(nt, FrameLayout.LayoutParams((d.w * 0.9f).toInt(), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = (d.h * 0.03f).toInt() })
        notice = nt
        // تنبيه الساعة: رسالة لطيفة بزرين (20 ثانية) ثم علامة صغيرة في الزاوية
        val ckb = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 30, 40, 30)
            background = GradientDrawable().apply { cornerRadius = 28f; setColor(Color.parseColor("#F21a120a")); setStroke(3, Color.parseColor("#c9a24a")) }
            visibility = View.GONE
        }
        ckb.addView(TextView(this).apply {
            text = tr("clock_q")
            typeface = font
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, if (d.w > d.h) 34f else 32f)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.2f)
        })
        val bw = if (d.w > d.h) 520 else 640
        val bFix = btn(tr("clock_fix")) {
            hideClockBox()
            PrayerService.settingsGrace = true
            try { startActivity(Intent(Settings.ACTION_DATE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {
                try { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
            }
        }
        val bOk = btn(tr("clock_ok")) { acceptClock() }
        ckb.addView(bFix, LinearLayout.LayoutParams(bw, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = 24 })
        ckb.addView(bOk, LinearLayout.LayoutParams(bw, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = 14 })
        st.addView(ckb, FrameLayout.LayoutParams((d.w * 0.8f).toInt(), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        clockBox = ckb; clockBtn = bFix
        val cmk = TextView(this).apply {
            text = "⚠️ " + tr("clock_mark")
            typeface = font
            setTextColor(Color.parseColor("#ffd27a"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 26f)
            setPadding(16, 8, 16, 8)
            background = GradientDrawable().apply { cornerRadius = 14f; setColor(Color.parseColor("#99000000")) }
            visibility = View.GONE
        }
        st.addView(cmk, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.LEFT).apply { leftMargin = 40; topMargin = (d.h * 0.05f).toInt() })
        clockMark = cmk

        cacheKey = ""
        applyTransform()
        if (panelWasOpen || !Prefs.hasCity(this)) openSettings(keepTimer = panelWasOpen)
        tick()
    }

    // تكبير النصوص الصغيرة عن التصميم الأصلي (الطول يكبر حول نفس المنتصف)
    private val growBy = mapOf("mn" to 1.65f, "dt" to 1.35f, "ap" to 1.3f, "nxl" to 1.4f, "nxu" to 1.35f)

    // dir: -1 يكبر للأعلى (اسم المسجد)، 1 للأسفل (التاريخ)، 0 حول المنتصف
    private fun grow(s: Slot, f: Float, dir: Int = 0): Slot {
        if (f == 1f) return s
        var nh = s.h * f
        var y = when (dir) {
            -1 -> s.y - (nh - s.h)
            1 -> s.y
            else -> s.y - (nh - s.h) / 2f
        }
        // هامش آمن من حافة الشاشة: بعض التلفزيونات تقص أطراف الصورة
        val safe = 36f
        if (y < safe) {
            // لا نزيح النص للأسفل (فيتداخل مع ما تحته)، بل نقلل التكبير ونبقي حافته السفلى مكانها
            y = minOf(safe, s.y)
            nh = (s.y + s.h - y).coerceAtLeast(s.h * 0.8f)
        }
        return Slot(s.x, y, s.w, nh, s.fs * (nh / s.h), s.col, s.al, s.sh)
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
        val loc = if (lang == "en") Locale.ENGLISH else Locale(lang)
        val day = if (ar) daysAr[c.get(Calendar.DAY_OF_WEEK) - 1]
        else c.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, loc) ?: ""
        val greg = if (ar) T.arDigits(c.get(Calendar.DAY_OF_MONTH).toString()) + " " + gregAr[c.get(Calendar.MONTH)] + " " + T.arDigits(c.get(Calendar.YEAR).toString())
        else c.get(Calendar.DAY_OF_MONTH).toString() + " " + (c.getDisplayName(Calendar.MONTH, Calendar.LONG_STANDALONE, loc) ?: c.getDisplayName(Calendar.MONTH, Calendar.LONG, loc) ?: "") + " " + c.get(Calendar.YEAR)
        var hij = ""
        try {
            val ld = Instant.ofEpochMilli(now).atZone(java.time.ZoneOffset.ofTotalSeconds(tz.rawOffset / 1000)).toLocalDate().plusDays(Prefs.hijriAdj(this).toLong())
            val hd = HijrahChronology.INSTANCE.date(ld)
            val d = hd.get(ChronoField.DAY_OF_MONTH)
            val m = hd.get(ChronoField.MONTH_OF_YEAR)
            val y = hd.get(ChronoField.YEAR_OF_ERA)
            hij = if (ar) T.arDigits(d.toString()) + " " + hijriAr[m - 1] + " " + T.arDigits(y.toString()) + " هـ"
            else d.toString() + " " + hijriEn[m - 1] + " " + y + " AH"
        } catch (_: Exception) {
        }
        // اتجاه ثابت من اليمين: اليوم | الهجري | الميلادي (كل جزء معزول حتى لا تختلط الأرقام)
        if (!ar) return listOf(day, hij, greg).filter { it.isNotEmpty() }.joinToString("  |  ")
        val rli = { x: String -> "\u2067" + x + "\u2069" }
        return "\u200F" + listOf(day, hij, greg).filter { it.isNotEmpty() }.map(rli).joinToString("\u200F  |  \u200F")
    }

    private fun tick() {
        val now = System.currentTimeMillis()
        try { checkClock(now) } catch (_: Exception) {}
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
        val tz = Tz.zone(city.tz, now)
        val h12 = Prefs.h12(this)
        val key = city.id + "|" + city.method + "|" + PrayerCalc.dayKey(city, now) + "|" +
            Prefs.offsetIds.joinToString(",") { Prefs.offset(this, it).toString() }
        if (key != cacheKey) {
            cacheKey = key
            today = PrayerCalc.forDay(city, now, Prefs.hijriAdj(this)) { Prefs.offset(this, it) }
            tomorrowFajr = PrayerCalc.forDay(city, now + 86400000L, Prefs.hijriAdj(this)) { Prefs.offset(this, it) }[0].timeMs
            yIsha = PrayerCalc.forDay(city, now - 86400000L, Prefs.hijriAdj(this)) { Prefs.offset(this, it) }[5].timeMs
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

        val ramadan = isRamadan(now, tz) && Prefs.bv(this, "rm_on")
        fun iqMin(id: String): Int {
            val k = if (id == "dhuhr" && friday) "jumua" else id
            return if (ramadan) Prefs.rmIqama(this, k) else Prefs.iqama(this, k)
        }

        for (i in today.indices) {
            if (i >= rowViews.size) break
            val e = today[i]
            val v = rowViews[i]
            val pid = if (e.id == "dhuhr" && friday) "jumua" else e.id
            v[0].text = T.prayer(lang, pid)
            v[1].text = if (hasCity) fmtTime(e.timeMs, tz, h12) else "--:--"
            val jumua = e.id == "dhuhr" && friday
            v[2].text = if (e.id == "sunrise" || jumua || !hasCity) "—" else fmtTime(e.timeMs + iqMin(e.id) * 60000L, tz, h12)
            val a = if (e.id == "sunrise") d.sunOp else 1f
            for (x in v) x.alpha = a
        }

        // ---- الحالة الآن ----
        // cover: 0 لا شيء، 1 إعلان الأذان، 2 إعلان الإقامة، 3 أثناء الصلاة، 4 الأذكار، 5 الشاشة الليلية
        var hlIdx = -1
        var label = ""
        var target = 0L
        var cover = 0
        var coverText = ""
        val prayMs = Prefs.prayMin(this) * 60000L
        val adhkarMs = Prefs.iv(this, "adhkar") * 60000L
        var lastEnd = 0L // نهاية آخر صلاة (لبداية الصور)
        for (i in today.indices) {
            val e = today[i]
            if (e.id == "sunrise") continue
            val q = e.timeMs + iqMin(e.id) * 60000L
            val pid = if (e.id == "dhuhr" && friday) "jumua" else e.id
            val pname = T.prayer(lang, pid)
            // الجمعة: لا إقامة ولا عدّاد؛ إعلان الأذان فقط، ولا صور لمدة ساعة (الخطبة والصلاة)
            if (e.id == "dhuhr" && friday) {
                if (now >= e.timeMs) lastEnd = e.timeMs + 90 * 60000L
                if (now >= e.timeMs && now < e.timeMs + 120000L) { cover = 1; coverText = tr("adhan_now").replace("{p}", pname); hlIdx = i; break }
                continue
            }
            if (now >= e.timeMs) lastEnd = q + prayMs + adhkarMs
            if (now >= e.timeMs && now < q) {
                hlIdx = i; label = tr("next_iqama").replace("{p}", pname); target = q
                if (now < e.timeMs + 120000L) { cover = 1; coverText = tr("adhan_now").replace("{p}", pname) }
                // آخر دقيقة قبل الإقامة: عدّ تنازلي كبير بالثواني
                else if (q - now <= 60000L) { cover = 6; coverText = ((q - now + 999) / 1000).coerceAtMost(59).toString() }
                break
            }
            if (now >= q && now < q + 60000L) { cover = 2; coverText = tr("iqama_now") + "\n📵"; break }
            // أثناء الصلاة: الساعة فقط في الوسط
            if (now >= q && now < q + prayMs) { cover = 3; coverText = fmtTime(now, tz, h12); break }
            // بعد لوحة الأذكار: أذكار الصباح بعد الفجر، وأذكار المساء بعد العصر (كل ذكر 30 ثانية)
            val zl = if (e.id == "fajr") Adhkar.sabah else if (e.id == "asr") Adhkar.masa else emptyList()
            val zs = q + prayMs + adhkarMs
            if (zl.isNotEmpty() && now >= zs && now < zs + zl.size * Adhkar.SECS * 1000L) {
                cover = 7
                dkKey = if (e.id == "fajr") "sabah" else "masa"
                dkIdx = ((now - zs) / (Adhkar.SECS * 1000L)).toInt()
                break
            }
            if (now >= q + prayMs && now < q + prayMs + adhkarMs) {
                cover = 4
                val idx = (((now - q - prayMs) / 30000L) % adhkarList.size).toInt()
                coverText = tr("adhkar_title") + "\n\n" + adhkarList[idx]
                break
            }
        }
        if (hlIdx < 0) {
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

        // الشاشة الليلية: بعد العشاء بمدة، وحتى قبل الفجر بمدة
        // العرض التجريبي: الأذان ← آخر 10 ثوانٍ قبل الإقامة ← الإقامة ← أثناء الصلاة ← الأذكار ← رجوع
        if (demoStart > 0L) {
            val de = now - demoStart
            val pn = T.prayer(lang, "asr")
            when {
                de < 8000L -> { cover = 1; coverText = tr("adhan_now").replace("{p}", pn) }
                de < 18000L -> { cover = 6; coverText = ((18000L - de + 999) / 1000).toString() }
                de < 24000L -> { cover = 2; coverText = tr("iqama_now") + "\n📵" }
                de < 30000L -> { cover = 3; coverText = fmtTime(now, tz, h12) }
                de < 40000L -> { cover = 4; coverText = "" }
                de < 55000L -> { cover = 7; dkKey = "sabah"; dkIdx = ((de - 40000L) / 5000L).toInt() }
                else -> { demoStart = 0L; cover = 0 }
            }
        }
        if (cover == 0 && hasCity && Prefs.bv(this, "night") && today.size >= 6 && now >= nightPauseUntil) {
            val from = today[5].timeMs + Prefs.iv(this, "night_from") * 60000L
            val to = today[0].timeMs - Prefs.iv(this, "night_to") * 60000L
            val toTomorrow = tomorrowFajr - Prefs.iv(this, "night_to") * 60000L
            if ((now >= from && now < toTomorrow) || now < to) cover = 5
        }

        if (hasCity) {
            tv["nxl"]?.text = label
            tv["nxv"]?.text = countdown(target - now).first
            tv["nxu"]?.text = "" // الثلث الأخير محذوف نهائيًا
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
                val hc = Prefs.color(this, "col_hl")
                val ck = hlIdx.toString() + "|" + hc
                if (ck != hlKey || h.visibility != View.VISIBLE) {
                    hlKey = ck
                    lp.width = r.w.toInt(); lp.height = r.h.toInt()
                    lp.leftMargin = r.x.toInt(); lp.topMargin = r.y.toInt()
                    lp.gravity = Gravity.TOP or Gravity.LEFT
                    h.layoutParams = lp
                    h.background = GradientDrawable().apply {
                        cornerRadius = d.curRad
                        setColor(if (hc != null) ((hc and 0x00FFFFFF) or 0x33000000) else d.curBg)
                        setStroke(3, hc ?: d.curRing)
                    }
                    h.visibility = View.VISIBLE
                }
            } else {
                h.visibility = View.GONE
            }
        }

        // شريط الإعلانات: الإعلان المهم (حتى تاريخه) + سطر رمضان + الشريط
        val parts = ArrayList<String>()
        val until = Prefs.str(this, "ann_until")
        if (ramadan && Prefs.str(this, "rm_note").isNotEmpty()) parts.add(Prefs.str(this, "rm_note"))
        // كل سطر في الشريط إعلان مستقل، وبينها فاصل ومسافة واضحة
        if (Prefs.ticker(this).isNotEmpty() && (until.isEmpty() || todayIso(now, tz) <= until))
            parts.addAll(Prefs.ticker(this).split('\n').map { it.trim() }.filter { it.isNotEmpty() })
        val tk = parts.joinToString("          ◆          ")
        setTicker(tk)

        // صور أو شعار جديد من الجوال
        if (Media.version != mediaSeen) {
            mediaSeen = Media.version
            reloadMedia()
        }
        try {
            positionLogo()
        } catch (_: Exception) {
        }
        // بعد منتصف الليل وقبل الفجر: آخر صلاة هي عشاء الأمس
        if (lastEnd == 0L && yIsha > 0) lastEnd = yIsha + iqMin("isha") * 60000L + prayMs + adhkarMs

        // الصور بين الصلوات
        var photo: java.io.File? = null
        // الجمعة: لا صور من الفجر حتى بعد أذان الجمعة بساعة ونصف
        val fridayBlock = friday && today.size >= 6 && now >= today[0].timeMs && now < today[2].timeMs + 90 * 60000L
        if (cover == 0 && hasCity && photos.isNotEmpty() && lastEnd > 0 && !fridayBlock) {
            val start = lastEnd + Prefs.iv(this, "gal_after") * 60000L
            val stop = target - Prefs.iv(this, "gal_stop") * 60000L
            val every = Prefs.iv(this, "gal_every") * 60000L
            val secs = Prefs.iv(this, "gal_secs") * 1000L
            // بالتناوب: الصور (كل صورة عدد ثوانٍ) ثم المواقيت، كل مرحلة نفس المدة
            if (now >= start && now < stop && every > 0 && secs > 0) {
                val phase = ((now - start) / every) % 2
                if (phase == 0L) {
                    val k = (now - start) / secs
                    photo = photos[(k % photos.size).toInt()]
                }
            }
        }
        showPhoto(photo)

        val panelOpen = panel?.visibility == View.VISIBLE
        val pc = prayCover
        val pt = prayText
        if (pc != null && pt != null) {
            adhkarView?.visibility = if (cover == 4) View.VISIBLE else View.GONE
            val dk = if (cover == 7 && !panelOpen) View.VISIBLE else View.GONE
            dkBg?.visibility = View.GONE; dkText?.visibility = dk; dkNum?.visibility = dk
            if (cover == 7) showDhikr()
            if (cover == 0 || panelOpen) {
                pc.visibility = View.GONE
            } else {
                pc.setBackgroundColor(if (cover == 1) Color.parseColor("#E6120d09") else if (cover == 4) Color.rgb(255, 253, 246) else Color.BLACK)
                pt.setTextColor(
                    when (cover) {
                        1, 2 -> Color.parseColor("#e0b64e")
                        4, 6 -> Color.parseColor("#f6ecd6")
                        3 -> Color.parseColor("#6f6a60")
                        5 -> Color.parseColor("#4a443a")
                        else -> Color.parseColor("#8a7a60")
                    }
                )
                val big = if (d.w > d.h) 110f else 96f
                val minSide = minOf(d.w, d.h).toFloat()
                pt.setTextSize(TypedValue.COMPLEX_UNIT_PX, when (cover) {
                    1, 2 -> big
                    4 -> big * 0.6f
                    6 -> minSide * 0.62f
                    3 -> minSide * 0.30f
                    5 -> minSide * 0.12f
                    else -> 54f
                })
                pt.text = if (cover == 5) (tv["clk"]?.text ?: "") else if (cover == 4 || cover == 7) "" else coverText
                pc.visibility = View.VISIBLE
            }
        }
    }

    private var hlKey = ""
    private var yIsha = 0L
    private var mediaSeen = -1
    private var tickerBand: FrameLayout? = null
    private var tickerText = ""
    private var tickerAnim: android.animation.ValueAnimator? = null

    // يتحرك النص من اليسار إلى اليمين (اتجاه القراءة العربية) ويتكرر
    private fun setTicker(tk: String) {
        val band = tickerBand ?: return
        val t = ticker ?: return
        if (tk == tickerText) return
        tickerText = tk
        tickerAnim?.cancel()
        if (tk.isEmpty()) {
            band.visibility = View.GONE
            return
        }
        band.visibility = View.VISIBLE
        t.text = tk
        val bw = (design?.w ?: 1920).toFloat()
        val tw = t.paint.measureText(tk) + 40f
        t.layoutParams = (t.layoutParams as FrameLayout.LayoutParams).apply { width = tw.toInt() }
        val rtl = L.isRtl(lang)
        val from = if (rtl) -tw else bw
        val to = if (rtl) bw else -tw
        val speed = 110f // بكسل في الثانية
        tickerAnim = android.animation.ValueAnimator.ofFloat(from, to).apply {
            duration = ((bw + tw) / speed * 1000f).toLong()
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { t.translationX = it.animatedValue as Float }
            start()
        }
    }
    private var photos: List<java.io.File> = emptyList()
    private var photoView: ImageView? = null
    private var shownPhoto: java.io.File? = null
    private var logoView: ImageView? = null
    private var adhkarView: ImageView? = null
    private var dkBg: ImageView? = null
    private var dkText: TextView? = null
    private var dkNum: TextView? = null
    private var dkShown = ""
    private var dkKey = ""
    private var dkIdx = 0

    private fun showDhikr() {
        val list = if (dkKey == "sabah") Adhkar.sabah else Adhkar.masa
        if (list.isEmpty()) return
        val i = dkIdx.coerceIn(0, list.size - 1)
        val tag = dkKey + i
        if (tag == dkShown) return
        val d = design ?: return
        dkShown = tag
        val (title, text, count) = list[i]
        val sb = android.text.SpannableStringBuilder()
        if (title.isNotEmpty()) {
            val a = sb.length
            sb.append(title).append("\n")
            sb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#e8c46a")), a, sb.length, 0)
            sb.setSpan(android.text.style.RelativeSizeSpan(0.8f), a, sb.length, 0)
        }
        sb.append(text)
        if (count.isNotEmpty()) {
            val a = sb.length
            sb.append("\n(").append(count).append(")")
            sb.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor("#e8c46a")), a, sb.length, 0)
            sb.setSpan(android.text.style.RelativeSizeSpan(0.7f), a, sb.length, 0)
        }
        dkText?.text = sb
        dkNum?.text = (if (dkKey == "sabah") "أذكار الصباح" else "أذكار المساء") + "   " + T.arDigits((i + 1).toString()) + " / " + T.arDigits(list.size.toString())
    }
    private var demoStart = 0L

    private val adhkarList = listOf(
        "أستغفر الله، أستغفر الله، أستغفر الله",
        "اللهم أنت السلام ومنك السلام، تباركت يا ذا الجلال والإكرام",
        "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
        "اللهم لا مانع لما أعطيت، ولا معطي لما منعت، ولا ينفع ذا الجد منك الجد",
        "سبحان الله ٣٣ — الحمد لله ٣٣ — الله أكبر ٣٣",
        "اللهم أعني على ذكرك وشكرك وحسن عبادتك"
    )

    private fun todayIso(now: Long, tz: TimeZone): String {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = now
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun isRamadan(now: Long, tz: TimeZone): Boolean {
        return try {
            val ld = Instant.ofEpochMilli(now).atZone(java.time.ZoneOffset.ofTotalSeconds(tz.rawOffset / 1000)).toLocalDate().plusDays(Prefs.hijriAdj(this).toLong())
            HijrahChronology.INSTANCE.date(ld).get(ChronoField.MONTH_OF_YEAR) == 9
        } catch (_: Exception) {
            false
        }
    }

    // بعد العشاء: باقي على الثلث الأخير من الليل، ثم «حان الثلث الأخير» حتى الفجر
    private fun extraLine(tz: TimeZone, h12: Boolean): String {
        val now = System.currentTimeMillis()
        val isha = today[5].timeMs
        val nightStart: Long
        val fajr: Long
        if (now >= isha) {
            nightStart = today[4].timeMs; fajr = tomorrowFajr
        } else if (now < today[0].timeMs) {
            nightStart = today[4].timeMs - 86400000L; fajr = today[0].timeMs
        } else {
            return ""
        }
        val third = nightStart + (fajr - nightStart) * 2 / 3
        return if (now < third) tr("third_in") + "  " + countdown(third - now).first
        else tr("third_now")
    }

    private fun showPhoto(f: java.io.File?) {
        val v = photoView ?: return
        if (f == null) {
            if (v.visibility != View.GONE) {
                v.visibility = View.GONE
                v.setImageBitmap(null)
                shownPhoto = null
            }
            return
        }
        if (f != shownPhoto) {
            val d = design ?: return
            v.setImageBitmap(Media.load(f, maxOf(d.w, d.h)))
            shownPhoto = f
        }
        v.visibility = View.VISIBLE
    }

    private fun reloadMedia() {
        photos = emptyList() // قسم الصور محذوف: الشعار فقط
        shownPhoto = null
        val lv = logoView ?: return
        val lf = Media.logoFile(this)
        if (lf.isFile) {
            lv.setImageBitmap(Media.load(lf, 400))
            lv.visibility = View.VISIBLE
        } else {
            lv.setImageBitmap(null)
            lv.visibility = View.GONE
        }
    }

    // الشعار بجانب اسم المسجد (على يمين الاسم)
    // الشعار على يمين اسم المسجد بدون تداخل: نُضيّق مساحة الاسم من الجهتين بعرض الشعار
    private var mnBase: IntArray? = null
    private var clkBase: FloatArray? = null

    // مع الشعار: الساعة تصغر قليلًا (تبقى بنفس مكان أسفلها) ليأخذ الشعار ارتفاعًا أكبر
    private fun fitClock(shrink: Boolean): FrameLayout.LayoutParams? {
        val c = tv["clk"] ?: return null
        val lp = c.layoutParams as FrameLayout.LayoutParams
        val b = clkBase ?: floatArrayOf(lp.leftMargin.toFloat(), lp.topMargin.toFloat(), lp.width.toFloat(), lp.height.toFloat(), c.textSize).also { clkBase = it }
        val k = if (shrink) 0.62f else 1f
        val nh = (b[3] * k).toInt()
        val nt = (b[1] + b[3] - nh).toInt()
        if (lp.topMargin != nt || lp.height != nh) {
            lp.topMargin = nt; lp.height = nh
            c.layoutParams = lp
            c.setTextSize(TypedValue.COMPLEX_UNIT_PX, b[4] * k)
        }
        return lp
    }

    // الشعار يأخذ مكان اسم المسجد بالضبط: إذا رُفع شعار يختفي الاسم المكتوب
    private fun positionLogo() {
        val lv = logoView ?: return
        val t = tv["mn"] ?: return
        val d = design ?: return
        val has = lv.visibility == View.VISIBLE
        t.visibility = if (has) View.INVISIBLE else View.VISIBLE
        if (!has) { if (d.ban == null) fitClock(false); return }
        val lp0 = t.layoutParams as FrameLayout.LayoutParams
        val b = d.ban
        var x: Int
        var y: Int
        var w: Int
        var h: Int
        if (b != null) {
            x = (b.x + 24f).toInt(); y = (b.y + 14f).toInt(); w = (b.w - 48f).toInt(); h = (b.h - 28f).toInt()
        } else {
            // نفس مكان الاسم بالضبط (وهو محسوب أصلًا بحيث لا يلمس التاريخ ولا الساعة)
            w = lp0.width
            h = lp0.height
            x = lp0.leftMargin
            y = lp0.topMargin
            // يكبر للأعلى فقط إذا لم يكن فوقه شيء (لا تاريخ ولا ساعة)
            val above = listOf("dt", "clk").mapNotNull { k -> tv[k]?.layoutParams as? FrameLayout.LayoutParams }
                .filter { o -> o.topMargin < y && o.leftMargin < x + w && x < o.leftMargin + o.width }
                .maxOfOrNull { o -> o.topMargin + o.height } ?: 0
            val top = maxOf(minOf(36, y), above + 6, (y + h - h * 1.35f).toInt())
            if (top < y) { h += y - top; y = top }
            // الساعة تحت الشعار مباشرة؟ نصغّرها ونعطي الشعار المساحة
            val cb = clkBase ?: (tv["clk"]?.layoutParams as? FrameLayout.LayoutParams)?.let { floatArrayOf(it.leftMargin.toFloat(), it.topMargin.toFloat(), it.width.toFloat(), it.height.toFloat(), tv["clk"]!!.textSize) }
            // فقط إذا لم يكن بين الشعار والساعة نص آخر (مثل التاريخ تحت الاسم)
            val dtl = tv["dt"]?.layoutParams as? FrameLayout.LayoutParams
            val dtBetween = dtl != null && cb != null && dtl.topMargin >= y && dtl.topMargin < cb[1]
            if (cb != null && !dtBetween && cb[1] >= y && cb[0] < x + w && x < cb[0] + cb[2]) {
                val c = fitClock(true)
                if (c != null) h = maxOf(h, c.topMargin - 10 - y)
            }
            // عرض الشعار: الطولية بعرض الشاشة كاملًا، والعرضية 70% من العرض، بدون أن يلمس أي نص بجانبه
            val cx = x + w / 2
            var lo = 24
            var hi = d.w - 24
            for ((k, v) in tv) {
                if (k == "mn" || v.visibility != View.VISIBLE) continue
                val o = v.layoutParams as? FrameLayout.LayoutParams ?: continue
                if (o.topMargin >= y + h || o.topMargin + o.height <= y) continue
                if (o.leftMargin + o.width <= cx) lo = maxOf(lo, o.leftMargin + o.width + 12)
                else if (o.leftMargin >= cx) hi = minOf(hi, o.leftMargin - 12)
            }
            val want = if (d.w > d.h) (d.w * 0.70f).toInt() else d.w - 48
            val half = minOf(want / 2, cx - lo, hi - cx)
            if (half * 2 > w) { x = cx - half; w = half * 2 }
        }
        val lp = lv.layoutParams as FrameLayout.LayoutParams
        if (lp.leftMargin != x || lp.topMargin != y || lp.width != w || lp.height != h) {
            lp.width = w; lp.height = h
            lp.leftMargin = x; lp.topMargin = y
            lp.gravity = Gravity.TOP or Gravity.LEFT
            lv.layoutParams = lp
        }
    }

    // ---------------- الإعدادات ----------------

    private var presses = 0
    private var lastPress = 0L

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val open = panel?.visibility == View.VISIBLE
        if (!open) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_SETTINGS -> {
                    // 5 ضغطات متتالية (خلال 4 ثوانٍ) تفتح الإعدادات، حتى لا تُفتح بالخطأ
                    val now = System.currentTimeMillis()
                    if (now - lastPress > 4000) presses = 0
                    lastPress = now
                    presses++
                    if (presses >= 5 || !Prefs.hasCity(this)) {
                        presses = 0
                        notice?.visibility = View.GONE
                        openSettings(false)
                    } else {
                        notice?.text = tr("press_more").replace("{n}", (5 - presses).toString())
                        notice?.visibility = View.VISIBLE
                        noticeUntil = now + 4000
                    }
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
        val ct = label(34f, "#7CFFB2")
        col.addView(ct, LinearLayout.LayoutParams(if (land) 980 else 960, LinearLayout.LayoutParams.WRAP_CONTENT))
        cityText = ct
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
        val b8 = btn("") {
            val codes = L.langs.keys.toList()
            val next = codes[(codes.indexOf(Prefs.lang(this)) + 1) % codes.size]
            Prefs.saveAll(this, mapOf("lang" to next))
            rebuildKeepingPanel()
        }
        btnLang = b8
        val b9 = btn("") {
            val list = Fonts.ids(this)
            val next = list[(list.indexOf(Fonts.current(this)) + 1) % list.size]
            Prefs.saveAll(this, mapOf("font" to next))
            rebuildKeepingPanel()
        }
        btnFont = b9
        val b10 = btn(tr("btn_device")) {
            PrayerService.settingsGrace = true
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
        // عرض سريع لمراحل الصلاة (40 ثانية) ليرى الإمام كيف تبدو الشاشة
        val b11 = btn(tr("btn_demo")) {
            closeSettings()
            demoStart = System.currentTimeMillis()
            cacheKey = ""
            tick()
        }
        btnOrient = b2; btnBg = b3; btnPerm = b4; firstBtn = b1
        panelButtons = listOf(b1, b8, b2, b3, b9, b11, b7, b10, b4, b5, b6)
        for (b in panelButtons) {
            val lp = LinearLayout.LayoutParams(if (land) 640 else 760, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(0, 7, 0, 7)
            side.addView(b, lp)
        }
        // البريد للتواصل تحت الأزرار
        side.addView(TextView(this).apply {
            text = tr("contact") + " sabt2@hotmail.com"
            setTextColor(Color.parseColor("#c9b88a"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 26f)
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 0)
        }, LinearLayout.LayoutParams(if (land) 640 else 760, LinearLayout.LayoutParams.WRAP_CONTENT))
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
        nightPauseUntil = System.currentTimeMillis() + NIGHT_PAUSE_MS
    }

    // بعد أي ضبط أو حفظ: لا تبدأ الشاشة الليلية إلا بعد 10 دقائق حتى يرى الإمام النتيجة
    private var nightPauseUntil = 0L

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
        cityText?.text = if (Prefs.hasCity(this)) tr("set_on").replace("{c}", Prefs.cityName(this) + " - " + Prefs.countryName(this)) else tr("no_city")
        val ok = Settings.canDrawOverlays(this)
        permText?.text = if (ok) tr("perm_ok") else tr("perm_no")
        permText?.setTextColor(if (ok) Color.parseColor("#7CFFB2") else Color.parseColor("#FF8A80"))
        btnPerm?.visibility = if (ok) View.GONE else View.VISIBLE
        btnFont?.text = tr("btn_font").replace("{x}", Fonts.label(lang, Fonts.current(this)))
        btnLang?.text = tr("btn_lang").replace("{x}", L.langs[Prefs.lang(this)] ?: "")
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

    private var panelButtons: List<TextView> = emptyList()

    private fun rebuildKeepingPanel() {
        val idx = panelButtons.indexOfFirst { it.isFocused }
        rebuild()
        if (panel?.visibility != View.VISIBLE) openSettings(true)
        handler.post {
            refreshPanel()
            // يبقى التحديد على نفس الزر بدل الرجوع لأعلى القائمة
            if (idx >= 0 && idx < panelButtons.size) panelButtons[idx].requestFocus()
        }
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
        PrayerService.settingsGrace = true
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName)))
        } catch (_: Exception) {
        }
    }

    // ---- التحقق من ساعة التلفزيون ----
    // بعض الأجهزة تفقد الوقت إذا انقطعت عنها الكهرباء ولا يوجد إنترنت يضبطها.
    // نحفظ آخر وقت معروف كل دقيقة؛ إذا رجع الوقت للخلف أو كانت السنة قديمة فالوقت غلط.
    private var clockChecked = 0L
    private var clockBad = false
    private var clockBoxUntil = 0L
    private var clockBox: LinearLayout? = null
    private var clockBtn: TextView? = null
    private var clockMark: TextView? = null

    private fun checkClock(now: Long) {
        if (now - clockChecked >= 30000L || clockChecked == 0L) {
            clockChecked = now
            val sp = getSharedPreferences("clock", MODE_PRIVATE)
            val last = sp.getLong("last", 0L)
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val bad = year < 2026 || (last > 0L && now + 5 * 60000L < last)
            if (!bad) sp.edit().putLong("last", maxOf(now, last)).apply()
            if (bad && !clockBad && panel?.visibility != View.VISIBLE) {
                clockBoxUntil = now + 20000L
                clockBox?.visibility = View.VISIBLE
                clockBtn?.requestFocus()
            }
            clockBad = bad
        }
        if (clockBox?.visibility == View.VISIBLE && (now > clockBoxUntil || !clockBad)) hideClockBox()
        val mark = clockBad && clockBox?.visibility != View.VISIBLE
        clockMark?.visibility = if (mark) View.VISIBLE else View.GONE
    }

    private fun hideClockBox() {
        clockBox?.visibility = View.GONE
    }

    // «الوقت صحيح، متابعة»: نعتمد الوقت الحالي ولا نعيد التنبيه حتى يتغير الوقت للخلف مرة أخرى
    private fun acceptClock() {
        getSharedPreferences("clock", MODE_PRIVATE).edit().putLong("last", System.currentTimeMillis()).apply()
        clockBad = false
        hideClockBox()
        clockMark?.visibility = View.GONE
    }

    private fun noNetwork(): Boolean = try {
        val cm = getSystemService(android.net.ConnectivityManager::class.java)
        cm.activeNetwork == null
    } catch (_: Exception) { false }

    private fun showNotice(text: String, ms: Long = NOTICE_MS) {
        notice?.text = text
        notice?.visibility = View.VISIBLE
        noticeUntil = System.currentTimeMillis() + ms
    }

    // من فتح التطبيق بنفسه (الأيقونة) بعد الضبط: تلميح 5 ثوانٍ لطريقة فتح الإعدادات.
    // لا يظهر إذا فتحه التطبيق وحده (بعد التشغيل أو الرجوع التلقائي)
    private var hintOnResume = false

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent?.getBooleanExtra("auto", false) != true) hintOnResume = true
    }

    // حفظ من الجوال: رجوع فوري لشاشة المسجد
    private fun onPhoneSaved(cityChanged: Boolean) {
        nightPauseUntil = System.currentTimeMillis() + NIGHT_PAUSE_MS
        rebuild()
        reloadMedia()
        hlKey = ""
        if (Prefs.hasCity(this)) closeSettings()
        cacheKey = ""
        if (cityChanged) showNotice(tr("time_note") + "\n\n" + tr("open_hint"))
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
            rebuild()
            cacheKey = ""
            showNotice(tr("time_note") + "\n\n" + tr("open_hint"))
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
