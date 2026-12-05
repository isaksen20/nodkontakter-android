package no.nodkontakter.domain

const val MAX_REPEAT_MS = 15 * 60_000L
const val MAX_SEEN_EVENTS = 128
data class RepeatState(
    val boot: Int = -1,
    val policy: String = "",
    val first: Map<String, Long> = emptyMap(),
    val seen: Map<String, Long> = emptyMap()
)

class RepeatCallTracker {
    fun clean(state: RepeatState, event: CallEvent, policy: String): RepeatState {
        if (state.boot != event.boot || state.policy != policy) return RepeatState(event.boot, policy)
        fun valid(time: Long) = event.elapsed - time in 0..MAX_REPEAT_MS
        return state.copy(first = state.first.filterValues(::valid), seen = state.seen.filterValues(::valid))
    }
    fun observe(state: RepeatState, event: CallEvent): RepeatState {
        val id = event.id ?: return state
        return state.copy(seen = (state.seen + (id to event.elapsed)).entries
            .sortedByDescending { it.value }.take(MAX_SEEN_EVENTS).associate { it.toPair() })
    }
    fun forgetNumber(state: RepeatState, number: String) = state.copy(first = state.first - number)
}

/** Suppresses duplicate screening callbacks before they stop a currently playing service. */
class CallEventRegistry {
    private val seen = linkedMapOf<String, Long>()
    fun accept(id: String?, elapsed: Long): Boolean {
        if (id == null) return true
        seen.entries.removeAll { elapsed - it.value !in 0..MAX_REPEAT_MS }
        if (id in seen) return false
        seen[id] = elapsed
        while (seen.size > MAX_SEEN_EVENTS) seen.remove(seen.keys.first())
        return true
    }
}
