package com.masjidscreen.test

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import fi.iki.elonen.NanoHTTPD

// خدمة دائمة: صفحة الضبط للجوال، وإرجاع شاشة المسجد تلقائيًا
// - بعد تشغيل التلفزيون أو رجوع الشاشة من الاستعداد: 10 ثوانٍ
// - إذا خرج أحد من التطبيق (زر البيت أو تطبيق آخر): 30 ثانية
class PrayerService : Service() {

    companion object {
        const val EXTRA_BOOT = "boot"
        private const val CHANNEL = "main"
        const val AFTER_BOOT = 10
        const val AFTER_LEAVE = 10
        // إذا خرج إلى إعدادات الجهاز أو المتجر من أزرار التطبيق: 25 دقيقة قبل الرجوع
        const val AFTER_SETTINGS = 25 * 60
        @Volatile
        var settingsGrace = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private var server: SetupServer? = null
    private var away = 0
    private var threshold = AFTER_LEAVE
    // بعد التشغيل أو رجوع الشاشة: يفتح دائمًا. بعد الخروج: فقط إذا فُعّل الوضع الدائم
    private var afterBoot = false

    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            away = 0
            threshold = AFTER_BOOT
            afterBoot = true
        }
    }

    private val loop = object : Runnable {
        override fun run() {
            try {
                watch()
            } catch (_: Exception) {
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Tz.init(this)
        startAsForeground()
        server = SetupServer(this)
        try {
            server?.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        } catch (_: Exception) {
        }
        try {
            registerReceiver(screenOn, IntentFilter(Intent.ACTION_SCREEN_ON))
        } catch (_: Exception) {
        }
        handler.post(loop)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra(EXTRA_BOOT, false) == true) {
            away = 0
            threshold = AFTER_BOOT
            afterBoot = true
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(screenOn)
        } catch (_: Exception) {
        }
        server?.stop()
        super.onDestroy()
    }

    private fun watch() {
        val pm = getSystemService(PowerManager::class.java)
        if (MainActivity.visible) {
            away = 0
            settingsGrace = false
            threshold = AFTER_LEAVE
            afterBoot = false
            return
        }
        // وضع الرجوع مطفأ = لا رجوع أبدًا، ولا حتى بعد تشغيل الجهاز
        if (!Prefs.keep(this)) {
            away = 0
            afterBoot = false
            return
        }
        if (!pm.isInteractive) {
            away = 0
            return
        }
        away++
        if (away >= (if (settingsGrace) AFTER_SETTINGS else threshold)) {
            settingsGrace = false
            away = 0
            threshold = AFTER_LEAVE
            afterBoot = false
            bringBack()
        }
    }

    private fun bringBack() {
        // أندرويد 10 فأحدث يسمح بفتح التطبيق من الخلفية فقط مع إذن «العرض فوق التطبيقات»
        if (Build.VERSION.SDK_INT >= 29 && !Settings.canDrawOverlays(this)) return
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra("auto", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        } catch (_: Exception) {
        }
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "أذان المساجد TV", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, CHANNEL)
            .setContentTitle("أذان المساجد TV")
            .setContentText("تعمل لإبقاء شاشة المسجد ظاهرة")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }
}
