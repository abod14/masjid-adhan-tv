package com.masjidscreen.test

import java.security.SecureRandom

// رمز قصير داخل الباركود: بدونه لا تفتح صفحة الإعداد ولا تحفظ شيئًا.
// يتجدد كل مرة تُفتح شاشة التطبيق على التلفزيون، وبعد 20 محاولة خاطئة.
object Access {
    private val rnd = SecureRandom()

    @Volatile
    var code: String = newCode()
        private set

    @Volatile
    private var fails = 0

    private fun newCode(): String = String.format(java.util.Locale.US, "%06d", rnd.nextInt(1000000))

    // يحوّل الأرقام العربية الهندية والفارسية إلى أرقام عادية قبل المقارنة
    fun normalize(v: String?): String? {
        if (v == null) return null
        val sb = StringBuilder()
        for (ch in v) {
            sb.append(
                when (ch) {
                    in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660'))
                    in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0'))
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun renew() {
        code = newCode()
        fails = 0
    }

    // محاولة خاطئة: بعد 20 يتغير الرمز تلقائيًا
    fun fail() {
        fails++
        if (fails >= 20) renew()
    }
}
