package com.subdroid.core.pe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PeAnalyzerTest {

    /** Monta um PE mínimo com uma seção .idata e dois imports. */
    private fun buildPe(plus: Boolean, machine: Int, dll: Boolean = false): File {
        val buf = ByteBuffer.allocate(0x800).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(0, 0x5A4D)
        buf.putInt(0x3C, 0x80)
        val pe = 0x80
        buf.putInt(pe, 0x00004550)
        buf.putShort(pe + 4, machine.toShort())
        buf.putShort(pe + 6, 1)
        buf.putInt(pe + 8, 1_600_000_000)
        val optSize = if (plus) 240 else 224
        buf.putShort(pe + 20, optSize.toShort())
        buf.putShort(pe + 22, (if (dll) 0x2002 else 0x0002).toShort())
        val opt = pe + 24
        buf.putShort(opt, (if (plus) 0x20B else 0x10B).toShort())
        buf.putInt(opt + 16, 0x1000)
        buf.putShort(opt + 68, 2)
        val countOff = if (plus) opt + 108 else opt + 92
        val dirBase = if (plus) opt + 112 else opt + 96
        buf.putInt(countOff, 16)
        buf.putInt(dirBase + 8, 0x2000) // import dir RVA
        buf.putInt(dirBase + 12, 40)
        val sec = opt + optSize
        "\u002eidata".toByteArray().forEachIndexed { i, b -> buf.put(sec + i, b) }
        buf.putInt(sec + 8, 0x200)   // virtual size
        buf.putInt(sec + 12, 0x2000) // VA
        buf.putInt(sec + 16, 0x200)  // raw size
        buf.putInt(sec + 20, 0x400)  // raw offset
        // descritores em 0x400; nomes em 0x480 e 0x490
        buf.putInt(0x400 + 12, 0x2080)
        buf.putInt(0x400 + 16, 0x2100)
        buf.putInt(0x414 + 12, 0x2090)
        buf.putInt(0x414 + 16, 0x2100)
        "KERNEL32.dll".toByteArray().forEachIndexed { i, b -> buf.put(0x480 + i, b) }
        "d3d11.dll".toByteArray().forEachIndexed { i, b -> buf.put(0x490 + i, b) }
        val f = File.createTempFile("pe_test", ".exe")
        f.deleteOnExit()
        f.writeBytes(buf.array())
        return f
    }

    @Test fun parsesPe32Plus() {
        val r = PeAnalyzer.analyze(buildPe(plus = true, machine = 0x8664))
        assertTrue(r.valid)
        assertEquals(PeFormat.PE32_PLUS, r.format)
        assertEquals(PeMachine.AMD64, r.machine)
        assertFalse(r.isDll)
        assertEquals(listOf("KERNEL32.dll", "d3d11.dll"), r.imports.map { it.name })
    }

    @Test fun parsesPe32X86Dll() {
        val r = PeAnalyzer.analyze(buildPe(plus = false, machine = 0x014C, dll = true))
        assertTrue(r.valid)
        assertEquals(PeFormat.PE32, r.format)
        assertEquals(PeMachine.I386, r.machine)
        assertTrue(r.isDll)
        assertEquals(2, r.imports.size)
    }

    @Test fun identifiesArm64() {
        val r = PeAnalyzer.analyze(buildPe(plus = true, machine = 0xAA64))
        assertEquals(PeMachine.ARM64, r.machine)
    }

    @Test fun rejectsGarbage() {
        val f = File.createTempFile("not_pe", ".exe").also { it.deleteOnExit(); it.writeText("isto não é um executável, mas tem mais de 64 bytes de conteúdo para passar do tamanho mínimo") }
        assertFalse(PeAnalyzer.analyze(f).valid)
    }
}
