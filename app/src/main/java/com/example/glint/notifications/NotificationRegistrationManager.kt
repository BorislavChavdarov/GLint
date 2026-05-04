package com.example.glint.notifications

import android.content.Context
import com.example.glint.data.model.DeviceRegisterRequest
import com.example.glint.data.remote.RetrofitClient
import com.example.glint.data.repository.GlintRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object NotificationRegistrationManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun registerCurrentDevice(
        context: Context,
        authToken: String,
        repository: GlintRepository = GlintRepository(RetrofitClient.getClient()),
        providedFcmToken: String? = null
    ) {
        val appContext = context.applicationContext
        val pendingToken = AuthSessionStore.getPendingFcmToken(appContext)
        val tokenToRegister = providedFcmToken?.takeIf { it.isNotBlank() }
            ?: pendingToken?.takeIf { it.isNotBlank() }

        if (tokenToRegister != null) {
            submitToken(appContext, authToken, tokenToRegister, repository)
            return
        }

        runCatching { FirebaseMessaging.getInstance().token }
            .onSuccess { task ->
                task.addOnSuccessListener { fetchedToken ->
                    if (fetchedToken.isNullOrBlank()) return@addOnSuccessListener
                    submitToken(appContext, authToken, fetchedToken, repository)
                }.addOnFailureListener {
                    pendingToken?.takeIf { it.isNotBlank() }
                        ?.let { AuthSessionStore.savePendingFcmToken(appContext, it) }
                }
            }
            .onFailure {
                pendingToken?.takeIf { it.isNotBlank() }
                    ?.let { AuthSessionStore.savePendingFcmToken(appContext, it) }
            }
    }

    private fun submitToken(
        context: Context,
        authToken: String,
        fcmToken: String,
        repository: GlintRepository
    ) {
        AuthSessionStore.savePendingFcmToken(context, fcmToken)

        scope.launch {
            val response = runCatching {
                repository.registerDevice("Bearer $authToken", DeviceRegisterRequest(fcmToken))
            }.getOrNull()

            if (response?.isSuccessful == true) {
                AuthSessionStore.saveLastRegisteredFcmToken(context, fcmToken)
                AuthSessionStore.clearPendingFcmToken(context)
            }
        }
    }
}

