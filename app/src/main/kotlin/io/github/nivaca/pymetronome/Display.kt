// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Lo que la ventana calcula antes de dibujar, como display.py de
 * py-metronome: las teclas, el péndulo, la pelota, el progreso del compás y
 * el gesto del director. Nada de esto sabe de Android, y las pruebas lo
 * comprueban en la JVM.
 */
package io.github.nivaca.pymetronome

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln

object Display {
    // El péndulo: el ángulo mayor de la varilla, a cada lado (grados)
    const val SWING = 30.0

    /** The settings after the key KEY (a name: "faster", "beats+"...), or null if the key changes none. (The
     * same names as the desktop's display.step.) */
    fun step(s: Settings, key: String): Settings? = when (key) {
        "slower", "faster", "slower10", "faster10" -> {
            val delta = mapOf("slower" to -1, "faster" to 1, "slower10" to -10, "faster10" to 10).getValue(key)
            s.copy(bpm = Tempo.clamp(s.bpm + delta))
        }
        "beats+" -> s.copy(beats = minOf(Settings.MAX_BEATS, s.beats + 1))
        "beats-" -> s.copy(beats = maxOf(1, s.beats - 1))
        "subdivision" -> s.copy(subdivision = next(Settings.SUBDIVISIONS, s.subdivision))
        "accent" -> s.copy(accent = !s.accent)
        "sound" -> s.copy(sound = next(Sounds.SOUNDS, s.sound))
        "boost" -> s.copy(boost = !s.boost)
        "show_beats" -> s.copy(showBeats = !s.showBeats)
        "animation" -> s.copy(animation = next(Settings.ANIMATIONS, s.animation))
        "louder", "softer" -> {
            // in steps of a tenth, kept within 0..1
            val v = Math.round((s.volume + if (key == "louder") 0.1 else -0.1) * 100) / 100.0
            s.copy(volume = v.coerceIn(0.0, 1.0))
        }
        else -> null
    }

    /** The one after NOW in LIST, round again after the last. */
    private fun <T> next(list: List<T>, now: T): T = list[(list.indexOf(now) + 1).mod(list.size)]

    /** Bar and beat counted from 1, as musicians count them: "3.2". */
    fun position(bar: Int, beat: Int) = "${bar + 1}.${beat + 1}"

    /** A factor of the boost as the language writes it: "1.8" (or "1,8"), "2". */
    fun factorText(factor: Double, comma: Boolean): String {
        val text = if (factor == Math.floor(factor)) factor.toInt().toString() else factor.toString()
        return if (comma) text.replace('.', ',') else text
    }

    /** Where the weight sits on the rod, from 0 (by the pivot) to 1 (the top): high for a slow tempo, low for a
     * fast one, as on a mechanical metronome. */
    fun weightHeight(bpm: Int): Double =
        1.0 - ln(bpm.toDouble() / Tempo.MIN_BPM) / ln(Tempo.MAX_BPM.toDouble() / Tempo.MIN_BPM)

    /** The height of the bouncing ball through a beat, 0 on the beat and 1 half way: a parabola. */
    fun bounce(phase: Double): Double {
        val p = phase.coerceIn(0.0, 1.0)
        return 4.0 * p * (1.0 - p)
    }

    /** Where the bouncing ball is: the beat it is over (with decimals, from 0) and its height (0 to 1). It
     * leaves the beat heard and lands on the next one as it sounds; stopped, it rests on the first. */
    fun hop(tick: Tick?, beats: Int, phase: Double): Pair<Double, Double> {
        if (tick == null) return 0.0 to 0.0
        val n = maxOf(1, beats)
        val here = tick.beat % n
        val there = (here + 1) % n
        val p = phase.coerceIn(0.0, 1.0)
        return here + (there - here) * p to bounce(p)
    }

    /** How much of the bar has gone, from 0 (its first beat heard) to 1 (the next bar due); 0 when stopped. */
    fun progress(tick: Tick?, beats: Int, phase: Double): Double {
        if (tick == null) return 0.0
        val n = maxOf(1, beats)
        return minOf(1.0, ((tick.beat % n) + phase.coerceIn(0.0, 1.0)) / n)
    }

    /** Where a conductor's hand marks each beat of a bar (x from -1 left to 1 right, y from -1 top to 1
     * bottom): the first beat down in the middle, the last one up, the others between, as in the usual
     * patterns. */
    fun conductorPoints(beats: Int): List<Pair<Double, Double>> {
        val n = maxOf(1, beats)
        val down = 0.0 to 0.9
        val up = 0.2 to 0.45
        if (n == 1) return listOf(down)
        if (n == 2) return listOf(down, 0.25 to 0.55)
        if (n == 3) return listOf(down, 0.75 to 0.7, up)
        // Los del medio: la primera mitad a la izquierda, la otra a la derecha, cada vez más afuera
        val middle = n - 2
        val left = middle / 2
        val right = middle - left
        val points = mutableListOf(down)
        for (k in 0 until left) points.add(-0.3 - 0.5 * (k + 1) / left to 0.7 + 0.05 * (left - k - 1))
        for (k in 0 until right) points.add(0.35 + 0.5 * (k + 1) / right to 0.7 + 0.05 * (right - k - 1))
        points.add(up)
        return points
    }

    /** Where the conductor's hand is: from the point of the beat heard to the next, rising on the way, higher
     * before the first beat of the bar. Stopped, it waits up, ready. */
    fun conductorAt(tick: Tick?, beats: Int, phase: Double): Pair<Double, Double> {
        if (tick == null) return 0.0 to -0.8
        val points = conductorPoints(beats)
        val here = tick.beat % points.size
        val there = (here + 1) % points.size
        val (x0, y0) = points[here]
        val (x1, y1) = points[there]
        val p = phase.coerceIn(0.0, 1.0)
        // (el rebote antes del primer pulso, más alto)
        val lift = if (there == 0) 1.1 else 0.6
        return x0 + (x1 - x0) * p to y0 + (y1 - y0) * p - lift * bounce(p)
    }

    /** The whole pattern as points, to draw it faintly under the moving hand. */
    fun conductorPath(beats: Int, steps: Int = 24): List<Pair<Double, Double>> {
        val n = maxOf(1, beats)
        return (0 until n).flatMap { b -> (0 until steps).map { k -> conductorAt(Tick(0, 0, b, 0), n, k.toDouble() / steps) } }
    }

    /** The box of the whole pattern (left, top, right, bottom), so that a drawing can fill its space with it. */
    fun conductorFit(beats: Int): DoubleArray {
        val points = conductorPath(beats, 32) + conductorPoints(beats) + listOf(conductorAt(null, beats, 0.0))
        return doubleArrayOf(points.minOf { it.first }, points.minOf { it.second },
            points.maxOf { it.first }, points.maxOf { it.second })
    }
}

/** Where the arm of the pendulum is, from -1 (left) to 1 (right). It reaches a side on each beat heard and
 * swings to the other through the beat, slowing at the ends; stopped, it stands up. */
class Swing {
    var side = -1
        private set
    private var beat: Pair<Int, Int>? = null  // (compás, pulso) del último pulso oído

    fun at(tick: Tick?, phase: Double): Double {
        if (tick == null) {
            // parado: de pie, y el primer pulso caerá a la izquierda
            side = -1
            beat = null
            return 0.0
        }
        val now = tick.bar to tick.beat
        if (now != beat) {
            // Each new beat sends it from the side it reached to the other one
            if (beat != null) side = -side
            beat = now
        }
        return side * cos(PI * phase.coerceIn(0.0, 1.0))
    }
}
