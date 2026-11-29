// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El metrónomo que suena, uno solo para toda la app: la ventana lo empieza,
 * lo para y le pasa la configuración, y el servicio (MetronomeService) lo
 * mantiene vivo mientras suena, aunque la ventana se cierre o la pantalla se
 * apague. Así la ventana es solo una vista de lo que suena.
 */
package io.github.nivaca.pymetronome

import android.content.Context
import android.content.Intent

object Engine {
    @Volatile var player: Player? = null
        private set
    // Why it stopped by itself, for the window to say (a string resource), or 0
    @Volatile var stopReason = 0
    // The window, to be told when the playing starts or stops elsewhere (the notification, the headphones)
    var listener: (() -> Unit)? = null

    val playing: Boolean get() = player != null

    /** Starts the clicks with S and the service that keeps them going; throws if the output does not open. */
    fun start(context: Context, s: Settings) {
        if (player != null) return
        val p = Player(s)
        try {
            p.start()
        } catch (e: Exception) {
            p.stop()
            throw e
        }
        player = p
        stopReason = 0
        val app = context.applicationContext
        app.startForegroundService(Intent(app, MetronomeService::class.java))
        listener?.invoke()
    }

    /** Stops the clicks and the service; REASON (a string resource, or 0) says why, if it was not the user. */
    fun stop(context: Context, reason: Int = 0) {
        val p = player ?: return
        player = null
        p.stop()
        stopReason = reason
        val app = context.applicationContext
        app.stopService(Intent(app, MetronomeService::class.java))
        listener?.invoke()
    }

    /** New settings, heard from the next click, and shown in the notification. */
    fun configure(context: Context, s: Settings) {
        val p = player ?: return
        p.configure(s)
        MetronomeService.refresh(context.applicationContext, s)
    }
}
