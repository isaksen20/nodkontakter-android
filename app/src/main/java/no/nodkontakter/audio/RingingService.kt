package no.nodkontakter.audio

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.*
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import no.nodkontakter.EmergencyApplication
import no.nodkontakter.R
import no.nodkontakter.domain.RingingGate
import no.nodkontakter.telecom.SystemStatus
import no.nodkontakter.ui.MainActivity

/** Exists only during a matching incoming call, or a five-second user-triggered test. */
class RingingService : Service() {
    companion object {
        const val TEST = "test"
        const val GENERATION = "generation"
        const val SOUND_CONTACT = "sound_contact"
        private const val CHANNEL = "emergency_playback"
        private const val NOTIFICATION = 1
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: EmergencyRingtonePlayer
    private lateinit var vibration: EmergencyVibrationPlayer
    private lateinit var configuredPlayer: ConfiguredRingtonePlayer
    private var soundContact: String? = null
    private var manager: TelephonyManager? = null
    private var callback: TelephonyCallback? = null
    private var legacy: PhoneStateListener? = null
    private var test = false
    private var started = false
    private var finished = false
    private var generation = -1L
    private val gate = RingingGate()
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { finish("Sikkerhetsstopp ved tidsgrense.") }
    private var wakeLock: PowerManager.WakeLock? = null
    private val app get() = application as EmergencyApplication

    override fun onCreate() { super.onCreate(); player = EmergencyRingtonePlayer(this); vibration = EmergencyVibrationPlayer(this); configuredPlayer = ConfiguredRingtonePlayer(this) }
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A second service start cannot leave the previous caller's sound running.
        if (started || finished) { finish("Ny lydforespørsel: gammel avspilling avsluttet."); return START_NOT_STICKY }
        started = true
        test = intent?.getBooleanExtra(TEST, false) == true
        generation = intent?.getLongExtra(GENERATION, -1) ?: -1
        soundContact = intent?.getStringExtra(SOUND_CONTACT)
        try {
            showNotification()
            app.log("Lydtjenesten er startet; venter på bekreftet telefonstatus.")
            val limit = if (test) 5_000L else 90_000L
            handler.postDelayed(timeout, limit)
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Nodkontakter:ringing").apply { acquire(limit + 1000L) }
            val status = SystemStatus(this)
            if (!test && (generation != app.callGeneration || !status.screeningRole())) {
                finish("Utdatert anropshendelse eller mistet rolle."); return START_NOT_STICKY
            }
            val subscription = status.singleSubscription()
            if (!status.has(Manifest.permission.READ_PHONE_STATE) || subscription == null) {
                finish("Lyd avbrutt: telefonstatus eller entydig SIM mangler."); return START_NOT_STICKY
            }
            manager = getSystemService(TelephonyManager::class.java).createForSubscriptionId(subscription)
            if (!test && getSystemService(AudioManager::class.java).mode == AudioManager.MODE_IN_CALL) {
                finish("Samtale pågår: samtale venter støttes ikke i prototypen."); return START_NOT_STICKY
            }
            registerMonitor()
            scope.launch {
                try {
                    val start = SystemClock.elapsedRealtime()
                    while (isActive && !finished) {
                        if (!status.has(Manifest.permission.READ_PHONE_STATE) || status.singleSubscription() != subscription) {
                            finish("Mistet telefonstatus eller endret SIM."); break
                        }
                        if (!test && (!status.screeningRole() || generation != app.callGeneration || !withTimeout(1000) { app.repository.settings.first() }.enabled)) {
                            finish("Funksjonen slått av, ny samtale eller mistet rolle."); break
                        }
                        @Suppress("DEPRECATION")
                        val state = if (Build.VERSION.SDK_INT >= 31) manager!!.callStateForSubscription else manager!!.callState
                        onState(state)
                        val elapsed = SystemClock.elapsedRealtime() - start
                        if (elapsed >= if (test) 5_000L else 90_000L) {
                            finish("Sikkerhetsstopp ved tidsgrense."); break
                        }
                        if (!test && !gate.hasRung && elapsed >= 5_000L) {
                            finish("Ingen bekreftet ringestatus; ingen lyd startet."); break
                        }
                        delay(500) // Only while handling this call; backup if a callback is lost.
                    }
                } catch (_: TimeoutCancellationException) {
                    finish("Innstillinger utilgjengelige; lyd avsluttet.")
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: SecurityException) {
                    finish("Tilgang til telefonstatus ble trukket tilbake; lyd avsluttet.")
                } catch (_: Exception) {
                    finish("Telefonovervåking feilet; lyd avsluttet.")
                }
            }
        } catch (error: Exception) {
            finish(when {
                Build.VERSION.SDK_INT >= 31 && error is ForegroundServiceStartNotAllowedException ->
                    "Android avviste lydtjenestens foreground-status. Bruk Tillat oppstart ved anrop."
                error is SecurityException -> "Lydtjenesten mangler nødvendig tilgang (SecurityException). Kontroller tillatelser."
                else -> "Lydtjenesten feilet under oppstart eller registrering av telefonstatus."
            })
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun registerMonitor() {
        if (Build.VERSION.SDK_INT >= 31) {
            val listener = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) = onState(state)
            }
            callback = listener
            manager!!.registerTelephonyCallback(mainExecutor, listener)
        } else {
            val listener = object : PhoneStateListener() {
                override fun onCallStateChanged(state: Int, phoneNumber: String?) = onState(state)
            }
            legacy = listener
            manager!!.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        }
    }

    private var playing = false
    private fun onState(state: Int) {
        if (finished) return
        if (test) {
            if (state != TelephonyManager.CALL_STATE_IDLE) { finish("Lydtest stoppet fordi en samtale pågår."); return }
            play()
        } else {
            when(gate.onState(state)) {
                RingingGate.Action.PLAY -> {
                    if (SystemStatus(this).ordinaryRingtoneAudible()) finish("Normal ringelyd brukes.") else play()
                }
                RingingGate.Action.STOP -> finish("Anrop besvart, avsluttet eller status ukjent.")
                RingingGate.Action.WAIT -> Unit
            }
        }
    }
    private fun play() {
        if (playing) return
        playing = true
        val profile = app.audioSettings.snapshot().resolve(soundContact)
        if (profile.vibration) {
            if (vibration.start()) app.log("Vibrering startet; faktisk vibrering må bekreftes på telefonen.")
            else app.log("Vibrering kunne ikke startes; forsøker ringetone likevel.")
        }
        val onStarted = { if (!finished) app.log("Valgt ringetone startet på alarmkanalen."); Unit }
        val onFailure = {
            if (!finished) app.log("Ringetonen kunne ikke spilles av. Vibreringen fortsetter hvis den startet. Kontroller telefonens ringetonevalg.")
            Unit
        }
        if (profile.usesOriginalPlayer) player.start(onStarted, onFailure)
        else configuredPlayer.start(profile, app.audioSettings.file(profile.tone), onStarted,
            { app.log("Egen ringetone feilet; prøver telefonens ringetone med valgt lydstyrke.") }, onFailure)
    }

    private fun showNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, no.nodkontakter.language.text(R.string.message_260), NotificationManager.IMPORTANCE_LOW)
            .apply { setSound(null, null) })
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        // Stop via UI also invalidates pending screening work. No public stop receiver.
        val notification = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if(test) no.nodkontakter.language.text(R.string.message_261) else no.nodkontakter.language.text(R.string.message_262))
            .setContentText(no.nodkontakter.language.text(R.string.message_263)).setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true).build()
        startForeground(NOTIFICATION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    }
    private fun finish(reason: String) {
        if (finished) return
        finished = true
        app.log(reason)
        cleanup()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    @Suppress("DEPRECATION")
    private fun cleanup() {
        handler.removeCallbacks(timeout)
        wakeLock?.let { runCatching { if (it.isHeld) it.release() } }
        wakeLock = null
        vibration.stop()
        player.stop()
        configuredPlayer.stop()
        callback?.let { if (Build.VERSION.SDK_INT >= 31) runCatching { manager?.unregisterTelephonyCallback(it) } }
        legacy?.let { runCatching { manager?.listen(it, PhoneStateListener.LISTEN_NONE) } }
        callback = null; legacy = null
        scope.cancel()
    }
    override fun onDestroy() { finished = true; cleanup(); super.onDestroy() }
    override fun onTaskRemoved(rootIntent: Intent?) { finish("App fjernet fra oppgavelisten; lyd stoppet.") }
}
