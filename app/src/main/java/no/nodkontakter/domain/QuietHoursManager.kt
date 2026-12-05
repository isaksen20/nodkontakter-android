package no.nodkontakter.domain

import java.time.*

class QuietHoursManager {
    private fun boundary(date: LocalDate, time: LocalTime, zone: ZoneId, end: Boolean): Instant {
        val local = date.atTime(time)
        val offsets = zone.rules.getValidOffsets(local)
        return when {
            offsets.isEmpty() -> zone.rules.getTransition(local)!!.instant
            else -> local.toInstant(if (end) offsets.last() else offsets.first())
        }
    }
    private fun spans(period: QuietPeriod, date: LocalDate, zone: ZoneId): Pair<Instant, Instant>? {
        if (!period.enabled || date.dayOfWeek !in period.days) return null
        val lastDay = if (period.end <= period.start) date.plusDays(1) else date
        return boundary(date, period.start, zone, false) to boundary(lastDay, period.end, zone, true)
    }
    fun isQuiet(now: ZonedDateTime, periods: List<QuietPeriod>): Boolean = periods.any { period ->
        listOf(now.toLocalDate().minusDays(1), now.toLocalDate()).any { date ->
            spans(period, date, now.zone)?.let { (start, end) ->
                !now.toInstant().isBefore(start) && now.toInstant().isBefore(end)
            } ?: false
        }
    }
    /** Used only across a maximum fifteen-minute repeat window. */
    fun intersects(from: ZonedDateTime, to: ZonedDateTime, periods: List<QuietPeriod>): Boolean {
        require(!from.toInstant().isAfter(to.toInstant()))
        var date = from.withZoneSameInstant(to.zone).toLocalDate().minusDays(1)
        val last = to.toLocalDate()
        while (!date.isAfter(last)) {
            if (periods.any { p -> spans(p, date, to.zone)?.let { (start, end) ->
                start.isBefore(to.toInstant()) && end.isAfter(from.toInstant())
            } ?: false }) return true
            date = date.plusDays(1)
        }
        return false
    }
}
