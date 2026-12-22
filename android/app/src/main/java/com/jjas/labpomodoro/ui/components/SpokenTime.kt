package com.jjas.labpomodoro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.jjas.labpomodoro.R

/** "24 minutos y 41 segundos", "25 minutos" o "40 segundos": sin las partes en cero. */
@Composable
fun spokenDuration(millis: Long): String {
    val total = ((millis + 999) / 1000).toInt().coerceAtLeast(0)
    val minutes = total / 60
    val seconds = total % 60
    val m = pluralStringResource(R.plurals.a11y_minutes, minutes, minutes)
    val s = pluralStringResource(R.plurals.a11y_seconds, seconds, seconds)
    val both = stringResource(R.string.a11y_and, m, s)
    return when {
        seconds == 0 -> m
        minutes == 0 -> s
        else -> both
    }
}

/** Lo que TalkBack dice del reloj: "Quedan 24 minutos y 41 segundos" en vez de "24 dos puntos 41". */
@Composable
fun spokenTimeLeft(millis: Long): String = stringResource(R.string.a11y_time_left_single, spokenDuration(millis))
