package no.nodkontakter.audio

enum class SoundSource { CUSTOM, PHONE }
interface PreparedSound {
    fun prepare(onReady: () -> Unit, onError: () -> Unit)
    fun play()
    fun release()
}
fun interface SoundFactory { fun create(source: SoundSource, gain: Float): PreparedSound }
fun interface PlaybackDeadline { fun schedule(delayMillis: Long, callback: () -> Unit): () -> Unit }

/** Platform-independent lifecycle: one fallback, bounded preparation, no playback after stop. */
class RingtonePlaybackController(private val factory: SoundFactory, private val deadline: PlaybackDeadline) {
    private var active = false
    private var generation = 0L
    private var current: PreparedSound? = null
    private var cancelDeadline: (() -> Unit)? = null

    fun start(custom: Boolean, gain: Float, onStarted: () -> Unit, onFallback: () -> Unit, onFailure: () -> Unit) {
        require(gain in 0f..1f)
        stop(); active = true
        fun attempt(source: SoundSource) {
            if (!active) return
            val token = ++generation
            fun failed() {
                if (!active || token != generation) return
                ++generation
                releaseCurrent()
                if (source == SoundSource.CUSTOM) { onFallback(); attempt(SoundSource.PHONE) }
                else { active = false; onFailure() }
            }
            try {
                val sound = factory.create(source, gain); current = sound
                cancelDeadline = deadline.schedule(2500) { failed() }
                sound.prepare(onReady = {
                    if (active && token == generation) {
                        cancelDeadline?.invoke(); cancelDeadline = null
                        try { sound.play(); onStarted() } catch (_: Exception) { failed() }
                    }
                }, onError = { failed() })
            } catch (_: Exception) { failed() }
        }
        attempt(if (custom) SoundSource.CUSTOM else SoundSource.PHONE)
    }
    private fun releaseCurrent() {
        cancelDeadline?.invoke(); cancelDeadline = null
        val previous = current; current = null
        runCatching { previous?.release() }
    }
    fun stop() { active = false; ++generation; releaseCurrent() }
}
