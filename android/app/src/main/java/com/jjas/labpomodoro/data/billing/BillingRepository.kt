package com.jjas.labpomodoro.data.billing

import android.os.SystemClock
import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.core.di.ApplicationScope
import com.jjas.labpomodoro.data.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Period
import javax.inject.Inject
import javax.inject.Singleton

/** Una forma de comprar Pro, con el precio ya formateado por Google Play en la moneda local. */
data class ProOffer(
    val plan: ProPlan,
    val price: String,
    /** Precio en millonésimas de la moneda, para calcular el ahorro del plan anual. */
    val priceMicros: Long,
    /** Días de prueba gratis (solo suscripciones, si Google Play se la ofrece a este usuario). */
    val trialDays: Int? = null,
    internal val details: ProductDetails,
    internal val offerToken: String?,
)

enum class ProPlan { MONTHLY, YEARLY, LIFETIME }

sealed interface StoreState {
    data object Connecting : StoreState

    /** La tienda respondió pero no hay productos (por ejemplo, la app aún no está en Google Play). */
    data object NoProducts : StoreState

    data class Unavailable(val message: String) : StoreState

    data class Ready(val offers: List<ProOffer>) : StoreState
}

/**
 * Compras con Google Play. Pro se puede tener de dos formas:
 * - Suscripción [PRO_SUBSCRIPTION] con los planes base [BASE_PLAN_MONTHLY] y [BASE_PLAN_YEARLY].
 * - Pago único [PRO_LIFETIME].
 *
 * El resultado se guarda en DataStore para que Pro funcione sin conexión; solo se quita cuando
 * Google Play confirma que ya no hay compra vigente (suscripción cancelada y vencida o reembolso).
 */
@Singleton
class BillingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<StoreState>(StoreState.Connecting)
    val state: StateFlow<StoreState> = _state.asStateFlow()

    /** Mensaje para el usuario tras una compra (pendiente, error, gracias). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val refreshLock = Mutex()

    private val _purchasesChecked = MutableStateFlow(false)

    /**
     * true cuando Google Play ya respondió (o falló) la primera revisión de compras. En una
     * instalación nueva de alguien con Pro, hasta entonces la app aún se cree gratis.
     */
    val purchasesChecked: StateFlow<Boolean> = _purchasesChecked.asStateFlow()

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingResponseCode.OK -> scope.launch { handlePurchases(purchases.orEmpty(), fromCheckout = true) }
            BillingResponseCode.USER_CANCELED -> Unit
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            else -> _message.value = context.getString(
                R.string.set_billing_purchase_failed,
                result.debugMessage.ifBlank { result.responseCode.toString() },
            )
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(purchasesListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Se conecta y revisa compras; se llama al abrir la app. */
    fun start() {
        if (client.isReady) {
            refresh()
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingResponseCode.OK) {
                    refresh()
                } else {
                    _state.value = StoreState.Unavailable(unavailableMessage(result))
                    _purchasesChecked.value = true
                }
            }

            // Con enableAutoServiceReconnection la librería reconecta sola al siguiente uso
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    /** Vuelve a consultar productos y compras (al abrir la pantalla Pro o "Restaurar compras"). */
    private var lastRefreshElapsed = 0L

    /** Como [refresh], pero solo si pasaron más de [REFRESH_COOLDOWN_MILLIS] desde la última. */
    fun refreshIfStale() {
        if (SystemClock.elapsedRealtime() - lastRefreshElapsed < REFRESH_COOLDOWN_MILLIS) return
        refresh()
    }

    fun refresh() {
        lastRefreshElapsed = SystemClock.elapsedRealtime()
        scope.launch {
            refreshLock.withLock {
                if (!client.isReady) {
                    _purchasesChecked.value = true
                    return@withLock
                }
                // Un fallo de la tienda nunca debe cerrar la app
                runCatching {
                    // Primero las compras: de ellas depende si se cargan anuncios al abrir
                    syncPurchases()
                    _purchasesChecked.value = true
                    loadOffers()
                }.onFailure { _state.value = StoreState.Unavailable(context.getString(R.string.set_billing_no_response)) }
                _purchasesChecked.value = true
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    /** Abre la hoja de pago de Google Play. */
    fun purchase(activity: Activity, offer: ProOffer) {
        val product = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.details)
            .apply { offer.offerToken?.let(::setOfferToken) }
            .build()
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product)).build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingResponseCode.OK) {
            _message.value = context.getString(R.string.set_billing_open_failed, result.responseCode)
        }
    }

    private suspend fun loadOffers() {
        // Google Play pide una consulta por tipo de producto
        val results = listOf(
            PRO_SUBSCRIPTION to ProductType.SUBS,
            PRO_LIFETIME to ProductType.INAPP,
        ).map { (id, type) ->
            client.queryProductDetails(
                QueryProductDetailsParams.newBuilder().setProductList(listOf(product(id, type))).build()
            )
        }
        results.firstOrNull { it.billingResult.responseCode != BillingResponseCode.OK }?.let {
            _state.value = StoreState.Unavailable(unavailableMessage(it.billingResult))
            return
        }
        val offers = results.flatMap { it.productDetailsList.orEmpty() }.flatMap(::toOffers).sortedBy { it.plan }
        _state.value = if (offers.isEmpty()) StoreState.NoProducts else StoreState.Ready(offers)
    }

    private fun toOffers(details: ProductDetails): List<ProOffer> = when (details.productId) {
        PRO_LIFETIME -> listOfNotNull(
            details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.let {
                ProOffer(ProPlan.LIFETIME, it.formattedPrice, it.priceAmountMicros, details = details, offerToken = it.offerToken)
            }
        )
        PRO_SUBSCRIPTION -> details.subscriptionOfferDetails.orEmpty()
            .groupBy { it.basePlanId }
            .mapNotNull { (basePlanId, offers) ->
                val plan = when (basePlanId) {
                    BASE_PLAN_MONTHLY -> ProPlan.MONTHLY
                    BASE_PLAN_YEARLY -> ProPlan.YEARLY
                    else -> return@mapNotNull null
                }
                // Google Play solo manda la oferta de prueba a quien todavía puede usarla
                val trial = offers.firstOrNull { offer ->
                    offer.pricingPhases.pricingPhaseList.firstOrNull()?.priceAmountMicros == 0L
                }
                val offer = trial ?: offers.firstOrNull { it.offerId == null } ?: return@mapNotNull null
                // La última fase es el precio normal (las anteriores son la prueba o descuentos)
                val phase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
                val trialDays = trial?.pricingPhases?.pricingPhaseList?.firstOrNull()?.billingPeriod?.let(::periodDays)
                ProOffer(plan, phase.formattedPrice, phase.priceAmountMicros, trialDays, details, offer.offerToken)
            }
        else -> emptyList()
    }

    /** Revisa lo que el usuario tiene comprado y actualiza Pro. */
    private suspend fun syncPurchases() {
        val subs = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build())
        val inApp = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build())
        // Si alguna consulta falla no se toca nada: mejor no quitarle Pro a alguien por un error de red
        if (subs.billingResult.responseCode != BillingResponseCode.OK ||
            inApp.billingResult.responseCode != BillingResponseCode.OK
        ) return
        handlePurchases(subs.purchasesList + inApp.purchasesList, fromCheckout = false)
    }

    private suspend fun handlePurchases(purchases: List<Purchase>, fromCheckout: Boolean) {
        val ours = purchases.filter { p -> p.products.any { it == PRO_SUBSCRIPTION || it == PRO_LIFETIME } }
        val owned = ours.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        // Google reembolsa las compras que no se confirman en 3 días
        owned.filter { !it.isAcknowledged }.forEach { purchase ->
            client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
            )
        }
        when {
            owned.isNotEmpty() -> {
                settings.setProPurchased(true)
                if (fromCheckout) _message.value = context.getString(R.string.set_billing_thanks)
            }
            ours.any { it.purchaseState == Purchase.PurchaseState.PENDING } ->
                _message.value = context.getString(R.string.set_billing_pending)
            // Desde el pago llegan solo las compras nuevas; la lista completa viene de syncPurchases
            !fromCheckout -> settings.setProPurchased(false)
        }
    }

    /** Días de un periodo ISO 8601 de Google Play ("P3D", "P1W"). */
    private fun periodDays(period: String): Int? = runCatching { Period.parse(period) }
        .getOrNull()
        ?.let { it.days + it.months * 30 + it.years * 365 }
        ?.takeIf { it > 0 }

    private fun product(id: String, type: String) =
        QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(type).build()

    private fun unavailableMessage(result: BillingResult) = when (result.responseCode) {
        BillingResponseCode.SERVICE_UNAVAILABLE, BillingResponseCode.NETWORK_ERROR -> context.getString(R.string.set_billing_no_connection)
        // Pasa cuando no hay cuenta de Google Play o la app aún no está publicada
        BillingResponseCode.BILLING_UNAVAILABLE, BillingResponseCode.SERVICE_DISCONNECTED,
        BillingResponseCode.ITEM_UNAVAILABLE, BillingResponseCode.DEVELOPER_ERROR ->
            context.getString(R.string.set_billing_unavailable)
        else -> context.getString(R.string.set_billing_error_code, result.responseCode)
    }

    companion object {
        const val PRO_SUBSCRIPTION = "pro_subscription"
        const val BASE_PLAN_MONTHLY = "monthly"
        const val BASE_PLAN_YEARLY = "yearly"
        const val PRO_LIFETIME = "pro_lifetime"
    }
}

/** Al volver a la app, consultar la tienda como mucho cada 10 minutos. */
private const val REFRESH_COOLDOWN_MILLIS = 10 * 60_000L
