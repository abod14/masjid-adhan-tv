package com.masjidscreen.test

import android.content.Context
import android.graphics.Color
import org.json.JSONObject

// مكان كل نص في التصميم (بالبكسل على مقاس التصميم الأصلي)
class Slot(
    val x: Float, val y: Float, val w: Float, val h: Float,
    val fs: Float, val col: Int, val al: String, val sh: Boolean
)

class RowSlots(val r: Slot, val pn: Slot, val ad: Slot, val iq: Slot)

// شريط عريض أعلى الشاشة لاسم المسجد وشعاره (في التصاميم التي تحدده)
class Banner(
    val x: Float, val y: Float, val w: Float, val h: Float,
    val bg: Int, val line: Int, val rad: Float
)

class Design(
    val id: String,
    val img: String?,
    val w: Int,
    val h: Int,
    val slots: Map<String, Slot>,
    val heads: List<Slot>,
    val rows: List<RowSlots>,
    val curBg: Int,
    val curRing: Int,
    val curRad: Float,
    val sunOp: Float,
    val ban: Banner? = null
)

object Designs {
    const val DEF_P = "PH2"
    const val DEF_L = "LBG1"
    const val BLACK_P = "BLACKP"
    const val BLACK_L = "BLACKL"

    val portraitIds = listOf("PH2", "N1", "PA", "PH3", "BG3", "BG4", "BG5", "BG1", "BG2", "W1", "TV1", "TV2", "TV3", "TV4", "TV5", "TV6", "TV7", "TV8", "TV9", "TV10")
    val landIds = listOf("LBG1", "SK1", "SK2", "SK3", "SK4", "SK5", "SK6", "SK7", "SK8", "SK9", "SK10", "SK11", "TH1", "TH2", "TH3", "TH4", "TH5", "TH6", "TH7", "TH8", "TH9", "TH10", BLACK_L)

    private val namesAr = mapOf(
        "BG1" to "رواق داكن", "BG2" to "محراب فاتح بباب ذهبي", "BG3" to "قوس مقلّم كريمي",
        "BG4" to "الباب والنافذة", "BG5" to "صورة المسجد", "N1" to "القوس المقلّم", "W1" to "محراب أزرق فاتح",
        "LBG1" to "رواق داكن", "LBG2" to "محراب فاتح بباب ذهبي", "LBG3" to "قوس مقلّم كريمي",
        "LBG4" to "الباب والنافذة", "LBG5" to "صورة المسجد",
        "A" to "تركوازي", "B" to "داكن", "C" to "كريمي", "D" to "أخضر",
        BLACK_P to "أسود (حماية الشاشة)", BLACK_L to "أسود (حماية الشاشة)",
        "PA" to "زخرفة بنفسجية ومحراب", "PH2" to "ممر الأقواس", "PH3" to "المسجد النبوي",
        "SP1" to "أزرق سادة", "SP1P" to "أزرق مزخرف", "SP2" to "أخضر سادة", "SP2P" to "أخضر مزخرف", "SP3" to "عنابي سادة", "SP3P" to "عنابي مزخرف", "SP4" to "أسود سادة", "SP4P" to "أسود مزخرف", "SL1" to "أزرق سادة", "SL1P" to "أزرق مزخرف", "SL2" to "أخضر سادة", "SL2P" to "أخضر مزخرف", "SL3" to "عنابي سادة", "SL3P" to "عنابي مزخرف", "SL4" to "أسود سادة", "SL4P" to "أسود مزخرف",
        "SK1" to "ليل بنجوم ونقش", "SK2" to "نقش كحلي", "SK3" to "هلال ونقش", "SK4" to "سماء الفجر", "SK5" to "سماء النجوم", "SK6" to "غروب الصحراء", "SK7" to "فجر وردي", "SK8" to "غروب برتقالي", "SK9" to "شفق المغرب", "SK10" to "ليل العشاء", "SK11" to "ضوء القمر"
    )
    private val namesEn = mapOf(
        "BG1" to "Dark arcade", "BG2" to "Light mihrab", "BG3" to "Striped arch",
        "BG4" to "Door and window", "BG5" to "Mosque photo", "N1" to "Striped arch 2", "W1" to "Light blue mihrab",
        "LBG1" to "Dark arcade", "LBG2" to "Light mihrab", "LBG3" to "Striped arch",
        "LBG4" to "Door and window", "LBG5" to "Mosque photo",
        "A" to "Turquoise", "B" to "Dark", "C" to "Cream", "D" to "Green",
        BLACK_P to "Black (screen saver)", BLACK_L to "Black (screen saver)",
        "PA" to "Lavender pattern and mihrab", "PH2" to "Arches corridor", "PH3" to "Prophet's Mosque",
        "SP1" to "Blue plain", "SP1P" to "Blue pattern", "SP2" to "Green plain", "SP2P" to "Green pattern", "SP3" to "Maroon plain", "SP3P" to "Maroon pattern", "SP4" to "Black plain", "SP4P" to "Black pattern", "SL1" to "Blue plain", "SL1P" to "Blue pattern", "SL2" to "Green plain", "SL2P" to "Green pattern", "SL3" to "Maroon plain", "SL3P" to "Maroon pattern", "SL4" to "Black plain", "SL4P" to "Black pattern",
        "SK1" to "Starry night pattern", "SK2" to "Navy pattern", "SK3" to "Crescent pattern", "SK4" to "Dawn sky", "SK5" to "Starry sky", "SK6" to "Desert sunset", "SK7" to "Pink dawn", "SK8" to "Orange sunset", "SK9" to "Maghrib twilight", "SK10" to "Isha night", "SK11" to "Moonlight sky"
    )

    // الأسماء أرقام: طولي 1، طولي 2... وعرضي 1، عرضي 2... (الأسود باسمه)
    fun label(lang: String, id: String): String {
        if (id == BLACK_P || id == BLACK_L) return (if (lang == "ar") namesAr[id] else namesEn[id]) ?: id
        val pi = portraitIds.indexOf(id)
        if (pi >= 0) return (if (lang == "ar") "طولي " else "Portrait ") + (pi + 1)
        val li = landIds.indexOf(id)
        if (li >= 0) return (if (lang == "ar") "عرضي " else "Landscape ") + (li + 1)
        return id
    }

    private var json: JSONObject? = null
    private val cache = HashMap<String, Design>()

    private fun col(s: String): Int {
        val n = Regex("[0-9.]+").findAll(s).map { it.value.toFloat() }.toList()
        if (n.size < 3) return Color.WHITE
        val a = if (n.size >= 4) (n[3] * 255f).toInt().coerceIn(0, 255) else 255
        return Color.argb(a, n[0].toInt(), n[1].toInt(), n[2].toInt())
    }

    private fun slot(o: JSONObject): Slot = Slot(
        o.getDouble("x").toFloat(), o.getDouble("y").toFloat(),
        o.getDouble("w").toFloat(), o.getDouble("h").toFloat(),
        o.getDouble("fs").toFloat(), col(o.getString("col")),
        o.optString("al", "center"), o.optBoolean("sh", false)
    )

    fun get(ctx: Context, id: String): Design {
        cache[id]?.let { return it }
        if (json == null) {
            val txt = ctx.assets.open("layouts.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json = JSONObject(txt)
        }
        val black = id == BLACK_P || id == BLACK_L
        // الأسود يأخذ ترتيب الرواق الداكن بدون صورة
        val src = when (id) {
            BLACK_P -> "BG1"
            BLACK_L -> "LBG1"
            else -> id
        }
        val o = json!!.getJSONObject(src)
        val slots = HashMap<String, Slot>()
        for (k in listOf("mn", "dt", "clk", "ap", "nxl", "nxv", "nxu", "foot")) {
            if (o.has(k)) slots[k] = slot(o.getJSONObject(k))
        }
        val heads = ArrayList<Slot>()
        val ha = o.getJSONArray("hd")
        for (i in 0 until ha.length()) heads.add(slot(ha.getJSONObject(i)))
        val rows = ArrayList<RowSlots>()
        val ra = o.getJSONArray("rows")
        for (i in 0 until ra.length()) {
            val r = ra.getJSONObject(i)
            rows.add(RowSlots(slot(r.getJSONObject("r")), slot(r.getJSONObject("pn")), slot(r.getJSONObject("ad")), slot(r.getJSONObject("iq"))))
        }
        val cur = o.getJSONObject("cur")
        val ban = o.optJSONObject("ban")?.let {
            Banner(
                it.getDouble("x").toFloat(), it.getDouble("y").toFloat(),
                it.getDouble("w").toFloat(), it.getDouble("h").toFloat(),
                col(it.getString("bg")), col(it.getString("line")),
                it.optDouble("rad", 16.0).toFloat()
            )
        }
        val d = Design(
            id, if (black) null else "bg/$src.jpg",
            o.getInt("w"), o.getInt("h"), slots, heads, rows,
            col(cur.getString("bg")), col(cur.getString("ring")),
            cur.optDouble("rad", 14.0).toFloat(), o.optDouble("sunop", 0.65).toFloat(),
            if (black) null else ban
        )
        cache[id] = d
        return d
    }
}
