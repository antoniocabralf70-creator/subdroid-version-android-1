package com.subdroid.core.controls

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class ControlType { STICK, BUTTON }

/** cx/cy = centro em fração da tela (0..1); r = raio em fração do menor lado da tela. */
class ControlElement(
    val id: String,
    val type: ControlType,
    val label: String,
    val key: String,
    var cx: Float,
    var cy: Float,
    var r: Float,
)

class ControlLayout(val elements: MutableList<ControlElement>) {
    companion object {
        /** Layout padrão pensado para jogos em primeira pessoa (ex.: Subnautica). */
        fun default() = ControlLayout(mutableListOf(
            ControlElement("stick_left", ControlType.STICK, "MOVER", "WASD", 0.15f, 0.68f, 0.16f),
            ControlElement("stick_right", ControlType.STICK, "OLHAR", "MOUSE", 0.80f, 0.55f, 0.15f),
            ControlElement("btn_use", ControlType.BUTTON, "USAR", "MOUSE1", 0.93f, 0.84f, 0.07f),
            ControlElement("btn_interact", ControlType.BUTTON, "E", "E", 0.80f, 0.87f, 0.07f),
            ControlElement("btn_up", ControlType.BUTTON, "SUBIR", "SPACE", 0.93f, 0.28f, 0.07f),
            ControlElement("btn_down", ControlType.BUTTON, "DESCER", "C", 0.93f, 0.12f, 0.07f),
            ControlElement("btn_sprint", ControlType.BUTTON, "CORRER", "LSHIFT", 0.31f, 0.86f, 0.07f),
            ControlElement("btn_pda", ControlType.BUTTON, "PDA", "TAB", 0.60f, 0.09f, 0.05f),
            ControlElement("btn_menu", ControlType.BUTTON, "MENU", "ESCAPE", 0.50f, 0.09f, 0.05f),
        ))
    }
}

class ControlsStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("subdroid_controls", Context.MODE_PRIVATE)

    fun load(): ControlLayout {
        val raw = p.getString("layout", null) ?: return ControlLayout.default()
        return try {
            val arr = JSONArray(raw)
            ControlLayout((0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                ControlElement(
                    o.getString("id"), ControlType.valueOf(o.getString("type")), o.getString("label"),
                    o.getString("key"), o.getDouble("cx").toFloat(), o.getDouble("cy").toFloat(), o.getDouble("r").toFloat(),
                )
            }.toMutableList())
        } catch (e: Exception) {
            ControlLayout.default()
        }
    }

    fun save(l: ControlLayout) {
        val arr = JSONArray()
        l.elements.forEach {
            arr.put(JSONObject().put("id", it.id).put("type", it.type.name).put("label", it.label)
                .put("key", it.key).put("cx", it.cx.toDouble()).put("cy", it.cy.toDouble()).put("r", it.r.toDouble()))
        }
        p.edit().putString("layout", arr.toString()).apply()
    }

    fun reset() { p.edit().remove("layout").apply() }
}

/** Destino dos eventos dos controles touch (implementado por um backend de display/entrada). */
interface InputSink {
    fun stick(id: String, x: Float, y: Float)
    fun button(id: String, key: String, pressed: Boolean)
}
