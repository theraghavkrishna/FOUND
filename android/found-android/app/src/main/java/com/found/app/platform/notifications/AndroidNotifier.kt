package com.found.app.platform.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.found.app.MainActivity
import com.found.app.R
import com.found.app.domain.model.NotificationDecision
import com.found.app.domain.model.NotificationIntent
import com.found.app.domain.model.PartId
import com.found.app.domain.model.ProtectionHealth
import com.found.app.domain.model.ProtectionHealthStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_PROTECTION_STATUS = "found_protection_status"
        const val CHANNEL_SEPARATION_ALERTS = "found_separation_alerts"
        const val CHANNEL_RECOVERY_UPDATES = "found_recovery_updates"

        const val FOREGROUND_NOTIFICATION_ID = 1001
        const val ALERT_NOTIFICATION_ID = 2001
        const val HEALTH_NOTIFICATION_ID = 2002

        const val EXTRA_NAV_TAB = "extra_nav_tab"
        const val EXTRA_FIND_TARGET = "extra_find_target"
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun buildForegroundNotification(
        deviceName: String?,
        health: ProtectionHealth,
        summaryLine: String
    ): Notification {
        val statusTitle = when (health.status) {
            ProtectionHealthStatus.ACTIVE -> "${deviceName ?: "Earbuds"} · Protection active"
            ProtectionHealthStatus.LIMITED -> "${deviceName ?: "Earbuds"} · Protection limited"
            ProtectionHealthStatus.PAUSED -> "FOUND · Protection paused"
        }

        val openIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_PROTECTION_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(statusTitle)
            .setContentText(summaryLine)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun dispatch(decision: NotificationDecision) {
        if (decision.intent == NotificationIntent.SILENT || !hasNotificationPermission()) return

        val channel = when (decision.intent) {
            NotificationIntent.DEGRADED_HEALTH,
            NotificationIntent.RECOVERY_CONFIRMED -> CHANNEL_RECOVERY_UPDATES
            else -> CHANNEL_SEPARATION_ALERTS
        }

        val notificationId = if (decision.intent == NotificationIntent.DEGRADED_HEALTH) {
            HEALTH_NOTIFICATION_ID
        } else {
            ALERT_NOTIFICATION_ID
        }

        val openFindIntent = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_NAV_TAB, "find")
                putExtra(
                    EXTRA_FIND_TARGET,
                    if (decision.affectedParts.size == 1) decision.affectedParts.first().name else "EVERYTHING"
                )
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(decision.title)
            .setContentText(decision.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(decision.body))
            .setAutoCancel(true)
            .setContentIntent(openFindIntent)
            .setPriority(
                if (decision.intent == NotificationIntent.URGENT_ALERT ||
                    decision.intent == NotificationIntent.COMBINED_ALERT
                ) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )

        if (decision.affectedParts.isNotEmpty()) {
            builder.addAction(
                0,
                decision.primaryActionLabel.ifBlank { "Find it" },
                openFindIntent
            )

            val partsArg = decision.affectedParts.joinToString(",") { it.name }
            val leaveIntent = PendingIntent.getBroadcast(
                context,
                31,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_LEAVE_HERE
                    putExtra(NotificationActionReceiver.EXTRA_PARTS, partsArg)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "I'm leaving it here", leaveIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun cancelSeparationAlert() {
        NotificationManagerCompat.from(context).cancel(ALERT_NOTIFICATION_ID)
    }
}
