package com.masjidscreen.test

import android.content.Context
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField

data class City(
    val id: String,
    val ar: String,
    val en: String,
    val lat: Double,
    val lng: Double,
    val tz: String,
    val method: String
)

object Cities {
    // مدن للتجربة فقط. الطرق المستخدمة: UMM_AL_QURA, MUSLIM_WORLD_LEAGUE, EGYPTIAN, KARACHI, NORTH_AMERICA, SINGAPORE
    val all = listOf(
        City("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753, "Asia/Riyadh", "UMM_AL_QURA"),
        City("makkah", "مكة المكرمة", "Makkah", 21.3891, 39.8579, "Asia/Riyadh", "UMM_AL_QURA"),
        City("madinah", "المدينة المنورة", "Madinah", 24.5247, 39.5692, "Asia/Riyadh", "UMM_AL_QURA"),
        City("jeddah", "جدة", "Jeddah", 21.4858, 39.1925, "Asia/Riyadh", "UMM_AL_QURA"),
        City("dammam", "الدمام", "Dammam", 26.4207, 50.0888, "Asia/Riyadh", "UMM_AL_QURA"),
        City("abha", "أبها", "Abha", 18.2164, 42.5053, "Asia/Riyadh", "UMM_AL_QURA"),
        City("tabuk", "تبوك", "Tabuk", 28.3838, 36.5550, "Asia/Riyadh", "UMM_AL_QURA"),
        City("buraydah", "بريدة", "Buraydah", 26.3260, 43.9750, "Asia/Riyadh", "UMM_AL_QURA"),
        City("dubai", "دبي", "Dubai", 25.2048, 55.2708, "Asia/Dubai", "MUSLIM_WORLD_LEAGUE"),
        City("kuwait", "الكويت", "Kuwait City", 29.3759, 47.9774, "Asia/Kuwait", "MUSLIM_WORLD_LEAGUE"),
        City("doha", "الدوحة", "Doha", 25.2854, 51.5310, "Asia/Qatar", "MUSLIM_WORLD_LEAGUE"),
        City("muscat", "مسقط", "Muscat", 23.5880, 58.3829, "Asia/Muscat", "MUSLIM_WORLD_LEAGUE"),
        City("cairo", "القاهرة", "Cairo", 30.0444, 31.2357, "Africa/Cairo", "EGYPTIAN"),
        City("amman", "عمّان", "Amman", 31.9454, 35.9284, "Asia/Amman", "MUSLIM_WORLD_LEAGUE"),
        City("baghdad", "بغداد", "Baghdad", 33.3152, 44.3661, "Asia/Baghdad", "MUSLIM_WORLD_LEAGUE"),
        City("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784, "Europe/Istanbul", "MUSLIM_WORLD_LEAGUE"),
        City("casablanca", "الدار البيضاء", "Casablanca", 33.5731, -7.5898, "Africa/Casablanca", "MUSLIM_WORLD_LEAGUE"),
        City("khartoum", "الخرطوم", "Khartoum", 15.5007, 32.5599, "Africa/Khartoum", "EGYPTIAN"),
        City("london", "لندن", "London", 51.5072, -0.1276, "Europe/London", "MUSLIM_WORLD_LEAGUE"),
        City("paris", "باريس", "Paris", 48.8566, 2.3522, "Europe/Paris", "MUSLIM_WORLD_LEAGUE"),
        City("newyork", "نيويورك", "New York", 40.7128, -74.0060, "America/New_York", "NORTH_AMERICA"),
        City("karachi", "كراتشي", "Karachi", 24.8607, 67.0011, "Asia/Karachi", "KARACHI"),
        City("dhaka", "دكا", "Dhaka", 23.8103, 90.4125, "Asia/Dhaka", "KARACHI"),
        City("jakarta", "جاكرتا", "Jakarta", -6.2088, 106.8456, "Asia/Jakarta", "SINGAPORE"),
        City("kualalumpur", "كوالالمبور", "Kuala Lumpur", 3.1390, 101.6869, "Asia/Kuala_Lumpur", "SINGAPORE")
    )

    fun byId(id: String): City = all.firstOrNull { it.id == id } ?: all.first()
}

object Themes {
    // رقم الثيم -> الاسم بالعربي (الرسم نفسه في BarBackground)
    val labels = linkedMapOf(
        "green" to "أخضر إسلامي",
        "blue" to "أزرق إسلامي",
        "gold" to "ذهبي",
        "dark" to "داكن",
        "ramadan" to "رمضان",
        "eid" to "العيد"
    )
}

object Seasons {
    // رمضان والعيدان حسب التقويم الهجري (أم القرى). قد يختلف يومًا عن الرؤية الفعلية.
    fun current(city: City): String? {
        return try {
            val today = LocalDate.now(ZoneId.of(city.tz))
            val h = HijrahChronology.INSTANCE.date(today)
            val m = h.get(ChronoField.MONTH_OF_YEAR)
            val d = h.get(ChronoField.DAY_OF_MONTH)
            when {
                m == 9 -> "ramadan"
                m == 10 && d <= 3 -> "eid"
                m == 12 && d in 10..13 -> "eid"
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
}

object Prefs {
    const val SHORT_SECONDS = 20

    // دقائق الإقامة الافتراضية بعد الأذان
    val defaultIqama = mapOf(
        "fajr" to 25,
        "dhuhr" to 20,
        "asr" to 20,
        "maghrib" to 10,
        "isha" to 20
    )

    private fun p(c: Context) = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    // طرق الحساب المتاحة
    val methods = linkedMapOf(
        "auto" to "تلقائي حسب الدولة",
        "UMM_AL_QURA" to "أم القرى",
        "MUSLIM_WORLD_LEAGUE" to "رابطة العالم الإسلامي",
        "EGYPTIAN" to "الهيئة المصرية",
        "KARACHI" to "جامعة العلوم الإسلامية - كراتشي",
        "NORTH_AMERICA" to "أمريكا الشمالية (ISNA)",
        "SINGAPORE" to "سنغافورة وجنوب شرق آسيا"
    )

    private fun autoMethod(cc: String): String = when (cc) {
        "SA", "YE" -> "UMM_AL_QURA"
        "EG", "SD", "LY", "SY", "LB" -> "EGYPTIAN"
        "PK", "IN", "BD", "AF", "LK", "NP" -> "KARACHI"
        "US", "CA" -> "NORTH_AMERICA"
        "SG", "MY", "ID", "BN", "TH" -> "SINGAPORE"
        else -> "MUSLIM_WORLD_LEAGUE"
    }

    fun method(c: Context): String = p(c).getString("method", "auto") ?: "auto"

    // المكان الحالي: مكان اختاره المستخدم من قاعدة المدن، وإلا الرياض
    fun city(c: Context): City {
        val sp = p(c)
        val lat = sp.getString("c_lat", null)?.toDoubleOrNull()
        val lng = sp.getString("c_lng", null)?.toDoubleOrNull()
        val tz = sp.getString("c_tz", null)
        if (lat != null && lng != null && tz != null) {
            val cc = sp.getString("c_cc", "") ?: ""
            val name = sp.getString("c_name", "") ?: ""
            val ar = sp.getString("c_ar", "") ?: ""
            val chosen = method(c)
            val m = if (chosen == "auto") autoMethod(cc) else chosen
            return City("c" + lat + "_" + lng, if (ar.isNotEmpty()) ar else name, name, lat, lng, tz, m)
        }
        val base = Cities.byId(sp.getString("city", "riyadh") ?: "riyadh")
        val chosen = method(c)
        return if (chosen == "auto") base else base.copy(method = chosen)
    }

    fun countryName(c: Context): String {
        val cc = p(c).getString("c_cc", "") ?: ""
        val lang = lang(c)
        return if (cc.isEmpty()) "" else java.util.Locale("", cc).getDisplayCountry(java.util.Locale(lang))
    }

    // اسم المدينة بلغة الواجهة: العربي للعربية وإلا الاسم اللاتيني
    fun cityName(c: Context): String {
        val city = city(c)
        return if (lang(c) == "ar") city.ar else city.en
    }

    fun methodLabel(lang: String, id: String): String =
        if (id == "auto") L.t(lang, "m_auto") else if (lang == "ar") (methods[id] ?: id) else (methodsEn[id] ?: id)

    private val methodsEn = mapOf(
        "UMM_AL_QURA" to "Umm al-Qura",
        "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
        "EGYPTIAN" to "Egyptian General Authority",
        "KARACHI" to "Karachi (Univ. of Islamic Sciences)",
        "NORTH_AMERICA" to "North America (ISNA)",
        "SINGAPORE" to "Singapore / Southeast Asia"
    )

    fun themeLabel(lang: String, id: String): String = L.t(lang, "th_" + id)

    fun lang(c: Context): String {
        val v = p(c).getString("lang", null)
        return if (v != null && L.langs.containsKey(v)) v else L.deviceDefault()
    }
    fun theme(c: Context): String = p(c).getString("theme", "green") ?: "green"
    fun pos(c: Context): String = p(c).getString("pos", "bottom") ?: "bottom"

    // هل اختار المستخدم مكانه؟ قبل ذلك لا تُحسب مواقيت ولا يظهر شريط
    fun hasCity(c: Context): Boolean {
        val sp = p(c)
        return sp.getString("c_lat", null)?.toDoubleOrNull() != null &&
            sp.getString("c_lng", null)?.toDoubleOrNull() != null &&
            sp.getString("c_tz", null) != null
    }
    fun pin(c: Context): Boolean = p(c).getBoolean("pin", false)
    fun auto(c: Context): Boolean = p(c).getBoolean("auto", true)

    fun iqama(c: Context, prayerId: String): Int =
        p(c).getInt("iq_" + prayerId, defaultIqama[prayerId] ?: 20)

    // الثيم الفعلي: رمضان/العيد تلقائيًا في موسمهما، وإلا الثيم المختار
    fun effectiveTheme(c: Context, override: String? = null): String {
        if (override != null && Themes.labels.containsKey(override)) return override
        if (auto(c)) {
            val s = Seasons.current(city(c))
            if (s != null) return s
        }
        return theme(c)
    }

    fun saveAll(c: Context, v: Map<String, String>) {
        val e = p(c).edit()
        // مكان من قاعدة المدن (يأتي من نتيجة البحث في صفحة الإعداد)
        val lat = v["c_lat"]?.toDoubleOrNull()
        val lng = v["c_lng"]?.toDoubleOrNull()
        val tz = v["c_tz"]
        if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0 &&
            tz != null && java.util.TimeZone.getAvailableIDs().contains(tz)
        ) {
            e.putString("c_lat", lat.toString())
            e.putString("c_lng", lng.toString())
            e.putString("c_tz", tz)
            e.putString("c_name", (v["c_name"] ?: "").take(80))
            e.putString("c_ar", (v["c_ar"] ?: "").take(80))
            e.putString("c_cc", (v["c_cc"] ?: "").take(2).uppercase())
        }
        v["method"]?.let { if (methods.containsKey(it)) e.putString("method", it) }
        v["lang"]?.let { if (L.langs.containsKey(it)) e.putString("lang", it) }
        v["theme"]?.let { if (Themes.labels.containsKey(it)) e.putString("theme", it) }
        v["pos"]?.let { if (it == "top" || it == "bottom") e.putString("pos", it) }
        v["pin"]?.let { e.putBoolean("pin", it == "1") }
        v["auto"]?.let { e.putBoolean("auto", it == "1") }
        for (id in defaultIqama.keys) {
            v["iq_" + id]?.toIntOrNull()?.let { e.putInt("iq_" + id, it.coerceIn(1, 90)) }
        }
        e.apply()
    }
}
