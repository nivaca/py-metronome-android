// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La configuración: los valores de fábrica, los que no sirven, y el mismo
 * JSON que el settings.json de py-metronome, de ida y vuelta (como
 * tests/test_settings.py).
 */
package io.github.nivaca.pymetronome

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreTest {
    @Test fun defaultsAreValid() {
        val s = Settings()
        assertEquals(s, s.validated())
        assertEquals(listOf<Any>(120, 4, 1, true, "wood"), listOf(s.bpm, s.beats, s.subdivision, s.accent, s.sound))
    }

    @Test fun badValuesGoBackToTheDefaults() {
        val bad = Settings(bpm = 5, beats = 0, subdivision = 5, sound = "bell", volume = 2.0, boostFactor = 1.7,
            animation = "fireworks")
        assertEquals(Settings(), bad.validated())
        assertEquals(Settings(), Settings(volume = Double.NaN).validated())
        assertEquals(0.35, Settings(volume = 0.3456).validated().volume, 0.0)
    }

    @Test fun roundTrip() {
        val s = Settings(bpm = 72, beats = 7, subdivision = 3, accent = false, sound = "click", volume = 0.35,
            boost = true, boostFactor = 2.5, keepAwake = false, showBeats = false, animation = "conductor",
            keepScreenOn = false, playInBackground = false)
        assertEquals(s, Store.fromJson(Store.toJson(s).toString()))
        // (lo de la app sola, con sus valores de fábrica si el archivo es del escritorio)
        assertTrue(Store.fromJson("""{"bpm": 80}""").playInBackground)
    }

    @Test fun readsTheDesktopsFile() {
        // the desktop's settings.json, with what this app does not have
        val desktop = """{"bpm": 90, "beats": 3, "subdivision": 2, "accent": true, "sound": "woodblock",
            "volume": 0.6, "boost": false, "boost_factor": 2, "device": "USB", "keep_awake": true,
            "show_beats": true, "animation": "ball", "terminal_animation": "sweep", "language": "es"}"""
        val s = Store.fromJson(desktop)
        assertEquals(Settings(bpm = 90, beats = 3, subdivision = 2, sound = "woodblock", volume = 0.6,
            boostFactor = 2.0, animation = "ball"), s)
        // y lo que escribe la app, el escritorio lo lee con sus mismos nombres
        val keys = Store.toJson(s).keys().asSequence().toSet()
        assertTrue(keys.containsAll(listOf("bpm", "beats", "subdivision", "accent", "sound", "volume", "boost",
            "boost_factor", "keep_awake", "show_beats", "animation")))
    }

    @Test fun missingBrokenAndForeign() {
        assertEquals(Settings(), Store.fromJson("{not json"))
        assertEquals(Settings(), Store.fromJson("[1, 2]"))
        // unknown keys are ignored, bad values replaced, good ones kept
        assertEquals(Settings(bpm = 90), Store.fromJson("""{"bpm": 90, "colour": "red", "beats": 99}"""))
        // un booleano no vale como número, ni un número decimal como entero
        assertEquals(Settings(), Store.fromJson("""{"bpm": true, "beats": 3.5, "accent": 1}"""))
        assertEquals(0.5, Store.fromJson("""{"volume": "0.5"}""").volume, 0.0)
    }

    @Test fun boost() {
        val s = Settings(volume = 0.5, boost = true, boostFactor = 1.5)
        assertEquals(0.75, s.gain(), 0.0)
        assertFalse(s.distorts())
        assertEquals(1.44, Settings(volume = 0.8, boost = true).gain(), 1e-9)
        assertTrue(Settings(volume = 0.8, boost = true).distorts())
        // apagado, el factor no cuenta
        assertEquals(0.8, Settings(volume = 0.8, boostFactor = 3.0).gain(), 0.0)
        assertEquals(Settings.BOOST, Store.fromJson("""{"boost_factor": 1.7}""").boostFactor, 0.0)
        assertFalse(Store.fromJson("""{"boost": "yes"}""").boost)
        assertEquals("none", JSONObject(Store.toJson(Settings(animation = "none")).toString()).getString("animation"))
    }
}
