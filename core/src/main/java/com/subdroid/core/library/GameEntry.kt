package com.subdroid.core.library

import com.subdroid.core.pe.PeReport
import java.io.File

data class GameEntry(
    val name: String,
    val folder: File,
    val mainExe: File?,
    val report: PeReport?,
    val sizeBytes: Long,
    val cover: File?,
) {
    val archLabel: String
        get() = report?.takeIf { it.valid }?.let { "${it.format.label} · ${it.machine.label}" } ?: "desconhecida"
}
