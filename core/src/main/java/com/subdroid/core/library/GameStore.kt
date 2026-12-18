package com.subdroid.core.library

import android.content.Context
import org.json.JSONArray

/** Persiste as pastas de jogos adicionadas e o jogo selecionado. */
class GameStore(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("subdroid_library", Context.MODE_PRIVATE)

    fun folders(): List<String> {
        val arr = JSONArray(prefs.getString("folders", "[]"))
        return (0 until arr.length()).map { arr.getString(it) }
    }
    fun add(path: String) {
        if (path !in folders()) save(folders() + path)
    }
    fun remove(path: String) {
        save(folders() - path)
        if (selected() == path) prefs.edit().remove("selected").apply()
    }
    fun selected(): String? = prefs.getString("selected", null)
    fun select(path: String) { add(path); prefs.edit().putString("selected", path).apply() }

    private fun save(list: List<String>) {
        prefs.edit().putString("folders", JSONArray(list).toString()).apply()
    }
}
