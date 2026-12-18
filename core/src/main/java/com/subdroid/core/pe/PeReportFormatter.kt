package com.subdroid.core.pe

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Gera o relatório textual de um [PeReport], classificando as DLLs importadas. */
object PeReportFormatter {

    private val SYSTEM_DLLS = setOf(
        "kernel32.dll", "kernelbase.dll", "user32.dll", "gdi32.dll", "advapi32.dll", "ntdll.dll",
        "shell32.dll", "ole32.dll", "oleaut32.dll", "ws2_32.dll", "winmm.dll", "comctl32.dll",
        "comdlg32.dll", "shlwapi.dll", "version.dll", "imm32.dll", "setupapi.dll", "crypt32.dll",
        "iphlpapi.dll", "psapi.dll", "dbghelp.dll", "winhttp.dll", "wininet.dll", "mscoree.dll",
        "rpcrt4.dll", "msvcrt.dll", "ucrtbase.dll", "bcrypt.dll", "secur32.dll", "shcore.dll",
        "dwmapi.dll", "uxtheme.dll", "wsock32.dll", "netapi32.dll", "userenv.dll", "mmdevapi.dll",
    )

    fun classify(dll: String, searchDirs: List<File>): String {
        val n = dll.lowercase()
        if (searchDirs.any { File(it, dll).isFile || File(it, n).isFile }) return "empacotada com o jogo"
        return when {
            n.startsWith("api-ms-win-") || n.startsWith("ext-ms-") -> "API set do Windows (resolvida pelo Wine)"
            n in SYSTEM_DLLS -> "DLL de sistema Windows (fornecida pelo Wine)"
            n.startsWith("d3d") || n.startsWith("dxgi") || n.startsWith("d2d1") || n.startsWith("dwrite") ->
                "DirectX (Wine wined3d / DXVK / VKD3D)"
            n.startsWith("vulkan") || n.startsWith("opengl32") -> "API gráfica (Vulkan/OpenGL)"
            n.startsWith("xinput") || n.startsWith("dinput") || n.startsWith("xaudio") || n.startsWith("x3daudio") ->
                "entrada/áudio DirectX (Wine)"
            n.startsWith("msvcr") || n.startsWith("msvcp") || n.startsWith("vcruntime") || n.startsWith("concrt") ||
                n.startsWith("mfc") -> "runtime Visual C++ (pode exigir vcredist no prefixo)"
            else -> "NÃO ENCONTRADA no diretório do jogo (verificar)"
        }
    }

    fun format(report: PeReport, gameRoot: File? = null): String {
        val sb = StringBuilder()
        val f = File(report.path)
        sb.appendLine("RELATÓRIO DE BINÁRIO — SubDroid")
        sb.appendLine("Arquivo     : ${f.name}")
        sb.appendLine("Caminho     : ${report.path}")
        sb.appendLine("Tamanho     : ${report.fileSize} bytes")
        if (!report.valid) {
            sb.appendLine("Resultado   : INVÁLIDO — ${report.error}")
            return sb.toString()
        }
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(report.timestamp * 1000))
        sb.appendLine("Tipo        : ${if (report.isDll) "DLL" else "Executável (EXE)"}")
        sb.appendLine("Formato     : ${report.format.label}")
        sb.appendLine("Arquitetura : ${report.machine.label} (0x${report.machineCode.toString(16).uppercase()})")
        sb.appendLine("Subsistema  : ${report.subsystemLabel}")
        sb.appendLine("Gerenciado  : ${if (report.isManaged) "sim (.NET/CLR)" else "não (nativo)"}")
        sb.appendLine("Entry point : RVA 0x${report.entryPointRva.toString(16).uppercase()}")
        sb.appendLine("Compilado em: $ts (carimbo do cabeçalho)")
        sb.appendLine()
        sb.appendLine("SEÇÕES (${report.sections.size})")
        report.sections.forEach {
            sb.appendLine("  %-8s VA=0x%08X  tam.virtual=%d  tam.bruto=%d".format(it.name, it.virtualAddress, it.virtualSize, it.rawSize))
        }
        sb.appendLine()
        val dirs = listOfNotNull(f.parentFile, gameRoot).distinct()
        sb.appendLine("DEPENDÊNCIAS (${report.imports.size})")
        report.imports.sortedBy { it.name.lowercase() }.forEach {
            sb.appendLine("  ${it.name}${if (it.delayLoaded) " [delay-load]" else ""}")
            sb.appendLine("      → ${classify(it.name, dirs)}")
        }
        sb.appendLine()
        sb.appendLine("NOTA: este relatório apenas IDENTIFICA arquitetura e dependências.")
        sb.appendLine("Nenhum binário é convertido ou recompilado pelo SubDroid.")
        return sb.toString()
    }
}
