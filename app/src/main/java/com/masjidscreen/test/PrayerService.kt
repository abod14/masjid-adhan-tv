package com.masjidscreen.test

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import fi.iki.elonen.NanoHTTPD

class PrayerService : Service() {

    companion object {
        const val ACTION_TEST = "com.masjidscreen.test.TEST"
        private const val CHANNEL = "main"
        private const val TEST_IQAMA_SECONDS = 90
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var overlay: OverlayBar
    private var server: SetupServer? = null
    private var cacheKey = ""
    private var cache: List<PrayerCalc.Entry> = emptyList()
    private var lastShown = ""

    private val loop = object : Runnable {
        override fun run() {
            try {
                checkPrayerTime()
            } catch (_: Exception) {
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        overlay = OverlayBar(this)
        startAsForeground()
        server = SetupServer(this) { delay, theme, pin ->
            handler.post { scheduleTest(delay, theme, pin) }
        }
        try {
            server?.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        } catch (_: Exception) {
        }
        handler.post(loop)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TEST) {
            scheduleTest(
                intent.getIntExtra("delay", 0),
                intent.getStringExtra("theme"),
                intent.getBooleanExtra("pin", false)
            )
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        overlay.hide()
        server?.stop()
        super.onDestroy()
    }

    private fun scheduleTest(delaySeconds: Int, theme: String?, pin: Boolean) {
        handler.postDelayed({
            // في التجربة: عدّاد الإقامة 90 ثانية بدل الدقائق الحقيقية
            val total = if (pin) TEST_IQAMA_SECONDS else Prefs.SHORT_SECONDS
            showBar("maghrib", total, pin, theme)
        }, delaySeconds * 1000L)
    }

    private fun showBar(prayerId: String, totalSeconds: Int, pinned: Boolean, themeOverride: String?): Boolean {
        val lang = Prefs.lang(this)
        val has = Prefs.hasCity(this)
        val msg = L.t(lang, "now").replace("{p}", L.t(lang, prayerId)) +
            (if (has) L.t(lang, "incity").replace("{c}", Prefs.cityName(this)) else "")
        val label = L.t(lang, "iqama")
        return overlay.show(
            msg,
            totalSeconds,
            Prefs.effectiveTheme(this, themeOverride),
            Prefs.pos(this) == "top",
            L.isRtl(lang),
            pinned,
            label
        )
    }

    private fun checkPrayerTime() {
        if (!Prefs.hasCity(this)) return
        val now = System.currentTimeMillis()
        val city = Prefs.city(this)
        val key = city.id + "|" + PrayerCalc.dayKey(city, now)
        if (key != cacheKey) {
            cache = PrayerCalc.forDay(city, now)
            cacheKey = key
        }
        val pin = Prefs.pin(this)
        for (e in cache) {
            val d = now - e.timeMs
            val total = if (pin) Prefs.iqama(this, e.id) * 60 else Prefs.SHORT_SECONDS
            if (d >= 0 && d < (total - 1) * 1000L) {
                val shownKey = key + "|" + e.id
                if (shownKey != lastShown) {
                    lastShown = shownKey
                    val left = (total - d / 1000).toInt().coerceAtLeast(1)
                    showBar(e.id, left, pin, null)
                }
            }
        }
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "أذان البيت TV", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, CHANNEL)
            .setContentTitle("أذان البيت TV")
            .setContentText("تعمل في الخلفية لعرض شريط وقت الصلاة")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }
}
