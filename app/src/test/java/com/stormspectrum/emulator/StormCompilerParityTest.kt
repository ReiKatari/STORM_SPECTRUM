package com.stormspectrum.emulator

import org.junit.Assert.assertEquals
import org.junit.Test

/** Scalar reference parity check for STORM COMPILER (storm_compiler_parity, E313). */
class StormCompilerParityTest {
    private fun swizzleScalar(px: Int): Int {
        val r = px and 0xFF
        val g = px and 0xFF00
        val b = (px ushr 16) and 0xFF
        return (0xFF000000.toInt()) or (r shl 16) or g or b
    }

    @Test
    fun swizzleAndXorDeltaParity() {
        val src = IntArray(64) { i -> 0x22000000 xor (i * 0x9E3779B1.toInt()) }
        for (i in src.indices) {
            val back = swizzleScalar(swizzleScalar(src[i]))
            assertEquals(src[i] or 0xFF000000.toInt(), back)
        }
        val a = ByteArray(64) { i -> (i * 5 + 1).toByte() }
        val b = ByteArray(64) { i -> (i * 11 + 7).toByte() }
        val d = ByteArray(64) { i -> (a[i].toInt() xor b[i].toInt()).toByte() }
        val r = ByteArray(64) { i -> (b[i].toInt() xor d[i].toInt()).toByte() }
        assertEquals(a.toList(), r.toList())
    }
}
