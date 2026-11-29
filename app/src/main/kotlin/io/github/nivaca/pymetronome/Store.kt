// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La configuración como el mismo JSON que py-metronome guarda en
 * ~/.config/py-metronome/settings.json: las mismas claves y los mismos
 * valores, de modo que un archivo del escritorio se puede pegar aquí
 * (Ajustes > Importar) y la configuración de aquí llevarse al escritorio. Lo
 * que el escritorio tiene y aquí no (device, terminal_animation, language)
 * se lee sin error y se deja de lado.
 */
package io.github.nivaca.pymetronome

import org.json.JSONException
import org.json.JSONObject

object Store {
    /** S as the JSON of py-metronome's settings.json (and this app's own keys). */
    fun toJson(s: Settings): JSONObject = JSONObject().apply {
        put("bpm", s.bpm)
        put("beats", s.beats)
        put("subdivision", s.subdivision)
        put("accent", s.accent)
        put("sound", s.sound)
        put("volume", s.volume)
        put("boost", s.boost)
        put("boost_factor", s.boostFactor)
        put("keep_awake", s.keepAwake)
        put("show_beats", s.showBeats)
        put("animation", s.animation)
        // las de la app sola
        put("keep_screen_on", s.keepScreenOn)
        put("play_in_background", s.playInBackground)
    }

    /** The settings in TEXT, each value that is missing or wrong at its default. */
    fun fromJson(text: String): Settings {
        val o = try { JSONObject(text) } catch (_: JSONException) { return Settings() }
        val d = Settings()
        // Como en el escritorio: un booleano no vale como número, ni un número como booleano
        fun num(key: String, default: Double): Double =
            (o.opt(key) as? Number)?.toDouble() ?: (o.opt(key) as? String)?.toDoubleOrNull() ?: default
        fun int(key: String, default: Int): Int {
            val v = o.opt(key)
            return if (v is Number && v.toDouble() == Math.floor(v.toDouble())) v.toInt() else default
        }
        fun str(key: String, default: String): String = (o.opt(key) as? String) ?: default
        fun bool(key: String, default: Boolean): Boolean = (o.opt(key) as? Boolean) ?: default
        // (el escritorio escribe 2.0 o 2 para el mismo factor)
        val factor = num("boost_factor", d.boostFactor)
        return Settings(
            bpm = int("bpm", d.bpm), beats = int("beats", d.beats), subdivision = int("subdivision", d.subdivision),
            accent = bool("accent", d.accent), sound = str("sound", d.sound), volume = num("volume", d.volume),
            boost = bool("boost", d.boost),
            boostFactor = Settings.BOOSTS.firstOrNull { Math.abs(it - factor) < 1e-9 } ?: factor,
            keepAwake = bool("keep_awake", d.keepAwake), showBeats = bool("show_beats", d.showBeats),
            animation = str("animation", d.animation), keepScreenOn = bool("keep_screen_on", d.keepScreenOn),
            playInBackground = bool("play_in_background", d.playInBackground),
        ).validated()
    }
}
