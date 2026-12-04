package com.masjidscreen.test

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

// خلفية الشريط: تدرّج لوني + زخرفة إسلامية (نجمة ثمانية) + هلال ونجوم لرمضان والعيد
class BarBackground(private val theme: String) : Drawable() {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val deco = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(45, 255, 255, 255)
    }

    private fun colors(): IntArray = when (theme) {
        "blue" -> intArrayOf(Color.parseColor("#1F4E8C"), Color.parseColor("#2E75C7"))
        "gold" -> intArrayOf(Color.parseColor("#8A6D1D"), Color.parseColor("#C9A227"))
        "dark" -> intArrayOf(Color.parseColor("#151515"), Color.parseColor("#3A3A3A"))
        "ramadan" -> intArrayOf(Color.parseColor("#1B1464"), Color.parseColor("#6A2C91"))
        "eid" -> intArrayOf(Color.parseColor("#0B6B3A"), Color.parseColor("#C9A227"))
        else -> intArrayOf(Color.parseColor("#0B6B3A"), Color.parseColor("#0E9455"))
    }

    override fun onBoundsChange(bounds: Rect) {
        val c = colors()
        fill.shader = LinearGradient(
            bounds.left.toFloat(), 0f, bounds.right.toFloat(), 0f,
            c[0], c[1], Shader.TileMode.CLAMP
        )
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val w = b.width().toFloat()
        val h = b.height().toFloat()

        canvas.drawRect(b, fill)

        // زخرفة النجمة الثمانية المتكررة (خفيفة جدًا)
        val step = h * 1.1f
        var x = step / 2f
        while (x < w) {
            drawStar8(canvas, x, h / 2f, h * 0.42f, stroke)
            x += step
        }

        if (theme == "ramadan" || theme == "eid") {
            deco.style = Paint.Style.FILL
            deco.color = if (theme == "ramadan") Color.parseColor("#FFD27A") else Color.WHITE
            // هلال في أقصى اليسار (بعيدًا عن نص العربية)
            drawCrescent(canvas, h * 1.1f, h * 0.5f, h * 0.32f, deco)
            // نجوم صغيرة بمواضع ثابتة
            val xs = floatArrayOf(0.22f, 0.31f, 0.43f, 0.55f, 0.67f, 0.78f)
            val ys = floatArrayOf(0.30f, 0.70f, 0.25f, 0.72f, 0.28f, 0.68f)
            val rs = floatArrayOf(0.07f, 0.05f, 0.06f, 0.05f, 0.07f, 0.05f)
            for (i in xs.indices) {
                drawSparkle(canvas, w * xs[i], h * ys[i], h * rs[i] * 2f, deco)
            }
        }
    }

    private fun drawStar8(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path()
        for (i in 0 until 16) {
            val ang = Math.PI * 2 * i / 16 - Math.PI / 2
            val rad = if (i % 2 == 0) r else r * 0.58f
            val px = (cx + rad * Math.cos(ang)).toFloat()
            val py = (cy + rad * Math.sin(ang)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, p)
    }

    private fun drawCrescent(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val outer = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx + r * 0.4f, cy, r * 0.85f, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        c.drawPath(outer, p)
    }

    private fun drawSparkle(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path()
        path.moveTo(cx, cy - r)
        path.quadTo(cx, cy, cx + r, cy)
        path.quadTo(cx, cy, cx, cy + r)
        path.quadTo(cx, cy, cx - r, cy)
        path.quadTo(cx, cy, cx, cy - r)
        path.close()
        c.drawPath(path, p)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
