package dev.orestegabo.portfolio.investments

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Playback methods are owned by the UI thread. A film can still play if native audio is unavailable. */
internal interface RecapSoundtrackPlayer {
    fun playFrom(positionMillis: Int)

    fun pause()

    fun release()
}

internal const val RECAP_SAMPLE_RATE = 24_000

// A two-minute ceiling keeps a single soundtrack's PCM under 6 MB even if a future recap has many scenes.
private const val MAX_RECAP_AUDIO_MILLIS = 120_000
private const val BEAT_MILLIS = 625
private const val ANGLE_PER_HZ = 2 * PI / RECAP_SAMPLE_RATE

internal suspend fun createRecapSoundtrack(
    durationMillis: Int,
    achievementCuesMillis: List<Int>,
): RecapSoundtrackPlayer? {
    if (durationMillis !in 1..MAX_RECAP_AUDIO_MILLIS) return null
    var prepared: RecapSoundtrackPlayer? = null
    var delivered = false
    try {
        withContext(Dispatchers.Default) {
            val samples = synthesizeRecapSoundtrack(durationMillis, achievementCuesMillis)
            try {
                prepared = preparePlatformRecapSoundtrack(samples)
            } finally {
                samples.fill(0)
            }
        }
        delivered = true
        return prepared
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return null
    } finally {
        // withContext can reject a completed return on cancellation. Keep ownership until it reaches the caller.
        if (!delivered) prepared?.release()
    }
}

internal expect fun preparePlatformRecapSoundtrack(samples: ShortArray): RecapSoundtrackPlayer?

internal suspend fun synthesizeRecapSoundtrack(durationMillis: Int, achievementCuesMillis: List<Int>): ShortArray {
    require(durationMillis in 1..MAX_RECAP_AUDIO_MILLIS)
    val context = currentCoroutineContext()
    val mix = FloatArray(recapFrame(durationMillis))
    val chords =
        listOf(
            intArrayOf(50, 57, 61, 64),
            intArrayOf(45, 57, 59, 64),
            intArrayOf(47, 54, 57, 62),
            intArrayOf(43, 55, 59, 66),
        )
    val motif = intArrayOf(69, 76, 73, 71, 66, 73, 71, 74)
    val measureMillis = 4 * BEAT_MILLIS
    for (start in 0 until durationMillis step measureMillis) {
        context.ensureActive()
        val index = start / measureMillis
        val chord = chords[index % chords.size]
        chord.forEach { note -> mix.addNote(start, measureMillis + 280, note, .024, 320, 750) }
        mix.addNote(start + BEAT_MILLIS / 2, 1_040, motif[index % motif.size], .074, 16, 970)
        mix.addNote(start + 2 * BEAT_MILLIS, 1_120, motif[(index + 2) % motif.size], .062, 18, 1_060)
        mix.addNote(start + 2 * BEAT_MILLIS + 220, 820, motif[(index + 2) % motif.size], .022, 26, 740)
    }
    achievementCuesMillis
        .asSequence()
        .filter { it in 0 until durationMillis }
        .distinct()
        .forEach { cue ->
            context.ensureActive()
            listOf(74, 78, 81).forEachIndexed { index, note ->
                mix.addNote(cue + 95 * index, 1_040, note, .098, 12, 980)
            }
        }

    val fadeIn = recapFrame(250)
    val fadeOut = recapFrame(700)
    return ShortArray(mix.size) { frame ->
        if (frame % RECAP_SAMPLE_RATE == 0) context.ensureActive()
        val envelope = minOf(frame.toDouble() / fadeIn, (mix.lastIndex - frame).toDouble() / fadeOut, 1.0)
        (mix[frame] * envelope * Short.MAX_VALUE)
            .roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}

internal fun recapFrame(millis: Int): Int = (millis.toLong() * RECAP_SAMPLE_RATE / 1_000).toInt()

private fun FloatArray.addNote(
    startMillis: Int,
    durationMillis: Int,
    midiNote: Int,
    gain: Double,
    attackMillis: Int,
    releaseMillis: Int,
) {
    val start = recapFrame(startMillis)
    val duration = recapFrame(durationMillis)
    val attack = recapFrame(attackMillis)
    val release = recapFrame(releaseMillis)
    val pitch = 440.0 * 2.0.pow((midiNote - 69) / 12.0)
    val phaseStep = pitch * ANGLE_PER_HZ
    for (frame in 0 until minOf(duration, size - start)) {
        val envelope = minOf(frame.toDouble() / attack, (duration - frame).toDouble() / release, 1.0)
        val phase = phaseStep * frame
        val tone = (sin(phase) + .21 * sin(2 * phase) + .07 * sin(3 * phase)) / 1.28
        this[start + frame] += (gain * envelope * envelope * tone).toFloat()
    }
}

/** Little-endian PCM WAV for the iOS player. Its format is fixed to mono and sixteen bits per sample. */
internal fun recapSoundtrackWave(samples: ShortArray): ByteArray {
    val headerBytes = 44
    val dataBytes = samples.size * 2
    val wave = ByteArray(headerBytes + dataBytes)
    fun writeInt(offset: Int, value: Int, width: Int = 4) {
        for (byte in 0 until width) wave[offset + byte] = (value ushr (8 * byte)).toByte()
    }
    "RIFF".encodeToByteArray().copyInto(wave)
    writeInt(4, wave.size - 8)
    "WAVEfmt ".encodeToByteArray().copyInto(wave, 8)
    writeInt(16, 16)
    writeInt(20, 1, 2)
    writeInt(22, 1, 2)
    writeInt(24, RECAP_SAMPLE_RATE)
    writeInt(28, RECAP_SAMPLE_RATE * 2)
    writeInt(32, 2, 2)
    writeInt(34, 16, 2)
    "data".encodeToByteArray().copyInto(wave, 36)
    writeInt(40, dataBytes)
    samples.forEachIndexed { index, value -> writeInt(headerBytes + index * 2, value.toInt(), 2) }
    return wave
}
