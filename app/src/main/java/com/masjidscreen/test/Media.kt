package com.masjidscreen.test

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

// صور المعرض وشعار المسجد: محفوظة داخل التلفزيون فقط
object Media {
    // يزيد مع كل تغيير في الصور أو الشعار، فتعيد الشاشة تحميلها
    @Volatile
    var version = 0

    const val MAX_PHOTOS = 30
    const val MAX_BYTES = 15L * 1024 * 1024

    fun galDir(c: Context): File = File(c.filesDir, "gallery").apply { mkdirs() }
    fun logoFile(c: Context): File = File(c.filesDir, "logo.img")

    fun photos(c: Context): List<File> =
        (galDir(c).listFiles()?.filter { it.isFile } ?: emptyList()).sortedBy { it.name }

    fun safeName(n: String): Boolean = Regex("[A-Za-z0-9_.-]{1,60}").matches(n)

    // يحفظ ملفًا مرفوعًا إذا كان صورة فعلًا
    fun addPhoto(c: Context, tmp: File): Boolean {
        if (photos(c).size >= MAX_PHOTOS || tmp.length() > MAX_BYTES || !isImage(tmp)) return false
        val dst = File(galDir(c), "p" + System.currentTimeMillis() + "_" + (100..999).random() + ".img")
        tmp.copyTo(dst, overwrite = true)
        version++
        return true
    }

    fun setLogo(c: Context, tmp: File): Boolean {
        if (tmp.length() > MAX_BYTES || !isImage(tmp)) return false
        tmp.copyTo(logoFile(c), overwrite = true)
        version++
        return true
    }

    private fun isImage(f: File): Boolean {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, o)
        return o.outWidth > 0 && o.outHeight > 0
    }

    // تحميل الصورة بحجم مناسب للشاشة حتى لا تمتلئ الذاكرة
    fun load(f: File, maxSide: Int): Bitmap? {
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, o)
            var s = 1
            while (o.outWidth / (s * 2) >= maxSide || o.outHeight / (s * 2) >= maxSide) s *= 2
            BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = s })
        } catch (_: Throwable) {
            null
        }
    }
}

// إرسال الإعدادات من الشاشة الرئيسية إلى الشاشات الفرعية على نفس الواي فاي
object Sync {
    fun push(c: Context) {
        val subs = Prefs.subs(c)
        if (subs.isEmpty()) return
        val body = Prefs.export(c).toString().toByteArray(Charsets.UTF_8)
        Thread {
            for (ip in subs) {
                try {
                    val con = java.net.URL("http://" + ip + ":" + SetupServer.PORT + "/sync").openConnection() as java.net.HttpURLConnection
                    con.connectTimeout = 4000
                    con.readTimeout = 4000
                    con.requestMethod = "POST"
                    con.doOutput = true
                    con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    con.outputStream.use { it.write(body) }
                    con.responseCode
                    con.disconnect()
                } catch (_: Exception) {
                }
            }
        }.start()
    }
}
