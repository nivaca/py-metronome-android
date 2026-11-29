// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La pista de golpes: cada golpe en su muestra exacta, sin deriva, sea cual
 * sea el tamaño de los bloques, como tests/test_engine.py de py-metronome; y
 * lo que se oye en cada instante (Position), que en el escritorio hace
 * Metronome.
 */
package io.github.nivaca.pymetronome

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs

class ClickerTest {
    companion object {
        const val RATE = 48000

        /** Settings without the keep-awake noise, so that the track is the clicks alone. */
        fun quiet(s: Settings = Settings()) = s.copy(keepAwake = false)

        fun runFor(c: Clicker, seconds: Double, block: Int = 512) {
            while (c.frame < seconds * c.rate) c.render(block)
        }
    }

    @Test fun noDrift() {
        // tras muchos pulsos, cada golpe sigue en el cuadro lead + n·período, redondeado
        for ((bpm, rate) in listOf(120 to 48000, 113 to 44100, 37 to 44100, 299 to 48000)) {
            val c = Clicker(quiet(Settings(bpm = bpm)), rate)
            c.keepTicks = Int.MAX_VALUE
            val seconds = 2000 * 60.0 / bpm
            while (c.frame < seconds * rate) c.render(4096)
            val period = rate * 60.0 / bpm
            val frames = c.ticks.map { it.frame }
            assertTrue(frames.size >= 1999)
            assertEquals("$bpm at $rate", frames.indices.map { Clicker.pyRound(c.lead + it * period) }, frames)
        }
    }

    @Test fun blocksDoNotMatter() {
        // the same track whatever the size of the blocks, also with clicks that cross from one into the next
        val s = quiet(Settings(bpm = 187, subdivision = 3))
        val one = Clicker(s, RATE).render(RATE * 3)
        val r = Random(1)
        val c = Clicker(s, RATE)
        val parts = ArrayList<Float>()
        while (c.frame < RATE * 3) parts.addAll(c.render(minOf(1 + r.nextInt(899), (RATE * 3 - c.frame).toInt())).toList())
        assertArrayEquals(one, parts.toFloatArray(), 0f)
    }

    @Test fun clickLandsWhereItShould() {
        val c = Clicker(quiet(Settings(bpm = 60, accent = true)), RATE)
        val x = c.render((2.5 * RATE).toInt())
        val accent = Sounds.bank("wood", RATE).getValue("accent").map { it * 0.8f }
        val beat = Sounds.bank("wood", RATE).getValue("beat").map { it * 0.8f }
        var at = c.lead.toInt()
        for (i in accent.indices) assertEquals(accent[i], x[at + i], 1e-6f)
        for (i in 0 until at) assertEquals(0f, x[i])
        // entre los golpes, silencio
        for (i in at + accent.size until at + RATE) assertEquals(0f, x[i])
        at += RATE
        for (i in beat.indices) assertEquals(beat[i], x[at + i], 1e-6f)
    }

    @Test fun countingAndKinds() {
        val c = Clicker(quiet(Settings(bpm = 240, beats = 3, subdivision = 2)), RATE)
        runFor(c, 4.0)
        val ticks = c.ticks.toList()
        assertEquals(listOf(Triple(0, 0, 0), Triple(0, 0, 1), Triple(0, 1, 0), Triple(0, 1, 1), Triple(0, 2, 0),
            Triple(0, 2, 1), Triple(1, 0, 0)), ticks.take(7).map { Triple(it.bar, it.beat, it.sub) })
        assertEquals("accent", c.kind(0, 0))
        assertEquals("beat", c.kind(1, 0))
        assertEquals("sub", c.kind(0, 1))
        c.configure(c.settings.copy(accent = false))
        assertEquals("beat", c.kind(0, 0))
        // dos golpes por pulso: medio período
        assertEquals(Clicker.pyRound(RATE * 60.0 / 240 / 2), ticks[1].frame - ticks[0].frame)
    }

    @Test fun tempoChangeCountsFromTheLastClick() {
        val c = Clicker(quiet(Settings(bpm = 60)), RATE)
        c.render(c.lead.toInt() + 1)  // suena el primer golpe
        val first = c.ticks.last().frame
        c.configure(c.settings.copy(bpm = 120))
        runFor(c, 3.0)
        val frames = c.ticks.map { it.frame }
        assertEquals(RATE / 2L, frames[1] - first)
        assertEquals(RATE / 2L, frames[2] - frames[1])
    }

    @Test fun tempoChangeWhenTheNewBeatIsAlreadyPast() {
        val c = Clicker(quiet(Settings(bpm = 30)), RATE)
        c.render(c.lead.toInt() + (1.5 * RATE).toInt())  // 1,5 s tras el primer golpe
        val now = c.frame
        c.configure(c.settings.copy(bpm = 120))
        c.render(1024)
        assertEquals(now, c.ticks.last().frame)
    }

    @Test fun fewerBeatsWrapAtOnce() {
        val c = Clicker(quiet(Settings(bpm = 300, beats = 8)), RATE)
        while (c.ticks.size < 6) c.render(256)
        c.configure(c.settings.copy(beats = 3))
        while (c.ticks.size < 8) c.render(256)
        assertEquals(listOf(5, 0, 1), c.ticks.map { it.beat }.subList(5, 8))
        assertEquals(1, c.ticks[6].bar)
    }

    @Test fun limitAndBars() {
        val c = Clicker(quiet(Settings(bpm = 120, beats = 4)), RATE, lead = 0.0, keepAwake = false)
        val x = c.bars(2)
        assertEquals(8, c.ticks.size)
        assertEquals(Clicker.pyRound(8 * RATE / 2.0), c.end)
        assertEquals(c.end!! + (Sounds.LENGTH * RATE).toInt(), x.size.toLong())
        assertEquals(0L, c.ticks[0].frame)
    }

    @Test fun soundAndVolumeChanges() {
        val c = Clicker(quiet(Settings(bpm = 60, volume = 0.0)), RATE)
        assertTrue(c.render(2 * RATE).all { it == 0f })
        c.configure(c.settings.copy(volume = 1.0, sound = "beep"))
        val x = c.render(RATE)
        assertEquals(Sounds.LEVEL.getValue("beat"), x.maxOf { abs(it) }.toDouble(), 1e-5)
    }

    @Test fun keepAwakeNoise() {
        val c = Clicker(Settings(bpm = 20), RATE)
        val x = c.render(c.lead.toInt())
        val wake = x.maxOf { abs(it) }
        assertTrue(wake > 0 && wake <= Clicker.WAKE_LEVEL)
        val y = c.render(RATE * 2)
        val gap = y.drop((Sounds.LENGTH * RATE).toInt()).maxOf { abs(it) }
        assertTrue(gap > 0 && gap <= Clicker.KEEP_LEVEL)
        c.configure(c.settings.copy(keepAwake = false))
        assertTrue(c.render(RATE).all { it == 0f })
    }

    @Test fun boostLouderAndCutOff() {
        // with the boost, the clicks are louder by its factor, and what passes full scale is cut off
        fun loudest(s: Settings) = Clicker(s.copy(keepAwake = false), RATE, lead = 0.0).bars(1).maxOf { abs(it) }
        val soft = loudest(Settings(volume = 0.5))
        val boosted = loudest(Settings(volume = 0.5, boost = true, boostFactor = 1.5))
        assertEquals(1.5 * soft, boosted.toDouble(), 1e-4)
        assertEquals(1f, loudest(Settings(volume = 1.0, boost = true, boostFactor = 3.0)), 1e-6f)
    }

    @Test fun keepsOnlyTheLastTicks() {
        val c = Clicker(quiet(Settings(bpm = 300, subdivision = 4)), RATE)
        runFor(c, 20.0, 4096)
        assertEquals(Clicker.KEEP_TICKS, c.ticks.size)
    }

    @Test fun positionThroughTheBeat() {
        // Position.of: the click heard and how far its beat has gone, also from a subdivision
        val s = Settings(bpm = 60, subdivision = 2)
        val c = Clicker(s, RATE, lead = 0.0)
        c.render(RATE * 2)
        val ticks = c.ticks.toList()
        // el cuadro 0 suena en el instante 100 s
        val sync = Sync(0, 100_000_000_000L)
        fun at(seconds: Double) = Position.of(ticks, Position.heard(sync, (seconds * 1e9).toLong(), RATE), s, RATE)
        var (tick, phase) = at(100.25)
        assertEquals(0 to 0, tick!!.beat to tick.sub)
        assertEquals(0.25, phase, 1e-6)
        at(100.75).let { (t, p) -> tick = t; phase = p }
        assertEquals(0 to 1, tick!!.beat to tick!!.sub)
        assertEquals(0.75, phase, 1e-6)
        at(101.1).let { (t, p) -> tick = t; phase = p }
        assertEquals(1, tick!!.beat)
        assertEquals(0.1, phase, 1e-6)
        // antes del primer golpe, y sin sincronía
        assertNull(at(99.0).first)
        assertEquals(null to 0.0, Position.of(ticks, Position.heard(null, 0, RATE), s, RATE))
    }
}
