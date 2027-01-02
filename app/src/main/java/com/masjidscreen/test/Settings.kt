package com.masjidscreen.test

import android.content.Context

data class City(
    val id: String,
    val ar: String,
    val en: String,
    val lat: Double,
    val lng: Double,
    val tz: String,
    val method: String
)

object Prefs {

    // دقائق الإقامة الافتراضية بعد الأذان (الجمعة بدون إقامة)
    val defaultIqama = linkedMapOf(
        "fajr" to 25,
        "dhuhr" to 20,
        "asr" to 20,
        "maghrib" to 10,
        "isha" to 20
    )

    // تصحيح الدقائق (زيادة أو نقص) لكل وقت
    val offsetIds = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")

    val orients = listOf("land", "portR", "portL")

    private fun p(c: Context) = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    val methods = linkedMapOf(
        "auto" to "تلقائي حسب الدولة",
        "UMM_AL_QURA" to "أم القرى",
        "MUSLIM_WORLD_LEAGUE" to "رابطة العالم الإسلامي",
        "EGYPTIAN" to "الهيئة المصرية",
        "KARACHI" to "جامعة العلوم الإسلامية - كراتشي",
        "NORTH_AMERICA" to "أمريكا الشمالية (ISNA)",
        "SINGAPORE" to "سنغافورة وجنوب شرق آسيا",
        "TURKEY" to "رئاسة الشؤون الدينية (تركيا)",
        "MOROCCO" to "وزارة الأوقاف (المغرب)",
        "ALGERIA" to "وزارة الشؤون الدينية (الجزائر)",
        "TUNISIA" to "وزارة الشؤون الدينية (تونس)",
        "FRANCE" to "فرنسا (زاوية 12)",
        "MOON_SIGHTING_COMMITTEE" to "لجنة رؤية الهلال (بريطانيا وأمريكا)"
    )

    private val methodsEn = mapOf(
        "UMM_AL_QURA" to "Umm al-Qura",
        "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
        "EGYPTIAN" to "Egyptian General Authority",
        "KARACHI" to "Karachi (Univ. of Islamic Sciences)",
        "NORTH_AMERICA" to "North America (ISNA)",
        "SINGAPORE" to "Singapore / Southeast Asia",
        "TURKEY" to "Diyanet (Turkey)",
        "MOROCCO" to "Ministry of Habous (Morocco)",
        "ALGERIA" to "Ministry of Religious Affairs (Algeria)",
        "TUNISIA" to "Ministry of Religious Affairs (Tunisia)",
        "FRANCE" to "France (12°)",
        "MOON_SIGHTING_COMMITTEE" to "Moonsighting Committee (UK / USA)"
    )

    private fun autoMethod(cc: String): String = when (cc) {
        "SA", "YE" -> "UMM_AL_QURA"
        "EG", "SD", "LY", "SY", "LB", "JO", "PS" -> "EGYPTIAN"
        "PK", "IN", "BD", "AF", "LK", "NP" -> "KARACHI"
        "US", "CA" -> "NORTH_AMERICA"
        "SG", "MY", "ID", "BN", "TH" -> "SINGAPORE"
        "TR" -> "TURKEY"
        "MA" -> "MOROCCO"
        "DZ" -> "ALGERIA"
        "TN" -> "TUNISIA"
        "FR", "BE" -> "FRANCE"
        "GB", "IE" -> "MOON_SIGHTING_COMMITTEE"
        else -> "MUSLIM_WORLD_LEAGUE"
    }

    // العصر: الحنفي للدول التي تصلي عليه، والجمهور لغيرها
    private val hanafiCountries = setOf("PK", "IN", "BD", "AF", "UZ", "TJ", "KZ", "KG", "TM")
    fun asr(c: Context): String = p(c).getString("asr", "auto") ?: "auto"
    fun asrIsHanafi(c: Context, cc: String): Boolean {
        val a = asr(c)
        return if (a == "auto") cc in hanafiCountries else a == "hanafi"
    }
    fun asrLabel(lang: String, id: String): String = if (lang == "ar") when (id) {
        "shafi" -> "الجمهور (شافعي، مالكي، حنبلي)"; "hanafi" -> "حنفي"; else -> "تلقائي حسب الدولة"
    } else when (id) {
        "shafi" -> "Standard (Shafi, Maliki, Hanbali)"; "hanafi" -> "Hanafi"; else -> "Automatic by country"
    }

    // سطر يوضح ما اختير تلقائيًا، وأنه يمكن تغييره
    fun autoLine(c: Context, lang: String): String {
        if (!hasCity(c)) return ""
        val cc = p(c).getString("c_cc", "") ?: ""
        val m = methodLabel(lang, if (method(c) == "auto") autoMethod(cc) else method(c))
        val a = asrLabel(lang, if (asrIsHanafi(c, cc)) "hanafi" else "shafi")
        return if (lang == "ar") "المطبّق الآن: $m، والعصر: $a. وتقدر تغيّرها من القائمتين."
        else "Now applied: $m, Asr: $a. You can change them from the two lists."
    }

    fun methodLabel(lang: String, id: String): String =
        if (id == "auto") L.t(lang, "m_auto") else if (lang == "ar") (methods[id] ?: id) else (methodsEn[id] ?: id)

    fun method(c: Context): String = p(c).getString("method", "auto") ?: "auto"

    fun hasCity(c: Context): Boolean {
        val sp = p(c)
        return sp.getString("c_lat", null)?.toDoubleOrNull() != null &&
            sp.getString("c_lng", null)?.toDoubleOrNull() != null &&
            sp.getString("c_tz", null) != null
    }

    // المكان المختار، وإلا الرياض (لا يُستعمل للعرض قبل اختيار المدينة)
    fun city(c: Context): City {
        val sp = p(c)
        val lat = sp.getString("c_lat", null)?.toDoubleOrNull() ?: 24.7136
        val lng = sp.getString("c_lng", null)?.toDoubleOrNull() ?: 46.6753
        val tz = sp.getString("c_tz", null) ?: "Asia/Riyadh"
        val cc = sp.getString("c_cc", "SA") ?: "SA"
        val name = sp.getString("c_name", "Riyadh") ?: "Riyadh"
        val ar = sp.getString("c_ar", "") ?: ""
        val chosen = method(c)
        val m = (if (chosen == "auto") autoMethod(cc) else chosen) + (if (asrIsHanafi(c, cc)) "+H" else "")
        return City("c" + lat + "_" + lng, if (ar.isNotEmpty()) ar else name, name, lat, lng, tz, m)
    }

    fun countryName(c: Context): String {
        val cc = p(c).getString("c_cc", "") ?: ""
        return if (cc.isEmpty()) "" else java.util.Locale("", cc).getDisplayCountry(java.util.Locale(lang(c)))
    }

    fun cityName(c: Context): String {
        val city = city(c)
        return if (lang(c) == "ar") city.ar else city.en
    }

    fun lang(c: Context): String {
        val v = p(c).getString("lang", null)
        return if (v != null && L.langs.containsKey(v)) v else L.deviceDefault()
    }

    fun orient(c: Context): String {
        val v = p(c).getString("orient", "land") ?: "land"
        return if (orients.contains(v)) v else "land"
    }

    fun portrait(c: Context): Boolean = orient(c) != "land"

    // الخلفية المختارة للاتجاه الحالي
    fun bg(c: Context): String {
        return if (portrait(c)) {
            val v = p(c).getString("bgP", Designs.DEF_P) ?: Designs.DEF_P
            if (Designs.portraitIds.contains(v)) v else Designs.DEF_P
        } else {
            val v = p(c).getString("bgL", Designs.DEF_L) ?: Designs.DEF_L
            if (Designs.landIds.contains(v)) v else Designs.DEF_L
        }
    }

    fun bgP(c: Context): String = (p(c).getString("bgP", Designs.DEF_P) ?: Designs.DEF_P).let { if (Designs.portraitIds.contains(it)) it else Designs.DEF_P }
    fun bgL(c: Context): String = (p(c).getString("bgL", Designs.DEF_L) ?: Designs.DEF_L).let { if (Designs.landIds.contains(it)) it else Designs.DEF_L }

    fun name(c: Context): String = p(c).getString("name", "") ?: ""

    fun iqama(c: Context, id: String): Int = p(c).getInt("iq_" + id, defaultIqama[id] ?: 20)

    fun offset(c: Context, id: String): Int = p(c).getInt("off_" + id, 0)

    fun hijriAdj(c: Context): Int = p(c).getInt("hadj", 0)

    fun ticker(c: Context): String = p(c).getString("ticker", "") ?: ""

    // شاشة سوداء أثناء الصلاة (بالدقائق بعد الإقامة)، 0 = بدون
    fun prayMin(c: Context): Int = p(c).getInt("praymin", 10)

    fun prayMsg(c: Context): String =
        p(c).getString("praymsg", "سوّوا صفوفكم · أغلقوا هواتفكم") ?: ""

    fun h12(c: Context): Boolean = p(c).getBoolean("h12", true)

    // وضع شاشة المسجد الدائم: يرجع التطبيق بعد 30 ثانية إذا خرج أحد منه (يفعّله صاحب الجهاز بنفسه)
    fun keep(c: Context): Boolean = p(c).getBoolean("keep", BuildConfig.KEEP_DEFAULT)


    // ---- إعدادات عامة بالمفتاح ----
    fun int(c: Context, k: String, def: Int): Int = p(c).getInt(k, def)
    fun str(c: Context, k: String, def: String = ""): String = p(c).getString(k, def) ?: def
    fun bool(c: Context, k: String, def: Boolean): Boolean = p(c).getBoolean(k, def)
    fun has(c: Context, k: String): Boolean = p(c).contains(k)

    // حدود الأرقام: المفتاح -> (أقل، أكثر، الافتراضي)
    val ints = linkedMapOf(
        "gal_after" to Triple(0, 60, 5),
        "gal_every" to Triple(1, 60, 5),
        "gal_secs" to Triple(5, 120, 15),
        "gal_stop" to Triple(0, 60, 10),
        "adhkar" to Triple(0, 15, 5),
        "night_from" to Triple(0, 300, 60),
        "night_to" to Triple(0, 300, 60)
    )
    val bools = linkedMapOf("night" to true, "rm_on" to true, "extra" to true)

    fun iv(c: Context, k: String): Int = p(c).getInt(k, ints[k]?.third ?: 0)
    fun bv(c: Context, k: String): Boolean = p(c).getBoolean(k, bools[k] ?: false)

    // إقامة رمضان: إذا لم تُضبط تأخذ إقامة الأيام العادية
    fun rmIqama(c: Context, id: String): Int = p(c).getInt("rm_iq_" + id, iqama(c, id))

    // ألوان اختيارية فوق ألوان التصميم ("" = لون التصميم)
    fun color(c: Context, k: String): Int? {
        val v = p(c).getString(k, "") ?: ""
        if (!Regex("#[0-9a-fA-F]{6}").matches(v)) return null
        return try { android.graphics.Color.parseColor(v) } catch (_: Exception) { null }
    }

    // الشاشات الفرعية: عناوين IP، واحد في كل سطر
    fun subs(c: Context): List<String> =
        (p(c).getString("subs", "") ?: "").split('\n', ',', ' ').map { it.trim() }
            .filter { Regex("\\d{1,3}(\\.\\d{1,3}){3}").matches(it) }.distinct().take(10)

    // نقل الإعدادات للشاشات الفرعية (بدون الاتجاه والخلفية وقائمة الشاشات)
    private val noSync = setOf("orient", "bgP", "bgL", "subs")

    fun export(c: Context): org.json.JSONObject {
        val o = org.json.JSONObject()
        for ((k, v) in p(c).all) {
            if (k in noSync || v == null) continue
            when (v) {
                is Int, is Boolean, is String -> o.put(k, v)
            }
        }
        return o
    }

    fun import(c: Context, o: org.json.JSONObject) {
        val e = p(c).edit()
        val iter = o.keys()
        while (iter.hasNext()) {
            val k = iter.next()
            if (k in noSync) continue
            when (val v = o.get(k)) {
                is Int -> e.putInt(k, v)
                is Boolean -> e.putBoolean(k, v)
                is String -> e.putString(k, v.take(400))
            }
        }
        e.apply()
    }

    fun reset(c: Context) {
        p(c).edit().clear().apply()
    }

    private fun putInt(e: android.content.SharedPreferences.Editor, v: Map<String, String>, key: String, min: Int, max: Int) {
        v[key]?.trim()?.let { Access.normalize(it) }?.toIntOrNull()?.let { e.putInt(key, it.coerceIn(min, max)) }
    }

    fun saveAll(c: Context, v: Map<String, String>) {
        val e = p(c).edit()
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
        v["asr"]?.let { if (it in listOf("auto", "shafi", "hanafi")) e.putString("asr", it) }
        v["lang"]?.let { if (L.langs.containsKey(it)) e.putString("lang", it) }
        // اختيار خلفية من الجهة الأخرى يغيّر اتجاه الشاشة تلقائيًا
        var ori = v["orient"]
        val oldO = orient(c)
        if (ori == null || ori == oldO) {
            val chL = v["bgL"] != null && v["bgL"] != bgL(c) && Designs.landIds.contains(v["bgL"])
            val chP = v["bgP"] != null && v["bgP"] != bgP(c) && Designs.portraitIds.contains(v["bgP"])
            if (chL && !chP && oldO != "land") ori = "land"
            else if (chP && !chL && oldO == "land") ori = "portR"
        }
        ori?.let { if (orients.contains(it)) e.putString("orient", it) }
        v["bgP"]?.let { if (Designs.portraitIds.contains(it)) e.putString("bgP", it) }
        v["bgL"]?.let { if (Designs.landIds.contains(it)) e.putString("bgL", it) }
        v["name"]?.let { e.putString("name", it.trim().take(60)) }
        v["ticker"]?.let { e.putString("ticker", it.split('\n').map { l -> l.trim() }.filter { l -> l.isNotEmpty() }.joinToString("\n").take(800)) }
        v["praymsg"]?.let { e.putString("praymsg", it.trim().take(120)) }
        v["h12"]?.let { e.putBoolean("h12", it == "1") }
        v["keep"]?.let { e.putBoolean("keep", it == "1") }
        for (id in defaultIqama.keys) putInt(e, v, "iq_" + id, 0, 120)
        for (id in offsetIds) putInt(e, v, "off_" + id, -60, 60)
        putInt(e, v, "hadj", -2, 2)
        putInt(e, v, "praymin", 0, 30)
        for ((k, r) in ints) putInt(e, v, k, r.first, r.second)
        for (k in bools.keys) v[k]?.let { e.putBoolean(k, it == "1") }
        for (id in defaultIqama.keys) putInt(e, v, "rm_iq_" + id, 0, 120)
        v["ann"]?.let { e.putString("ann", it.replace('\n', ' ').trim().take(300)) }
        v["ann_until"]?.let { if (it.isEmpty() || Regex("\\d{4}-\\d{2}-\\d{2}").matches(it)) e.putString("ann_until", it) }
        v["rm_note"]?.let { e.putString("rm_note", it.replace('\n', ' ').trim().take(200)) }
        for (k in listOf("col_ad", "col_iq", "col_hl")) {
            v[k]?.let { if (it.isEmpty() || Regex("#[0-9a-fA-F]{6}").matches(it)) e.putString(k, it) }
        }
        // مربع "لون التصميم": يمسح اللون المختار
        for (k in listOf("col_ad", "col_iq", "col_hl")) if (v[k + "_def"] == "1") e.putString(k, "")
        v["subs"]?.let { e.putString("subs", it.take(300)) }
        v["font"]?.let { if (Regex("[a-z]{2,10}").matches(it)) e.putString("font", it) }
        e.apply()
    }
}

// تحويل الأرقام العربية الهندية والفارسية إلى أرقام عادية
object Access {
    fun normalize(v: String?): String? {
        if (v == null) return null
        val sb = StringBuilder()
        for (ch in v) {
            sb.append(
                when (ch) {
                    in '٠'..'٩' -> ('0' + (ch - '٠'))
                    in '۰'..'۹' -> ('0' + (ch - '۰'))
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
