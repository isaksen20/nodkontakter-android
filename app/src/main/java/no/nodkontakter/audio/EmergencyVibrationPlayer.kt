package no.nodkontakter.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class EmergencyVibrationPlayer(private val context: Context) {
    private var vibrator: Vibrator? = null

    @Suppress("DEPRECATION")
    fun start(): Boolean {
        stop()
        return runCatching {
            val device = if (Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else context.getSystemService(Vibrator::class.java)
            if (device == null || !device.hasVibrator()) return false
            vibrator = device
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 800), 0)
            if (Build.VERSION.SDK_INT >= 33) {
                device.vibrate(effect, VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_ALARM).build())
            } else {
                device.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            }
            true
        }.getOrDefault(false)
    }
    fun stop() {
        val previous = vibrator
        vibrator = null
        runCatching { previous?.cancel() }
    }
}
