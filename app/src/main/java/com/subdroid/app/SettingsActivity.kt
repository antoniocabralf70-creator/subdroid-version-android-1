package com.subdroid.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import com.subdroid.app.ui.*
import com.subdroid.compat.LaunchPlan
import com.subdroid.compat.RuntimeManager
import com.subdroid.compat.WineLauncher
import com.subdroid.core.settings.*
import java.io.File

class SettingsActivity : BaseActivity() {
    private val REQ_PACK = 30
    private lateinit var store: SettingsStore
    private lateinit var s: GameSettings
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SettingsStore(this)
        s = store.load()

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val gp = panel()
        gp.addView(label("DESEMPENHO E VÍDEO", 12f, Theme.CYAN, bold = true))
        gp.addView(choice("Resolução", GameSettings.RESOLUTIONS, GameSettings.RESOLUTIONS.indexOf(s.resolution)) { s = s.copy(resolution = GameSettings.RESOLUTIONS[it]); store.save(s) })
        gp.addView(choice("Limite de FPS", GameSettings.FPS_OPTIONS.map { if (it == 0) "Ilimitado" else "$it FPS" }, GameSettings.FPS_OPTIONS.indexOf(s.fpsLimit)) { s = s.copy(fpsLimit = GameSettings.FPS_OPTIONS[it]); store.save(s) })
        gp.addView(choice("Qualidade gráfica", Quality.values().map { it.label }, s.quality.ordinal) { s = s.copy(quality = Quality.values()[it]); store.save(s) })
        gp.addView(choice("Driver gráfico", GraphicsDriver.values().map { it.label }, s.graphics.ordinal) { s = s.copy(graphics = GraphicsDriver.values()[it]); store.save(s) })
        gp.addView(seek("Escala de renderização", 50, 100, s.scalePercent, "%") { s = s.copy(scalePercent = it); store.save(s) })
        gp.addView(label("Qualidade e FPS são aplicados via DXVK_CONFIG / DXVK_FRAME_RATE (só têm efeito com DXVK instalado no prefixo).", 11f, Theme.DIM))
        col.addView(gp, lp(MATCH, WRAP, 0f, dp(5)))

        val ap = panel()
        ap.addView(label("ÁUDIO", 12f, Theme.CYAN, bold = true))
        ap.addView(choice("Driver de áudio do Wine", AudioDriver.values().map { it.label }, s.audio.ordinal) { s = s.copy(audio = AudioDriver.values()[it]); store.save(s) })
        col.addView(ap, lp(MATCH, WRAP, 0f, dp(5)))

        val rp = panel()
        rp.addView(label("RUNTIME", 12f, Theme.CYAN, bold = true))
        status = label("", 12f, Theme.DIM, mono = true)
        rp.addView(status)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(NeonButton(this, "IMPORTAR PACOTE DE RUNTIME").apply {
            setOnClickListener {
                startActivityForResult(Intent(this@SettingsActivity, FileBrowserActivity::class.java)
                    .putExtra(FileBrowserActivity.EXTRA_MODE, FileBrowserActivity.MODE_FILE)
                    .putExtra(FileBrowserActivity.EXTRA_TITLE, "ESCOLHER PACOTE (.tar.xz)"), REQ_PACK)
            }
        }, lp(WRAP, WRAP, 0f, dp(3)))
        row.addView(NeonButton(this, "CRIAR PREFIXO WINE").apply { setOnClickListener { createPrefix() } }, lp(WRAP, WRAP, 0f, dp(3)))
        rp.addView(row)
        col.addView(rp, lp(MATCH, WRAP, 0f, dp(5)))

        col.addView(label("Controles touch: menu CONTROLES.", 12f, Theme.DIM))
        setContentView(scaffold("CONFIGURAÇÕES", col))
        refreshStatus()
    }

    private fun refreshStatus() {
        val st = RuntimeManager(this).state()
        status.text = "Box64: ${if (st.box64Present) "ok" else "ausente"} | Wine: ${if (st.winePresent) "ok" else "ausente"} | " +
            "Prefixo: ${if (st.prefixReady) "criado" else "não criado"} | Runtime: ${st.manifest?.let { "${it.name} ${it.version} (Wine ${it.wineVersion})" } ?: "não importado"}"
    }

    private fun createPrefix() {
        status.text = "Preparando Box64 e criando prefixo…"
        Thread {
            val launcher = WineLauncher(this, RuntimeManager(this))
            val msg = when (val plan = launcher.prefixInitPlan(s)) {
                is LaunchPlan.Blocked -> plan.reason
                is LaunchPlan.Ready -> {
                    val pid = launcher.spawn(plan.spec)
                    if (pid > 0) "wineboot iniciado (pid $pid). Log: ${plan.spec.logFile.path}" else "Falha ao iniciar (código $pid)."
                }
            }
            runOnUiThread { toast(msg); status.text = msg; status.postDelayed({ refreshStatus() }, 15000) }
        }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_PACK || resultCode != RESULT_OK) return
        val pack = File(data?.getStringExtra(FileBrowserActivity.EXTRA_PATH) ?: return)
        status.text = "Importando ${pack.name}…"
        Thread {
            try {
                RuntimeManager(this).importPack(pack) { msg -> runOnUiThread { status.text = msg } }
                runOnUiThread { refreshStatus() }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Falha na importação: ${e.message}" }
            }
        }.start()
    }

    private fun choice(name: String, options: List<String>, selected: Int, onPick: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(6)) }
        row.addView(label(name, 14f), lp(0, WRAP, 1f))
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, options)
        sp.setSelection(selected.coerceAtLeast(0))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = onPick(pos)
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        row.addView(sp, lp(0, WRAP, 1f))
        return row
    }

    private fun seek(name: String, min: Int, max: Int, value: Int, unit: String, onChange: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(6)) }
        val tv = label("$name: $value$unit", 14f)
        row.addView(tv, lp(0, WRAP, 1f))
        val sb = SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(b: SeekBar?, p: Int, user: Boolean) { tv.text = "$name: ${p + min}$unit"; if (user) onChange(p + min) }
                override fun onStartTrackingTouch(b: SeekBar?) {}
                override fun onStopTrackingTouch(b: SeekBar?) {}
            })
        }
        row.addView(sb, lp(0, WRAP, 1f))
        return row
    }
}
