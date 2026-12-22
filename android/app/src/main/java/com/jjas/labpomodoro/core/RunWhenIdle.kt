package com.jjas.labpomodoro.core

import android.os.Looper

/**
 * Corre [block] en el hilo principal cuando quede libre: al arrancar, eso es justo después de
 * dibujar la primera pantalla. Para lo que no hace falta en el primer cuadro (Billing, Firebase,
 * atajos, el reloj…), que así no retrasa el arranque.
 */
fun runWhenIdle(block: () -> Unit) {
    Looper.getMainLooper().queue.addIdleHandler {
        block()
        false
    }
}
