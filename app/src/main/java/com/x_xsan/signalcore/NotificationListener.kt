package com.x_xsan.signalcore

import SignalManager
import android.annotation.SuppressLint
import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class NotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val contactRepository: ContactRepository by lazy {
        val dao = AppDatabase.getDatabase(applicationContext).contactSettingsDao()
        ContactRepository(dao)
    }
    private val signalManager: SignalManager by lazy {
        SignalManager(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        Log.d("NotificationListener", "Service onCreate")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("NotificationListener", "Service onStartCommand")

        val notification: Notification = NotificationCompat.Builder(this, "FOREGROUND_SERVICE_CHANNEL_ID")
            .setContentTitle("SignalCore Активен")
            .setContentText("Приложение слушает важные уведомления")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()

        startForeground(1, notification)

        return START_STICKY
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null && sbn.packageName == "org.telegram.messenger") {
            val title = sbn.notification.extras.getString("android.title")
            if (title != null) {
                serviceScope.launch {
                    val priorityContacts = contactRepository.allContacts.first()
                    val contactNames = priorityContacts.map { it.name }

                    if (title in contactNames) {
                        val contactSettings = priorityContacts.find { it.name == title }
                        if (contactSettings != null) {
                            Log.d("NotificationListener", "!!! MATCH FOUND: $title !!!")
                            signalManager.startSignal(contactSettings)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        Log.d("NotificationListener", "Service onDestroy")
    }
}