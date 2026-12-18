package com.subdroid.app

import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.subdroid.app.ui.*
import com.subdroid.compat.CompatStatus
import com.subdroid.compat.CompatibilityAdvisor
import com.subdroid.compat.RuntimeManager
import com.subdroid.core.library.GameScanner
import com.subdroid.core.library.GameStore
import java.io.File

class MainActivity : BaseActivity() {
    private lateinit var gameInfo: TextView
    private lateinit var runtimeInfo: TextView
    private val REQ_PICK_GAME = 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(32), dp(24), dp(32), dp(24))
        }

        // ----- coluna esquerda: título + menu -----
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = label("SUBDROID", 40f, Theme.CYAN, bold = true).apply { letterSpacing = 0.2f }
        ObjectAnimator.ofFloat(title, "alpha", 1f, 0.7f).apply {
            duration = 1600; repeatMode = ObjectAnimator.REVERSE; repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator(); start()
        }
        left.addView(title)
        left.addView(label("WINDOWS GAME LAUNCHER · ARM64", 12f, Theme.DIM).apply { letterSpacing = 0.15f })

        val menu = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val items = listOf<Pair<String, () -> Unit>>(
            "INICIAR JOGO" to ::startGame,
            "SELECIONAR JOGO" to {
                startActivityForResult(Intent(this, FileBrowserActivity::class.java)
                    .putExtra(FileBrowserActivity.EXTRA_MODE, FileBrowserActivity.MODE_FOLDER)
                    .putExtra(FileBrowserActivity.EXTRA_TITLE, "SELECIONAR PASTA DO JOGO"), REQ_PICK_GAME)
            },
            "BIBLIOTECA" to { startActivity(Intent(this, LibraryActivity::class.java)) },
            "CONFIGURAÇÕES" to { startActivity(Intent(this, SettingsActivity::class.java)) },
            "CONTROLES" to { startActivity(Intent(this, ControlsActivity::class.java)) },
            "GERENCIADOR DE ARQUIVOS" to {
                startActivity(Intent(this, FileBrowserActivity::class.java)
                    .putExtra(FileBrowserActivity.EXTRA_MODE, FileBrowserActivity.MODE_BROWSE)
                    .putExtra(FileBrowserActivity.EXTRA_TITLE, "GERENCIADOR DE ARQUIVOS"))
            },
            "SOBRE" to { startActivity(Intent(this, AboutActivity::class.java)) },
        )
        items.forEachIndexed { i, (text, action) ->
            val b = NeonButton(this, text).apply { setOnClickListener { action() } }
            menu.addView(b, lp(MATCH, dp(58), 0f, dp(4)))
            slideIn(b, 80L * i)
        }
        left.addView(ScrollView(this).apply { addView(menu) }, lp(MATCH, 0, 1f).apply { topMargin = dp(16) })
        row.addView(left, lp(0, MATCH, 1f).apply { rightMargin = dp(24) })

        // ----- coluna direita: painéis de estado -----
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val gamePanel = panel()
        gamePanel.addView(label("JOGO SELECIONADO", 12f, Theme.CYAN, bold = true).apply { letterSpacing = 0.15f })
        gameInfo = label("…", 15f, Theme.TEXT, mono = true)
        gamePanel.addView(gameInfo)
        val rtPanel = panel()
        rtPanel.addView(label("RUNTIME DE COMPATIBILIDADE", 12f, Theme.CYAN, bold = true).apply { letterSpacing = 0.15f })
        runtimeInfo = label("…", 14f, Theme.TEXT, mono = true)
        rtPanel.addView(runtimeInfo)
        right.addView(gamePanel, lp(MATCH, WRAP, 0f, dp(6)))
        right.addView(rtPanel, lp(MATCH, WRAP, 0f, dp(6)))
        row.addView(right, lp(0, MATCH, 1.25f))

        setContentView(row)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val rt = RuntimeManager(this)
        val st = rt.state()
        fun yn(b: Boolean) = if (b) "OK " else "AUSENTE"
        runtimeInfo.text = buildString {
            appendLine("ABI do dispositivo ..... ${st.abi}")
            appendLine("Biblioteca nativa ...... ${yn(st.nativeLoaded)}")
            appendLine("Box64 .................. ${yn(st.box64Present)}")
            appendLine("Wine ................... ${yn(st.winePresent)}")
            appendLine("Prefixo Wine ........... ${if (st.prefixReady) "criado" else "não criado"}")
            appendLine("WOW64 (32 bits) ........ ${if (st.manifest?.wow64 == true) "sim" else "não"}")
            append("Servidor gráfico ....... NÃO INTEGRADO")
        }
        val sel = GameStore(this).selected()
        if (sel == null) {
            gameInfo.text = "Nenhum jogo selecionado.\nUse SELECIONAR JOGO."
            return
        }
        gameInfo.text = "Analisando…"
        Thread {
            val g = GameScanner.scan(File(sel))
            val status = CompatibilityAdvisor(rt).evaluate(g)
            runOnUiThread {
                gameInfo.text = buildString {
                    appendLine("Nome ........ ${g.name}")
                    appendLine("Executável .. ${g.mainExe?.name ?: "—"}")
                    appendLine("Arquitetura . ${g.archLabel}")
                    appendLine("Tamanho ..... ${GameScanner.humanSize(g.sizeBytes)}")
                    append("Status ...... ${status.label}")
                }
            }
        }.start()
    }

    private fun startGame() {
        val sel = GameStore(this).selected()
        if (sel == null) { toast("Selecione um jogo primeiro."); return }
        startActivity(Intent(this, GameActivity::class.java).putExtra("folder", sel))
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_GAME && resultCode == RESULT_OK) {
            data?.getStringExtra(FileBrowserActivity.EXTRA_PATH)?.let { GameStore(this).select(it) }
        }
    }
}
