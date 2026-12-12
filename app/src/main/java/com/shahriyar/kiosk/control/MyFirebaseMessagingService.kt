package com.kiosk.control

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Admin থেকে রিমোট কমান্ড
        val command = remoteMessage.data["command"]
        val newPassword = remoteMessage.data["password"]
        
        if (command == "lock" || command == "unlock") {
            // পরবর্তী আপডেটে হ্যান্ডেল করা হবে
        }

        // নোটিফিকেশন দেখানো (ঐচ্ছিক)
        showNotification("Security", remoteMessage.notification?.body ?: "New command received")
    }

    private fun showNotification(title: String, body: String) {
        val channelId = "kiosk_notifications"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(channelId, "Kiosk", NotificationManager.IMPORTANCE_LOW)
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1, notification)
    }
}
