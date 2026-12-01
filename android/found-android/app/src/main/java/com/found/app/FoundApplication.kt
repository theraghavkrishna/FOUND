package com.found.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.found.app.platform.notifications.AndroidNotifier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FoundApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val statusChannel = NotificationChannel(
            AndroidNotifier.CHANNEL_PROTECTION_STATUS,
            getString(R.string.channel_protection_status),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_protection_status_desc)
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            AndroidNotifier.CHANNEL_SEPARATION_ALERTS,
            getString(R.string.channel_separation_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_separation_alerts_desc)
            enableVibration(true)
        }

        val recoveryChannel = NotificationChannel(
            AndroidNotifier.CHANNEL_RECOVERY_UPDATES,
            getString(R.string.channel_recovery_updates),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.channel_recovery_updates_desc)
        }

        manager.createNotificationChannels(listOf(statusChannel, alertsChannel, recoveryChannel))
    }
}
