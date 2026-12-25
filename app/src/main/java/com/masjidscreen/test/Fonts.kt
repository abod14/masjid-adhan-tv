package com.masjidscreen.test

import android.content.Context
import android.graphics.Typeface

// خطوط عربية مجانية (SIL Open Font License) تُنزَّل وقت البناء من Google Fonts، والخط العادي للجهاز
object Fonts {
    // المعرّف -> (اسم الملف، خط متغيّر الوزن؟، الاسم بالعربي، الاسم بالإنجليزي)
    private val all = linkedMapOf(
        "cairo" to arrayOf("Cairo.ttf", "1", "القاهرة", "Cairo"),
        "almarai" to arrayOf("Almarai-Bold.ttf", "0", "المراعي", "Almarai"),
                "reem" to arrayOf("ReemKufi.ttf", "0", "ريم كوفي", "Reem Kufi"),
                "amiri" to arrayOf("Amiri-Bold.ttf", "0", "أميري (نسخ)", "Amiri"),
        "ruqaa" to arrayOf("ArefRuqaa-Bold.ttf", "0", "رقعة (زخرفي)", "Aref Ruqaa"),
        "system" to arrayOf("", "0", "خط الجهاز", "Device default")
    )

    const val DEF = "almarai"

    private var present: Set<String>? = null

    // الخطوط الموجودة فعلًا داخل التطبيق
    fun ids(c: Context): List<String> {
        if (present == null) present = (c.assets.list("fonts") ?: emptyArray()).toSet()
        val l = all.filter { it.key != "system" && present!!.contains(it.value[0]) }.keys.toList()
        return if (l.isEmpty()) listOf("system") else l
    }

    fun label(lang: String, id: String): String = all[id]?.let { if (lang == "ar") it[2] else it[3] } ?: id

    fun current(c: Context): String {
        val v = Prefs.str(c, "font", DEF)
        val list = ids(c)
        return if (list.contains(v)) v else (if (list.contains(DEF)) DEF else "system")
    }

    fun typeface(c: Context): Typeface {
        val id = current(c)
        val f = all[id] ?: return Typeface.DEFAULT_BOLD
        if (f[0].isEmpty()) return Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        return try {
            if (f[1] == "1") {
                Typeface.Builder(c.assets, "fonts/" + f[0]).setFontVariationSettings("'wght' 700").build()
            } else {
                Typeface.createFromAsset(c.assets, "fonts/" + f[0])
            }
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }
}
