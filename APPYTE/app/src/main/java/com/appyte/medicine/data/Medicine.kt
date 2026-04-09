package com.appyte.medicine.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicines")
data class Medicine(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val itemCode: String = "",              // Mã VT
    val name: String,
    val activeIngredient: String = "",      // Hoạt chất
    val dosage: String = "",                // Hàm lượng
    val dosageForm: String = FORM_TABLET,   // Dạng thuốc
    val description: String = "",
    val quantity: Int = 0,
    val unit: String = "viên",
    val unitPrice: Long = 0L,               // Đơn giá (VNĐ)
    val expiryDate: Long,                   // timestamp in milliseconds
    val batchNumber: String = "",           // Số lô
    val category: String = "Khác",
    val group: String = GROUP_OTHER,        // Nhóm thuốc
    val source: String = SOURCE_ALLOCATED,  // Nguồn cấp
    val sourceDetail: String = "",          // Chi tiết nguồn (tên NGO, dự án)
    val essentialLevel: Int = ESSENTIAL_NORMAL, // Mức thiết yếu
    val minStock: Int = 10,                 // Tồn kho tối thiểu
    val avgDailyUsage: Float = 0f,          // Tốc độ sử dụng TB/ngày
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val imageUri: String? = null
) {
    companion object {
        // Dạng thuốc
        const val FORM_TABLET = "Viên nén"
        const val FORM_CAPSULE = "Viên nang"
        const val FORM_LIQUID = "Dung dịch"
        const val FORM_INJECTION = "Tiêm"
        const val FORM_CREAM = "Kem/Mỡ"
        const val FORM_POWDER = "Bột"
        const val FORM_DROP = "Nhỏ giọt"
        const val FORM_OTHER = "Khác"

        val ALL_FORMS = listOf(
            FORM_TABLET, FORM_CAPSULE, FORM_LIQUID,
            FORM_INJECTION, FORM_CREAM, FORM_POWDER,
            FORM_DROP, FORM_OTHER
        )

        // Legacy categories (kept for compatibility)
        const val CATEGORY_TABLET = "Viên nén"
        const val CATEGORY_CAPSULE = "Viên nang"
        const val CATEGORY_LIQUID = "Dung dịch"
        const val CATEGORY_INJECTION = "Tiêm"
        const val CATEGORY_CREAM = "Kem/Mỡ"
        const val CATEGORY_POWDER = "Bột"
        const val CATEGORY_DROP = "Nhỏ giọt"
        const val CATEGORY_OTHER = "Khác"

        val ALL_CATEGORIES = listOf(
            CATEGORY_TABLET, CATEGORY_CAPSULE, CATEGORY_LIQUID,
            CATEGORY_INJECTION, CATEGORY_CREAM, CATEGORY_POWDER,
            CATEGORY_DROP, CATEGORY_OTHER
        )

        // Nhóm thuốc
        const val GROUP_ANTIBIOTIC = "Kháng sinh"
        const val GROUP_PAIN = "Giảm đau/Hạ sốt"
        const val GROUP_COLD = "Cảm cúm"
        const val GROUP_STOMACH = "Tiêu hóa"
        const val GROUP_SKIN = "Da liễu"
        const val GROUP_VITAMIN = "Vitamin/Bổ sung"
        const val GROUP_FIRST_AID = "Sơ cứu"
        const val GROUP_CHRONIC = "Mãn tính"
        const val GROUP_PEDIATRIC = "Nhi khoa"
        const val GROUP_HERBAL = "Thuốc YHCT/Thảo dược"
        const val GROUP_ELECTROLYTE = "Điện giải/Dịch truyền"
        const val GROUP_CARDIOVASCULAR = "Tim mạch/Huyết áp"
        const val GROUP_OTHER = "Khác"

        val ALL_GROUPS = listOf(
            GROUP_ANTIBIOTIC, GROUP_PAIN, GROUP_COLD, GROUP_STOMACH,
            GROUP_SKIN, GROUP_VITAMIN, GROUP_FIRST_AID, GROUP_CHRONIC,
            GROUP_PEDIATRIC, GROUP_HERBAL, GROUP_ELECTROLYTE,
            GROUP_CARDIOVASCULAR, GROUP_OTHER
        )

        // Đơn vị
        const val UNIT_VIEN = "viên"
        const val UNIT_CHAI = "chai"
        const val UNIT_HOP = "hộp"
        const val UNIT_ONG = "ống"
        const val UNIT_GOI = "gói"
        const val UNIT_TUYT = "tuyết"
        const val UNIT_LO = "lọ"
        const val UNIT_TUI = "túi"
        const val UNIT_DNG = "dng"

        val ALL_UNITS = listOf(
            UNIT_VIEN, UNIT_CHAI, UNIT_HOP, UNIT_ONG,
            UNIT_GOI, UNIT_TUYT, UNIT_LO, UNIT_TUI, UNIT_DNG
        )

        // Nguồn cấp
        const val SOURCE_ALLOCATED = "Cấp phát"
        const val SOURCE_AID = "Viện trợ"
        const val SOURCE_PURCHASED = "Mua"
        const val SOURCE_DONATED = "Tài trợ"

        val ALL_SOURCES = listOf(
            SOURCE_ALLOCATED, SOURCE_AID, SOURCE_PURCHASED, SOURCE_DONATED
        )

        // Mức thiết yếu
        const val ESSENTIAL_CRITICAL = 1   // Thiết yếu
        const val ESSENTIAL_NORMAL = 2     // Thường
        const val ESSENTIAL_SUPPLEMENT = 3 // Bổ sung

        val ALL_ESSENTIAL_LEVELS = listOf(
            ESSENTIAL_CRITICAL to "Thiết yếu",
            ESSENTIAL_NORMAL to "Thường",
            ESSENTIAL_SUPPLEMENT to "Bổ sung"
        )

        fun getEssentialLevelName(level: Int): String {
            return when (level) {
                ESSENTIAL_CRITICAL -> "Thiết yếu"
                ESSENTIAL_NORMAL -> "Thường"
                ESSENTIAL_SUPPLEMENT -> "Bổ sung"
                else -> "Không rõ"
            }
        }
    }
}
