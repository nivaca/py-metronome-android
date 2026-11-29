// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La configuración del metrónomo, la misma que la de py-metronome
 * (settings.py), con los mismos nombres y valores de fábrica.
 *
 * Se guarda en las preferencias de la app como el mismo JSON que
 * py-metronome escribe en ~/.config/py-metronome/settings.json (Store.kt). Al
 * leerla, un valor que falte o no sirva vuelve al de fábrica, sin error. Lo
 * que en el escritorio elige la tarjeta de sonido (device), la animación de
 * la terminal y el idioma no hace falta aquí: el teléfono lleva el sonido
 * adonde toca, y el idioma lo guarda Android.
 */
package io.github.nivaca.pymetronome

import kotlin.math.round

data class Settings(
    val bpm: Int = Tempo.DEFAULT_BPM,
    val beats: Int = 4,
    val subdivision: Int = 1,
    val accent: Boolean = true,
    val sound: String = "wood",
    val volume: Double = 0.8,
    val boost: Boolean = false,
    val boostFactor: Double = BOOST,
    val keepAwake: Boolean = true,
    val showBeats: Boolean = true,
    val animation: String = "pendulum",
    // los de la app sola
    val keepScreenOn: Boolean = true,
    val playInBackground: Boolean = true,
) {
    companion object {
        const val MAX_BEATS = 16
        // Subdivisions of the beat: 1 none, 2 eighths, 3 triplets, 4 sixteenths
        val SUBDIVISIONS = listOf(1, 2, 3, 4)
        // Por cuánto puede multiplicar el refuerzo, y el de siempre (como en py-slowdown)
        val BOOSTS = listOf(1.2, 1.5, 1.8, 2.0, 2.5, 3.0)
        const val BOOST = 1.8
        // Las animaciones que pueden acompañar a los pulsos ("none": ninguna)
        val ANIMATIONS = listOf("pendulum", "ball", "sweep", "progress", "flash", "conductor", "none")
    }

    /** Una copia en la que cada valor que no sirve vuelve al de fábrica. */
    fun validated(): Settings {
        val good = Settings()
        return Settings(
            bpm = if (bpm in Tempo.MIN_BPM..Tempo.MAX_BPM) bpm else good.bpm,
            beats = if (beats in 1..MAX_BEATS) beats else good.beats,
            subdivision = if (subdivision in SUBDIVISIONS) subdivision else good.subdivision,
            accent = accent,
            sound = if (sound in Sounds.SOUNDS) sound else good.sound,
            // (en centésimas, como el escritorio)
            volume = if (!volume.isNaN() && volume in 0.0..1.0) round(volume * 100) / 100 else good.volume,
            boost = boost,
            boostFactor = if (boostFactor in BOOSTS) boostFactor else good.boostFactor,
            keepAwake = keepAwake,
            showBeats = showBeats,
            animation = if (animation in ANIMATIONS) animation else good.animation,
            keepScreenOn = keepScreenOn,
            playInBackground = playInBackground,
        )
    }

    /** What the clicks are multiplied by: the volume, times the boost if it is on. */
    fun gain(): Double = volume * (if (boost) boostFactor else 1.0)

    /** Whether the boost takes the loudest click above what the output can play, where it is cut off. */
    fun distorts(): Boolean = gain() > 1.0
}
