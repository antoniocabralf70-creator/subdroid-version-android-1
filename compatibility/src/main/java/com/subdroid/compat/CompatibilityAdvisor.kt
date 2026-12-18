package com.subdroid.compat

import com.subdroid.core.library.GameEntry
import com.subdroid.core.pe.PeMachine

enum class CompatStatus(val label: String, val detail: String) {
    NO_EXECUTABLE("SEM EXECUTÁVEL", "Nenhum .exe encontrado na pasta."),
    INVALID_BINARY("BINÁRIO INVÁLIDO", "O executável principal não é um PE válido."),
    UNSUPPORTED_ARCH("ARQUITETURA NÃO SUPORTADA", "Esta arquitetura PE não é tratada pelo runtime."),
    ARM64_NOT_SUPPORTED("ARM64 NÃO SUPORTADO", "Binário Windows ARM64: fora do escopo do Wine x86_64 + Box64."),
    NO_RUNTIME("RUNTIME AUSENTE", "Box64 e/ou Wine não estão instalados."),
    NEEDS_WOW64("32 BITS: EXIGE WOW64", "Jogo x86 de 32 bits precisa de Wine com WOW64 no runtime."),
    NO_PREFIX("PREFIXO NÃO CRIADO", "Crie o prefixo Wine em Configurações."),
    READY_UNTESTED("PRONTO PARA TESTE", "Pré-requisitos presentes. NÃO significa que o jogo funciona."),
}

/** Calcula o status a partir de fatos verificáveis (análise PE + estado do runtime). Nunca afirma "funciona". */
class CompatibilityAdvisor(private val runtime: RuntimeManager) {
    fun evaluate(game: GameEntry): CompatStatus {
        if (game.mainExe == null) return CompatStatus.NO_EXECUTABLE
        val r = game.report
        if (r == null || !r.valid) return CompatStatus.INVALID_BINARY
        when (r.machine) {
            PeMachine.ARM64, PeMachine.ARM64EC -> return CompatStatus.ARM64_NOT_SUPPORTED
            PeMachine.AMD64, PeMachine.I386 -> {}
            else -> return CompatStatus.UNSUPPORTED_ARCH
        }
        val st = runtime.state()
        if (!st.box64Present || !st.winePresent) return CompatStatus.NO_RUNTIME
        if (r.machine == PeMachine.I386 && st.manifest?.wow64 != true) return CompatStatus.NEEDS_WOW64
        if (!st.prefixReady) return CompatStatus.NO_PREFIX
        return CompatStatus.READY_UNTESTED
    }
}
