package no.nodkontakter.domain

import com.google.i18n.phonenumbers.PhoneNumberUtil

class PhoneNumberNormalizer {
    private val util = PhoneNumberUtil.getInstance()
    fun normalize(raw: String, region: String): String? = runCatching {
        val number = util.parse(raw, region.uppercase())
        if (!util.isValidNumber(number) || number.hasExtension()) null
        else util.format(number, PhoneNumberUtil.PhoneNumberFormat.E164)
    }.getOrNull()
}

enum class CallDecision { DISABLED, UNKNOWN_NUMBER, NOT_SELECTED, NORMAL_RINGING, ALERT }

/** Pure decision logic. Technical checks and playback belong to the Android layer. */
class IncomingCallRule(private val normalizer: PhoneNumberNormalizer = PhoneNumberNormalizer()) {
    fun evaluate(enabled: Boolean, selected: Set<String>, incoming: String?, region: String,
                 ordinaryRingtoneAudible: Boolean): CallDecision {
        if (!enabled) return CallDecision.DISABLED
        val number = incoming?.let { normalizer.normalize(it, region) } ?: return CallDecision.UNKNOWN_NUMBER
        if (number !in selected) return CallDecision.NOT_SELECTED
        if (ordinaryRingtoneAudible) return CallDecision.NORMAL_RINGING
        return CallDecision.ALERT
    }
}
