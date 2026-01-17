package com.bts.app.notification

import android.content.Context
import androidx.work.*
import com.bts.app.utils.ErrorHandler
import java.util.concurrent.TimeUnit

/**
 * Ödeme hatırlatıcı zamanlayıcı
 * WorkManager ile günlük tekrarlayan iş oluşturur
 */
object PaymentReminderScheduler {

    private const val WORK_NAME = "payment_reminder_work"

    /**
     * Günlük ödeme hatırlatıcısını başlatır
     * Her gün saat 09:00'da çalışır
     */
    fun scheduleDaily(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(false)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<PaymentReminderWorker>(
            1, TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .setInitialDelay(calculateInitialDelay(), TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        ErrorHandler.logInfo("PaymentScheduler", "Daily payment reminder scheduled")
    }

    /**
     * Hatırlatıcıyı iptal eder
     */
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        ErrorHandler.logInfo("PaymentScheduler", "Payment reminder cancelled")
    }

    /**
     * Hemen bir kez çalıştır (test için)
     */
    fun runOnce(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<PaymentReminderWorker>()
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
        ErrorHandler.logInfo("PaymentScheduler", "One-time payment reminder triggered")
    }

    /**
     * Saat 09:00'a kadar olan süreyi hesaplar
     * Eğer saat 09:00'ı geçtiyse, yarın 09:00'a ayarlar
     */
    private fun calculateInitialDelay(): Long {
        val currentTime = System.currentTimeMillis()
        val calendar = java.util.Calendar.getInstance()

        // Set to 9 AM today
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 9)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)

        var targetTime = calendar.timeInMillis

        // If 9 AM has passed today, schedule for 9 AM tomorrow
        if (targetTime <= currentTime) {
            calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
            targetTime = calendar.timeInMillis
        }

        return targetTime - currentTime
    }

    /**
     * Hatırlatıcının çalışıp çalışmadığını kontrol eder
     */
    fun isScheduled(context: Context): Boolean {
        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(WORK_NAME)
            .get()

        return workInfos.any { !it.state.isFinished }
    }
}
