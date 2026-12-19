package com.subdroid.compat

import android.content.Context
import com.subdroid.core.library.GameEntry
import com.subdroid.core.pe.PeMachine
import com.subdroid.core.settings.AudioDriver
import com.subdroid.core.settings.GameSettings
import com.subdroid.core.settings.GraphicsDriver
import com.subdroid.nativebridge.NativeBridge
import java.io.File

data class LaunchSpec(
    val argv: List<String>,
    val env: Map<String, String>,
    val workDir: File,
    val logFile: File,
    /** true = sem servidor gráfico: o processo roda apenas para diagnóstico (log), sem janela. */
    val diagnosticOnly: Boolean,
)

sealed class LaunchPlan {
    class Ready(val spec: LaunchSpec) : LaunchPlan()
    class Blocked(val reason: String) : LaunchPlan()
}

/**
 * Monta a linha de comando REAL: libbox64.so wine64 [explorer /desktop=…] Z:\caminho\jogo.exe
 * e a executa pelo lançador nativo. Não afirma que o jogo funciona: apenas inicia e registra o log.
 * Os valores padrão de ambiente (BOX64_LD_LIBRARY_PATH etc.) seguem a documentação do Box64/Wine
 * e PRECISAM ser validados com um runtime real; ver docs/LIMITATIONS.md.
 */
class WineLauncher(private val ctx: Context, private val runtime: RuntimeManager) {

    private fun baseEnv(settings: GameSettings, display: DisplayBackend): MutableMap<String, String> {
        val r = runtime.root
        val libPaths = listOf(
            "wine/lib/wine/x86_64-unix", "wine/lib", "wine/lib64",
            "rootfs/usr/lib/x86_64-linux-gnu", "rootfs/lib/x86_64-linux-gnu", "rootfs/usr/lib64", "rootfs/lib64",
        ).map { File(r, it) }.filter { it.isDirectory }.joinToString(":") { it.path }

        val overrides = ArrayList<String>()
        when (settings.graphics) {
            GraphicsDriver.WINED3D -> {}
            GraphicsDriver.DXVK -> overrides += "d3d9,d3d10core,d3d11,dxgi=n,b"
            GraphicsDriver.DXVK_VKD3D -> overrides += "d3d9,d3d10core,d3d11,dxgi,d3d12,d3d12core=n,b"
        }
        when (settings.audio) {
            AudioDriver.PULSE -> overrides += "winealsa.drv=d"
            AudioDriver.ALSA -> overrides += "winepulse.drv=d"
            AudioDriver.OFF -> overrides += "winealsa.drv,winepulse.drv=d"
        }

        val env = LinkedHashMap<String, String>()
        env["HOME"] = runtime.homeDir.path
        env["TMPDIR"] = runtime.tmpDir.path
        env["PATH"] = "${File(r, "wine/bin").path}:/system/bin"
        env["WINEPREFIX"] = runtime.prefixDir.path
        env["WINEARCH"] = "win64"
        env["WINEDEBUG"] = "err+all,fixme-all"
        env["WINEDLLOVERRIDES"] = overrides.joinToString(";")
        env["BOX64_LD_LIBRARY_PATH"] = libPaths
        env["BOX64_PATH"] = File(r, "wine/bin").path
        env["BOX64_LOG"] = "1"
        env["BOX64_DYNAREC"] = "1"
        if (settings.fpsLimit > 0) env["DXVK_FRAME_RATE"] = settings.fpsLimit.toString()
        if (settings.graphics != GraphicsDriver.WINED3D) {
            val a = settings.quality.anisotropy
            env["DXVK_CONFIG"] = "d3d9.samplerAnisotropy = $a; d3d11.samplerAnisotropy = $a"
        }
        display.displayName?.let { env["DISPLAY"] = it }
        return env
    }

    private fun checkBasics(): String? {
        runtime.ensureDirs()
        if (!NativeBridge.isLoaded) return "Biblioteca nativa do SubDroid não carregou (ABI: ${NativeBridge.abi()}). O app exige arm64-v8a."
                if (!runtime.ensureBox64()) return "Box64 não está no APK (asset box64-glibc.tar.xz ausente). Gere com native/scripts/build_box64.sh. Veja docs/LIMITATIONS.md."
        if (runtime.wineBinary == null) return "Wine não encontrado. Importe um pacote de runtime em CONFIGURAÇÕES (docs/RUNTIME_PACK.md)."
        return null
    }

    /** Plano para inicializar o prefixo Wine (wineboot -u). */
    fun prefixInitPlan(settings: GameSettings, display: DisplayBackend = NoDisplayBackend): LaunchPlan {
        checkBasics()?.let { return LaunchPlan.Blocked(it) }
        val argv = listOf(runtime.box64.path, runtime.wineBinary!!.path, "wineboot", "-u")
        return LaunchPlan.Ready(LaunchSpec(argv, baseEnv(settings, display), runtime.homeDir,
            File(runtime.logsDir, "prefix-init.log"), !display.available))
    }

    fun gamePlan(game: GameEntry, settings: GameSettings, display: DisplayBackend = NoDisplayBackend): LaunchPlan {
        val exe = game.mainExe ?: return LaunchPlan.Blocked("Nenhum executável (.exe) encontrado na pasta do jogo.")
        val rep = game.report
        if (rep == null || !rep.valid) return LaunchPlan.Blocked("Executável inválido: ${rep?.error}")
        when (rep.machine) {
            PeMachine.ARM64, PeMachine.ARM64EC ->
                return LaunchPlan.Blocked("Binário ARM64 do Windows: este runtime (Wine x86_64 + Box64) não o executa.")
            PeMachine.AMD64 -> {}
            PeMachine.I386 ->
                if (runtime.manifest()?.wow64 != true)
                    return LaunchPlan.Blocked("Jogo de 32 bits (x86): exige um Wine compilado com WOW64 no pacote de runtime.")
            else -> return LaunchPlan.Blocked("Arquitetura PE não suportada: ${rep.machine.label}")
        }
        checkBasics()?.let { return LaunchPlan.Blocked(it) }
        if (!runtime.state().prefixReady) return LaunchPlan.Blocked("Prefixo Wine ainda não criado. Use CONFIGURAÇÕES → CRIAR PREFIXO.")

        val winPath = "Z:" + exe.absolutePath.replace('/', '\\')
        val argv = ArrayList<String>()
        argv += runtime.box64.path
        argv += runtime.wineBinary!!.path
        argv += listOf("explorer", "/desktop=SubDroid,${settings.scaledWidth}x${settings.scaledHeight}", winPath)
        return LaunchPlan.Ready(LaunchSpec(argv, baseEnv(settings, display), exe.parentFile ?: game.folder,
            File(runtime.logsDir, "game.log"), !display.available))
    }

    /** Inicia o processo; devolve o PID (>0) ou um código negativo de erro. */
    fun spawn(spec: LaunchSpec): Int = NativeBridge.spawn(spec.argv, spec.env, spec.workDir.path, spec.logFile.path)
}
