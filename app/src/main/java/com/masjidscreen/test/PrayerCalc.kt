package com.masjidscreen.test

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar
import java.util.TimeZone

object PrayerCalc {

    data class Entry(val id: String, val timeMs: Long)

    // الأوقات الستة بالترتيب كما في الجدول
    val ids = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")

    fun dayKey(city: City, epochMs: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.tz))
        cal.timeInMillis = epochMs
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    // مواقيت اليوم (حسب توقيت المدينة) داخل الجهاز بدون نت، مع تصحيح الدقائق
    fun forDay(city: City, epochMs: Long, hadj: Int = 0, offsetMin: (String) -> Int): List<Entry> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.tz))
        cal.timeInMillis = epochMs
        val dc = DateComponents(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val params = params(city.method)
        if (ummAlQuraRamadan(city.method.substringBefore("+"), dc.year, dc.month, dc.day, hadj)) params.ishaInterval = 120
        val pt = PrayerTimes(Coordinates(city.lat, city.lng), dc, params)
        val raw = listOf(pt.fajr, pt.sunrise, pt.dhuhr, pt.asr, pt.maghrib, pt.isha)
        return ids.mapIndexed { i, id -> Entry(id, raw[i].time + offsetMin(id) * 60000L) }
    }

    // طريقة الحساب (و«+H» في آخرها = العصر الحنفي)
    fun params(method: String): com.batoulapps.adhan.CalculationParameters {
        val id = method.substringBefore("+")
        val pr = when (id) {
            "TURKEY" -> com.batoulapps.adhan.CalculationParameters(18.0, 17.0).also {
                it.methodAdjustments.sunrise = -7; it.methodAdjustments.dhuhr = 5
                it.methodAdjustments.asr = 4; it.methodAdjustments.maghrib = 7
            }
            "MOROCCO" -> com.batoulapps.adhan.CalculationParameters(19.0, 17.0)
            "ALGERIA" -> com.batoulapps.adhan.CalculationParameters(18.0, 17.0)
            "TUNISIA" -> com.batoulapps.adhan.CalculationParameters(18.0, 18.0)
            "FRANCE" -> com.batoulapps.adhan.CalculationParameters(12.0, 12.0)
            else -> try { CalculationMethod.valueOf(id).parameters } catch (_: Exception) { CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters }
        }
        if (method.endsWith("+H")) pr.madhab = com.batoulapps.adhan.Madhab.HANAFI
        return pr
    }

    // أم القرى: العشاء بعد المغرب بساعتين في رمضان (وساعة ونصف بقية السنة)
    fun ummAlQuraRamadan(method: String, y: Int, m: Int, d: Int, hadj: Int): Boolean {
        if (method != "UMM_AL_QURA") return false
        return try {
            val ld = java.time.LocalDate.of(y, m, d).plusDays(hadj.toLong())
            java.time.chrono.HijrahChronology.INSTANCE.date(ld).get(java.time.temporal.ChronoField.MONTH_OF_YEAR) == 9
        } catch (_: Exception) {
            false
        }
    }
}
