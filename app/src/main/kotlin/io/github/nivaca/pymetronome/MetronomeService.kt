// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El servicio que deja sonar el metrónomo con la pantalla apagada o con la
 * app en segundo plano: un servicio en primer plano de reproducción, con su
 * notificación (el tempo y el compás, y un botón para parar), y un bloqueo
 * parcial que mantiene despierto el procesador mientras suena.
 *
 * También para los golpes al desconectarse los auriculares, como hacen los
 * reproductores de música, y al quitar la app de las recientes.
 */
package io.github.nivaca.pymetronome

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.os.IBinder
import android.os.PowerManager

class MetronomeService : Service() {
    companion object {
        private const val CHANNEL = "playing"
        private const val ID = 1
        private const val STOP = "io.github.nivaca.pymetronome.STOP"
        // Un tope de horas para el bloqueo, por si algo falla y nadie lo suelta
        private const val WAKE_LIMIT = 6 * 60 * 60 * 1000L

        /** The text of the notification: "120 BPM · Allegro · 4 beats". */
        fun summary(context: Context, s: Settings) = "${s.bpm} BPM · ${Tempo.marking(s.bpm.toDouble())} · " +
            context.resources.getQuantityString(R.plurals.beats, s.beats, s.beats)

        /** The notification shown again, with the settings S (nothing if the service is not running). */
        fun refresh(context: Context, s: Settings) {
            if (!running) return
            context.getSystemService(NotificationManager::class.java).notify(ID, notification(context, s))
        }

        @Volatile private var running = false

        private fun notification(context: Context, s: Settings): Notification {
            // Un toque abre la ventana; Parar detiene los golpes
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            val stop = PendingIntent.getService(context, 1, Intent(context, MetronomeService::class.java)
                .setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
            return Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.notification_title))
                .setContentText(summary(context, s))
                .setContentIntent(open)
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_TRANSPORT)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_stop), context.getString(R.string.stop), stop).build())
                .build()
        }
    }

    private var wake: PowerManager.WakeLock? = null
    private var receiving = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // (el canal se crea cada vez: si ya existe, Android lo deja como está)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val p = Engine.player
        // El botón Parar de la notificación, o un arranque sin nada que tocar
        if (intent?.action == STOP || p == null) {
            startForeground(ID, notification(this, p?.settings ?: Settings()),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            Engine.stop(this)
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(ID, notification(this, p.settings), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        running = true
        // The processor kept awake while it plays, so that the thread of the clicks is never late
        if (wake == null) {
            wake = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "py-metronome:clicks").apply { acquire(WAKE_LIMIT) }
        }
        if (!receiving) {
            registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
            receiving = true
        }
        // (si el sistema mata el proceso, no vuelve a sonar solo)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Quitada de las recientes, la app deja de sonar
        Engine.stop(this)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        running = false
        if (receiving) {
            unregisterReceiver(noisy)
            receiving = false
        }
        wake?.let { if (it.isHeld) it.release() }
        wake = null
        // (si el sistema lo cierra por su cuenta, los golpes paran con él)
        Engine.stop(this)
        super.onDestroy()
    }

    // Si se desconectan los auriculares, para: que los golpes no salgan de pronto por el altavoz
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) Engine.stop(context, R.string.unplugged)
        }
    }
}
