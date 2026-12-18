package com.subdroid.compat

/**
 * Contrato de um servidor gráfico/entrada para o Wine (X11 ou Wayland para Android).
 * NENHUM backend real está integrado nesta versão: ver docs/LIMITATIONS.md.
 */
interface DisplayBackend {
    val name: String
    val available: Boolean
    /** Valor para a variável DISPLAY do Wine, ou null se não há servidor. */
    val displayName: String?
    fun key(key: String, pressed: Boolean)
    fun stick(id: String, x: Float, y: Float)
}

object NoDisplayBackend : DisplayBackend {
    override val name = "Nenhum (servidor gráfico não integrado)"
    override val available = false
    override val displayName: String? = null
    override fun key(key: String, pressed: Boolean) {}
    override fun stick(id: String, x: Float, y: Float) {}
}
