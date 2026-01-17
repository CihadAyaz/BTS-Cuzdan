package com.bts.app.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bts.app.MainActivity
import com.bts.app.R
import com.bts.app.data.CreditCard
import com.bts.app.data.DataManager
import java.util.*

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "bts_payments"
        private const val CHANNEL_NAME = "Ödeme Hatırlatmaları"
        private const val CHANNEL_DESC = "Kredi kartı ödeme tarihi hatırlatmaları"
        
        private const val STATEMENT_NOTIFICATION_ID_BASE = 1000
        private const val DUE_NOTIFICATION_ID_BASE = 2000
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                enableLights(true)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun scheduleCardNotifications(card: CreditCard) {
        // Schedule statement date notification (3 days before)
        scheduleNotification(
            card.id,
            card.statementDay,
            -3,
            "Ekstre Bildirimi",
            "${card.name} kartınızın ekstre kesim tarihi yaklaşıyor (${card.statementDay}. gün)",
            STATEMENT_NOTIFICATION_ID_BASE
        )

        // Schedule due date notification (1 day before)
        scheduleNotification(
            card.id,
            card.dueDay,
            -1,
            "Ödeme Tarihi Hatırlatması",
            "${card.name} kartınızın son ödeme tarihi yarın! Aylık ödeme: ₺${String.format("%,.0f", card.monthlyPayment)}",
            DUE_NOTIFICATION_ID_BASE
        )
    }

    private fun scheduleNotification(
        cardId: String,
        dayOfMonth: Int,
        daysOffset: Int,
        title: String,
        message: String,
        notificationIdBase: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            add(Calendar.DAY_OF_MONTH, daysOffset)
            
            // If the date has passed this month, schedule for next month
            if (timeInMillis < System.currentTimeMillis()) {
                add(Calendar.MONTH, 1)
            }
        }

        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("message", message)
            putExtra("notification_id", notificationIdBase + cardId.hashCode())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationIdBase + cardId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        AlarmManager.INTERVAL_DAY * 30, // Monthly
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY * 30, // Monthly
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationHelper", "Failed to schedule notification: ${e.message}")
        }
    }

    fun cancelCardNotifications(cardId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Cancel statement notification
        val statementIntent = Intent(context, NotificationReceiver::class.java)
        val statementPendingIntent = PendingIntent.getBroadcast(
            context,
            STATEMENT_NOTIFICATION_ID_BASE + cardId.hashCode(),
            statementIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(statementPendingIntent)
        
        // Cancel due date notification
        val dueIntent = Intent(context, NotificationReceiver::class.java)
        val duePendingIntent = PendingIntent.getBroadcast(
            context,
            DUE_NOTIFICATION_ID_BASE + cardId.hashCode(),
            dueIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(duePendingIntent)
    }

    fun showImmediateNotification(title: String, message: String) {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
    }
    
    // Bill Reminder Notifications
    fun scheduleBillNotification(bill: com.bts.app.data.BillReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Schedule notification X days before due date
        val calendar = Calendar.getInstance().apply {
            timeInMillis = bill.nextDueDate
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            add(Calendar.DAY_OF_MONTH, -bill.reminderDaysBefore)
            
            // If the date has passed, schedule for next month
            if (timeInMillis < System.currentTimeMillis()) {
                add(Calendar.MONTH, 1)
            }
        }
        
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("title", "Fatura Hatırlatması")
            putExtra("message", "${bill.name} faturası ${bill.reminderDaysBefore} gün sonra ödenecek. Tutar: ₺${String.format("%,.0f", bill.amount)}")
            putExtra("notification_id", 3000 + bill.id.hashCode())
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3000 + bill.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        AlarmManager.INTERVAL_DAY * 30, // Monthly
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY * 30, // Monthly
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationHelper", "Failed to schedule bill notification: ${e.message}")
        }
    }
    
    fun cancelBillNotification(billId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3000 + billId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Borç Takip Sistemi"
        val message = intent.getStringExtra("message") ?: ""
        val notificationId = intent.getIntExtra("notification_id", 0)

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, "bts_payments")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()

        val notificationManager = NotificationManagerCompat.from(context)
        notificationManager.notify(notificationId, notification)
    }
}

