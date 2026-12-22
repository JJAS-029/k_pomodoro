package com.jjas.labpomodoro.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jjas.labpomodoro.core.di.ApplicationScope
import com.jjas.labpomodoro.timer.TimerEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Botones de la notificación, del widget y de la ventana flotante (pausar, continuar, saltar,
 * detener). Un broadcast llega aunque Android haya cerrado la app; arrancar el servicio desde
 * segundo plano, en cambio, puede estar prohibido y el toque se perdería.
 */
@AndroidEntryPoint
class TimerActionReceiver : BroadcastReceiver() {

    @Inject lateinit var engine: TimerEngine

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                engine.ensureRestored()
                when (intent.action) {
                    TimerService.ACTION_PAUSE -> engine.pause()
                    TimerService.ACTION_RESUME -> engine.resume()
                    TimerService.ACTION_SKIP -> engine.skip()
                    TimerService.ACTION_STOP -> engine.reset()
                }
            } finally {
                pending.finish()
            }
        }
    }
}
