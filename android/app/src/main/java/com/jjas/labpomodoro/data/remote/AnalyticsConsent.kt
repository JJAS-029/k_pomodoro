package com.jjas.labpomodoro.data.remote

import android.content.Context
import android.telephony.TelephonyManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Consentimiento de las estadísticas de uso (Firebase Analytics). El manifiesto lo deja denegado
 * por defecto; aquí se concede donde la ley no pide permiso previo o donde la persona lo dio en el
 * formulario de privacidad (UMP, que guarda su respuesta en las claves IABTCF). Analytics nunca se
 * usa para anuncios: esas tres señales quedan denegadas siempre.
 */
@Singleton
class AnalyticsConsent @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analytics: FirebaseAnalytics,
) {

    fun refresh() {
        val storage = if (analyticsAllowed()) ConsentStatus.GRANTED else ConsentStatus.DENIED
        analytics.setConsent(
            mapOf(
                ConsentType.ANALYTICS_STORAGE to storage,
                ConsentType.AD_STORAGE to ConsentStatus.DENIED,
                ConsentType.AD_USER_DATA to ConsentStatus.DENIED,
                ConsentType.AD_PERSONALIZATION to ConsentStatus.DENIED,
            )
        )
    }

    private fun analyticsAllowed(): Boolean {
        // UMP escribe estas claves en las preferencias por defecto (estándar IAB TCF)
        val prefs = context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
        val gdprApplies = runCatching { prefs.getInt(TCF_GDPR_APPLIES, -1) }.getOrDefault(-1)
        return when (gdprApplies) {
            0 -> true
            // Propósito 1 del TCF: guardar o leer información en el dispositivo
            1 -> runCatching { prefs.getString(TCF_PURPOSE_CONSENTS, null) }.getOrNull()?.firstOrNull() == '1'
            // Sin respuesta de UMP (Pro o primer arranque): se decide por el país
            else -> regionCountry()?.let { it !in CONSENT_REGIONS } ?: false
        }
    }

    private fun regionCountry(): String? {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        return listOfNotNull(
            runCatching { telephony?.networkCountryIso }.getOrNull(),
            runCatching { telephony?.simCountryIso }.getOrNull(),
            Locale.getDefault().country,
        ).map { it.uppercase(Locale.ROOT) }.firstOrNull { it.length == 2 }
    }

    private companion object {
        const val TCF_GDPR_APPLIES = "IABTCF_gdprApplies"
        const val TCF_PURPOSE_CONSENTS = "IABTCF_PurposeConsents"

        /** Espacio Económico Europeo, Reino Unido y Suiza: piden consentimiento antes de medir. */
        val CONSENT_REGIONS = setOf(
            "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT",
            "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE", "IS", "LI", "NO",
            "GB", "CH",
        )
    }
}
