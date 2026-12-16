package dev.orestegabo.portfolio.investments

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

internal actual fun preparePlatformRecapSoundtrack(samples: ShortArray): RecapSoundtrackPlayer? {
    val attributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    val format =
        AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(RECAP_SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
    val track =
        AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
            .build()
    var loaded = false
    try {
        if (track.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING) != samples.size) return null
        loaded = true
        return AndroidRecapSoundtrackPlayer(track, samples.size)
    } finally {
        if (!loaded) track.release()
    }
}

private class AndroidRecapSoundtrackPlayer(private val track: AudioTrack, private val frameCount: Int) :
    RecapSoundtrackPlayer {
    private var released = false

    override fun playFrom(positionMillis: Int) {
        if (released) return
        pause()
        val frame = recapFrame(positionMillis.coerceAtLeast(0))
        if (frame in 0 until frameCount && track.setPlaybackHeadPosition(frame) == AudioTrack.SUCCESS) {
            try {
                track.play()
            } catch (_: IllegalStateException) {
                // This track can become unavailable if the system audio route was lost.
            }
        }
    }

    override fun pause() {
        if (!released && track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
    }

    override fun release() {
        if (released) return
        released = true
        track.release()
    }
}
