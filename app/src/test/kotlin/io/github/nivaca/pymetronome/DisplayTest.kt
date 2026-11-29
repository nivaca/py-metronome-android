// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El péndulo, la pelota, el progreso, el gesto del director y las teclas,
 * como las pruebas de display.py de py-metronome (tests/test_tempo.py).
 */
package io.github.nivaca.pymetronome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayTest {
    private fun tick(beat: Int, sub: Int = 0) = Tick(0, 0, beat, sub)

    @Test fun swingReachesASideOnEachBeat() {
        // el brazo llega a un lado en cada pulso y cruza al otro durante el pulso; parado, de pie
        val swing = Swing()
        assertEquals(0.0, swing.at(null, 0.0), 0.0)
        assertEquals(-1.0, swing.at(tick(0), 0.0), 1e-9)
        assertEquals(0.0, swing.at(tick(0), 0.5), 1e-9)
        // (una subdivisión no lo cambia de lado)
        assertEquals(1.0, swing.at(tick(0, 1), 0.99), 1e-3)
        assertEquals(1.0, swing.at(tick(1), 0.0), 1e-9)
        assertEquals(-1.0, swing.at(tick(2), 0.0), 1e-9)
        assertEquals(1.0, swing.at(tick(2), 1.7), 1e-9)
        assertEquals(0.0, swing.at(null, 0.0), 0.0)
        assertEquals(-1, swing.side)
    }

    @Test fun weightHighWhenSlow() {
        assertEquals(1.0, Display.weightHeight(Tempo.MIN_BPM), 1e-9)
        assertEquals(0.0, Display.weightHeight(Tempo.MAX_BPM), 1e-9)
        assertTrue(Display.weightHeight(60) > Display.weightHeight(120))
    }

    @Test fun ballHopsFromBeatToBeat() {
        assertEquals(0.0 to 0.0, Display.hop(null, 4, 0.3))
        assertEquals(1.0 to 0.0, Display.hop(tick(1), 4, 0.0))
        assertEquals(1.5 to 1.0, Display.hop(tick(1), 4, 0.5))
        // de vuelta en el primero, y con un solo pulso salta en su sitio
        assertEquals(0.0 to 0.0, Display.hop(tick(3), 4, 1.0))
        assertEquals(0.0, Display.hop(tick(0), 1, 0.5).first, 0.0)
        assertEquals(0.75, Display.bounce(0.25), 0.0)
    }

    @Test fun progressThroughTheBar() {
        assertEquals(0.0, Display.progress(null, 4, 0.5), 0.0)
        assertEquals(0.0, Display.progress(tick(0), 4, 0.0), 0.0)
        assertEquals(0.625, Display.progress(tick(2), 4, 0.5), 0.0)
        assertEquals(1.0, Display.progress(tick(3), 4, 1.0), 0.0)
    }

    @Test fun conductorPattern() {
        for (beats in listOf(1, 2, 3, 4, 5, 6, 7, 12)) {
            val points = Display.conductorPoints(beats)
            assertEquals(beats, points.size)
            assertEquals(0.0 to 0.9, points[0])
            if (beats > 1) assertTrue(points.last().second < points[0].second)
            for (b in 0 until beats) {
                val (x0, y0) = Display.conductorAt(tick(b), beats, 0.0)
                assertEquals(points[b].first, x0, 1e-9)
                assertEquals(points[b].second, y0, 1e-9)
                val (x, y) = Display.conductorAt(tick(b), beats, 0.5)
                assertTrue(y < maxOf(points[b].second, points[(b + 1) % beats].second))
                assertTrue(x in -1.0..1.0 && y in -1.0..1.0)
            }
            assertEquals(10 * beats, Display.conductorPath(beats, 10).size)
        }
    }

    @Test fun conductorPatternsGoTheUsualWays() {
        // en cuatro: abajo, izquierda, derecha, arriba; en tres: abajo, derecha, arriba
        val four = Display.conductorPoints(4)
        assertTrue(four[1].first < 0 && 0 < four[2].first)
        assertTrue(Display.conductorPoints(3)[1].first > 0)
        val box = Display.conductorFit(4)
        assertTrue(box[0] < box[2] && box[1] < box[3])
    }

    @Test fun keys() {
        val s = Settings()
        assertEquals(121, Display.step(s, "faster")!!.bpm)
        assertEquals(110, Display.step(s, "slower10")!!.bpm)
        assertEquals(Tempo.MAX_BPM, Display.step(s.copy(bpm = 295), "faster10")!!.bpm)
        assertEquals(5, Display.step(s, "beats+")!!.beats)
        assertEquals(1, Display.step(s.copy(beats = 1), "beats-")!!.beats)
        assertEquals(Settings.MAX_BEATS, Display.step(s.copy(beats = 16), "beats+")!!.beats)
        assertEquals(2, Display.step(s, "subdivision")!!.subdivision)
        assertEquals(1, Display.step(s.copy(subdivision = 4), "subdivision")!!.subdivision)
        assertEquals(false, Display.step(s, "accent")!!.accent)
        assertEquals("woodblock", Display.step(s, "sound")!!.sound)
        assertEquals("wood", Display.step(s.copy(sound = "click"), "sound")!!.sound)
        assertEquals(true, Display.step(s, "boost")!!.boost)
        assertEquals(false, Display.step(s, "show_beats")!!.showBeats)
        assertEquals("ball", Display.step(s, "animation")!!.animation)
        assertEquals("pendulum", Display.step(s.copy(animation = "none"), "animation")!!.animation)
        assertEquals(0.9, Display.step(s, "louder")!!.volume, 1e-9)
        assertEquals(1.0, Display.step(s.copy(volume = 0.95), "louder")!!.volume, 1e-9)
        assertEquals(0.0, Display.step(s.copy(volume = 0.05), "softer")!!.volume, 1e-9)
        assertNull(Display.step(s, "nothing"))
    }

    @Test fun factorText() {
        assertEquals("1.8", Display.factorText(1.8, false))
        assertEquals("1,8", Display.factorText(1.8, true))
        assertEquals("2", Display.factorText(2.0, true))
        assertEquals("3.2", Display.position(2, 1))
    }
}
