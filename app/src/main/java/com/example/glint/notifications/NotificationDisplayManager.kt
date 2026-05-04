package com.example.glint.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.Manifest
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.glint.MainActivity
import com.example.glint.R
import kotlin.math.absoluteValue

object NotificationDisplayManager {
    const val EXTRA_OPEN_INVENTORY = "open_inventory"
    const val EXTRA_PRODUCT_ID = "product_id"

    private const val CHANNEL_ID = "glint_price_alerts"
    private const val CHANNEL_NAME = "Известия за цени"
    private const val CHANNEL_DESCRIPTION = "Известия за промени в цените на инвентара"

    fun ensureChannelExists(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        manager.createNotificationChannel(channel)
    }

    fun showPriceChangeNotification(
        context: Context,
        title: String?,
        body: String?,
        data: Map<String, String>
    ) {
        ensureChannelExists(context)

        val notificationTitle = title?.takeIf { it.isNotBlank() }
            ?: data["title"]?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.app_name)

        val notificationBody = body?.takeIf { it.isNotBlank() }
            ?: data["body"]?.takeIf { it.isNotBlank() }
            ?: buildFallbackBody(data)
            ?: context.getString(R.string.notification_default_body)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_INVENTORY, true)
            data["productId"]?.takeIf { it.isNotBlank() }?.let {
                putExtra(EXTRA_PRODUCT_ID, it)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            data.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(notificationTitle)
            .setContentText(notificationBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val hasNotificationPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasNotificationPermission) return

        NotificationManagerCompat.from(context).notify(buildNotificationId(data), notification)
    }

    private fun buildFallbackBody(data: Map<String, String>): String? {
        val itemName = data["itemName"] ?: data["productName"] ?: data["itemId"] ?: data["productId"]
        val oldPrice = data["oldPrice"]?.toDoubleOrNull()
        val newPrice = data["newPrice"]?.toDoubleOrNull()

        if (itemName != null && oldPrice != null && newPrice != null) {
            val direction = if (newPrice >= oldPrice) "▲" else "▼"
            val diff = (newPrice - oldPrice).absoluteValue
            return "$itemName $direction ${"%.2f".format(diff)} — сега ${"%.2f".format(newPrice)}"
        }

        if (itemName != null && newPrice != null) {
            return "$itemName вече е ${"%.2f".format(newPrice)}"
        }

        return null
    }

    private fun buildNotificationId(data: Map<String, String>): Int {
        val stableKey = data["productId"] ?: data["itemId"] ?: data["notificationId"]
        return stableKey?.hashCode() ?: System.currentTimeMillis().toInt()
    }
}


