package com.masjidscreen.test

import android.content.Context
import java.util.SimpleTimeZone
import java.util.TimeZone

// التوقيت من جدول داخل التطبيق (tzdata حديثة) بدل بيانات الجهاز،
// لأن الأجهزة القديمة لا تعرف تغييرات التوقيت الأخيرة (المغرب، الأردن، سوريا، مصر…)
object Tz {
    @Volatile private var table: Map<String, LongArray>? = null

    fun init(ctx: Context) {
        if (table != null) return
        try {
            val m = HashMap<String, LongArray>(600)
            ctx.assets.open("tz.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    val tab = line.indexOf('\t')
                    if (tab <= 0) continue
                    val parts = line.substring(tab + 1).split(',')
                    val arr = LongArray(parts.size * 2)
                    for ((i, p) in parts.withIndex()) {
                        val c = p.indexOf(':')
                        arr[i * 2] = p.substring(0, c).toLong()
                        arr[i * 2 + 1] = p.substring(c + 1).toLong()
                    }
                    m[line.substring(0, tab)] = arr
                }
            }
            table = m
        } catch (_: Exception) {
        }
    }

    // الفرق عن UTC بالملّي ثانية في لحظة معيّنة
    fun offsetMs(id: String, ms: Long): Int {
        val t = table?.get(id)
        val sec = ms / 1000
        if (t != null && t.isNotEmpty() && sec >= t[0] && ms < 2145916800000L) {
            var lo = 0
            var hi = t.size / 2 - 1
            while (lo < hi) {
                val mid = (lo + hi + 1) / 2
                if (t[mid * 2] <= sec) lo = mid else hi = mid - 1
            }
            return (t[lo * 2 + 1] * 60000L).toInt()
        }
        return TimeZone.getTimeZone(id).getOffset(ms)
    }

    // منطقة بفرق ثابت صالح لهذه اللحظة (للساعة والتاريخ وحساب اليوم)
    fun zone(id: String, ms: Long): TimeZone = SimpleTimeZone(offsetMs(id, ms), id)
}
