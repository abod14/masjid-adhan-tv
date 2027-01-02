package com.masjidscreen.test

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

data class Place(
    val name: String,
    val ar: String,
    val cc: String,
    val lat: Double,
    val lng: Double,
    val tz: String,
    val pop: Int
)

// قاعدة مدن وقرى العالم من GeoNames (https://www.geonames.org - CC BY 4.0)، مضغوطة داخل التطبيق: البحث بدون نت
// كل سطر: مفتاح البحث المطبَّع، الاسم، الاسم العربي، الدولة، خط العرض، خط الطول، المنطقة الزمنية، السكان
object CityDb {

    // نفس التطبيع في scripts/build_cities.py
    fun norm(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s.lowercase()) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                else -> {
                    if ((ch in 'ً'..'ْ') || ch == 'ـ') {
                        // تشكيل أو تطويل: يُحذف
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        val words = sb.toString().trim().split(Regex("\\s+")).map { w ->
            // «الرياض» و«رياض» يتطابقان
            if (w.startsWith("ال") && w.length > 3) w.substring(2)
            else if (w.startsWith("al-") && w.length > 4) w.substring(3)
            else w
        }.filter { it != "al" }
        return words.joinToString(" ").trim()
    }

    // أداة البناء قد تفك ضغط الملف وتحذف .gz من اسمه، فنقبل الاسمين
    private fun assetName(ctx: Context): String {
        val names = ctx.assets.list("")?.toList() ?: emptyList()
        return if (names.contains("cities.tsv.gz")) "cities.tsv.gz" else "cities.tsv"
    }

    // النتائج مرتبة من الأكبر سكانًا للأصغر. الأخطاء تظهر للمستخدم في صفحة الإعداد.
    fun search(ctx: Context, query: String, max: Int = 25): List<Place> {
        val q = norm(query)
        val qFull = fullForm(query)
        if (q.length < 2) return emptyList()
        val out = ArrayList<Place>()
        ctx.assets.open(assetName(ctx)).use { raw0 ->
            val raw = java.io.BufferedInputStream(raw0, 65536)
            raw.mark(4)
            val b0 = raw.read(); val b1 = raw.read()
            raw.reset()
            val isGz = b0 == 0x1f && b1 == 0x8b
            val ins: java.io.InputStream = if (isGz) GZIPInputStream(raw, 65536) else raw
            BufferedReader(InputStreamReader(ins, Charsets.UTF_8), 65536).use { br ->
                var line = br.readLine()
                // الترتيب: اسم مطابق تمامًا، ثم اسم يبدأ بكلمة البحث، ثم الباقي (وكل قسم من الأكبر سكانًا)
                val top = ArrayList<Place>()
                val starts = ArrayList<Place>()
                val other = ArrayList<Place>()
                val wq = " " + q
                val eq = " " + q + " "
                while (line != null) {
                    val tab = line.indexOf('\t')
                    if (tab > 0) {
                        val at = line.indexOf(q)
                        if (at in 0 until tab) {
                            val p = line.split('\t')
                            if (p.size >= 8) {
                                val lat = p[4].toDoubleOrNull()
                                val lng = p[5].toDoubleOrNull()
                                if (lat != null && lng != null) {
                                    val pl = Place(p[1], p[2], p[3], lat, lng, p[6], p[7].toIntOrNull() ?: 0)
                                    val key = " " + line.substring(0, tab) + " "
                                    // المدينة التي اسمها نفس كلمة البحث بالضبط أولًا (المدينة ← المدينة المنورة)
                                    if (norm(p[2]) == q || norm(p[1]) == q) { if (top.size < max) top.add(pl) }
                                    else if (key.contains(eq)) { if (out.size < max) out.add(pl) }
                                    else if (key.contains(wq)) { if (starts.size < max) starts.add(pl) }
                                    else if (other.size < max) other.add(pl)
                                }
                            }
                        }
                    }
                    line = br.readLine()
                }
                // الاسم المطابق تمامًا يتقدم، إلا إذا كانت مدينة أخرى أكبر منه بكثير فيها نفس الكلمة (mecca ← مكة المكرمة)
                val merged = ArrayList<Pair<Place, Double>>()
                // نفس الاسم بالضبط مع «ال» (الرين ← الرين لا رين)
                for (pl in top) merged.add(Pair(pl, pl.pop.toDouble() * (if (fullForm(pl.ar) == qFull) 1000000.0 else 100.0) + 1))
                for (pl in out) merged.add(Pair(pl, pl.pop.toDouble()))
                out.clear()
                for (m in merged.sortedByDescending { it.second }) out.add(m.first)
                for (pl in starts) { if (out.size >= max) break; out.add(pl) }
                for (pl in other) { if (out.size >= max) break; out.add(pl) }
            }
        }
        return if (out.size > max) ArrayList(out.subList(0, max)) else out
    }

    // شكل الاسم بعد التطبيع لكن مع إبقاء «ال»
    fun fullForm(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s.lowercase()) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                else -> if (!((ch in 'ً'..'ْ') || ch == 'ـ' || ch == '\u200e' || ch == '\u200f')) sb.append(ch)
            }
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }
}
