package com.jjas.labpomodoro.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

const val PACKAGE = "com.jjas.labpomodoro"
private const val WAIT_MS = 5_000L

/**
 * Recorridos críticos: abrir la app, el menú, la tabla periódica, estadísticas y ajustes.
 * Los textos son los de la app en español (el emulador de pruebas está en español); si no se
 * encuentra un texto el paso se salta, así el perfil se genera aunque cambie un detalle.
 */
fun MacrobenchmarkScope.criticalJourneys() {
    device.wait(Until.hasObject(By.desc("Más opciones")), WAIT_MS)
    openFromMenu("Tabla periódica") { scrollDown() }
    openFromMenu("Sintetizador") { scrollDown() }
    openFromMenu("Estadísticas") { scrollDown(); scrollDown() }
    openFromMenu("Medallas") { scrollDown() }
    openFromMenu("Ajustes") {
        device.findObject(By.text("Temporizador"))?.click()
        device.waitForIdle()
        scrollDown()
        device.pressBack()
    }
}

private fun MacrobenchmarkScope.openFromMenu(item: String, inside: () -> Unit) {
    val menu = device.findObject(By.desc("Más opciones")) ?: return
    menu.click()
    // El menú es una hoja que se desplaza: la opción puede estar más abajo
    var option = device.wait(Until.findObject(By.text(item)), WAIT_MS)
    if (option == null) {
        device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.8f)
        option = device.wait(Until.findObject(By.text(item)), WAIT_MS)
    }
    if (option == null) {
        device.pressBack()
        return
    }
    option.click()
    device.waitForIdle()
    inside()
    device.pressBack()
    device.wait(Until.hasObject(By.desc("Más opciones")), WAIT_MS)
}

private fun MacrobenchmarkScope.scrollDown() {
    device.findObject(By.scrollable(true))?.let {
        it.setGestureMargin(device.displayWidth / 5)
        it.scroll(Direction.DOWN, 1f)
    }
    device.waitForIdle()
}
