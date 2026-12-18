package com.subdroid.app

import android.os.Bundle
import com.subdroid.app.ui.*
import com.subdroid.core.pe.PeAnalyzer
import com.subdroid.core.pe.PeReportFormatter
import java.io.File

class ReportActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val file = File(intent.getStringExtra("file") ?: "")
        val text = PeReportFormatter.format(PeAnalyzer.analyze(file), intent.getStringExtra("root")?.let { File(it) })
        val body = panel().apply { addView(label(text, 13f, Theme.TEXT, mono = true)) }
        val save = NeonButton(this, "SALVAR RELATÓRIO").apply {
            setOnClickListener {
                val dir = getExternalFilesDir("reports") ?: filesDir
                dir.mkdirs()
                val out = File(dir, file.name + ".report.txt")
                out.writeText(text)
                toast("Salvo em ${out.absolutePath}")
            }
        }
        setContentView(scaffold("RELATÓRIO PE — ${file.name}", body, save))
    }
}
