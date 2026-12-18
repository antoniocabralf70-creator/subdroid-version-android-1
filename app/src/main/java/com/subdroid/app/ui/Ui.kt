package com.subdroid.app.ui

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

object Theme {
    val NAVY = 0xFF06101E.toInt()
    val PANEL = 0xFF0C1C31.toInt()
    val PANEL_HI = 0xFF12324F.toInt()
    val CYAN = 0xFF00E5FF.toInt()
    val CYAN_DIM = 0x6600E5FF
    val TEXT = 0xFFE6F7FF.toInt()
    val DIM = 0xFF7FA3B8.toInt()
    val WARN = 0xFFFFB74D.toInt()
    val OK = 0xFF69F0AE.toInt()
    val BAD = 0xFFFF5252.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun panelBg(ctx: Context, fill: Int = Theme.PANEL, stroke: Int = Theme.CYAN_DIM, radius: Int = 14): GradientDrawable =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = ctx.dp(radius).toFloat()
        setStroke(ctx.dp(1), stroke)
    }

class NeonButton(ctx: Context, label: String) : Button(ctx) {
    init {
        text = label
        isAllCaps = true
        textSize = 15f
        letterSpacing = 0.08f
        setTextColor(Theme.TEXT)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        stateListAnimator = null
        minHeight = ctx.dp(56)
        setPadding(ctx.dp(20), ctx.dp(10), ctx.dp(20), ctx.dp(10))
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), panelBg(ctx, Theme.PANEL_HI, Theme.CYAN))
            addState(intArrayOf(), panelBg(ctx))
        }
        setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }
            false
        }
    }
}

fun Context.label(text: String, sizeSp: Float = 14f, color: Int = Theme.TEXT, bold: Boolean = false, mono: Boolean = false) =
    TextView(this).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(color)
        if (mono) typeface = Typeface.MONOSPACE
        else if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

fun Context.panel(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = panelBg(this@panel)
    setPadding(dp(18), dp(14), dp(18), dp(14))
}

fun lp(w: Int, h: Int, weight: Float = 0f, margin: Int = 0): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(w, h, weight).apply { setMargins(margin, margin, margin, margin) }

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

abstract class BaseActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Theme.NAVY))
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        }
    }

    fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    fun slideIn(v: View, delay: Long) {
        v.alpha = 0f
        v.translationX = -50f
        v.animate().alpha(1f).translationX(0f).setStartDelay(delay).setDuration(350).start()
    }

    /** Moldura padrão: cabeçalho com título + VOLTAR, e corpo rolável. */
    fun scaffold(title: String, body: View, vararg headerButtons: View): View {
        val rootCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(28), dp(20), dp(28), dp(20))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        header.addView(label(title, 26f, Theme.CYAN, bold = true).apply { letterSpacing = 0.1f }, lp(0, WRAP, 1f))
        headerButtons.forEach { header.addView(it, lp(WRAP, WRAP, 0f, dp(4))) }
        header.addView(NeonButton(this, "VOLTAR").apply { setOnClickListener { finish() } }, lp(WRAP, WRAP, 0f, dp(4)))
        rootCol.addView(header, lp(MATCH, WRAP))
        val scroll = ScrollView(this).apply { addView(body, ViewGroup.LayoutParams(MATCH, WRAP)) }
        rootCol.addView(scroll, lp(MATCH, 0, 1f).apply { topMargin = dp(12) })
        return rootCol
    }
}
