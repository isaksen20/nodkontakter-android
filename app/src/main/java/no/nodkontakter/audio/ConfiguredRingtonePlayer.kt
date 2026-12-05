package no.nodkontakter.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import no.nodkontakter.domain.AudioProfile
import java.io.File

/** Optional custom tone/gain. Default settings still use the original ringtone player. */
class ConfiguredRingtonePlayer(private val context: Context) {
    private var file: File? = null
    private val handler = Handler(Looper.getMainLooper())
    private val controller = RingtonePlaybackController(SoundFactory { source, gain ->
        val player = MediaPlayer()
        object : PreparedSound {
            override fun prepare(onReady: () -> Unit, onError: () -> Unit) {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                if (source == SoundSource.CUSTOM) player.setDataSource(requireNotNull(file).path)
                else player.setDataSource(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
                player.isLooping = true
                player.setVolume(gain, gain)
                player.setOnPreparedListener { onReady() }
                player.setOnErrorListener { _, _, _ -> onError(); true }
                player.prepareAsync()
            }
            override fun play() = player.start()
            override fun release() = player.release()
        }
    }, PlaybackDeadline { delay, callback ->
        val runnable = Runnable { callback() }
        handler.postDelayed(runnable, delay)
        val cancel: () -> Unit = { handler.removeCallbacks(runnable) }
        cancel
    })
    fun start(profile: AudioProfile, customFile: File?, onStarted: () -> Unit, onFallback: () -> Unit, onFailure: () -> Unit) {
        controller.stop(); file = customFile
        controller.start(customFile != null, profile.gain, onStarted, onFallback, onFailure)
    }
    fun stop() { controller.stop(); file = null }
}
