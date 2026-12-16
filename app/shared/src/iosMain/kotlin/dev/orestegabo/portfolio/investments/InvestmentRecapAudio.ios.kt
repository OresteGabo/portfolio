@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.orestegabo.portfolio.investments

import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient

internal actual fun preparePlatformRecapSoundtrack(samples: ShortArray): RecapSoundtrackPlayer? {
    // The ambient category is scoped to the app. It mixes with other audio and follows Silent mode.
    if (!AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, error = null)) return null
    val wave = recapSoundtrackWave(samples)
    val player =
        try {
            AVAudioPlayer(data = wave.toData(), error = null)
        } finally {
            wave.fill(0)
        }
    if (!player.prepareToPlay()) return null
    return IosRecapSoundtrackPlayer(player)
}

private class IosRecapSoundtrackPlayer(private var player: AVAudioPlayer?) : RecapSoundtrackPlayer {
    override fun playFrom(positionMillis: Int) {
        val audio = player ?: return
        val position = positionMillis.coerceAtLeast(0) / 1_000.0
        if (position >= audio.duration) return
        audio.currentTime = position
        audio.play()
    }

    override fun pause() {
        player?.pause()
    }

    override fun release() {
        val audio = player
        player = null
        audio?.stop()
    }
}
