package com.example.glint.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class GlintFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return

        val appContext = applicationContext
        AuthSessionStore.savePendingFcmToken(appContext, token)

        AuthSessionStore.getAuthToken(appContext)
            ?.takeIf { it.isNotBlank() }
            ?.let { authToken ->
                NotificationRegistrationManager.registerCurrentDevice(
                    context = appContext,
                    authToken = authToken,
                    providedFcmToken = token
                )
            }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        NotificationDisplayManager.showPriceChangeNotification(
            context = applicationContext,
            title = message.notification?.title,
            body = message.notification?.body,
            data = message.data
        )
    }
}

