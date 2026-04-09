package com.appyte.medicine.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.appyte.medicine.MainActivity
import com.appyte.medicine.R

class ExpiryNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "medicine_expiry_channel"
        const val CHANNEL_NAME = "Cảnh báo hạn sử dụng thuốc"
        const val CHANNEL_DESCRIPTION = "Thông báo khi thuốc sắp hết hạn hoặc đã hết hạn"
        const val NOTIFICATION_GROUP = "com.appyte.medicine.EXPIRY_GROUP"
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(true)
            enableLights(true)
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun sendExpiredNotification(medicineName: String, notificationId: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("⚠️ Thuốc đã hết hạn!")
            .setContentText("$medicineName đã hết hạn sử dụng. Vui lòng kiểm tra và xử lý.")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("$medicineName đã hết hạn sử dụng. Vui lòng kiểm tra và loại bỏ thuốc hết hạn để đảm bảo an toàn sức khỏe."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setGroup(NOTIFICATION_GROUP)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notification)
    }

    fun sendExpiringSoonNotification(medicineName: String, daysLeft: Long, notificationId: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val daysText = if (daysLeft == 0L) "hôm nay" else "trong $daysLeft ngày"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("⏰ Thuốc sắp hết hạn!")
            .setContentText("$medicineName sẽ hết hạn $daysText.")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("$medicineName sẽ hết hạn sử dụng $daysText. Hãy kiểm tra và sử dụng trước khi hết hạn."))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setGroup(NOTIFICATION_GROUP)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notification)
    }

    fun sendSummaryNotification(expiredCount: Int, expiringSoonCount: Int) {
        if (expiredCount == 0 && expiringSoonCount == 0) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "📋 Tóm tắt thuốc cần chú ý"
        val parts = mutableListOf<String>()
        if (expiredCount > 0) parts.add("$expiredCount thuốc đã hết hạn")
        if (expiringSoonCount > 0) parts.add("$expiringSoonCount thuốc sắp hết hạn")
        val text = parts.joinToString(", ")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setGroup(NOTIFICATION_GROUP)
            .setGroupSummary(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(0, notification)
    }
}
