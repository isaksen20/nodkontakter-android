package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class QuietHoursManagerTest {
    private val manager = QuietHoursManager()
    private val zone = ZoneId.of("Europe/Oslo")
    private val night = QuietPeriod("night", "Natt", setOf(DayOfWeek.MONDAY), LocalTime.of(22, 0), LocalTime.of(6, 0))
    private fun time(day: Int, hour: Int, minute: Int = 0) = ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, zone)
    @Test fun `overnight belongs to the starting weekday`() {
        assertTrue(manager.isQuiet(time(23, 22), listOf(night)))
        assertTrue(manager.isQuiet(time(24, 5), listOf(night)))
        assertFalse(manager.isQuiet(time(24, 22), listOf(night)))
    }
    @Test fun `start inclusive end exclusive`() {
        assertFalse(manager.isQuiet(time(23, 21, 59), listOf(night)))
        assertTrue(manager.isQuiet(time(23, 22), listOf(night)))
        assertFalse(manager.isQuiet(time(24, 6), listOf(night)))
    }
    @Test fun `disabled and overlapping periods`() {
        assertFalse(manager.isQuiet(time(23, 23), listOf(night.copy(enabled = false))))
        assertTrue(manager.isQuiet(time(23, 23), listOf(night.copy(enabled = false), night)))
    }
    @Test fun `equal endpoints define a full day from its starting time`() {
        val period = night.copy(end = night.start)
        assertTrue(manager.isQuiet(time(24, 21), listOf(period)))
        assertFalse(manager.isQuiet(time(24, 22), listOf(period)))
    }
    @Test fun `spring gap clamps nonexistent boundary to the transition`() {
        val period = night.copy(days = setOf(DayOfWeek.SUNDAY), start = LocalTime.of(2, 30), end = LocalTime.of(4, 0))
        val afterJump = Instant.parse("2026-03-29T01:00:00Z").atZone(zone)
        assertTrue(manager.isQuiet(afterJump, listOf(period)))
        assertFalse(manager.isQuiet(afterJump.minusSeconds(1), listOf(period)))
    }
    @Test fun `both repetitions of autumn hour are quiet`() {
        val period = night.copy(days = setOf(DayOfWeek.SUNDAY), start = LocalTime.of(2, 15), end = LocalTime.of(2, 45))
        assertTrue(manager.isQuiet(Instant.parse("2026-10-25T00:30:00Z").atZone(zone), listOf(period)))
        assertTrue(manager.isQuiet(Instant.parse("2026-10-25T01:30:00Z").atZone(zone), listOf(period)))
        assertFalse(manager.isQuiet(Instant.parse("2026-10-25T01:45:00Z").atZone(zone), listOf(period)))
    }
    @Test fun `current phone timezone determines weekday and local time`() {
        val moment = time(23, 22)
        assertTrue(manager.isQuiet(moment, listOf(night)))
        assertFalse(manager.isQuiet(moment.withZoneSameInstant(ZoneId.of("America/New_York")), listOf(night)))
    }
}
