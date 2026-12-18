package com.subdroid.core.library

import com.subdroid.core.pe.PeAnalyzer
import java.io.File

/** Varre uma pasta de instalação de jogo Windows e escolhe o executável principal. */
object GameScanner {
    private val IGNORED_DIRS = setOf(
        "_commonredist", "redist", "directx", "dotnetfx", "vcredist", "__installer", "crashreport", "support",
    )
    private val IGNORED_NAMES = listOf(
        "unins", "setup", "crash", "redist", "vc_redist", "dxsetup", "dotnet", "installer",
        "updater", "ue4prereq", "oalinst", "vcredist", "helper",
    )
    private val COVER_NAMES = listOf("cover", "capa", "poster", "boxart", "folder", "library_600x900", "header", "logo", "icon")
    private val COVER_EXT = listOf("png", "jpg", "jpeg", "webp")

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    fun scan(folder: File): GameEntry {
        val exes = ArrayList<Pair<File, Int>>()
        fun walk(dir: File, depth: Int) {
            val list = dir.listFiles() ?: return
            for (f in list) {
                if (f.isDirectory) {
                    if (depth < 3 && f.name.lowercase() !in IGNORED_DIRS) walk(f, depth + 1)
                } else if (f.name.endsWith(".exe", ignoreCase = true)) {
                    exes += f to depth
                }
            }
        }
        walk(folder, 0)
        val folderKey = norm(folder.name)
        val preferred = exes.filter { (f, _) -> IGNORED_NAMES.none { f.name.lowercase().contains(it) } }
        val pool = if (preferred.isNotEmpty()) preferred else exes
        val main = pool.maxByOrNull { (f, depth) ->
            var score = f.length() / (1024.0 * 1024.0)
            if (depth == 0) score += 1000
            val n = norm(f.nameWithoutExtension)
            if (n.isNotEmpty() && folderKey.isNotEmpty() && (folderKey.contains(n) || n.contains(folderKey))) score += 2000
            if (File(f.parentFile, f.nameWithoutExtension + "_Data").isDirectory) score += 500 // Unity
            score
        }?.first

        return GameEntry(
            name = folder.name,
            folder = folder,
            mainExe = main,
            report = main?.let { PeAnalyzer.analyze(it) },
            sizeBytes = dirSize(folder),
            cover = findCover(folder),
        )
    }

    fun dirSize(root: File): Long {
        var total = 0L
        var count = 0
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && count < 500_000) {
            val d = stack.removeLast()
            val list = d.listFiles() ?: continue
            for (f in list) {
                count++
                if (f.isDirectory) stack.add(f) else total += f.length()
            }
        }
        return total
    }

    private fun findCover(folder: File): File? {
        for (dir in listOf(folder, File(folder, ".subdroid"))) {
            for (n in COVER_NAMES) for (e in COVER_EXT) {
                val f = File(dir, "$n.$e")
                if (f.isFile) return f
            }
        }
        return null
    }

    fun humanSize(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = bytes.toDouble()
        var i = 0
        while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
        return "%.1f %s".format(v, units[i])
    }
}
