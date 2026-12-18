package com.subdroid.core.game_detector

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

data class AnalysisReport(
    val found: List<String>,
    val missing: List<String>,
    val recognized: Boolean,
    val sizeBytes: Long,
    val version: String?
) {
    val isValid: Boolean get() = recognized && missing.isEmpty()

    fun toText(): String = buildString {
        appendLine("Arquivos encontrados:")
        found.forEach { appendLine("  • $it") }
        appendLine("Arquivos ausentes:")
        if (missing.isEmpty()) appendLine("  nenhum") else missing.forEach { appendLine("  • $it") }
        appendLine("Estrutura reconhecida: ${if (recognized) "sim" else "não"}")
        appendLine("Tamanho da instalação: ${sizeBytes / (1024 * 1024)} MB")
        appendLine("Versão: ${version ?: "não identificada"}")
    }
}

/** Analisa a pasta escolhida via Storage Access Framework. Não lê nem copia conteúdo proprietário. */
object GameDetector {
    val REQUIRED = listOf("Subnautica.exe", "Subnautica_Data", "UnityPlayer.dll", "MonoBleedingEdge")

    fun analyze(context: Context, treeUri: Uri): AnalysisReport {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return AnalysisReport(emptyList(), REQUIRED, false, 0, null)
        val names = root.listFiles().mapNotNull { it.name }.toSet()
        val found = REQUIRED.filter { it in names }
        val missing = REQUIRED.filter { it !in names }
        return AnalysisReport(
            found = found,
            missing = missing,
            recognized = missing.isEmpty(),
            sizeBytes = sizeOf(root),
            version = null // nenhuma fonte confiável de versão nesta etapa
        )
    }

    private fun sizeOf(file: DocumentFile): Long =
        if (file.isDirectory) file.listFiles().sumOf { sizeOf(it) } else file.length()
}
