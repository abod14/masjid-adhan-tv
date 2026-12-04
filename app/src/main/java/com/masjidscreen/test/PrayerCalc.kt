package com.masjidscreen.test

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar
import java.util.TimeZone

object PrayerCalc {

    data class Entry(val id: String, val timeMs: Long)

    val names = mapOf(
        "fajr" to Pair("الفجر", "Fajr"),
        "dhuhr" to Pair("الظهر", "Dhuhr"),
        "asr" to Pair("العصر", "Asr"),
        "maghrib" to Pair("المغرب", "Maghrib"),
        "isha" to Pair("العشاء", "Isha")
    )

    fun dayKey(city: City, epochMs: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.tz))
        cal.timeInMillis = epochMs
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    // مواقيت اليوم (حسب توقيت المدينة) تُحسب داخل الجهاز بدون نت
    fun forDay(city: City, epochMs: Long): List<Entry> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.tz))
        cal.timeInMillis = epochMs
        val dc = DateComponents(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val params = CalculationMethod.valueOf(city.method).parameters
        val pt = PrayerTimes(Coordinates(city.lat, city.lng), dc, params)
        return listOf(
            Entry("fajr", pt.fajr.time),
            Entry("dhuhr", pt.dhuhr.time),
            Entry("asr", pt.asr.time),
            Entry("maghrib", pt.maghrib.time),
            Entry("isha", pt.isha.time)
        )
    }
}
