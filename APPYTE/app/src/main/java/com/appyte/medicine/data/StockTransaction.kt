package com.appyte.medicine.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_transactions")
data class StockTransaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val medicineId: Long,           // FK → medicines
    val medicineName: String = "",  // Denormalized for quick display
    val type: String,               // IMPORT / EXPORT_USE / EXPORT_DESTROY / EXPORT_EXPIRED
    val quantity: Int,
    val batchNumber: String = "",
    val expiryDate: Long = 0L,
    val source: String = "",        // Nguồn nhập hoặc lý do xuất
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_IMPORT = "IMPORT"
        const val TYPE_EXPORT_USE = "EXPORT_USE"
        const val TYPE_EXPORT_DESTROY = "EXPORT_DESTROY"
        const val TYPE_EXPORT_EXPIRED = "EXPORT_EXPIRED"

        val IMPORT_SOURCES = listOf("Cấp phát", "Viện trợ", "Mua", "Tài trợ")
        val EXPORT_REASONS = listOf("Cấp phát cho bệnh nhân", "Hủy thuốc", "Hết hạn", "Chuyển trạm khác")

        fun getTypeName(type: String): String {
            return when (type) {
                TYPE_IMPORT -> "Nhập kho"
                TYPE_EXPORT_USE -> "Xuất cấp phát"
                TYPE_EXPORT_DESTROY -> "Hủy thuốc"
                TYPE_EXPORT_EXPIRED -> "Xuất hết hạn"
                else -> type
            }
        }
    }
}
