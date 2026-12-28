package com.jjas.labpomodoro.ui.pro

import com.jjas.labpomodoro.ui.components.isLargeFont
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.shape.CircleShape
import com.jjas.labpomodoro.ui.components.ScreenHeader
import com.jjas.labpomodoro.ui.components.readableWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jjas.labpomodoro.BuildConfig
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.data.billing.BillingRepository
import com.jjas.labpomodoro.data.billing.ProOffer
import com.jjas.labpomodoro.data.billing.ProPlan
import com.jjas.labpomodoro.data.billing.StoreState
import com.jjas.labpomodoro.data.repository.InventoryRepository
import com.jjas.labpomodoro.data.repository.LabRepository
import com.jjas.labpomodoro.data.repository.SessionRepository
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.domain.model.AppSettings
import com.jjas.labpomodoro.domain.model.SessionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class ProViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val sessions: SessionRepository,
    private val billing: BillingRepository,
    private val inventory: InventoryRepository,
    private val lab: LabRepository,
    private val clock: Clock,
) : ViewModel() {

    val prefs: StateFlow<AppSettings?> = settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val store: StateFlow<StoreState> = billing.state
    val message: StateFlow<String?> = billing.message

    init {
        billing.refresh()
    }

    fun buy(activity: Activity, offer: ProOffer) = billing.purchase(activity, offer)

    fun restore() = billing.refresh()

    fun clearMessage() = billing.clearMessage()

    fun setPro(enabled: Boolean) {
        viewModelScope.launch { settings.setPro(enabled) }
    }

    /** Solo pruebas: descubre los elementos que falten, para ver la celebración final. */
    fun completeTable() {
        viewModelScope.launch {
            val missing = inventory.items.first().filter { it.firstObtainedAtMillis == null }
            missing.forEach { inventory.add(it.element.atomicNumber) }
        }
    }

    /** Solo pruebas: obtiene cinco veces cada elemento, para ver la maestría y sus celebraciones. */
    fun addFiveOfEach() {
        viewModelScope.launch { lab.grantEachForTesting(5) }
    }

    /** Solo pruebas: guarda una hora de trabajo completada para ganar elementos sin esperar. */
    fun addTestFocusHour() {
        viewModelScope.launch {
            val end = clock.instant()
            sessions.record(SessionType.WORK, end.minusSeconds(3600), end, 3600, 3600, completed = true)
        }
    }
}

/**
 * Lo que trae Pro, en grupos, con íconos vectoriales (los emojis se leían en voz alta y con poco
 * contraste).
 */
private val BENEFITS: List<Pair<Int, List<Pair<Int, Int>>>> = listOf(
    R.string.pro_group_focus to listOf(
        R.drawable.ic_block to R.string.set_pro_benefit_no_ads,
        R.drawable.ic_flask to R.string.set_pro_benefit_focus,
        R.drawable.ic_headphones to R.string.set_pro_benefit_sounds,
        R.drawable.ic_moon to R.string.set_pro_benefit_ambient,
        R.drawable.ic_sparkles to R.string.set_pro_benefit_clean,
    ),
    R.string.pro_group_together to listOf(
        R.drawable.ic_group to R.string.set_pro_benefit_rooms,
        R.drawable.ic_watch to R.string.set_pro_benefit_watch,
    ),
    R.string.pro_group_look to listOf(
        R.drawable.ic_palette to R.string.set_pro_benefit_colors,
        R.drawable.ic_beaker to R.string.set_pro_benefit_palettes,
        R.drawable.ic_search to R.string.set_pro_benefit_glass,
        R.drawable.ic_atom to R.string.set_pro_benefit_atom_cloud,
    ),
    R.string.pro_group_data to listOf(
        R.drawable.ic_chart to R.string.set_pro_benefit_places,
        R.drawable.ic_description to R.string.set_pro_benefit_export,
    ),
)

/** Insignia "Activo" junto al título cuando ya se tiene Pro. */
@Composable
private fun ProActiveBadge() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            stringResource(R.string.pro_active),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
    // La barra deja 16 dp al final (pensados para íconos); el contenido va a 24
    Spacer(Modifier.width(8.dp))
}

@Composable
fun ProScreen(onBack: () -> Unit, viewModel: ProViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val purchased = prefs?.proPurchased == true

    LaunchedEffect(Unit) { viewModel.clearMessage() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // La barra queda fija arriba; lo demás se desplaza
        Column(Modifier.safeDrawingPadding().readableWidth()) {
            ScreenHeader("Lab Pomodoro Pro", stringResource(R.string.nav_back), onBack, Modifier.padding(start = 8.dp, end = 16.dp)) {
                // Pro activo: insignia en vez de una palomita en el título
                if (prefs?.isPro == true) ProActiveBadge()
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                // Los beneficios en una tarjeta, por grupos
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(16.dp)) {
                        BENEFITS.forEachIndexed { i, (group, items) ->
                            if (i > 0) Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(group),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.semantics { heading() },
                            )
                            items.forEach { (icon, text) ->
                                // Ícono a la altura de la primera línea: con letra grande cada beneficio
                                // ocupa varias y centrado quedaba flotando a media frase
                                Row(Modifier.padding(vertical = if (isLargeFont()) 10.dp else 6.dp)) {
                                    Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp).size(24.dp))
                                    Spacer(Modifier.width(14.dp))
                                    Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))

                message?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                }

                if (purchased) {
                    Text(stringResource(R.string.set_pro_owned), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = {
                        // Las suscripciones se administran (cancelar, cambiar de plan) en Google Play
                        val uri = "https://play.google.com/store/account/subscriptions?package=${context.packageName}".toUri()
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }) { Text(stringResource(R.string.set_pro_manage)) }
                } else {
                    when (val s = store) {
                        StoreState.Connecting -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.padding(end = 12.dp))
                            Text(stringResource(R.string.set_pro_connecting))
                        }
                        StoreState.NoProducts -> Note(stringResource(R.string.set_pro_not_published))
                        is StoreState.Unavailable -> Note(s.message)
                        is StoreState.Ready -> Offers(s.offers, onBuy = { offer -> activity?.let { viewModel.buy(it, offer) } })
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = viewModel::restore) { Text(stringResource(R.string.set_pro_restore)) }

                // Solo en compilaciones de prueba, para probar las funciones Pro sin comprar
                if (BuildConfig.DEBUG) {
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.set_pro_debug_toggle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = prefs?.proTesting == true, onCheckedChange = viewModel::setPro)
                    }
                    TextButton(onClick = viewModel::addTestFocusHour) { Text(stringResource(R.string.set_pro_debug_hour)) }
                    TextButton(onClick = viewModel::completeTable) { Text(stringResource(R.string.set_pro_debug_table)) }
                    TextButton(onClick = viewModel::addFiveOfEach) { Text(stringResource(R.string.set_pro_debug_five)) }
                }
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Offers(offers: List<ProOffer>, onBuy: (ProOffer) -> Unit) {
    val monthly = offers.firstOrNull { it.plan == ProPlan.MONTHLY }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        offers.forEach { offer ->
            val (title, period) = when (offer.plan) {
                ProPlan.MONTHLY -> stringResource(R.string.set_pro_monthly) to stringResource(R.string.set_pro_per_month)
                ProPlan.YEARLY -> stringResource(R.string.set_pro_yearly) to stringResource(R.string.set_pro_per_year)
                ProPlan.LIFETIME -> stringResource(R.string.set_pro_lifetime) to stringResource(R.string.set_pro_one_time)
            }
            // Cuánto ahorra el anual frente a pagar 12 meses
            val savings = if (offer.plan == ProPlan.YEARLY && monthly != null && monthly.priceMicros > 0) {
                (100 - offer.priceMicros * 100.0 / (monthly.priceMicros * 12)).roundToInt().takeIf { it > 0 }
            } else {
                null
            }
            OfferCard(
                title = title,
                price = offer.trialDays?.let { pluralStringResource(R.plurals.set_pro_trial, it, it, offer.price) } ?: offer.price,
                period = period,
                badge = savings?.let { stringResource(R.string.set_pro_savings, it) }
                    ?: if (offer.plan == ProPlan.LIFETIME) stringResource(R.string.set_pro_no_subscription) else null,
                highlighted = offer.plan == ProPlan.YEARLY,
                action = stringResource(if (offer.trialDays != null) R.string.set_pro_try else R.string.set_pro_choose),
                onClick = { onBuy(offer) },
            )
        }
        Note(stringResource(R.string.set_pro_renew_note))
    }
}

@Composable
private fun OfferCard(
    title: String,
    price: String,
    period: String,
    badge: String?,
    highlighted: Boolean,
    action: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text("$price $period", style = MaterialTheme.typography.bodyLarge)
                badge?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
            }
            Button(onClick = onClick) { Text(action) }
        }
    }
}
