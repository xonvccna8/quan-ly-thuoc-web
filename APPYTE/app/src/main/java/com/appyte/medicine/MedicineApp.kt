package com.appyte.medicine

import android.app.Application
import com.appyte.medicine.notification.ExpiryCheckWorker
import com.appyte.medicine.notification.ExpiryNotificationManager

class MedicineApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Create notification channel
        ExpiryNotificationManager(this)
        // Schedule daily expiry check
        ExpiryCheckWorker.schedule(this)
    }
}
