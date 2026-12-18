package com.subdroid.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import com.subdroid.app.ui.*
import com.subdroid.compat.CompatibilityAdvisor
import com.subdroid.compat.RuntimeManager
import com.subdroid.core.library.GameEntry
import com.subdroid.core.library.GameScanner
import com.subdroid.core.library.GameStore
import java.io.File

class LibraryActivity : BaseActivity() {
    private val REQ_ADD = 20
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val add = NeonButton(this, "ADICIONAR PASTA").apply {
            setOnClickListener {
                startActivityForResult(Intent(this@LibraryActivity, FileBrowserActivity::class.java)
                    .putExtra(FileBrowserActivity.EXTRA_MODE, FileBrowserActivity.MODE_FOLDER)
                    .putExtra(FileBrowserActivity.EXTRA_TITLE, "ADICIONAR PASTA DE JOGO"), REQ_ADD)
            }
        }
        setContentView(scaffold("BIBLIOTECA", list, add))
    }

    override fun onResume() { super.onResume(); reload() }

    private fun reload() {
        list.removeAllViews()
        val folders = GameStore(this).folders()
        if (folders.isEmpty()) { list.addView(label("Nenhum jogo na biblioteca. Use ADICIONAR PASTA.", 15f, Theme.DIM)); return }
        val advisor = CompatibilityAdvisor(RuntimeManager(this))
        folders.forEach { path ->
            Thread {
                val g = GameScanner.scan(File(path))
                val status = advisor.evaluate(g)
                runOnUiThread { list.addView(card(g, status.label, status.detail)) }
            }.start()
        }
    }

    private fun card(g: GameEntry, status: String, detail: String): LinearLayout {
        val store = GameStore(this)
        val card = panel().apply { orientation = LinearLayout.HORIZONTAL }
        val cover = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(Theme.PANEL_HI) }
        g.cover?.let {
            val o = BitmapFactory.Options().apply { inSampleSize = 4 }
            cover.setImageBitmap(BitmapFactory.decodeFile(it.path, o))
        }
        card.addView(cover, lp(dp(110), dp(140), 0f, dp(4)))
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info.addView(label(g.name, 20f, Theme.CYAN, bold = true))
        info.addView(label("Executável: ${g.mainExe?.name ?: "—"}", 13f, Theme.TEXT, mono = true))
        info.addView(label("Arquitetura: ${g.archLabel}", 13f, Theme.TEXT, mono = true))
        info.addView(label("Tamanho: ${GameScanner.humanSize(g.sizeBytes)}", 13f, Theme.TEXT, mono = true))
        info.addView(label("Compatibilidade: $status", 13f, Theme.WARN, bold = true))
        info.addView(label(detail, 12f, Theme.DIM))
        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btns.addView(NeonButton(this, "SELECIONAR").apply { setOnClickListener { store.select(g.folder.absolutePath); toast("Selecionado: ${g.name}") } }, lp(WRAP, WRAP, 0f, dp(3)))
        g.mainExe?.let { exe ->
            btns.addView(NeonButton(this, "RELATÓRIO").apply {
                setOnClickListener {
                    startActivity(Intent(this@LibraryActivity, ReportActivity::class.java)
                        .putExtra("file", exe.absolutePath).putExtra("root", g.folder.absolutePath))
                }
            }, lp(WRAP, WRAP, 0f, dp(3)))
        }
        btns.addView(NeonButton(this, "REMOVER").apply { setOnClickListener { store.remove(g.folder.absolutePath); reload() } }, lp(WRAP, WRAP, 0f, dp(3)))
        info.addView(btns)
        card.addView(info, lp(0, WRAP, 1f).apply { leftMargin = dp(12) })
        return card.also { it.layoutParams = lp(MATCH, WRAP, 0f, dp(5)) }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_ADD && resultCode == RESULT_OK)
            data?.getStringExtra(FileBrowserActivity.EXTRA_PATH)?.let { GameStore(this).add(it) }
    }
}
