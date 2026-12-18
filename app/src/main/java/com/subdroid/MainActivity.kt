package com.subdroid

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.subdroid.core.compatibility.LaunchResult
import com.subdroid.core.compatibility.NoCompatibilityLayer
import com.subdroid.core.game_detector.GameDetector
import com.subdroid.core.game_launcher.GameLauncher
import com.subdroid.core.settings.SettingsStore

class MainActivity : ComponentActivity() {

    private lateinit var settings: SettingsStore
    private lateinit var statusView: TextView
    private val compat = NoCompatibilityLayer()

    private val pickFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        contentResolver.takePersistableUriPermission(uri, flags)
        settings.gameTreeUri = uri
        refreshStatus()
        showReport(GameDetector.analyze(this, uri).toText())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = SettingsStore(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#0A1A2F"))
            setPadding(48, 48, 48, 48)
        }

        root.addView(TextView(this).apply {
            text = "SUBDROID"
            textSize = 36f
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
        })

        statusView = TextView(this).apply {
            setTextColor(Color.parseColor("#8FB8D0"))
            gravity = Gravity.CENTER
            textSize = 14f
        }
        root.addView(statusView)

        val actions = listOf(
            "INICIAR JOGO" to { startGame() },
            "SELECIONAR JOGO" to { pickFolder.launch(settings.gameTreeUri) },
            "CONFIGURAÇÕES" to { showSettings() },
            "CONTROLES" to { notImplemented("Controles touchscreen") },
            "IDIOMAS" to { notImplemented("Sistema de idiomas") },
            "GERENCIADOR DE ARQUIVOS" to { notImplemented("Gerenciador de arquivos") },
            "SOBRE" to { showAbout() }
        )
        actions.forEach { (label, action) ->
            root.addView(Button(this).apply {
                text = label
                setTextColor(Color.parseColor("#00E5FF"))
                setBackgroundColor(Color.parseColor("#112A44"))
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            })
        }

        setContentView(root)
        refreshStatus()
    }

    private fun refreshStatus() {
        val uri = settings.gameTreeUri
        statusView.text = if (uri == null) "Nenhum jogo selecionado" else "Pasta selecionada: ${uri.lastPathSegment}"
    }

    private fun startGame() {
        val uri = settings.gameTreeUri
        if (uri == null) {
            toast("Selecione a pasta do jogo primeiro.")
            return
        }
        val report = GameDetector.analyze(this, uri)
        val result = GameLauncher(compat).start(report)
        when (result) {
            is LaunchResult.Started -> toast("Jogo iniciado.")
            is LaunchResult.Failed -> AlertDialog.Builder(this)
                .setTitle("Não foi possível iniciar")
                .setMessage(result.reason)
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun showSettings() {
        val text = "Resolução salva: ${settings.resolution}\n" +
            "FPS salvo: ${settings.fps}\n" +
            "Qualidade salva: ${settings.quality}\n\n" +
            "Estas opções só terão efeito quando a camada de compatibilidade aplicá-las. " +
            "Nesta versão nenhuma camada está integrada, então nada é aplicado ainda."
        showReport(text, "CONFIGURAÇÕES")
    }

    private fun showAbout() {
        showReport(
            "SubDroid 0.1.0\nLauncher para testar a instalação de PC do Subnautica com camada de compatibilidade.\n\n" +
            "Não inclui arquivos do jogo nem conversão de executáveis.",
            "SOBRE"
        )
    }

    private fun notImplemented(feature: String) {
        showReport("$feature ainda não está implementado nesta versão.", "Em desenvolvimento")
    }

    private fun showReport(text: String, title: String = "Análise da instalação") {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(text)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
