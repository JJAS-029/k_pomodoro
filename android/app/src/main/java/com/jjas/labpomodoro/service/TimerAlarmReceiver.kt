package com.jjas.labpomodoro.service

import kotlinx.coroutines.delay
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jjas.labpomodoro.core.di.ApplicationScope
import com.jjas.labpomodoro.timer.TimerEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Recibe la alarma de fin de sesión y le avisa al motor. */
@AndroidEntryPoint
class TimerAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var engine: TimerEngine

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        // goAsync mantiene despierto al teléfono hasta que el motor termine de procesar
        val pending = goAsync()
        scope.launch {
            try {
                engine.onDeadline()
                // El teléfono sigue despierto mientras suena y vibra el aviso (si la app estaba
                // cerrada, el sonido aún tiene que cargar). Al terminar el plan no hay servicio que
                // lo mantenga
                delay(EFFECTS_GRACE_MILLIS)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Lo que dura el aviso de fin de sesión (carga del sonido y vibración de ~2 s). */
private const val EFFECTS_GRACE_MILLIS = 4_000L
