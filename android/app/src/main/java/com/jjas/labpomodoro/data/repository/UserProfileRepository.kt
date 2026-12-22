package com.jjas.labpomodoro.data.repository

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hasta la 1.12 se copiaban a `users/{uid}` el nombre, el correo y la fecha del último inicio de
 * sesión, que nada leía (Firebase Authentication ya los guarda). Ahora no se escriben, y los que
 * quedaron se borran una sola vez.
 */
@Singleton
class UserProfileRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    private val prefs by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    suspend fun forgetLegacyProfile() {
        val uid = auth.currentUser?.uid ?: return
        if (prefs.getString(KEY_CLEANED_UID, null) == uid) return
        try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "displayName" to FieldValue.delete(),
                    "email" to FieldValue.delete(),
                    "lastLoginAt" to FieldValue.delete(),
                )
            ).await()
        } catch (e: FirebaseFirestoreException) {
            // Sin documento no hay nada que borrar
            if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
        }
        prefs.edit { putString(KEY_CLEANED_UID, uid) }
    }

    private companion object {
        const val PREFS = "user_profile"
        const val KEY_CLEANED_UID = "legacy_profile_cleaned_uid"
    }
}
