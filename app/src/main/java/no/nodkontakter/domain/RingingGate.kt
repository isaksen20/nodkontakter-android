package no.nodkontakter.domain

/** Android call-state integer values: IDLE=0, RINGING=1, OFFHOOK=2. */
class RingingGate {
    enum class Action { WAIT, PLAY, STOP }
    var hasRung = false
        private set
    private var ended = false
    fun onState(state: Int): Action {
        if (ended) return Action.STOP
        return when (state) {
            1 -> { hasRung = true; Action.PLAY }
            0 -> if (hasRung) { ended = true; Action.STOP } else Action.WAIT
            else -> { ended = true; Action.STOP }
        }
    }
}
