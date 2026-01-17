package com.bts.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bts.app.MainActivity
import com.bts.app.R
import com.bts.app.data.DataManager
import com.bts.app.utils.ErrorHandler
import com.bts.app.utils.toTurkishLira
import java.util.Calendar

/**
 * Ödeme hatırlatıcı Worker
 * Günlük olarak çalışır ve yaklaşan ödemeleri kontrol eder
 */
class PaymentReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val dataManager = DataManager(context)

    companion object {
        const val CHANNEL_ID = "payment_reminders"
        const val NOTIFICATION_ID_PREFIX = 1000
    }

    override suspend fun doWork(): Result {
        return try {
            ErrorHandler.logInfo("PaymentReminder", "Checking for upcoming payments...")

            createNotificationChannel()
            checkUpcomingPayments()

            Result.success()
        } catch (e: Exception) {
            ErrorHandler.logError("PaymentReminder", "Error checking payments: ${e.message}")
            Result.retry()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Ödeme Hatırlatıcıları"
            val descriptionText = "Kredi kartı ve borç ödeme hatırlatmaları"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
                enableLights(true)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun checkUpcomingPayments() {
        val cards = dataManager.getAllCreditCards()
        val today = Calendar.getInstance()
        val threeDaysLater = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 3)
        }

        for (card in cards) {
            // Calculate next due date
            val statementDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, card.statementDay)
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
            }

            val dueDate = statementDate.clone() as Calendar
            dueDate.set(Calendar.DAY_OF_MONTH, card.dueDay)
            if (card.dueDay < card.statementDay) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Move to next unpaid period
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            val totalPaid = dataManager.getTotalPaidAmount(card.id)
            val remaining = card.totalDebt - totalPaid

            if (remaining > 0) {
                val diffInMillis = dueDate.timeInMillis - today.timeInMillis
                val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

                when {
                    // Payment is TODAY
                    daysUntil == 0 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + card.hashCode(),
                            title = "🔴 SON GÜN: ${card.name}",
                            message = "Bugün ödeme günü! Kalan borç: ${remaining.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_MAX
                        )
                    }
                    // Payment is in 1-3 days
                    daysUntil in 1..3 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + card.hashCode(),
                            title = "⚠️ ${card.name} - $daysUntil Gün Kaldı",
                            message = "Ödeme tarihi yaklaşıyor. Kalan borç: ${remaining.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_HIGH
                        )
                    }
                    // Payment is OVERDUE
                    daysUntil < 0 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + card.hashCode(),
                            title = "🚨 GECİKMİŞ ÖDEME: ${card.name}",
                            message = "${Math.abs(daysUntil)} gün gecikmiş! Kalan borç: ${remaining.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_MAX
                        )
                    }
                }
            }
        }

        // Check debts
        val debts = dataManager.getAllDebts()
        for (debt in debts) {
            val totalPaid = dataManager.getTotalPaidAmount(debt.id)
            val remaining = debt.totalDebt - totalPaid

            if (remaining > 0) {
                val dueDate = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, debt.paymentDay)
                    set(Calendar.MONTH, debt.paymentMonth - 1)
                    set(Calendar.YEAR, debt.paymentYear)
                }

                // Move to next month if date passed
                while (dueDate.before(today)) {
                    dueDate.add(Calendar.MONTH, 1)
                }

                val diffInMillis = dueDate.timeInMillis - today.timeInMillis
                val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

                when {
                    daysUntil == 0 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + debt.hashCode(),
                            title = "🔴 SON GÜN: ${debt.name}",
                            message = "Bugün ödeme günü! Kalan borç: ${remaining.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_MAX
                        )
                    }
                    daysUntil in 1..3 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + debt.hashCode(),
                            title = "⚠️ ${debt.name} - $daysUntil Gün Kaldı",
                            message = "Ödeme tarihi yaklaşıyor. Kalan borç: ${remaining.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_HIGH
                        )
                    }
                    daysUntil < 0 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + debt.hashCode(),
                            title = "🚨 GECİKMİŞ ÖDEME: ${debt.name}",
                            message = "${Math.abs(daysUntil)} gün gecikmiş! Kalan borç: ${remaining.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_MAX
                        )
                    }
                }
            }
        }

        // Check bills
        val bills = dataManager.getAllBillReminders()
        for (bill in bills) {
            if (!bill.isPaid) {
                val dueDate = Calendar.getInstance().apply {
                    timeInMillis = bill.nextDueDate
                }

                val diffInMillis = dueDate.timeInMillis - today.timeInMillis
                val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

                when {
                    daysUntil == 0 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + bill.hashCode(),
                            title = "🔴 SON GÜN: ${bill.name} Faturası",
                            message = "Bugün ödeme günü! Tutar: ${bill.amount.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_MAX
                        )
                    }
                    daysUntil in 1..3 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + bill.hashCode(),
                            title = "⚠️ ${bill.name} Faturası - $daysUntil Gün Kaldı",
                            message = "Ödeme tarihi yaklaşıyor. Tutar: ${bill.amount.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_HIGH
                        )
                    }
                    daysUntil < 0 -> {
                        sendNotification(
                            id = NOTIFICATION_ID_PREFIX + bill.hashCode(),
                            title = "🚨 GECİKMİŞ FATURA: ${bill.name}",
                            message = "${Math.abs(daysUntil)} gün gecikmiş! Tutar: ${bill.amount.toTurkishLira()}",
                            priority = NotificationCompat.PRIORITY_MAX
                        )
                    }
                }
            }
        }
    }

    private fun sendNotification(id: Int, title: String, message: String, priority: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(id, notification)

        ErrorHandler.logInfo("PaymentReminder", "Notification sent: $title")
    }
}
