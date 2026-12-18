package com.subdroid.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.subdroid.app.ui.*
import java.io.File

/** Gerenciador de arquivos próprio: seleciona pastas (jogos) ou arquivos (runtime) e abre relatórios PE. */
class FileBrowserActivity : BaseActivity() {
    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_TITLE = "title"
        const val EXTRA_PATH = "path"
        const val MODE_FOLDER = "folder"
        const val MODE_FILE = "file"
        const val MODE_BROWSE = "browse"
    }

    private lateinit var mode: String
    private lateinit var current: File
    private lateinit var pathView: TextView
    private val entries = ArrayList<File>()
    private val labels = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_BROWSE
        current = Environment.getExternalStorageDirectory()
        requestStorage()

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pathView = label("", 13f, Theme.DIM, mono = true)
        col.addView(pathView, lp(MATCH, WRAP, 0f, dp(4)))

        adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(if (entries[position].isDirectory) Theme.CYAN else Theme.TEXT)
                v.typeface = Typeface.MONOSPACE
                v.textSize = 15f
                return v
            }
        }
        val list = ListView(this).apply {
            this.adapter = this@FileBrowserActivity.adapter
            divider = null
            background = panelBg(this@FileBrowserActivity)
            setOnItemClickListener { _, _, pos, _ -> onEntry(entries[pos]) }
        }
        col.addView(list, lp(MATCH, dp(280)))

        val buttons = ArrayList<View>()
        buttons += NeonButton(this, "ARMAZENAMENTO").apply { setOnClickListener { go(Environment.getExternalStorageDirectory()) } }
        buttons += NeonButton(this, "SUBIR").apply { setOnClickListener { current.parentFile?.let { go(it) } } }
        if (mode == MODE_FOLDER) {
            buttons += NeonButton(this, "SELECIONAR ESTA PASTA").apply {
                setOnClickListener {
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_PATH, current.absolutePath))
                    finish()
                }
            }
        }
        setContentView(scaffold(intent.getStringExtra(EXTRA_TITLE) ?: "ARQUIVOS", col, *buttons.toTypedArray()))
        go(current)
    }

    private fun requestStorage() {
        val perms = arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        if (perms.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) requestPermissions(perms, 1)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        go(current)
    }

    private fun go(dir: File) {
        current = dir
        pathView.text = dir.absolutePath
        entries.clear(); labels.clear()
        val list = dir.listFiles()
        if (list == null) {
            labels += "(sem acesso a esta pasta — conceda a permissão de armazenamento)"
            entries += dir
        } else {
            list.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })).forEach {
                entries += it
                labels += if (it.isDirectory) "[ ${it.name} ]" else "${it.name}   (${formatSize(it.length())})"
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun formatSize(b: Long) = com.subdroid.core.library.GameScanner.humanSize(b)

    private fun onEntry(f: File) {
        when {
            f.isDirectory -> go(f)
            mode == MODE_FILE -> {
                setResult(RESULT_OK, Intent().putExtra(EXTRA_PATH, f.absolutePath)); finish()
            }
            mode == MODE_BROWSE && (f.name.endsWith(".exe", true) || f.name.endsWith(".dll", true)) ->
                startActivity(Intent(this, ReportActivity::class.java).putExtra("file", f.absolutePath))
            else -> toast(f.name)
        }
    }
}
