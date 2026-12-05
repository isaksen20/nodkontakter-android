package no.nodkontakter.telecom

import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import java.security.MessageDigest
import java.time.ZonedDateTime
import android.content.Intent
import android.telecom.Call
import android.telecom.CallScreeningService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import no.nodkontakter.EmergencyApplication
import no.nodkontakter.audio.RingingService
import no.nodkontakter.domain.*

class IncomingCallScreeningService : CallScreeningService() {
    // stopService matches the explicit component, not Intent object identity (lint false positive).
    @SuppressLint("ImplicitSamInstance")
    override fun onScreenCall(details: Call.Details) {
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) return
        // Respond before storage, logging or playback: all calls pass unchanged.
        respondToCall(details, CallResponse.Builder().setDisallowCall(false).setRejectCall(false)
            .setSilenceCall(false).setSkipCallLog(false).setSkipNotification(false).build())
        val app = application as EmergencyApplication
        val number = details.handle?.takeIf { it.scheme == "tel" }?.schemeSpecificPart
        val elapsed = SystemClock.elapsedRealtime()
        val time = ZonedDateTime.now()
        val normalized = number?.let { PhoneNumberNormalizer().normalize(it, "NO") } ?: number
        val eventId = if (details.creationTimeMillis > 0 && normalized != null) {
            MessageDigest.getInstance("SHA-256").digest("$normalized/${details.creationTimeMillis}".toByteArray())
                .joinToString("") { "%02x".format(it) }
        } else null
        if (!app.callEvents.accept(eventId, elapsed)) { app.log("Duplikat av samme anrop ignorert."); return }
        val generation = app.newCall()
        stopService(Intent(this, RingingService::class.java))
        app.scope.launch {
            try {
                withTimeout(2500) {
                    val settings = app.repository.settings.first()
                    val status = SystemStatus(this@IncomingCallScreeningService)
                    val boot = if (settings.rules.usesLegacyDefaults) -1 else runCatching {
                        Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)
                    }.getOrDefault(-1)
                    val decision = app.repository.evaluate(settings, number, status.ordinaryRingtoneAudible(),
                        CallEvent(eventId, elapsed, time, boot))
                    app.log(when(decision) {
                        RuleDecision.DISABLED -> "Anrop: funksjonen er slått av."
                        RuleDecision.UNKNOWN_NUMBER -> "Anrop: nummer kan ikke identifiseres."
                        RuleDecision.NOT_SELECTED -> "Anrop: ingen valgt nødkontakt."
                        RuleDecision.NORMAL_RINGING -> "Nødkontakt: normal ringelyd brukes."
                        RuleDecision.ALERT -> "Nødkontakt: forsøker alarmlyd."
                        RuleDecision.CONTACT_DISABLED -> "Nødkontakten er satt på pause."
                        RuleDecision.QUIET -> "Stilleperiode: ingen ekstra ringelyd."
                        RuleDecision.FIRST_CALL -> "Første anrop registrert; venter på et nytt anrop innen valgt intervall."
                        RuleDecision.DUPLICATE -> "Duplikat av samme anrop ignorert."
                        RuleDecision.UNIDENTIFIABLE_CALL -> "Gjentaksregel: Android ga ingen entydig anropsidentitet; ingen ekstra lyd."
                    })
                    if (decision != RuleDecision.ALERT || generation != app.callGeneration) return@withTimeout
                    if (!status.screeningRole() || status.singleSubscription() == null) {
                        app.repository.log("Alarmlyd avbrutt: mangler rolle, telefonstatus eller entydig SIM.")
                        return@withTimeout
                    }
                    app.log(if (status.backgroundStartExempt()) "Lydtjeneste: starter med batteriunntak." else "Lydtjeneste: batteriunntak mangler; bakgrunnsstart kan avvises.")
                    startForegroundService(Intent(this@IncomingCallScreeningService, RingingService::class.java)
                        .putExtra(RingingService.GENERATION, generation)
                        .putExtra(RingingService.SOUND_CONTACT, number?.let { PhoneNumberNormalizer().normalize(it, settings.region) }))
                }
            } catch (_: TimeoutCancellationException) {
                app.log("Anropsbehandling tok for lang tid; lydtjenesten ble ikke startet.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                app.log(when {
                    Build.VERSION.SDK_INT >= 31 && error is ForegroundServiceStartNotAllowedException ->
                        "Android avviste bakgrunnsstart (ForegroundServiceStartNotAllowedException). Bruk knappen Tillat oppstart ved anrop."
                    error is SecurityException -> "Android avviste tilgang ved anropsbehandling (SecurityException). Kontroller tillatelser."
                    error is IllegalStateException -> "Android avviste tjenestestart (IllegalStateException). Kontroller bakgrunnsaktivitet."
                    else -> "Anropsbehandling feilet før lydoppstart. Kontroller oppsettet og prøv igjen."
                })
            }
        }
    }
}
