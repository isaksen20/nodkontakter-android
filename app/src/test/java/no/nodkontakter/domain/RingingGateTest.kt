package no.nodkontakter.domain

import org.junit.Assert.*
import org.junit.Test
import no.nodkontakter.domain.RingingGate.Action.*

class RingingGateTest {
    @Test fun `initial idle does not terminate before ringing arrives`() {
        val gate = RingingGate()
        assertEquals(WAIT, gate.onState(0))
        assertFalse(gate.hasRung)
        assertEquals(PLAY, gate.onState(1))
        assertTrue(gate.hasRung)
    }
    @Test fun `answer stops and late events cannot restart sound`() {
        val gate = RingingGate()
        gate.onState(1)
        assertEquals(STOP, gate.onState(2))
        assertEquals(STOP, gate.onState(1))
    }
    @Test fun `rejection or hangup stops`() {
        val gate = RingingGate()
        gate.onState(1)
        assertEquals(STOP, gate.onState(0))
    }
    @Test fun `already answered call and unknown state fail closed`() {
        assertEquals(STOP, RingingGate().onState(2))
        assertEquals(STOP, RingingGate().onState(-1))
    }
    @Test fun `duplicate ringing event does not terminate ringing`() {
        val gate = RingingGate()
        assertEquals(PLAY, gate.onState(1))
        assertEquals(PLAY, gate.onState(1))
    }
}
