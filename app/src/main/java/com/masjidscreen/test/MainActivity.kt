package com.masjidscreen.test

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.app.AlertDialog
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var qrView: ImageView
    private lateinit var urlText: TextView
    private lateinit var statusText: TextView
    private lateinit var permText: TextView
    private lateinit var infoText: TextView
    private var shownUrl = ""
    private lateinit var titleText: TextView
    private lateinit var steps: TextView
    private lateinit var btnTest: Button
    private lateinit var btnPerm: Button
    private lateinit var btnCity: Button
    private lateinit var btnLang: Button
    private var lang = "en"
    private fun tr(k: String) = L.t(lang, k)

    private val refresh = object : Runnable {
        override fun run() {
            updateScreen()
            handler.postDelayed(this, 3000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Access.renew() // رمز جديد في الباركود كل مرة تُفتح فيها الشاشة
        try {
            startForegroundService(Intent(this, PrayerService::class.java))
        } catch (_: Exception) {
        }
        lang = Prefs.lang(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun text(size: Float, bold: Boolean = false): TextView = TextView(this).apply {
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(0, dp(6), 0, dp(6))
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = if (L.isRtl(lang)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.parseColor("#0F1A14"))
            setPadding(dp(40), dp(30), dp(40), dp(30))
            gravity = Gravity.CENTER_VERTICAL
        }

        // العمود الأول: الباركود
        val qrCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        qrView = ImageView(this)
        qrCol.addView(qrView, LinearLayout.LayoutParams(dp(300), dp(300)))
        urlText = text(18f).apply { gravity = Gravity.CENTER }
        qrCol.addView(urlText)
        root.addView(qrCol, LinearLayout.LayoutParams(dp(330), LinearLayout.LayoutParams.WRAP_CONTENT))

        // العمود الثاني: النصوص والأزرار
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(30), 0, dp(30), 0)
        }
        titleText = text(30f, true)
        col.addView(titleText)
        steps = text(19f)
        col.addView(steps)
        statusText = text(18f)
        col.addView(statusText)
        permText = text(19f, true)
        col.addView(permText)
        infoText = text(16f).apply { setTextColor(Color.parseColor("#FFD27A")) }
        col.addView(infoText)

        btnTest = Button(this).apply { setOnClickListener { delayedTest() } }
        btnPerm = Button(this).apply { setOnClickListener { openPermission() } }
        btnCity = Button(this).apply { setOnClickListener { showCityPicker() } }
        btnLang = Button(this).apply { setOnClickListener { cycleLang() } }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) }
        col.addView(btnCity, lp)
        col.addView(btnTest, lp)
        col.addView(btnPerm, lp)
        col.addView(btnLang, lp)
        applyTexts()

        root.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        setContentView(root)
        btnCity.requestFocus()
    }

    private fun applyTexts() {
        titleText.text = L.app(lang)
        steps.text = tr("tv_s1") + "\n" + tr("tv_s2") + "\n" + tr("tv_s3") + "\n" + tr("tv_s4")
        btnTest.text = tr("tv_btn_test")
        btnPerm.text = tr("tv_btn_perm")
        btnCity.text = tr("tv_btn_city")
        btnLang.text = tr("tv_btn_lang").replace("{l}", L.langs.getValue(lang))
    }

    // تبديل اللغة بالريموت: يمر على اللغات واحدة تلو الأخرى
    private fun cycleLang() {
        val codes = L.langs.keys.toList()
        val next = codes[(codes.indexOf(lang) + 1) % codes.size]
        val e = HashMap<String, String>()
        e["lang"] = next
        Prefs.saveAll(this, e)
        recreate()
    }

    // اختيار المدينة من التلفزيون بالريموت (بحث بلوحة مفاتيح التلفزيون)
    private fun showCityPicker() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }
        val input = EditText(this).apply {
            hint = tr("tv_search_hint")
            setSingleLine(true)
        }
        val status = TextView(this).apply { setPadding(0, dp(6), 0, dp(6)) }
        val list = ListView(this)
        box.addView(input)
        box.addView(status)
        box.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(300)))

        val dlg = AlertDialog.Builder(this)
            .setTitle(tr("tv_search_title"))
            .setView(box)
            .setNegativeButton(tr("tv_close"), null)
            .create()

        var found: List<Place> = emptyList()
        var seq = 0
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun afterTextChanged(e: Editable?) {
                val q = e?.toString()?.trim() ?: ""
                val my = ++seq
                if (q.length < 2) {
                    list.adapter = null
                    status.text = ""
                    return
                }
                status.text = tr("searching")
                Thread {
                    var res: List<Place> = emptyList()
                    var err: String? = null
                    try {
                        res = CityDb.search(this@MainActivity, q)
                    } catch (t: Throwable) {
                        err = t.toString()
                    }
                    val errMsg: String? = err
                    val result: List<Place> = res
                    handler.post {
                        if (my != seq) return@post
                        if (errMsg != null) {
                            status.text = tr("tv_err").replace("{e}", errMsg)
                            return@post
                        }
                        found = result
                        status.text = if (result.isEmpty()) tr("nores") else ""
                        val labels = result.map { pl ->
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
            val m = HashMap<String, String>()
            m["c_name"] = pl.name
            m["c_ar"] = pl.ar
            m["c_cc"] = pl.cc
            m["c_lat"] = pl.lat.toString()
            m["c_lng"] = pl.lng.toString()
            m["c_tz"] = pl.tz
            Prefs.saveAll(this, m)
            Toast.makeText(this, tr("tv_saved").replace("{c}", Prefs.cityName(this)), Toast.LENGTH_LONG).show()
            dlg.dismiss()
            updateScreen()
        }
        dlg.show()
        input.requestFocus()
    }

    private fun delayedTest() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, tr("tv_perm_first"), Toast.LENGTH_LONG).show()
            return
        }
        try {
            startForegroundService(
                Intent(this, PrayerService::class.java)
                    .setAction(PrayerService.ACTION_TEST)
                    .putExtra("delay", 20)
            )
            Toast.makeText(this, tr("tv_test_toast"), Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            infoText.text = e.message ?: ""
        }
    }

    private fun openPermission() {
        try {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName))
            )
        } catch (e: Exception) {
            infoText.text = tr("tv_no_overlay") + " (adb shell appops set " + packageName + " SYSTEM_ALERT_WINDOW allow)"
        }
    }

    private fun updateScreen() {
        val ip = localIp()
        val url = if (ip != null) "http://" + ip + ":" + SetupServer.PORT + "/?k=" + Access.code else ""
        if (url != shownUrl) {
            shownUrl = url
            if (url.isNotEmpty()) {
                qrView.setImageBitmap(makeQr(url, 600))
                urlText.text = url
            } else {
                qrView.setImageBitmap(null)
                urlText.text = tr("tv_nowifi")
            }
        }

        if (!Prefs.hasCity(this)) {
            statusText.text = tr("tv_nocity")
        } else try {
            val city = Prefs.city(this)
            val fmt = SimpleDateFormat("HH:mm", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone(city.tz)
            val line = PrayerCalc.forDay(city, System.currentTimeMillis()).joinToString("   ") {
                tr(it.id) + " " + fmt.format(Date(it.timeMs))
            }
            statusText.text = tr("tv_city").replace("{c}", Prefs.cityName(this)) + "\n" + line
        } catch (e: Exception) {
            statusText.text = tr("tv_calc_err").replace("{e}", e.message ?: "")
        }

        val ok = Settings.canDrawOverlays(this)
        permText.text = if (ok) tr("tv_perm_ok") else tr("tv_perm_no")
        permText.setTextColor(if (ok) Color.parseColor("#7CFFB2") else Color.parseColor("#FF8A80"))
    }

    private fun localIp(): String? {
        try {
            val list = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (ni in list) {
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
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (m.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        return bmp
    }
}
