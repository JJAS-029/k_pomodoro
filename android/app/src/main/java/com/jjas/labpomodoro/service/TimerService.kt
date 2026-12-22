package com.jjas.labpomodoro.service

import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.PowerManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.jjas.labpomodoro.timer.TimerEngine
import com.jjas.labpomodoro.timer.TimerState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Servicio en primer plano mientras hay un plan en curso: mantiene vivo el proceso, muestra la
 * cuenta regresiva y atiende los botones de la notificación. Se detiene solo cuando el plan acaba.
 */
@AndroidEntryPoint
class TimerService : Service() {

    @Inject lateinit var engine: TimerEngine

    @Inject lateinit var notifications: TimerNotifications

    private val scope = MainScope()
    private val power by lazy { getSystemService(PowerManager::class.java) }

    override fun onCreate() {
        super.onCreate()
        notifications.ensureChannel()
        startInForeground()
        ContextCompat.registerReceiver(
            this,
            refreshReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        scope.launch {
            // Si Android reinició el servicio tras cerrar la app, primero se recupera el plan
            engine.ensureRestored()
            engine.state.collectLatest { state ->
                if (state is TimerState.Active) {
                    // El cronómetro avanza solo; la barra del plan se refresca cada 30 s mientras corre
                    var first = true
                    do {
                        // Al cruzar el segundo, para que el cronómetro de la notificación vaya parejo con la app
                        if (!state.isPaused) delay(state.millisToNextSecond(SystemClock.elapsedRealtime()))
                        // Con la pantalla apagada nadie ve la barra: solo se publica al cambiar de
                        // estado (cada publicación despierta al sistema). El cronómetro sigue solo
                        if (first || power.isInteractive) {
                            notifications.notify(
                                notifications.build(state, SystemClock.elapsedRealtime(), System.currentTimeMillis())
                            )
                        }
                        first = false
                        if (state.isPaused) break
                        delay(PROGRESS_REFRESH_MILLIS)
                    } while (true)
                } else {
                    ServiceCompat.stopForeground(this@TimerService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // startForegroundService exige llamar a startForeground en cada arranque
        startInForeground()
        when (intent?.action) {
            ACTION_PAUSE -> scope.launch { engine.pause() }
            ACTION_RESUME -> scope.launch { engine.resume() }
            ACTION_SKIP -> scope.launch { engine.skip() }
            ACTION_STOP -> scope.launch { engine.reset() }
        }
        // Si el sistema mata el proceso, lo vuelve a crear y el motor recupera el plan guardado
        return START_STICKY
    }

    private fun startInForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        val notification = notifications.build(engine.state.value, SystemClock.elapsedRealtime(), System.currentTimeMillis())
        ServiceCompat.startForeground(this, TimerNotifications.NOTIFICATION_ID, notification, type)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * El cronómetro de la notificación cuenta con la hora de pared: si el usuario o la red la
     * cambian, se vuelve a publicar. Al encender la pantalla también, porque con ella apagada la
     * barra del plan no se refresca.
     */
    private val refreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val state = engine.state.value as? TimerState.Active ?: return
            notifications.notify(notifications.build(state, SystemClock.elapsedRealtime(), System.currentTimeMillis()))
            // Revisa si la sesión ya terminó (la alarma pudo atrasarse en reposo) y, si no, vuelve
            // a programar la alarma: la de despertador va en hora de pared
            scope.launch { engine.onDeadline() }
        }
    }

    override fun onDestroy() {
        unregisterReceiver(refreshReceiver)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PAUSE = "com.jjas.labpomodoro.action.PAUSE"
        const val ACTION_RESUME = "com.jjas.labpomodoro.action.RESUME"
        const val ACTION_SKIP = "com.jjas.labpomodoro.action.SKIP"
        const val ACTION_STOP = "com.jjas.labpomodoro.action.STOP"
        private const val PROGRESS_REFRESH_MILLIS = 30_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
        }

        /** Para los botones de la notificación y de la ventana PiP. */
        fun actionIntent(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, TimerActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
