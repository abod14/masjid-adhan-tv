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
        return sb.toString().trim()
    }

    // أداة البناء قد تفك ضغط الملف وتحذف .gz من اسمه، فنقبل الاسمين
    private fun assetName(ctx: Context): String {
        val names = ctx.assets.list("")?.toList() ?: emptyList()
        return if (names.contains("cities.tsv.gz")) "cities.tsv.gz" else "cities.tsv"
    }

    // النتائج مرتبة من الأكبر سكانًا للأصغر. الأخطاء تظهر للمستخدم في صفحة الإعداد.
    fun search(ctx: Context, query: String, max: Int = 25): List<Place> {
        val q = norm(query)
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
                while (line != null && out.size < max) {
                    val tab = line.indexOf('\t')
                    if (tab > 0) {
                        val at = line.indexOf(q)
                        // أول ظهور للكلمة داخل مفتاح البحث فقط (قبل أول tab)
                        if (at in 0 until tab) {
                            val p = line.split('\t')
                            if (p.size >= 8) {
                                val lat = p[4].toDoubleOrNull()
                                val lng = p[5].toDoubleOrNull()
                                if (lat != null && lng != null) {
                                    out.add(Place(p[1], p[2], p[3], lat, lng, p[6], p[7].toIntOrNull() ?: 0))
                                }
                            }
                        }
                    }
                    line = br.readLine()
                }
            }
        }
        return out
    }
}
