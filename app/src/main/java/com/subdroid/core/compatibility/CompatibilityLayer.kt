package com.subdroid.core.compatibility

import android.os.Build

sealed class LaunchResult {
    object Started : LaunchResult()
    data class Failed(val reason: String) : LaunchResult()
}

/**
 * Contrato para uma camada de compatibilidade Windows (ex.: Wine + Box64).
 * Implementações reais devem ser adicionadas aqui; nenhuma é simulada.
 */
interface CompatibilityLayer {
    val name: String
    fun isInstalled(): Boolean
    /** Lista de problemas conhecidos. Vazia significa pronto para tentar. */
    fun checkRequirements(): List<String>
    fun launch(gameDir: String): LaunchResult
}

object DeviceCheck {
    fun isArm64(): Boolean = Build.SUPPORTED_ABIS.contains("arm64-v8a")
}

class NoCompatibilityLayer : CompatibilityLayer {
    override val name = "Nenhuma"
    override fun isInstalled() = false
    override fun checkRequirements() = listOf(
        "Nenhuma camada de compatibilidade Windows está integrada nesta versão.",
        "Wine/Box64 e a compatibilidade com Unity ainda não foram validados neste projeto."
    )
    override fun launch(gameDir: String) =
        LaunchResult.Failed("A execução não pode ser garantida: nenhuma camada de compatibilidade está integrada.")
}
