package no.nodkontakter.notificationalarms

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import no.nodkontakter.audio.*
import java.io.File

/** Uses the unchanged, tested lifecycle controller, with PHONE resolved to the phone alarm. */
class NotificationAlarmSoundPlayer(context: Context, private val isCurrent: () -> Boolean) {
    private var customFile: File? = null
    private val handler = Handler(Looper.getMainLooper())
    private val controller = RingtonePlaybackController(SoundFactory { source, gain ->
        val player = MediaPlayer()
        object : PreparedSound {
            override fun prepare(onReady: () -> Unit, onError: () -> Unit) {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                if (source == SoundSource.CUSTOM) player.setDataSource(requireNotNull(customFile).path)
                else {
                    val type = when {
                        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM) != null -> RingtoneManager.TYPE_ALARM
                        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE) != null -> RingtoneManager.TYPE_RINGTONE
                        else -> error("No phone alarm tone")
                    }
                    player.setDataSource(context, RingtoneManager.getDefaultUri(type))
                }
                player.isLooping = true; player.setVolume(gain, gain)
                player.setOnPreparedListener { onReady() }
                player.setOnErrorListener { _, _, _ -> onError(); true }
                player.prepareAsync()
            }
            override fun play() { check(isCurrent()); player.start() }
            override fun release() = player.release()
        }
    }, PlaybackDeadline { delay, callback ->
        val runnable = Runnable { callback() }; handler.postDelayed(runnable, delay)
        val cancel: () -> Unit = { handler.removeCallbacks(runnable) }; cancel
    })
    fun start(audio: NotificationAlarmAudio, file: File?, onStarted: () -> Unit, onFallback: () -> Unit, onFailure: () -> Unit) {
        customFile = file
        controller.start(audio.fileName != null, audio.gain, onStarted, onFallback, onFailure)
    }
    fun stop() { controller.stop(); customFile = null }
}
