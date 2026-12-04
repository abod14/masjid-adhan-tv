package com.masjidscreen.test

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

// الشريط الصامت الذي يظهر فوق أي تطبيق مفتوح (بدون أي صوت)
class OverlayBar(private val ctx: Context) {

    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var root: View? = null
    private var counter: TextView? = null
    private var remaining = 0
    private var pinnedMode = false

    private val tick = object : Runnable {
        override fun run() {
            remaining--
            if (remaining <= 0) {
                hide()
            } else {
                counter?.text = format(remaining)
                handler.postDelayed(this, 1000)
            }
        }
    }

    private fun format(sec: Int): String =
        if (pinnedMode) String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60) else sec.toString()

    fun canShow(): Boolean = Settings.canDrawOverlays(ctx)

    // pinned=false: عدّاد ثواني ثم يختفي. pinned=true: عدّاد تنازلي حتى الإقامة ثم يختفي.
    // يرجع false إذا لم يُمنح إذن العرض فوق التطبيقات
    fun show(
        message: String,
        totalSeconds: Int,
        theme: String,
        atTop: Boolean,
        rtl: Boolean,
        pinned: Boolean,
        label: String
    ): Boolean {
        if (!canShow()) return false
        hide()
        pinnedMode = pinned

        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = BarBackground(theme)
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            val pad = dp(28)
            setPadding(pad, dp(14), pad, dp(14))
        }

        val msg = TextView(ctx).apply {
            text = message
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 0f, 2f, Color.argb(160, 0, 0, 0))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val numBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumWidth = dp(110)
        }
        if (pinned) {
            numBox.addView(TextView(ctx).apply {
                text = label
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
            })
        }
        val num = TextView(ctx).apply {
            text = format(totalSeconds)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 40f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setShadowLayer(4f, 0f, 2f, Color.argb(160, 0, 0, 0))
        }
        numBox.addView(num)

        bar.addView(msg)
        bar.addView(numBox)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = if (atTop) Gravity.TOP else Gravity.BOTTOM

        return try {
            wm.addView(bar, lp)
            root = bar
            counter = num
            remaining = totalSeconds
            handler.postDelayed(tick, 1000)
            true
        } catch (e: Exception) {
            root = null
            counter = null
            false
        }
    }

    fun hide() {
        handler.removeCallbacks(tick)
        root?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }
        root = null
        counter = null
    }

    private fun dp(v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
}
