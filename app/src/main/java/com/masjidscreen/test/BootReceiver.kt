package com.masjidscreen.test

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// بعد تشغيل التلفزيون (أو تحديث التطبيق): تبدأ الخدمة، وهي تفتح شاشة المسجد بعد 10 ثوانٍ
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            context.startForegroundService(
                Intent(context, PrayerService::class.java).putExtra(PrayerService.EXTRA_BOOT, true)
            )
        } catch (_: Exception) {
        }
    }
}
