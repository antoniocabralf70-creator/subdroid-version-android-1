package com.subdroid.compat

import android.content.Context
import android.system.Os
import com.subdroid.nativebridge.NativeBridge
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

data class RuntimeManifest(val name: String, val version: String, val wineVersion: String, val wow64: Boolean)

data class RuntimeState(
    val nativeLoaded: Boolean,
    val abi: String,
    val box64Present: Boolean,
    val winePresent: Boolean,
    val manifest: RuntimeManifest?,
    val prefixReady: Boolean,
)

/**
 * Gerencia o runtime de compatibilidade:
 *  - Box64: empacotado no APK (asset box64-glibc.tar.xz): Box64 oficial ARM64 glibc + libs glibc.
 *  - Wine + rootfs x86_64: importados pelo usuário como pacote .tar.xz (ver docs/RUNTIME_PACK.md).
 */
class RuntimeManager(private val ctx: Context) {
    companion object { const val BOX64_ASSET = "box64-glibc.tar.xz" }

    val root = File(ctx.filesDir, "runtime")
    val prefixDir = File(ctx.filesDir, "prefix")
    val homeDir = File(ctx.filesDir, "home")
    val tmpDir = File(ctx.filesDir, "tmp")
    val logsDir = File(ctx.filesDir, "logs")
    val box64Dir = File(ctx.filesDir, "box64")
    val box64: File get() = File(box64Dir, "bin/box64")
    val wineBinary: File?
        get() = listOf("wine/bin/wine64", "wine/bin/wine").map { File(root, it) }.firstOrNull { it.isFile }

    fun manifest(): RuntimeManifest? = try {
        val f = File(root, "subdroid-runtime.json")
        if (!f.isFile) null else JSONObject(f.readText()).let {
            RuntimeManifest(it.optString("name", "?"), it.optString("version", "?"), it.optString("wine_version", "?"), it.optBoolean("wow64", false))
        }
    } catch (_: Exception) { null }

    fun state() = RuntimeState(
        nativeLoaded = NativeBridge.isLoaded,
        abi = NativeBridge.abi(),
        box64Present = box64.isFile || box64Bundled(),
        winePresent = wineBinary != null,
        manifest = manifest(),
        prefixReady = File(prefixDir, "system.reg").isFile,
    )

    private fun extractTar(input: InputStream, dest: File, onProgress: (String) -> Unit): Int {
        var count = 0
        TarArchiveInputStream(input).use { tar ->
            var next: TarArchiveEntry? = tar.nextTarEntry
            while (next != null) {
                val e: TarArchiveEntry = next
                val out = File(dest, e.name)
                // Proteção contra path traversal (zip-slip)
                require(out.canonicalPath.startsWith(dest.canonicalPath)) { "Entrada maliciosa no pacote: " + e.name }
                when {
                    e.isDirectory -> out.mkdirs()
                    e.isSymbolicLink -> {
                        out.parentFile?.mkdirs()
                        try { Os.symlink(e.linkName, out.path) } catch (_: Exception) {}
                    }
                    e.isFile -> {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { o -> tar.copyTo(o) }
                        if ((e.mode and 0b001001001) != 0) out.setExecutable(true, false)
                    }
                }
                count++
                if (count % 200 == 0) onProgress("Extraindo… $count itens")
                next = tar.nextTarEntry
            }
        }
        return count
    }

    /** Extrai um pacote .tar.xz / .tar.gz / .tar para [root]. Chamar fora da thread principal. */
    fun importPack(pack: File, onProgress: (String) -> Unit) {
        val staging = File(ctx.filesDir, "runtime.new")
        staging.deleteRecursively()
        staging.mkdirs()
        val raw = BufferedInputStream(FileInputStream(pack), 1 shl 16)
        val stream: InputStream = when {
            pack.name.endsWith(".tar.xz") || pack.name.endsWith(".txz") -> XZCompressorInputStream(raw)
            pack.name.endsWith(".tar.gz") || pack.name.endsWith(".tgz") -> GzipCompressorInputStream(raw)
            pack.name.endsWith(".tar") -> raw
            else -> throw IllegalArgumentException("Formato não suportado (use .tar.xz, .tar.gz ou .tar)")
        }
        val count = extractTar(stream, staging, onProgress)
        root.deleteRecursively()
        if (!staging.renameTo(root)) throw IllegalStateException("Não foi possível ativar o runtime importado")
        onProgress("Concluído: $count itens extraídos.")
    }

    fun box64Bundled(): Boolean = try {
        ctx.assets.list("")?.contains(BOX64_ASSET) == true
    } catch (_: Exception) { false }

    /** Extrai o Box64 do APK (1x por instalação/atualização). Chamar fora da thread principal. */
    @Synchronized
    fun ensureBox64(): Boolean {
        val stamp = try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime.toString() } catch (_: Exception) { "0" }
        val marker = File(box64Dir, ".installed")
        if (box64.isFile && marker.isFile && marker.readText() == stamp) return true
        if (!box64Bundled()) return box64.isFile
        val staging = File(ctx.filesDir, "box64.new")
        staging.deleteRecursively(); staging.mkdirs()
        ctx.assets.open(BOX64_ASSET).use { a ->
            extractTar(XZCompressorInputStream(BufferedInputStream(a, 1 shl 16)), staging) {}
        }
        File(staging, ".installed").writeText(stamp)
        box64Dir.deleteRecursively()
        return staging.renameTo(box64Dir) && box64.isFile
    }

    fun ensureDirs() {
        listOf(homeDir, tmpDir, logsDir, prefixDir).forEach { it.mkdirs() }
    }
}
