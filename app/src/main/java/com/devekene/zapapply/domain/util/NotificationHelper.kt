package com.devekene.zapapply.domain.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devekene.zapapply.MainActivity
import com.devekene.zapapply.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

enum class ZapNotificationCategory(val label: String) {
    AUTH("Account"),
    TAILOR("Tailor Studio"),
    DOWNLOAD("Export & Download"),
    PROFILE("Master Profile"),
    ATS("ATS Match"),
    JOBS("Jobs & Agencies"),
    TRACKER("Tracker"),
    MEMBERSHIP("Membership")
}

data class ZapNotification(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val category: ZapNotificationCategory,
    val timestampLabel: String = NotificationHelper.nowTimeLabel(),
    val isRead: Boolean = false
)

object NotificationHelper {
    private const val CHANNEL_ID = "zap_apply_activity_alerts"
    private const val CHANNEL_NAME = "Zap Apply Activity Alerts"
    private const val CHANNEL_DESC = "Notifications for tailored CVs, PDF downloads, account sign-in, and tracker updates."
    private val nextNotificationId = AtomicInteger(1001)

    fun nowTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableLights(true)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun postSystemNotification(
        context: Context,
        notification: ZapNotification
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            nextNotificationId.get(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bolt)
            .setContentTitle(notification.title)
            .setContentText(notification.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(nextNotificationId.getAndIncrement(), builder.build())
        }
    }
}
