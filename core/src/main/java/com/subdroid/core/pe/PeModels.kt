package com.subdroid.core.pe

enum class PeMachine(val code: Int, val label: String) {
    I386(0x014C, "x86 (32 bits)"),
    AMD64(0x8664, "x86_64"),
    ARM64(0xAA64, "ARM64"),
    ARM64EC(0xA641, "ARM64EC"),
    ARM(0x01C4, "ARM (Thumb-2)"),
    UNKNOWN(-1, "Desconhecida");

    companion object {
        fun fromCode(code: Int): PeMachine = values().firstOrNull { it.code == code } ?: UNKNOWN
    }
}

enum class PeFormat(val label: String) { PE32("PE32"), PE32_PLUS("PE32+"), NONE("N/A") }

data class PeSection(
    val name: String,
    val virtualAddress: Long,
    val virtualSize: Long,
    val rawSize: Long,
    val rawOffset: Long,
)

data class ImportedDll(val name: String, val delayLoaded: Boolean)

/** Resultado da análise de um arquivo PE. Apenas IDENTIFICA; nunca converte nada. */
data class PeReport(
    val path: String,
    val fileSize: Long,
    val valid: Boolean,
    val error: String?,
    val format: PeFormat,
    val machine: PeMachine,
    val machineCode: Int,
    val isDll: Boolean,
    val isManaged: Boolean,
    val subsystem: Int,
    val entryPointRva: Long,
    val timestamp: Long,
    val sections: List<PeSection>,
    val imports: List<ImportedDll>,
) {
    val is64Bit: Boolean get() = format == PeFormat.PE32_PLUS
    val subsystemLabel: String
        get() = when (subsystem) {
            1 -> "Native"
            2 -> "Windows GUI"
            3 -> "Windows Console"
            else -> "Subsistema $subsystem"
        }

    companion object {
        fun invalid(path: String, size: Long, error: String) = PeReport(
            path, size, false, error, PeFormat.NONE, PeMachine.UNKNOWN, -1,
            false, false, 0, 0, 0, emptyList(), emptyList(),
        )
    }
}
