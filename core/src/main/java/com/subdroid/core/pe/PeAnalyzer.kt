package com.subdroid.core.pe

import java.io.File
import java.io.RandomAccessFile

/** Analisador real de cabeçalhos PE/COFF (EXE e DLL; PE32 e PE32+). */
object PeAnalyzer {

    private class Rd(val raf: RandomAccessFile) {
        val len: Long = raf.length()
        fun bytes(off: Long, n: Int): ByteArray {
            require(off >= 0 && off + n <= len) { "Leitura fora do arquivo (offset $off)" }
            val b = ByteArray(n)
            raf.seek(off)
            raf.readFully(b)
            return b
        }
        fun u8(off: Long): Int = bytes(off, 1)[0].toInt() and 0xFF
        fun u16(off: Long): Int {
            val b = bytes(off, 2)
            return (b[0].toInt() and 0xFF) or ((b[1].toInt() and 0xFF) shl 8)
        }
        fun u32(off: Long): Long {
            val b = bytes(off, 4)
            return (b[0].toLong() and 0xFF) or
                ((b[1].toLong() and 0xFF) shl 8) or
                ((b[2].toLong() and 0xFF) shl 16) or
                ((b[3].toLong() and 0xFF) shl 24)
        }
        fun cstr(off: Long, max: Int = 256): String {
            val sb = StringBuilder()
            var o = off
            while (sb.length < max && o < len) {
                val c = u8(o)
                if (c == 0) break
                sb.append(c.toChar())
                o++
            }
            return sb.toString()
        }
    }

    fun analyze(file: File): PeReport {
        val size = if (file.isFile) file.length() else 0L
        if (!file.isFile) return PeReport.invalid(file.path, 0, "Arquivo inexistente")
        return try {
            RandomAccessFile(file, "r").use { parse(file, Rd(it)) }
        } catch (e: Exception) {
            PeReport.invalid(file.path, size, "Falha ao ler PE: ${e.message}")
        }
    }

    private fun parse(file: File, r: Rd): PeReport {
        val path = file.path
        if (r.len < 0x40) return PeReport.invalid(path, r.len, "Arquivo pequeno demais para ser PE")
        if (r.u16(0) != 0x5A4D) return PeReport.invalid(path, r.len, "Cabeçalho MZ ausente")
        val peOff = r.u32(0x3C)
        if (peOff <= 0 || peOff + 24 > r.len) return PeReport.invalid(path, r.len, "Offset PE inválido")
        if (r.u32(peOff) != 0x00004550L) return PeReport.invalid(path, r.len, "Assinatura PE ausente")

        val machineCode = r.u16(peOff + 4)
        val numSections = r.u16(peOff + 6)
        val timestamp = r.u32(peOff + 8)
        val optSize = r.u16(peOff + 20)
        val characteristics = r.u16(peOff + 22)
        val isDll = (characteristics and 0x2000) != 0

        val opt = peOff + 24
        if (optSize < 96) return PeReport.invalid(path, r.len, "Cabeçalho opcional ausente ou truncado")
        val magic = r.u16(opt)
        val format = when (magic) {
            0x10B -> PeFormat.PE32
            0x20B -> PeFormat.PE32_PLUS
            else -> return PeReport.invalid(path, r.len, "Magic opcional desconhecido: 0x${magic.toString(16)}")
        }
        val plus = format == PeFormat.PE32_PLUS
        val entry = r.u32(opt + 16)
        val subsystem = r.u16(opt + 68)
        val dirCountOff = if (plus) opt + 108 else opt + 92
        val dirBase = if (plus) opt + 112 else opt + 96
        val declaredDirs = if (dirCountOff + 4 <= opt + optSize) r.u32(dirCountOff).toInt() else 0
        val nDirs = declaredDirs.coerceIn(0, 16)

        fun dir(i: Int): Pair<Long, Long> {
            if (i >= nDirs) return Pair(0L, 0L)
            val o = dirBase + i * 8L
            if (o + 8 > opt + optSize) return Pair(0L, 0L)
            return Pair(r.u32(o), r.u32(o + 4))
        }

        // Seções
        val secTable = opt + optSize
        val sections = ArrayList<PeSection>()
        for (i in 0 until minOf(numSections, 96)) {
            val o = secTable + i * 40L
            if (o + 40 > r.len) break
            sections += PeSection(
                name = String(r.bytes(o, 8), Charsets.ISO_8859_1).trimEnd('\u0000'),
                virtualSize = r.u32(o + 8),
                virtualAddress = r.u32(o + 12),
                rawSize = r.u32(o + 16),
                rawOffset = r.u32(o + 20),
            )
        }

        fun rvaToOffset(rva: Long): Long? {
            for (s in sections) {
                val span = maxOf(s.virtualSize, s.rawSize)
                if (rva >= s.virtualAddress && rva < s.virtualAddress + span) {
                    return rva - s.virtualAddress + s.rawOffset
                }
            }
            if (sections.isEmpty() || rva < sections.minOf { it.virtualAddress }) return rva
            return null
        }

        val imports = ArrayList<ImportedDll>()
        try {
            val impRva = dir(1).first
            val base = if (impRva != 0L) rvaToOffset(impRva) else null
            if (base != null) {
                for (i in 0 until 1024) {
                    val d = base + i * 20L
                    if (d + 20 > r.len) break
                    val nameRva = r.u32(d + 12)
                    val firstThunk = r.u32(d + 16)
                    if (nameRva == 0L && firstThunk == 0L) break
                    val nameOff = rvaToOffset(nameRva) ?: continue
                    imports += ImportedDll(r.cstr(nameOff), false)
                }
            }
            val delayRva = dir(13).first
            val dbase = if (delayRva != 0L) rvaToOffset(delayRva) else null
            if (dbase != null) {
                for (i in 0 until 1024) {
                    val d = dbase + i * 32L
                    if (d + 32 > r.len) break
                    val attrs = r.u32(d)
                    val nameRva = r.u32(d + 4)
                    if (attrs == 0L && nameRva == 0L) break
                    if ((attrs and 1L) == 0L) continue // formato antigo baseado em VA; ignorado
                    val nameOff = rvaToOffset(nameRva) ?: continue
                    imports += ImportedDll(r.cstr(nameOff), true)
                }
            }
        } catch (_: Exception) {
            // Tabela de imports corrompida: devolve o que foi lido até aqui.
        }

        return PeReport(
            path = path, fileSize = r.len, valid = true, error = null,
            format = format, machine = PeMachine.fromCode(machineCode), machineCode = machineCode,
            isDll = isDll, isManaged = dir(14).first != 0L, subsystem = subsystem,
            entryPointRva = entry, timestamp = timestamp,
            sections = sections, imports = imports.distinctBy { it.name.lowercase() + it.delayLoaded },
        )
    }
}
