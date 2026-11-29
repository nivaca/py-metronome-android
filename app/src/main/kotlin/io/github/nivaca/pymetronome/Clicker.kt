// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La pista de golpes, bloque a bloque, como Clicker de engine.py de
 * py-metronome, sin saber nada de la salida de sonido.
 *
 * Lleva la posición del próximo golpe en muestras, con decimales, de modo
 * que a ningún tempo se acumula un error de redondeo, y mezcla cada sonido
 * donde cae, aunque empiece en un bloque y acabe en otro. El soplo para los
 * auriculares Bluetooth viene de py-slowdown: muchos se silencian mientras
 * reciben silencio y se tragaban los golpes cortos y aislados.
 */
package io.github.nivaca.pymetronome

import java.util.Random

/** One click: the frame where it starts, its bar (from 0), its beat in the bar (from 0) and its subdivision in
 * the beat (0: the beat itself). */
data class Tick(val frame: Long, val bar: Int, val beat: Int, val sub: Int) {
    val kind: String get() = if (sub != 0) "sub" else "beat"
}

class Clicker(settings: Settings, val rate: Int = RATE, lead: Double = LEAD, keepAwake: Boolean? = null) {
    companion object {
        const val RATE = 48000
        // El primer golpe suena tras este silencio (segundos): la salida ya está despierta
        const val LEAD = 0.25
        // The faint noise before the first click and between the others (as in py-slowdown)
        const val WAKE_LEVEL = 0.002f
        const val KEEP_LEVEL = 0.0008f
        // Ticks remembered, for the screen
        const val KEEP_TICKS = 256

        /** X rounded as Python rounds it (half to even), so that the frames are those of the desktop. */
        fun pyRound(x: Double): Long = Math.rint(x).toLong()
    }

    var settings: Settings = settings
        private set
    var keepAwake: Boolean = keepAwake ?: settings.keepAwake
    var frame = 0L  // el próximo cuadro que se hará
        private set
    // (truncado, como int() en Python)
    val lead: Long = (lead * rate).toLong()
    private var next = this.lead.toDouble()  // where the next click falls, in frames (with decimals)
    private var last = 0.0  // where the last one fell
    private var bar = 0
    private var beat = 0
    private var sub = 0
    private var voices = ArrayList<Pair<FloatArray, Long>>()  // (muestras, cuadro donde empiezan)
    private var bank = Sounds.bank(settings.sound, rate)
    val ticks = ArrayDeque<Tick>()
    var keepTicks = KEEP_TICKS
    private val rng = Random(7)
    // Bars to play before stopping (null: for ever), and the frame where the first one left out would fall
    var limit: Int? = null
    var end: Long? = null
        private set

    /** Frames between two clicks (a subdivision, or a beat without them). */
    fun period(s: Settings = settings): Double = rate * 60.0 / s.bpm / s.subdivision

    /** New settings, heard from the next click; with a new tempo, that click comes one new period after the
     * last one. */
    fun configure(s: Settings) {
        val old = settings
        if (s.sound != old.sound) bank = Sounds.bank(s.sound, rate)
        if (ticks.isNotEmpty() && (s.bpm != old.bpm || s.subdivision != old.subdivision)) {
            // el próximo golpe, a un período nuevo del último (o ya, si ese momento pasó)
            next = maxOf(frame.toDouble(), last + period(s))
        }
        settings = s
        keepAwake = s.keepAwake
    }

    /** accent, beat or sub. */
    fun kind(beat: Int, sub: Int): String = when {
        sub != 0 -> "sub"
        beat == 0 && settings.accent -> "accent"
        else -> "beat"
    }

    /** The next N frames of the click track, mono. */
    fun render(n: Int): FloatArray {
        val s = settings
        val start = frame
        val end = frame + n
        // The clicks that begin in this block
        while (next < end) {
            val at = pyRound(next)
            // (un compás o una subdivisión que se acortan pasan al siguiente pulso o compás)
            if (sub >= s.subdivision) {
                sub = 0
                beat += 1
            }
            if (beat >= s.beats) {
                beat = 0
                bar += 1
            }
            // con un límite de compases, el primero de más ya no suena
            val lim = limit
            if (lim != null && bar >= lim) {
                this.end = at
                next = Double.POSITIVE_INFINITY
                break
            }
            val tick = Tick(at, bar, beat, sub)
            ticks.addLast(tick)
            while (ticks.size > keepTicks) ticks.removeFirst()
            // (con el refuerzo puede pasar de 1: lo que sobra se recorta al final del bloque)
            val source = bank.getValue(kind(tick.beat, tick.sub))
            val gain = s.gain().toFloat()
            voices.add(FloatArray(source.size) { source[it] * gain } to at)
            last = next
            next += period()
            // the counter: the turn to the next beat and bar is made before the next click
            sub += 1
        }
        val out = FloatArray(n)
        // Mix every sound into the part of it that falls in this block
        val alive = ArrayList<Pair<FloatArray, Long>>()
        for ((sample, at) in voices) {
            val lo = maxOf(at, start)
            val hi = minOf(at + sample.size, end)
            for (f in lo until hi) out[(f - start).toInt()] += sample[(f - at).toInt()]
            if (at + sample.size > end) alive.add(sample to at)
        }
        voices = alive
        if (keepAwake) {
            for (i in 0 until n) {
                // más fuerte antes del primer golpe, para despertar la salida
                val level = if (start + i < lead) WAKE_LEVEL else KEEP_LEVEL
                out[i] += (rng.nextDouble() * 2.0 - 1.0).toFloat() * level
            }
        }
        frame = end
        for (i in 0 until n) out[i] = out[i].coerceIn(-1f, 1f)
        return out
    }

    /** COUNT whole bars from the start, and the sound of the last click. */
    fun bars(count: Int): FloatArray {
        val s = settings
        limit = count
        val length = pyRound(lead + count * s.beats * s.subdivision * period()) + bank.getValue("accent").size
        return render((length - frame).toInt())
    }
}
