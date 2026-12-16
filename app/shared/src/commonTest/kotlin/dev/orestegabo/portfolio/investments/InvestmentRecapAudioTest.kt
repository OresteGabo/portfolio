package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class InvestmentRecapAudioTest {
    @Test
    fun achievementCueChangesOnlyTheAudioAfterItsTimestamp() = runTest {
        val duration = 3_120
        val cueMillis = 1_725
        val neutral = synthesizeRecapSoundtrack(duration, emptyList())
        val celebratory = synthesizeRecapSoundtrack(duration, listOf(cueMillis))
        val repeatedCue = synthesizeRecapSoundtrack(duration, listOf(-1, cueMillis, cueMillis, duration))

        assertEquals(recapFrame(duration), celebratory.size)
        assertEquals(0, celebratory.first().toInt())
        assertEquals(0, celebratory.last().toInt())
        assertTrue(neutral.any { it != 0.toShort() })
        assertTrue(celebratory.maxOf { abs(it.toInt()) } < Short.MAX_VALUE / 2)
        assertContentEquals(
            neutral.copyOfRange(0, recapFrame(cueMillis)),
            celebratory.copyOfRange(0, recapFrame(cueMillis)),
        )
        assertTrue((recapFrame(cueMillis) until celebratory.size).any { neutral[it] != celebratory[it] })
        assertContentEquals(celebratory, repeatedCue)
    }

    @Test
    fun wavePayloadUsesLittleEndianMonoPcmAtTheNativePlaybackRate() {
        val samples = shortArrayOf(0x1234, -2)
        val wave = recapSoundtrackWave(samples)

        assertEquals("RIFF", wave.decodeToString(0, 4))
        assertEquals(40, wave.readInt(4, 4))
        assertEquals("WAVEfmt ", wave.decodeToString(8, 16))
        assertEquals(1, wave.readInt(20, 2))
        assertEquals(1, wave.readInt(22, 2))
        assertEquals(RECAP_SAMPLE_RATE, wave.readInt(24, 4))
        assertEquals(16, wave.readInt(34, 2))
        assertEquals("data", wave.decodeToString(36, 40))
        assertEquals(4, wave.readInt(40, 4))
        assertContentEquals(byteArrayOf(0x34, 0x12, -2, -1), wave.copyOfRange(44, wave.size))
    }

    private fun ByteArray.readInt(offset: Int, bytes: Int): Int =
        (0 until bytes).sumOf { (this[offset + it].toInt() and 0xff) shl (8 * it) }
}
