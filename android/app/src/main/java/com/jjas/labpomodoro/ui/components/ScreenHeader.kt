package com.jjas.labpomodoro.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jjas.labpomodoro.R

/**
 * Barra superior de las pantallas secundarias, como la de Android: flecha para regresar a la
 * izquierda, título (encabezado para TalkBack) y acciones a la derecha. Va fuera del desplazamiento,
 * así que no se pierde al bajar.
 *
 * Con [navigation] en false (la guía) no hay flecha: [actionLabel] se muestra como botón de texto
 * a la derecha ("Omitir").
 */
@Composable
fun ScreenHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    navigation: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        if (navigation) {
            IconButton(onClick = onAction) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = actionLabel)
            }
            Spacer(Modifier.width(4.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            // Con letra grande, dos líneas: en una se cortaba ("Estudiar con amig…")
            maxLines = if (isLargeFont()) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
        if (!navigation) TextButton(onClick = onAction) { Text(actionLabel) }
    }
}
