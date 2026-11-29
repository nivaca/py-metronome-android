// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los límites del tempo, sus nombres y el tempo marcado a golpes, como
 * tests/test_tempo.py de py-metronome.
 */
package io.github.nivaca.pymetronome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TempoTest {
    @Test fun clamp() {
        assertEquals(Tempo.MIN_BPM, Tempo.clamp(5.0))
        assertEquals(Tempo.MAX_BPM, Tempo.clamp(1000.0))
        assertEquals(120, Tempo.clamp(119.6))
        assertEquals(Tempo.MAX_BPM, Tempo.clamp(301))
    }

    @Test fun markingsCoverTheRangeInOrder() {
        assertEquals("Grave", Tempo.marking(Tempo.MIN_BPM.toDouble()))
        assertEquals("Largo", Tempo.marking(59.0))
        assertEquals("Larghetto", Tempo.marking(60.0))
        assertEquals("Andante", Tempo.marking(100.0))
        assertEquals("Allegro", Tempo.marking(120.0))
        assertEquals("Prestissimo", Tempo.marking(Tempo.MAX_BPM.toDouble()))
        val lows = Tempo.MARKINGS.map { it.first }
        assertEquals(lows.sorted(), lows)
        assertEquals(Tempo.MIN_BPM, lows[0])
    }

    @Test fun tapSteady() {
        val t = TapTempo()
        assertNull(t.tap(10.0))
        var bpm: Int? = null
        for (n in 1..5) bpm = t.tap(10.0 + n * 0.5)
        assertEquals(120, bpm)
    }

    @Test fun tapIgnoresOneUnevenTap() {
        val t = TapTempo()
        var bpm: Int? = null
        // el cuarto golpe, adelantado
        for (time in listOf(0.0, 0.6, 1.2, 1.5, 2.4, 3.0)) bpm = t.tap(time)
        assertEquals(100, bpm)
    }

    @Test fun tapPauseStartsAgain() {
        val t = TapTempo()
        t.tap(0.0)
        t.tap(1.0)
        assertNull(t.tap(10.0))
        assertEquals(1, t.taps)
        assertEquals(240, t.tap(10.25))
    }

    @Test fun tapLimits() {
        var t = TapTempo()
        t.tap(0.0)
        assertEquals(Tempo.MAX_BPM, t.tap(0.0))
        t = TapTempo()
        t.tap(0.0)
        assertEquals(32, t.tap(1.9))
    }

    @Test fun keepsTheLastEightTaps() {
        val t = TapTempo()
        for (n in 0 until 20) t.tap(n * 0.5)
        assertEquals(TapTempo.KEEP, t.taps)
        assertTrue(t.tap(10.0) == 120)
    }
}
