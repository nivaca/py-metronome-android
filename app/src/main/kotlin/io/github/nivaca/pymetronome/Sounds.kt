// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los sonidos del metrónomo: el golpe del acento, el del pulso y el de la
 * subdivisión, los mismos siete de sounds.py de py-metronome.
 *
 * Cada sonido es un arreglo corto de muestras float, hecho una vez y
 * mezclado después donde cae cada golpe. La madera viene de la cuenta previa
 * de py-slowdown: una nota y su octava que se apagan pronto. La caja china
 * tiene tres modos inarmónicos sobre el ruido del golpe; el cencerro, dos
 * cuadradas desafinadas; las claves, un tono agudo casi puro; el hi-hat,
 * ruido muy brillante con un brillo metálico; el pitido es un seno y el clic,
 * ruido filtrado muy breve. El ruido sale de java.util.Random con una semilla
 * fija: no es el de numpy, pero es siempre el mismo.
 */
package io.github.nivaca.pymetronome

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin

object Sounds {
    val SOUNDS = listOf("wood", "woodblock", "cowbell", "claves", "hihat", "beep", "click")
    val KINDS = listOf("accent", "beat", "sub")

    // Length of every sound, in seconds
    const val LENGTH = 0.06
    // La subida del principio (segundos), para que el golpe no chasquee
    const val RISE = 0.002

    // La altura de cada golpe: el acento más agudo, la subdivisión más grave
    val PITCH = mapOf("accent" to 1760.0, "beat" to 1320.0, "sub" to 990.0)
    // Loudness of each kind, before the volume
    val LEVEL = mapOf("accent" to 1.0, "beat" to 0.7, "sub" to 0.4)

    // The woodblock: the lowest mode of each kind
    val WOODBLOCK_PITCH = mapOf("accent" to 1050.0, "beat" to 800.0, "sub" to 620.0)
    // Sus modos: la razón con el más grave, la amplitud y el tiempo de caída (segundos)
    val WOODBLOCK_MODES = listOf(Triple(1.0, 1.0, 0.018), Triple(2.43, 0.5, 0.009), Triple(3.87, 0.25, 0.005))

    // El cencerro de las cajas de ritmos: dos cuadradas a algo menos de una quinta
    val COWBELL = listOf(540.0, 800.0)
    // Claves: a nearly pure tone, high and short
    const val CLAVES = 2500.0
    // Hi-hat: the metallic tones under its noise
    val HIHAT_TONES = listOf(3205.0, 4304.0, 5369.6, 6522.7)

    /** An exponential decay of DECAY seconds, with a short rise at the start. */
    private fun envelope(n: Int, rate: Int, decay: Double): DoubleArray {
        val env = DoubleArray(n) { exp(-(it.toDouble() / rate) / decay) }
        val rise = maxOf(1, (RISE * rate).toInt())
        // (como linspace(0, 1, rise): con un solo punto, cero)
        for (i in 0 until minOf(rise, n)) env[i] *= if (rise > 1) i.toDouble() / (rise - 1) else 0.0
        return env
    }

    /** The last 10 ms faded out, so that a sound never ends with a click. */
    private fun fadeOut(x: DoubleArray, rate: Int) {
        val fade = maxOf(1, (0.01 * rate).toInt())
        val n = x.size
        for (k in 0 until minOf(fade, n)) x[n - fade + k] *= if (fade > 1) 1.0 - k.toDouble() / (fade - 1) else 0.0
    }

    /** N + EXTRA uniform values in -1..1, from a fixed SEED. */
    private fun uniform(seed: Long, count: Int): DoubleArray {
        val r = Random(seed)
        return DoubleArray(count) { r.nextDouble() * 2.0 - 1.0 }
    }

    /** The samples of SOUND for KIND (accent, beat or sub) at RATE, peak at its LEVEL. */
    fun make(sound: String, kind: String, rate: Int): FloatArray {
        val n = (LENGTH * rate).toInt()
        val t = DoubleArray(n) { it.toDouble() / rate }
        val pitch = PITCH.getValue(kind)
        val k = KINDS.indexOf(kind)
        val x = DoubleArray(n)
        when (sound) {
            "beep" -> {
                // un seno con una caída lenta y un final suave
                val env = envelope(n, rate, 0.04)
                for (i in 0 until n) x[i] = sin(2 * PI * pitch * 0.6 * t[i]) * env[i]
                fadeOut(x, rate)
            }
            "cowbell" -> {
                // Dos cuadradas de banda limitada (armónicos impares hasta el quinto)
                val ratio = pitch / PITCH.getValue("beat")
                for (f in COWBELL) for (h in listOf(1, 3, 5)) for (i in 0 until n)
                    x[i] += sin(2 * PI * f * ratio * h * t[i]) / h
                // a dry hit and a short tail
                val a = envelope(n, rate, 0.008)
                val b = envelope(n, rate, 0.04)
                for (i in 0 until n) x[i] *= 0.6 * a[i] + 0.4 * b[i]
                fadeOut(x, rate)
            }
            "claves" -> {
                // (un tono y un poco de su modo de arriba, que se apaga antes)
                val f = CLAVES * pitch / PITCH.getValue("beat")
                val a = envelope(n, rate, 0.012)
                val b = envelope(n, rate, 0.004)
                for (i in 0 until n) x[i] = sin(2 * PI * f * t[i]) * a[i] + 0.15 * sin(2 * PI * f * 2.76 * t[i]) * b[i]
            }
            "hihat" -> {
                // Ruido muy brillante (dos diferencias le quitan los graves) y los tonos metálicos debajo
                val u = uniform(20L + k, n + 2)
                val decay = mapOf("accent" to 0.03, "beat" to 0.018, "sub" to 0.01).getValue(kind)
                val env = envelope(n, rate, decay)
                for (i in 0 until n) {
                    val noise = (u[i + 2] - 2 * u[i + 1] + u[i]) / 4
                    val metal = HIHAT_TONES.sumOf { sign(sin(2 * PI * it * t[i])) } / HIHAT_TONES.size
                    x[i] = (noise + 0.3 * metal) * env[i]
                }
                fadeOut(x, rate)
            }
            "click" -> {
                // White noise through a first difference (brighter), very short
                val u = uniform(k.toLong(), n + 1)
                val env = envelope(n, rate, if (kind != "accent") 0.003 else 0.005)
                for (i in 0 until n) x[i] = (u[i + 1] - u[i]) * env[i]
                // el acento lleva además un poco de tono, para distinguirlo
                if (kind == "accent") {
                    val tone = envelope(n, rate, 0.01)
                    for (i in 0 until n) x[i] += 0.5 * sin(2 * PI * pitch * t[i]) * tone[i]
                }
            }
            "woodblock" -> {
                // Modos inarmónicos: no hay octava, por eso suena a madera hueca
                val base = WOODBLOCK_PITCH.getValue(kind)
                for ((ratio, amplitude, decay) in WOODBLOCK_MODES) {
                    val env = envelope(n, rate, decay)
                    for (i in 0 until n) x[i] += amplitude * sin(2 * PI * base * ratio * t[i]) * env[i]
                }
                // the blow of the stick: bright noise of a couple of milliseconds
                val u = uniform(10L + k, n + 1)
                val env = envelope(n, rate, 0.0015)
                for (i in 0 until n) x[i] += 0.3 * (u[i + 1] - u[i]) * env[i]
                fadeOut(x, rate)
            }
            else -> {
                // madera: la nota y su octava, que se apagan pronto
                val env = envelope(n, rate, 0.015)
                for (i in 0 until n)
                    x[i] = (sin(2 * PI * pitch * t[i]) + 0.35 * sin(2 * PI * 2 * pitch * t[i])) * env[i]
            }
        }
        val peak = x.maxOfOrNull { abs(it) } ?: 0.0
        val level = LEVEL.getValue(kind)
        return FloatArray(n) { (if (peak > 0) x[it] / peak * level else x[it]).toFloat() }
    }

    /** {kind: samples} of SOUND at RATE, for the three kinds (an unknown sound is the wood). */
    fun bank(sound: String, rate: Int): Map<String, FloatArray> {
        val s = if (sound in SOUNDS) sound else SOUNDS[0]
        return KINDS.associateWith { make(s, it, rate) }
    }
}
