package com.appyte.medicine.notification

import android.content.Context
import android.util.Log
import androidx.work.*
import com.appyte.medicine.data.MedicineDatabase
import com.appyte.medicine.util.DateUtils
import java.util.concurrent.TimeUnit

class ExpiryCheckWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val WORK_NAME = "expiry_check_work"
        private const val TAG = "ExpiryCheckWorker"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<ExpiryCheckWorker>(
                1, TimeUnit.DAYS
            )
                .setConstraints(constraints)
                .setInitialDelay(calculateInitialDelay(), TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
                )
            Log.d(TAG, "Expiry check worker scheduled")
        }

        private fun calculateInitialDelay(): Long {
            val now = java.util.Calendar.getInstance()
            val target = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 8)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            if (target.before(now)) {
                target.add(java.util.Calendar.DAY_OF_MONTH, 1)
            }
            return target.timeInMillis - now.timeInMillis
        }
    }

    override suspend fun doWork(): Result {
        return try {
            val database = MedicineDatabase.getDatabase(applicationContext)
            val dao = database.medicineDao()
            val notificationManager = ExpiryNotificationManager(applicationContext)

            val expiredMedicines = dao.getExpiredMedicinesList()
            val expiringSoonMedicines = dao.getExpiringSoonMedicinesList()

            // Send individual notifications for expired medicines (max 5)
            expiredMedicines.take(5).forEach { medicine ->
                notificationManager.sendExpiredNotification(
                    medicine.name,
                    (medicine.id * 10 + 1).toInt()
                )
            }

            // Send individual notifications for expiring soon (max 5)
            expiringSoonMedicines.take(5).forEach { medicine ->
                val daysLeft = DateUtils.getDaysUntilExpiry(medicine.expiryDate)
                notificationManager.sendExpiringSoonNotification(
                    medicine.name,
                    daysLeft,
                    (medicine.id * 10 + 2).toInt()
                )
            }

            // Send summary notification
            if (expiredMedicines.isNotEmpty() || expiringSoonMedicines.isNotEmpty()) {
                notificationManager.sendSummaryNotification(
                    expiredMedicines.size,
                    expiringSoonMedicines.size
                )
            }

            Log.d(TAG, "Expiry check completed: ${expiredMedicines.size} expired, ${expiringSoonMedicines.size} expiring soon")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Expiry check failed", e)
            Result.retry()
        }
    }
}
