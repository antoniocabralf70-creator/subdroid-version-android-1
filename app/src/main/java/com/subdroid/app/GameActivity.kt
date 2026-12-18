package com.subdroid.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.subdroid.app.ui.*
import com.subdroid.compat.DisplayBackend
import com.subdroid.compat.LaunchPlan
import com.subdroid.compat.NoDisplayBackend
import com.subdroid.compat.RuntimeManager
import com.subdroid.compat.WineLauncher
import com.subdroid.core.controls.ControlsStore
import com.subdroid.core.controls.InputSink
import com.subdroid.core.library.GameScanner
import com.subdroid.core.settings.SettingsStore
import com.subdroid.nativebridge.NativeBridge
import java.io.File
import java.io.RandomAccessFile

/**
 * Inicia o jogo pelo Box64/Wine e mostra o log em tempo real. Sem servidor gráfico integrado o
 * processo roda em modo DIAGNÓSTICO (sem janela) — o app diz isso claramente.
 */
class GameActivity : BaseActivity(), InputSink {
    private val display: DisplayBackend = NoDisplayBackend
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var logView: TextView
    private lateinit var scroll: ScrollView
    private lateinit var banner: TextView
    private var pid = -1
    private var logFile: File? = null
    private var ticking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(16), dp(24), dp(16)) }
        banner = label("Preparando…", 14f, Theme.WARN, bold = true)
        col.addView(banner)
        logView = label("", 11f, Theme.TEXT, mono = true)
        scroll = ScrollView(this).apply { background = panelBg(this@GameActivity); addView(logView); setPadding(dp(8), dp(8), dp(8), dp(8)) }
        col.addView(scroll, lp(MATCH, 0, 1f).apply { topMargin = dp(8) })
        root.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(TouchControlsView(this, ControlsStore(this).load(), editMode = false, sink = this),
            FrameLayout.LayoutParams(MATCH, MATCH))
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bar.addView(NeonButton(this, "PARAR").apply { setOnClickListener { stopGame() } }, lp(WRAP, WRAP, 0f, dp(3)))
        bar.addView(NeonButton(this, "SAIR").apply { setOnClickListener { stopGame(); finish() } }, lp(WRAP, WRAP, 0f, dp(3)))
        root.addView(bar, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { topMargin = dp(10); rightMargin = dp(20) })
        setContentView(root)

        val folder = File(intent.getStringExtra("folder") ?: "")
        Thread {
            val game = GameScanner.scan(folder)
            val rt = RuntimeManager(this)
            val launcher = WineLauncher(this, rt)
            when (val plan = launcher.gamePlan(game, SettingsStore(this).load(), display)) {
                is LaunchPlan.Blocked -> runOnUiThread {
                    banner.text = "NÃO FOI POSSÍVEL INICIAR"
                    logView.text = plan.reason
                }
                is LaunchPlan.Ready -> {
                    pid = launcher.spawn(plan.spec)
                    logFile = plan.spec.logFile
                    runOnUiThread {
                        if (pid <= 0) {
                            banner.text = "FALHA AO CRIAR PROCESSO (código $pid)"
                        } else {
                            banner.text = if (plan.spec.diagnosticOnly)
                                "MODO DIAGNÓSTICO — servidor gráfico não integrado; sem janela do jogo. PID $pid"
                            else "Em execução — PID $pid"
                            logView.text = "$ " + plan.spec.argv.joinToString(" ") + "\n\n"
                            startTicking()
                        }
                    }
                }
            }
        }.start()
    }

    private fun startTicking() {
        ticking = true
        handler.post(object : Runnable {
            override fun run() {
                if (!ticking) return
                val f = logFile
                if (f != null && f.isFile) {
                    try {
                        RandomAccessFile(f, "r").use { raf ->
                            val len = raf.length()
                            val start = maxOf(0L, len - 8000)
                            val b = ByteArray((len - start).toInt())
                            raf.seek(start); raf.readFully(b)
                            logView.text = String(b)
                        }
                        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
                    } catch (_: Exception) {}
                }
                val code = NativeBridge.poll(pid)
                if (code != -1) {
                    banner.text = "Processo encerrado (código de saída $code)"
                    ticking = false
                } else handler.postDelayed(this, 700)
            }
        })
    }

    private fun stopGame() { if (pid > 0) NativeBridge.kill(pid, 15) }

    override fun onDestroy() { ticking = false; stopGame(); super.onDestroy() }

    // Entrada: encaminhada ao backend de display; hoje é NoDisplayBackend (descarta).
    override fun stick(id: String, x: Float, y: Float) = display.stick(id, x, y)
    override fun button(id: String, key: String, pressed: Boolean) = display.key(key, pressed)
}
