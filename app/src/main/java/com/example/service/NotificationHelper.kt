package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.AnalyticsEngine
import com.example.model.TransactionItem

object NotificationHelper {

    private const val CHANNEL_ID = "upi_expense_alerts"
    private const val CHANNEL_NAME = "UPI Expense Alerts"
    private const val CHANNEL_DESC = "Notifications for auto-tracked UPI debit transactions"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showTransactionLoggedNotification(context: Context, item: TransactionItem) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isCredit = item.type == com.example.model.TransactionType.CREDIT
        val title = if (isCredit) {
            "UPI Received: +${AnalyticsEngine.formatRupees(item.amount)}"
        } else {
            "UPI Spent: ${AnalyticsEngine.formatRupees(item.amount)}"
        }
        val content = if (isCredit) {
            "From ${item.merchantName} routed to Received Money"
        } else {
            "${item.merchantName} (${item.category.displayName}) auto-recorded"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$content\n${item.notes ?: ""}"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            if (notificationManager.areNotificationsEnabled()) {
                notificationManager.notify(item.id.hashCode(), builder.build())
            }
        } catch (_: SecurityException) {
            // Permission denied or missing
        } catch (_: Exception) {
            // Safe fallback
        }
    }
}
