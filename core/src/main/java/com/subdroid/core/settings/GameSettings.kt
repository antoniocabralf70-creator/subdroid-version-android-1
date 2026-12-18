package com.subdroid.core.settings

import android.content.Context

enum class Quality(val label: String, val anisotropy: Int) {
    LOW("Baixa", 0), MEDIUM("Média", 4), HIGH("Alta", 16)
}

enum class GraphicsDriver(val label: String) {
    WINED3D("Wine D3D (OpenGL)"),
    DXVK("DXVK (D3D9/10/11 → Vulkan)"),
    DXVK_VKD3D("DXVK + VKD3D-Proton (D3D12)")
}

enum class AudioDriver(val label: String) { PULSE("PulseAudio"), ALSA("ALSA"), OFF("Desativado") }

data class GameSettings(
    val resolution: String = "1280x720",
    val fpsLimit: Int = 60,           // 0 = ilimitado
    val quality: Quality = Quality.MEDIUM,
    val audio: AudioDriver = AudioDriver.PULSE,
    val graphics: GraphicsDriver = GraphicsDriver.DXVK,
    val scalePercent: Int = 100,      // escala de renderização aplicada à resolução
) {
    val width: Int get() = resolution.substringBefore('x').toIntOrNull() ?: 1280
    val height: Int get() = resolution.substringAfter('x').toIntOrNull() ?: 720
    val scaledWidth: Int get() = (width * scalePercent / 100).coerceAtLeast(320)
    val scaledHeight: Int get() = (height * scalePercent / 100).coerceAtLeast(240)

    companion object {
        val RESOLUTIONS = listOf("800x450", "960x540", "1280x720", "1600x900", "1920x1080", "2400x1080")
        val FPS_OPTIONS = listOf(0, 30, 45, 60, 90, 120)
    }
}

class SettingsStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("subdroid_settings", Context.MODE_PRIVATE)

    fun load(): GameSettings {
        val d = GameSettings()
        return GameSettings(
            resolution = p.getString("resolution", d.resolution) ?: d.resolution,
            fpsLimit = p.getInt("fps", d.fpsLimit),
            quality = enumOr(p.getString("quality", null), d.quality),
            audio = enumOr(p.getString("audio", null), d.audio),
            graphics = enumOr(p.getString("graphics", null), d.graphics),
            scalePercent = p.getInt("scale", d.scalePercent),
        )
    }

    fun save(s: GameSettings) {
        p.edit()
            .putString("resolution", s.resolution).putInt("fps", s.fpsLimit)
            .putString("quality", s.quality.name).putString("audio", s.audio.name)
            .putString("graphics", s.graphics.name).putInt("scale", s.scalePercent)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, def: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: def
}
