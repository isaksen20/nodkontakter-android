package no.nodkontakter.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager

class EmergencyRingtonePlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    fun start(onStarted: () -> Unit, onFailure: () -> Unit) {
        stop()
        val current = MediaPlayer()
        player = current
        try {
            current.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            current.setDataSource(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
            current.isLooping = true
            current.setVolume(1f, 1f) // Player gain only. System alarm volume is never changed.
            current.setOnPreparedListener {
                if (player === it) {
                    try { it.start(); onStarted() } catch (_: Exception) { stop(); onFailure() }
                }
            }
            current.setOnErrorListener { source, _, _ ->
                if (player === source) { stop(); onFailure() }
                true
            }
            current.prepareAsync()
        } catch (_: Exception) { stop(); onFailure() }
    }
    fun stop() {
        val previous = player
        player = null
        runCatching { previous?.release() }
    }
}
