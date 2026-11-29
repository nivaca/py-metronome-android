// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los sonidos: su largo, su nivel, que el acento, el pulso y la subdivisión
 * se distingan, y la altura de cada uno, como tests/test_sounds.py de
 * py-metronome. Sin numpy, el espectro se mide con una transformada de
 * Fourier directa en las frecuencias que interesan.
 */
package io.github.nivaca.pymetronome

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class SoundsTest {
    companion object {
        const val RATE = 48000

        /** The magnitude of X's spectrum at F Hz. */
        fun magnitude(x: FloatArray, f: Double, rate: Int = RATE): Double {
            var re = 0.0
            var im = 0.0
            for (i in x.indices) {
                val a = 2 * PI * f * i / rate
                re += x[i] * cos(a)
                im -= x[i] * sin(a)
            }
            return hypot(re, im)
        }

        /** The frequency from LO to HI (in steps of STEP Hz) where X is loudest. */
        fun peak(x: FloatArray, lo: Double, hi: Double, step: Double = 1.0): Double {
            var best = lo
            var most = -1.0
            var f = lo
            while (f <= hi) {
                val m = magnitude(x, f)
                if (m > most) { most = m; best = f }
                f += step
            }
            return best
        }
    }

    @Test fun shapeAndLevel() {
        for (rate in listOf(44100, 48000)) for (sound in Sounds.SOUNDS) {
            val bank = Sounds.bank(sound, rate)
            assertEquals(Sounds.KINDS.toSet(), bank.keys)
            for ((kind, x) in bank) {
                val level = Sounds.LEVEL.getValue(kind)
                assertEquals((Sounds.LENGTH * rate).toInt(), x.size)
                assertEquals("$sound $kind", level, x.maxOf { abs(it) }.toDouble(), 1e-5 * level)
                // empieza en silencio (sin chasquido) y acaba casi apagado
                assertTrue("$sound $kind start", abs(x[0]) < 1e-3)
                assertTrue("$sound $kind end", x.takeLast(50).maxOf { abs(it) } < 0.05 * level)
            }
        }
    }

    @Test fun kindsDiffer() {
        for (sound in Sounds.SOUNDS) {
            val bank = Sounds.bank(sound, RATE)
            fun norm(kind: String) = bank.getValue(kind).map { it / Sounds.LEVEL.getValue(kind) }
            fun close(a: List<Double>, b: List<Double>) = a.zip(b).all { (p, q) -> abs(p - q) <= 1e-8 + 1e-5 * abs(q) }
            assertFalse(sound, close(norm("accent"), norm("beat")))
            assertFalse(sound, close(norm("beat"), norm("sub")))
        }
    }

    @Test fun unknownSoundIsWood() {
        val a = Sounds.bank("bell", RATE)
        val b = Sounds.bank("wood", RATE)
        for (k in Sounds.KINDS) assertArrayEquals(b.getValue(k), a.getValue(k), 0f)
    }

    @Test fun woodPitch() {
        val x = Sounds.make("wood", "beat", RATE)
        assertEquals(Sounds.PITCH.getValue("beat"), peak(x, 900.0, 2000.0), 5.0)
    }

    @Test fun woodblockModes() {
        // la caja china suena en su modo más grave, y sus modos no son armónicos: nada en la octava
        val x = Sounds.make("woodblock", "beat", RATE)
        val base = Sounds.WOODBLOCK_PITCH.getValue("beat")
        assertEquals(base, peak(x, 300.0, 4000.0, 2.0), 10.0)
        fun near(f: Double) = (-28..28 step 4).maxOf { magnitude(x, f + it) }
        assertTrue(near(base * Sounds.WOODBLOCK_MODES[1].first) > 0.2 * near(base))
        assertTrue(near(2 * base) < 0.1 * near(base))
    }

    @Test fun cowbellHasItsTwoTones() {
        val x = Sounds.make("cowbell", "beat", RATE)
        // each of the two tones stands above the space between them
        val between = magnitude(x, 670.0)
        for (f in Sounds.COWBELL) assertTrue("$f", (-14..14 step 2).maxOf { magnitude(x, f + it) } > 2 * between)
    }

    @Test fun clavesPitch() {
        val x = Sounds.make("claves", "beat", RATE)
        assertEquals(Sounds.CLAVES, peak(x, 1000.0, 8000.0, 5.0), 15.0)
    }

    @Test fun hihatIsBright() {
        // most of its energy is above 3 kHz
        val x = Sounds.make("hihat", "beat", RATE)
        var high = 0.0
        var all = 0.0
        var f = 50.0
        while (f < RATE / 2) {
            val e = magnitude(x, f).let { it * it }
            all += e
            if (f > 3000) high += e
            f += 50.0
        }
        assertTrue(high > 0.8 * all)
    }
}
