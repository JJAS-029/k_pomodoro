package com.jjas.labpomodoro.service

import android.app.ActivityManager
import kotlinx.coroutines.CoroutineStart
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.jjas.labpomodoro.core.di.ApplicationScope
import com.jjas.labpomodoro.data.repository.PlaceRepository
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.timer.TimerEngine
import com.jjas.labpomodoro.timer.TimerEvent
import com.jjas.labpomodoro.timer.TimerState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Lugares (Pro, opcional): al iniciar un plan toma la ubicación aproximada una sola vez (la app
 * está abierta, así que no hace falta permiso en segundo plano) y la asigna a cada sesión de ese
 * plan conforme se guarda.
 */
@Singleton
class PlaceTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val engine: TimerEngine,
    private val settings: SettingsRepository,
    private val places: PlaceRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    @Volatile private var currentPlaceId: Long? = null

    // Sesiones que terminaron antes de tener la ubicación: se les asigna en cuanto llegue
    private val pending = mutableListOf<Long>()
    private val lock = Mutex()

    /**
     * El lugar del plan en curso, guardado con la semilla del plan: si Android cierra la app y el
     * motor recupera ese mismo plan, las sesiones siguientes siguen ligadas al lugar.
     */
    private val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun start() {
        // Plan recuperado tras cerrar la app: vuelve su lugar (y se asigna a lo que quedó pendiente)
        scope.launch {
            engine.state.collect { state ->
                val active = state as? TimerState.Active ?: return@collect
                if (currentPlaceId != null || saved.getLong(KEY_SEED, 0L) != active.planSeed) return@collect
                val id = saved.getLong(KEY_PLACE, 0L).takeIf { it > 0 } ?: return@collect
                lock.withLock { setPlace(id) }
            }
        }
        // Suscrito en el acto: al recuperar un plan, el motor emite las sesiones que terminaron
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            engine.events.collect { event ->
                when (event) {
                    TimerEvent.PlanStarted -> {
                        lock.withLock {
                            currentPlaceId = null
                            pending.clear()
                        }
                        saved.edit { clear() }
                        val seed = (engine.state.value as? TimerState.Active)?.planSeed
                        val prefs = settings.settings.first()
                        // Solo con la app a la vista: si el plan empezó desde el widget, el mosaico o
                        // el reloj, ese plan se queda sin lugar (como promete el permiso)
                        if (prefs.isPro && prefs.placesEnabled && hasPermission() && appVisible()) {
                            // En paralelo: obtener la ubicación puede tardar unos segundos
                            launch {
                                val id = locate() ?: return@launch
                                lock.withLock { setPlace(id) }
                                if (seed != null) saved.edit { putLong(KEY_SEED, seed).putLong(KEY_PLACE, id) }
                            }
                        }
                    }
                    is TimerEvent.SessionEnded -> lock.withLock {
                        val start = event.startedAt.toEpochMilli()
                        // Plan recuperado que terminó de golpe: el lugar sale de lo guardado con su semilla
                        val place = currentPlaceId ?: saved.getLong(KEY_PLACE, 0L)
                            .takeIf { it > 0 && event.planSeed != 0L && saved.getLong(KEY_SEED, 0L) == event.planSeed }
                        place?.let { places.tagSession(start, it) } ?: pending.add(start)
                    }
                }
            }
        }
    }

    /** Usa [id] para lo que sigue y para lo que esperaba la ubicación. Llamar con [lock]. */
    private suspend fun setPlace(id: Long) {
        currentPlaceId = id
        pending.forEach { places.tagSession(it, id) }
        pending.clear()
    }

    private fun hasPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Se revisa en hasPermission()
    private suspend fun locate(): Long? = runCatching {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val token = CancellationTokenSource()
        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MILLIS) {
            // Una sola vez por plan. Basta con saber en qué lugar se estudia (casa, biblioteca…):
            // la precisión equilibrada (wifi y antenas) no enciende el GPS
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, token.token).await()
        } ?: run {
            token.cancel()
            client.lastLocation.await()
        } ?: return@runCatching null
        places.resolve(location.latitude, location.longitude, suggestName(location.latitude, location.longitude))
    }.onFailure { Log.w(TAG, "No se pudo obtener el lugar", it) }.getOrNull()

    /** Nombre sugerido para un lugar nuevo: la colonia o la calle, si el teléfono la conoce. */
    private suspend fun suggestName(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = withTimeoutOrNull(GEOCODER_TIMEOUT_MILLIS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses.firstOrNull())
                        override fun onError(errorMessage: String?) = cont.resume(null)
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    runCatching { geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull() }.getOrNull()
                }
            }
        }
        // Colonia o ciudad, nunca la calle: este nombre sí viaja en el respaldo en la nube
        return address?.let { it.subLocality ?: it.locality }
    }

    private fun appVisible(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        // Ojo: con el servicio del timer la importancia es FOREGROUND_SERVICE (125), no FOREGROUND
        return info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    private companion object {
        const val TAG = "PlaceTracker"
        const val PREFS = "place_tracker"
        const val KEY_SEED = "plan_seed"
        const val KEY_PLACE = "place_id"
        const val LOCATION_TIMEOUT_MILLIS = 15_000L
        const val GEOCODER_TIMEOUT_MILLIS = 5_000L
    }
}
