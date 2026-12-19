package com.subdroid.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import com.subdroid.app.ui.BaseActivity
import java.io.File

/** Converte o URI de árvore do seletor do sistema (SAF) num caminho real, quando possível. */
fun treeUriToPath(uri: Uri): String? = try {
    val docId = DocumentsContract.getTreeDocumentId(uri)           // ex.: "primary:Games/Subnautica"
    val vol = docId.substringBefore(':')
    val rel = docId.substringAfter(':', "")
    val base = if (vol == "primary") Environment.getExternalStorageDirectory().path else "/storage/$vol"
    val f = if (rel.isEmpty()) File(base) else File(base, rel)
    if (f.isDirectory) f.path else null
} catch (_: Exception) { null }

fun BaseActivity.ensureStoragePermission() {
    val perms = arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
    if (perms.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) requestPermissions(perms, 99)
}

/** Abre o gerenciador de arquivos do celular para escolher uma pasta. */
fun BaseActivity.pickFolderSystem(request: Int) {
    ensureStoragePermission()
    try {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), request)
    } catch (e: Exception) {
        pickFolderInternal(request)
    }
}

/** Navegador interno do SubDroid (alternativa se o seletor do sistema não existir). */
fun BaseActivity.pickFolderInternal(request: Int) {
    startActivityForResult(Intent(this, FileBrowserActivity::class.java)
        .putExtra(FileBrowserActivity.EXTRA_MODE, FileBrowserActivity.MODE_FOLDER)
        .putExtra(FileBrowserActivity.EXTRA_TITLE, "SELECIONAR PASTA DO JOGO"), request)
}

/** Caminho da pasta escolhida (seletor do sistema ou interno); null se cancelado/inacessível. */
fun BaseActivity.folderFromResult(resultCode: Int, data: Intent?): String? {
    if (resultCode != android.app.Activity.RESULT_OK || data == null) return null
    data.data?.let { uri ->
        val p = treeUriToPath(uri)
        if (p == null) toast("Não consegui acessar essa pasta como caminho. Escolha uma pasta no armazenamento interno/SD.")
        return p
    }
    return data.getStringExtra(FileBrowserActivity.EXTRA_PATH)
}
