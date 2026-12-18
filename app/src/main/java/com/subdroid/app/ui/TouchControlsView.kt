package com.subdroid.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.view.MotionEvent
import android.view.View
import com.subdroid.core.controls.ControlElement
import com.subdroid.core.controls.ControlLayout
import com.subdroid.core.controls.ControlType
import com.subdroid.core.controls.InputSink
import kotlin.math.hypot
import kotlin.math.min

/** Controles touch: analógicos esquerdo/direito e botões de ação; arrastáveis no modo de edição. */
class TouchControlsView(
    ctx: Context,
    var layout: ControlLayout,
    var editMode: Boolean,
    var sink: InputSink? = null,
) : View(ctx) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * resources.displayMetrics.density }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = Theme.TEXT }

    private val activeByPointer = HashMap<Int, String>()
    private val sticks = HashMap<String, PointF>()
    private val pressed = HashSet<String>()
    var selectedId: String? = null
        private set

    private fun px(e: ControlElement) = e.cx * width
    private fun py(e: ControlElement) = e.cy * height
    private fun pr(e: ControlElement) = e.r * min(width, height)

    private fun hit(x: Float, y: Float): ControlElement? =
        layout.elements.lastOrNull { hypot(x - px(it), y - py(it)) <= pr(it) * 1.15f }

    fun selected(): ControlElement? = layout.elements.firstOrNull { it.id == selectedId }

    override fun onDraw(c: Canvas) {
        for (e in layout.elements) {
            val x = px(e); val y = py(e); val r = pr(e)
            val on = pressed.contains(e.id) || (editMode && e.id == selectedId)
            fill.color = if (on) 0x5500E5FF else 0x330C1C31
            stroke.color = if (editMode && e.id == selectedId) Theme.WARN else Theme.CYAN
            c.drawCircle(x, y, r, fill)
            c.drawCircle(x, y, r, stroke)
            if (e.type == ControlType.STICK) {
                val s = sticks[e.id] ?: PointF(0f, 0f)
                fill.color = 0x8800E5FF.toInt()
                c.drawCircle(x + s.x * r * 0.6f, y + s.y * r * 0.6f, r * 0.38f, fill)
            }
            text.textSize = if (e.type == ControlType.STICK) r * 0.22f else r * 0.42f
            c.drawText(e.label, x, y + text.textSize / 3f + (if (e.type == ControlType.STICK) r * 0.85f else 0f), text)
        }
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = ev.actionIndex
                val e = hit(ev.getX(i), ev.getY(i))
                if (e != null) {
                    activeByPointer[ev.getPointerId(i)] = e.id
                    if (editMode) selectedId = e.id
                    else if (e.type == ControlType.BUTTON) { pressed += e.id; sink?.button(e.id, e.key, true) }
                    else updateStick(e, ev.getX(i), ev.getY(i))
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until ev.pointerCount) {
                    val id = activeByPointer[ev.getPointerId(i)] ?: continue
                    val e = layout.elements.firstOrNull { it.id == id } ?: continue
                    if (editMode) {
                        e.cx = (ev.getX(i) / width).coerceIn(0.03f, 0.97f)
                        e.cy = (ev.getY(i) / height).coerceIn(0.05f, 0.95f)
                    } else if (e.type == ControlType.STICK) updateStick(e, ev.getX(i), ev.getY(i))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val idx = if (ev.actionMasked == MotionEvent.ACTION_CANCEL) -1 else ev.actionIndex
                val ids = if (idx < 0) activeByPointer.keys.toList() else listOf(ev.getPointerId(idx))
                for (pid in ids) release(activeByPointer.remove(pid))
            }
        }
        invalidate()
        return true
    }

    private fun updateStick(e: ControlElement, x: Float, y: Float) {
        var dx = (x - px(e)) / pr(e)
        var dy = (y - py(e)) / pr(e)
        val len = hypot(dx, dy)
        if (len > 1f) { dx /= len; dy /= len }
        sticks[e.id] = PointF(dx, dy)
        sink?.stick(e.id, dx, dy)
    }

    private fun release(id: String?) {
        if (id == null) return
        val e = layout.elements.firstOrNull { it.id == id } ?: return
        if (editMode) return
        if (e.type == ControlType.BUTTON) { pressed -= id; sink?.button(id, e.key, false) }
        else { sticks[id] = PointF(0f, 0f); sink?.stick(id, 0f, 0f) }
    }

    fun resizeSelected(delta: Float) {
        selected()?.let { it.r = (it.r + delta).coerceIn(0.04f, 0.25f); invalidate() }
    }
}
