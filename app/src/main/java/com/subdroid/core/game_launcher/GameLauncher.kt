package com.subdroid.core.game_launcher

import com.subdroid.core.compatibility.CompatibilityLayer
import com.subdroid.core.compatibility.DeviceCheck
import com.subdroid.core.compatibility.LaunchResult
import com.subdroid.core.game_detector.AnalysisReport

class GameLauncher(private val layer: CompatibilityLayer) {

    fun start(report: AnalysisReport): LaunchResult {
        if (!report.isValid) {
            return LaunchResult.Failed("Instalação incompleta. Ausentes: ${report.missing.joinToString()}")
        }
        if (!DeviceCheck.isArm64()) {
            return LaunchResult.Failed("Este dispositivo não é ARM64 (arm64-v8a).")
        }
        if (!layer.isInstalled()) {
            return LaunchResult.Failed(
                "Camada de compatibilidade indisponível (${layer.name}).\n" +
                layer.checkRequirements().joinToString("\n") { "• $it" }
            )
        }
        return layer.launch(gameDir = "selected")
    }
}
