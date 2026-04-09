package com.appyte.medicine.util

import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

object DateUtils {

    private val displayFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val fullFormat = SimpleDateFormat("dd 'tháng' MM, yyyy", Locale.getDefault())

    fun formatDate(timestamp: Long): String {
        return displayFormat.format(Date(timestamp))
    }

    fun formatDateFull(timestamp: Long): String {
        return fullFormat.format(Date(timestamp))
    }

    fun getDaysUntilExpiry(expiryDate: Long): Long {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val diff = expiryDate - now
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun isExpired(expiryDate: Long): Boolean {
        return expiryDate < System.currentTimeMillis()
    }

    fun isExpiringSoon(expiryDate: Long, daysWarning: Int = 7): Boolean {
        val daysLeft = getDaysUntilExpiry(expiryDate)
        return daysLeft in 0..daysWarning
    }

    fun isValid(expiryDate: Long, daysWarning: Int = 7): Boolean {
        return getDaysUntilExpiry(expiryDate) > daysWarning
    }

    fun getExpiryStatusText(expiryDate: Long): String {
        val daysLeft = getDaysUntilExpiry(expiryDate)
        return when {
            daysLeft < 0 -> "Đã hết hạn ${-daysLeft} ngày"
            daysLeft == 0L -> "Hết hạn hôm nay"
            daysLeft <= 7 -> "Còn $daysLeft ngày"
            daysLeft <= 30 -> "Còn $daysLeft ngày"
            else -> "Còn hạn"
        }
    }

    fun getStartOfDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun parseDate(dateString: String): Long? {
        return try {
            displayFormat.parse(dateString)?.time
        } catch (e: Exception) {
            null
        }
    }
}
