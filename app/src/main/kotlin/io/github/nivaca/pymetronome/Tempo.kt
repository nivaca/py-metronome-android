// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El tempo: sus límites, su nombre italiano y el tempo marcado a golpes,
 * como tempo.py de py-metronome.
 *
 * TapTempo viene de la cuenta previa de py-slowdown, del mismo autor: la
 * mediana de los intervalos entre los últimos golpes, para que un golpe
 * desparejo no mueva el resultado.
 */
package io.github.nivaca.pymetronome

object Tempo {
    const val MIN_BPM = 20
    const val MAX_BPM = 300
    const val DEFAULT_BPM = 120

    // Each marking holds from its tempo up to the next one
    val MARKINGS = listOf(
        20 to "Grave",
        40 to "Largo",
        60 to "Larghetto",
        66 to "Adagio",
        76 to "Andante",
        108 to "Moderato",
        120 to "Allegro",
        156 to "Vivace",
        176 to "Presto",
        200 to "Prestissimo",
    )

    /** BPM rounded (as Python rounds, half to even) and kept between MIN_BPM and MAX_BPM. */
    fun clamp(bpm: Double): Int = Math.rint(bpm).coerceIn(MIN_BPM.toDouble(), MAX_BPM.toDouble()).toInt()

    fun clamp(bpm: Int): Int = bpm.coerceIn(MIN_BPM, MAX_BPM)

    /** The Italian marking of BPM (the same in every language). */
    fun marking(bpm: Double): String {
        var name = MARKINGS[0].second
        // la última marca cuyo comienzo ya pasó
        for ((low, text) in MARKINGS) if (bpm >= low) name = text
        return name
    }
}

/** The tempo of taps: the median of the intervals between the last taps; a pause of more than PAUSE seconds
 * begins a new count. */
class TapTempo {
    companion object {
        const val PAUSE = 2.0
        const val KEEP = 8  // taps measured (seven intervals)
    }

    private val times = ArrayList<Double>()

    val taps: Int get() = times.size

    /** A tap at WHEN (seconds): the tempo in BPM so far, or null after the first tap. */
    fun tap(time: Double): Int? {
        // una pausa larga empieza a contar de nuevo
        if (times.isNotEmpty() && time - times.last() > PAUSE) times.clear()
        times.add(time)
        while (times.size > KEEP) times.removeAt(0)
        if (times.size < 2) return null
        val intervals = times.zipWithNext { a, b -> b - a }.sorted()
        val middle = intervals.size / 2
        val median = if (intervals.size % 2 == 1) intervals[middle]
        else (intervals[middle - 1] + intervals[middle]) / 2
        // (dos golpes en el mismo instante no dan un tempo infinito)
        if (median <= 0) return Tempo.MAX_BPM
        return Tempo.clamp(60.0 / median)
    }
}
