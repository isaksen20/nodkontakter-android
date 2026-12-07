package no.nodkontakter.notificationalarms

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.*
import no.nodkontakter.EmergencyApplication

/** Independent of phone calls. Never changes system volume, audio focus, or the call service. */
class NotificationAlarmService : Service() {
    private val app get() = application as EmergencyApplication
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var lock: PowerManager.WakeLock? = null
    private var session: String? = null
    private var testOnly = false
    private val timeout = Runnable {
        val current = app.notificationAlarms.current()
        when (NotificationAlarmTimeout.decide(current, session, testOnly)) {
            AlarmTimeoutAction.IGNORE -> Unit
            AlarmTimeoutAction.PROMOTE_REAL_ALARM -> current.session?.let { NotificationAlarmCommands.start(this, it) }
            AlarmTimeoutAction.STOP_TEST -> current.session?.let { NotificationAlarmCommands.stop(this, it) }
            AlarmTimeoutAction.KEEP_PENDING -> {
                app.notificationAlarms.playback.value = AlarmPlaybackStatus.TIMED_OUT
                stopForeground(STOP_FOREGROUND_DETACH)
                NotificationAlarmNotifications.pending(this, current)
                stopSelf()
            }
        }
    }
    private val prepareTimeout = Runnable { failed() }
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val state = app.notificationAlarms.current()
        if (state.active.isEmpty() || intent?.getStringExtra(NotificationAlarmCommands.SESSION) != state.session) {
            if (session == null) stopSelf(); return START_NOT_STICKY
        }
        if (!state.active.all { it.test } && (!state.enabled || !NotificationAlarmAccess.listener(this))) {
            failed(); return START_NOT_STICKY
        }
        try {
            val restart = (intent?.getBooleanExtra(NotificationAlarmCommands.RESTART, false) == true)
            val promoted = testOnly && state.active.any { !it.test }
            // Foreground status must be established before preparing the audio.
            startForeground(NotificationAlarmNotifications.ID, NotificationAlarmNotifications.build(this, state, true, session != state.session || promoted || restart), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            if (session == state.session && !promoted && !restart) return START_NOT_STICKY
            if (session != state.session || restart) releaseAudio()
            session = state.session; testOnly = state.active.all { it.test }
            handler.removeCallbacks(timeout)
            val duration = if (testOnly) ALARM_TEST_DURATION_MS else ALARM_DURATION_MS
            handler.postDelayed(timeout, duration)
            lock?.let { if (it.isHeld) it.release() }
            lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "EmergencyContacts:notificationAlarm").apply { acquire(duration + 1000) }
            if (player == null) { app.notificationAlarms.playback.value = AlarmPlaybackStatus.STARTING; startAudio() }
        } catch (_: Exception) { failed() }
        return START_NOT_STICKY
    }
    private fun startAudio() {
        val toneType = when {
            RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM) != null -> RingtoneManager.TYPE_ALARM
            RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE) != null -> RingtoneManager.TYPE_RINGTONE
            else -> return failed()
        }
        // Settings URI lets Android use its default-tone cache without broad media-read access.
        val uri = RingtoneManager.getDefaultUri(toneType)
        val sound = MediaPlayer(); player = sound
        sound.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        sound.setDataSource(this, uri); sound.isLooping = true; sound.setVolume(1f, 1f)
        sound.setOnPreparedListener {
            if (player === sound && app.notificationAlarms.current().session == session) {
                handler.removeCallbacks(prepareTimeout)
                runCatching { sound.start() }.onSuccess { app.notificationAlarms.playback.value = AlarmPlaybackStatus.PLAYING }.onFailure { failed() }
            }
        }
        sound.setOnErrorListener { _, _, _ -> if (player === sound) failed(); true }
        handler.postDelayed(prepareTimeout, 8_000); sound.prepareAsync()
    }
    private fun failed() {
        app.notificationAlarms.playback.value = AlarmPlaybackStatus.FAILED
        stopForeground(STOP_FOREGROUND_DETACH)
        NotificationAlarmNotifications.pending(this, app.notificationAlarms.current())
        stopSelf()
    }
    private fun releaseAudio() {
        handler.removeCallbacks(prepareTimeout)
        player?.let { runCatching { it.release() } }; player = null
        lock?.let { runCatching { if (it.isHeld) it.release() } }; lock = null
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null); releaseAudio()
        if ((app.notificationAlarms.current().session == null || app.notificationAlarms.current().session == session) && app.notificationAlarms.playback.value in setOf(AlarmPlaybackStatus.PLAYING, AlarmPlaybackStatus.STARTING)) app.notificationAlarms.playback.value = AlarmPlaybackStatus.IDLE
        super.onDestroy()
    }
}
