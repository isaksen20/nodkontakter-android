package no.nodkontakter.audio

import org.junit.Assert.*
import org.junit.Test

class RingtonePlaybackControllerTest {
    private class FakeSound : PreparedSound {
        lateinit var ready: () -> Unit
        lateinit var error: () -> Unit
        var plays = 0; var releases = 0; var throwOnPlay = false
        override fun prepare(onReady: () -> Unit, onError: () -> Unit) { ready = onReady; error = onError }
        override fun play() { if (throwOnPlay) throw IllegalStateException("Decoder failed"); plays++ }
        override fun release() { releases++ }
    }
    private class Fixture {
        val sounds = mutableListOf<FakeSound>()
        val attempts = mutableListOf<Pair<SoundSource, Float>>()
        val timers = mutableListOf<Pair<() -> Unit, BooleanArray>>()
        var started = 0; var fallback = 0; var failure = 0
        val controller = RingtonePlaybackController(SoundFactory { source, gain ->
            attempts += source to gain
            FakeSound().also { sounds += it }
        }, PlaybackDeadline { _, callback ->
            val cancelled = booleanArrayOf(false); timers += callback to cancelled
            val cancel: () -> Unit = { cancelled[0] = true }; cancel
        })
        fun start(custom: Boolean = true, gain: Float = 1f) = controller.start(custom, gain, { started++ }, { fallback++ }, { failure++ })
        fun fireTimer(index: Int) { timers[index].let { if (!it.second[0]) it.first() } }
    }
    @Test fun `custom audio starts only after preparation`() {
        val f = Fixture(); f.start()
        assertEquals(0, f.sounds.single().plays)
        f.sounds.single().ready()
        assertEquals(1, f.started); assertEquals(1, f.sounds.single().plays)
    }
    @Test fun `failed custom tone falls back to phone with exactly the chosen gain`() {
        val f = Fixture(); f.start(gain = 0.35f); f.sounds[0].error()
        assertEquals(listOf(SoundSource.CUSTOM to 0.35f, SoundSource.PHONE to 0.35f), f.attempts)
        assertEquals(1, f.fallback); assertEquals(1, f.sounds[0].releases)
        f.sounds[1].ready(); assertEquals(1, f.started)
    }
    @Test fun `failed phone fallback cannot loop indefinitely`() {
        val f = Fixture(); f.start(); f.sounds[0].error(); f.sounds[1].error(); f.sounds[1].error()
        assertEquals(2, f.attempts.size); assertEquals(1, f.failure)
    }
    @Test fun `stop cancels preparation and ignores a late ready callback`() {
        val f = Fixture(); f.start(); f.controller.stop(); f.sounds[0].ready(); f.sounds[0].error(); f.fireTimer(0)
        assertEquals(0, f.started); assertEquals(0, f.sounds[0].plays)
        assertEquals(1, f.attempts.size); assertEquals(1, f.sounds[0].releases)
    }
    @Test fun `stopping during fallback also prevents late playback`() {
        val f = Fixture(); f.start(); f.sounds[0].error(); f.controller.stop(); f.sounds[1].ready()
        assertEquals(0, f.started); assertEquals(1, f.sounds[1].releases)
    }
    @Test fun `timeout falls back once then terminates a stuck phone preparation`() {
        val f = Fixture(); f.start(); f.fireTimer(0); f.fireTimer(1)
        assertEquals(1, f.fallback); assertEquals(1, f.failure); assertEquals(2, f.attempts.size)
    }
    @Test fun `preparation deadline cannot terminate an already playing tone`() {
        val f = Fixture(); f.start(); f.sounds[0].ready(); f.fireTimer(0)
        assertEquals(1, f.attempts.size); assertEquals(0, f.failure)
    }
    @Test fun `starting a new session releases the previous one and ignores old callbacks`() {
        val f = Fixture(); f.start(); val old = f.sounds[0]; f.start(custom = false, gain = 0.5f)
        old.ready(); old.error(); f.sounds[1].ready()
        assertEquals(0, old.plays); assertEquals(1, old.releases); assertEquals(1, f.started)
    }
    @Test fun `zero gain is retained on fallback rather than reset to full volume`() {
        val f = Fixture(); f.start(gain = 0f); f.sounds[0].error()
        assertEquals(0f, f.attempts.last().second, 0.0001f)
    }
    @Test fun `playback exception uses the same bounded fallback path`() {
        val f = Fixture(); f.start(); f.sounds[0].throwOnPlay = true; f.sounds[0].ready()
        assertEquals(1, f.fallback); assertEquals(SoundSource.PHONE, f.attempts.last().first)
    }
    @Test fun `phone-only choice never attempts custom audio`() {
        val f = Fixture(); f.start(custom = false, gain = 0.8f); f.sounds[0].error()
        assertEquals(listOf(SoundSource.PHONE to 0.8f), f.attempts); assertEquals(1, f.failure)
    }
}
