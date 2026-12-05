package no.nodkontakter.domain

import java.security.MessageDigest

/** All added rules run before the unchanged Android audio service. */
class EmergencyCallRuleEngine {
    private val normalizer = PhoneNumberNormalizer()
    private val quiet = QuietHoursManager()
    private val tracker = RepeatCallTracker()

    fun evaluate(enabled: Boolean, selected: Set<String>, raw: String?, region: String,
                 ordinaryAudible: Boolean, configuration: RuleConfiguration,
                 event: CallEvent, previous: RepeatState = RepeatState()): RuleEvaluation {
        val token = MessageDigest.getInstance("SHA-256").digest(RulesCodec.encode(configuration).toByteArray())
            .joinToString("") { "%02x".format(it) }
        var state = tracker.clean(previous, event, token)
        fun result(decision: RuleDecision) = RuleEvaluation(decision, state)
        if (!enabled) return RuleEvaluation(RuleDecision.DISABLED, RepeatState(event.boot, token))
        val number = raw?.let { normalizer.normalize(it, region) } ?: return result(RuleDecision.UNKNOWN_NUMBER)
        if (number !in selected) return result(RuleDecision.NOT_SELECTED)
        if (event.id != null && event.id in state.seen) return result(RuleDecision.DUPLICATE)
        state = tracker.observe(state, event)
        val contact = configuration.contacts[number] ?: ContactRules()
        if (!contact.enabled) {
            state = tracker.forgetNumber(state, number)
            return result(RuleDecision.CONTACT_DISABLED)
        }
        val periods = configuration.periodsFor(number)
        if (quiet.isQuiet(event.time, periods)) {
            state = tracker.forgetNumber(state, number)
            return result(RuleDecision.QUIET)
        }
        val mode = contact.mode ?: configuration.global.mode
        if (mode == RingMode.SECOND_CALL) {
            if (event.id == null) return result(RuleDecision.UNIDENTIFIABLE_CALL)
            val minutes = contact.minutes ?: configuration.global.minutes
            require(minutes in repeatIntervals)
            val first = state.first[number]
            val elapsed = first?.let { event.elapsed - it }
            val withinWindow = elapsed != null && elapsed in 1..(minutes * 60_000L)
            // Any intervening quiet period breaks a pair, even when no call arrived during it.
            val crossesQuiet = withinWindow && quiet.intersects(
                event.time.minusNanos(elapsed!! * 1_000_000), event.time, periods)
            if (!withinWindow || crossesQuiet) {
                state = state.copy(first = state.first + (number to event.elapsed))
                return result(RuleDecision.FIRST_CALL)
            }
        }
        state = tracker.forgetNumber(state, number)
        return result(if (ordinaryAudible) RuleDecision.NORMAL_RINGING else RuleDecision.ALERT)
    }
}
