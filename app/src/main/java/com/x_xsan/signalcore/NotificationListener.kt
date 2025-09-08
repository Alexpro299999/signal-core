package com.x_xsan.signalcore

// NotificationListener.kt
import SignalManager
import android.annotation.SuppressLint
import android.app.Notification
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
        startForegroundService()
    }

    @SuppressLint("ForegroundServiceType")
    private fun startForegroundService() {
        val notification: Notification = NotificationCompat.Builder(this, "FOREGROUND_SERVICE_CHANNEL_ID")
            .setContentTitle("SignalCore Активен")
            .setContentText("Приложение слушает важные уведомления")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
        startForeground(1, notification)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null && sbn.packageName == "org.telegram.messenger") {
            val title = sbn.notification.extras.getString("android.title")
            if (title != null) {
                serviceScope.launch {
                    // ПОЛУЧАЕМ СПИСОК ОБЪЕКТОВ И ПРЕВРАЩАЕМ ЕГО В СПИСОК ИМЕН
                    val priorityContacts = contactRepository.allContacts.first()
                    val contactNames = priorityContacts.map { it.name }

                    Log.d("NotificationListener", "Checking notification. Title: '$title'. Priority list: $contactNames")

                    if (title in contactNames) {
                        Log.d("NotificationListener", "!!! MATCH FOUND: $title !!!")
                        // TODO: В будущем здесь мы будем передавать в SignalManager настройки для этого контакта
                        signalManager.startSignal()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}