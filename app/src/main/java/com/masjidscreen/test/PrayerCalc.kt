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
    fun forDay(city: City, epochMs: Long, offsetMin: (String) -> Int): List<Entry> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.tz))
        cal.timeInMillis = epochMs
        val dc = DateComponents(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val params = CalculationMethod.valueOf(city.method).parameters
        val pt = PrayerTimes(Coordinates(city.lat, city.lng), dc, params)
        val raw = listOf(pt.fajr, pt.sunrise, pt.dhuhr, pt.asr, pt.maghrib, pt.isha)
        return ids.mapIndexed { i, id -> Entry(id, raw[i].time + offsetMin(id) * 60000L) }
    }
}
