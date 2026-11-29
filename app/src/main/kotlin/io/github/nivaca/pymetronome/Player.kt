// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La salida: la pista de Clicker por el altavoz o los auriculares, y qué
 * golpe se está oyendo ahora, como Metronome de engine.py de py-metronome.
 *
 * En el escritorio, PortAudio pide cada bloque y dice cuándo sonará; aquí un
 * hilo de prioridad de audio escribe bloques en un AudioTrack, que se bloquea
 * mientras su búfer está lleno, y AudioTrack.getTimestamp dice qué cuadro
 * salió por el altavoz y en qué instante. De ahí sale el cuadro que suena en
 * cada momento, y con él lo que la ventana muestra, a tiempo con lo que se
 * oye aunque los auriculares Bluetooth lo retrasen un cuarto de segundo.
 */
package io.github.nivaca.pymetronome

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process

/** Where the sound is: the frame of the click track that the speaker played at a given moment. */
data class Sync(val frame: Long, val nanos: Long)

object Position {
    /** The frame heard at NOW (nanoseconds, the clock of SYNC), or null without a sync. */
    fun heard(sync: Sync?, now: Long, rate: Int): Double? =
        sync?.let { it.frame + (now - it.nanos) / 1e9 * rate }

    /** The last click of TICKS heard by HEARD, and how far its beat has gone, from 0 (just heard) to 1 (the next
     * beat is due); (null, 0) before the first click. The animations follow it. */
    fun of(ticks: List<Tick>, heard: Double?, s: Settings, rate: Int): Pair<Tick?, Double> {
        if (heard == null) return null to 0.0
        val tick = ticks.lastOrNull { it.frame <= heard } ?: return null to 0.0
        // (el pulso de una subdivisión empezó unas subdivisiones antes)
        val beat = rate * 60.0 / s.bpm
        val start = tick.frame - tick.sub * beat / maxOf(1, s.subdivision)
        return tick to ((heard - start) / beat).coerceIn(0.0, 1.0)
    }
}

class Player(settings: Settings) {
    companion object {
        // Frames written at a time (10 ms at 48 kHz)
        const val BLOCK_SECONDS = 0.01
        // El búfer de la salida: margen para cuando el hilo tarda (como OUTPUT_LATENCY en el escritorio)
        const val BUFFER_SECONDS = 0.1
        // How often the timestamp is asked for again (it changes only by the drift of the clocks)
        const val SYNC_EVERY = 250_000_000L
    }

    var settings = settings
        private set
    val rate: Int = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC).takeIf { it > 0 } ?: Clicker.RATE
    private val clicker = Clicker(settings, rate)
    private val lock = Any()
    private var track: AudioTrack? = null
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile var error: String? = null
        private set
    private val stamp = AudioTimestamp()
    @Volatile private var sync: Sync? = null
    private var asked = 0L

    val playing: Boolean get() = running

    /** Starts the clicks from the first beat; throws if the output does not open. */
    fun start() {
        if (running) return
        val block = (BLOCK_SECONDS * rate).toInt()
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        val bytes = maxOf(min, (BUFFER_SECONDS * rate).toInt() * 4)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                .setSampleRate(rate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setBufferSizeInBytes(bytes)
            .build()
        if (t.state != AudioTrack.STATE_INITIALIZED) {
            t.release()
            throw IllegalStateException("AudioTrack")
        }
        track = t
        running = true
        // El hilo que hace y escribe los bloques; write() espera mientras el búfer está lleno
        thread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            var started = false
            try {
                while (running) {
                    val data = synchronized(lock) { clicker.render(block) }
                    val wrote = t.write(data, 0, data.size, AudioTrack.WRITE_BLOCKING)
                    if (wrote < 0) {
                        error = "AudioTrack.write: $wrote"
                        break
                    }
                    // (se empieza a tocar con el búfer ya lleno: así no falta nada al principio)
                    if (!started && clicker.frame >= bytes / 4) {
                        t.play()
                        started = true
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: e.javaClass.simpleName
            }
        }, "clicks").apply { start() }
    }

    fun stop() {
        running = false
        val t = track
        track = null
        // (stop() suelta un write() que espera)
        try { t?.pause(); t?.flush(); t?.stop() } catch (_: IllegalStateException) {}
        thread?.join(500)
        thread = null
        t?.release()
        sync = null
    }

    /** New settings while it plays, heard from the next click. */
    fun configure(s: Settings) {
        settings = s
        synchronized(lock) { clicker.configure(s) }
    }

    /** The frame of the click track that the speaker plays at NOW (System.nanoTime, the monotonic clock of the
     * timestamps), or null before the output has started. */
    fun heardFrame(now: Long = System.nanoTime()): Double? {
        val t = track ?: return null
        // El sello de tiempo se pide de vez en cuando; entre uno y otro, se cuenta
        if (sync == null || now - asked > SYNC_EVERY) {
            asked = now
            val fresh = try { t.getTimestamp(stamp) } catch (_: IllegalStateException) { false }
            if (fresh && stamp.framePosition > 0) sync = Sync(stamp.framePosition, stamp.nanoTime)
        }
        return Position.heard(sync, now, rate)
    }

    /** The last click heard by now, and how far its beat has gone (Position.of). */
    fun position(): Pair<Tick?, Double> {
        val heard = heardFrame()
        val ticks = synchronized(lock) { clicker.ticks.toList() }
        return Position.of(ticks, heard, settings, rate)
    }
}
