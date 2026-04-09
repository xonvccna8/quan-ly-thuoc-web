package com.appyte.medicine.data

import android.app.Application
import androidx.lifecycle.LiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

class MedicineRepository(application: Application) {
    data class SeasonalForecastItem(
        val medicine: Medicine,
        val forecastTotal: Int,
        val safetyStock: Int,
        val recommendImport: Int,
        val daysCover: Int,
        val seasonTag: String,
        val riskLevel: String
    )

    private val medicineDao: MedicineDao
    private val stockTransactionDao: StockTransactionDao

    init {
        val database = MedicineDatabase.getDatabase(application)
        medicineDao = database.medicineDao()
        stockTransactionDao = database.stockTransactionDao()
    }

    // ==================== Medicine CRUD ====================

    fun getAllMedicines(): LiveData<List<Medicine>> = medicineDao.getAllMedicines()

    suspend fun getAllMedicinesList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getAllMedicinesList()
    }

    fun getExpiredMedicines(): LiveData<List<Medicine>> = medicineDao.getExpiredMedicines()

    suspend fun getExpiredMedicinesList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getExpiredMedicinesList()
    }

    fun getExpiringSoonMedicines(): LiveData<List<Medicine>> = medicineDao.getExpiringSoonMedicines()

    suspend fun getExpiringSoonMedicinesList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getExpiringSoonMedicinesList()
    }

    fun getExpiringSoon30Days(): LiveData<List<Medicine>> = medicineDao.getExpiringSoon30Days()

    suspend fun getExpiringSoon30DaysList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getExpiringSoon30DaysList()
    }

    fun getExpiringSoon90Days(): LiveData<List<Medicine>> = medicineDao.getExpiringSoon90Days()

    suspend fun getExpiringSoon90DaysList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getExpiringSoon90DaysList()
    }

    fun getValidMedicines(): LiveData<List<Medicine>> = medicineDao.getValidMedicines()

    fun getLowStockMedicines(): LiveData<List<Medicine>> = medicineDao.getLowStockMedicines()

    suspend fun getLowStockMedicinesList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getLowStockMedicinesList()
    }

    fun getOutOfStockMedicines(): LiveData<List<Medicine>> = medicineDao.getOutOfStockMedicines()

    fun getMedicinesBySource(source: String): LiveData<List<Medicine>> =
        medicineDao.getMedicinesBySource(source)

    suspend fun getMedicinesBySourceList(source: String): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getMedicinesBySourceList(source)
    }

    fun getAidMedicines(): LiveData<List<Medicine>> = medicineDao.getAidMedicines()

    suspend fun getAidMedicinesList(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getAidMedicinesList()
    }

    fun getMedicinesByEssentialLevel(level: Int): LiveData<List<Medicine>> =
        medicineDao.getMedicinesByEssentialLevel(level)

    suspend fun getMedicineById(id: Long): Medicine? = withContext(Dispatchers.IO) {
        medicineDao.getMedicineById(id)
    }

    fun searchMedicines(query: String): LiveData<List<Medicine>> = medicineDao.searchMedicines(query)

    // Counts
    fun getTotalCount(): LiveData<Int> = medicineDao.getTotalCount()
    fun getExpiredCount(): LiveData<Int> = medicineDao.getExpiredCount()
    fun getExpiringSoonCount(): LiveData<Int> = medicineDao.getExpiringSoonCount()
    fun getExpiringSoon30Count(): LiveData<Int> = medicineDao.getExpiringSoon30Count()
    fun getExpiringSoon90Count(): LiveData<Int> = medicineDao.getExpiringSoon90Count()
    fun getLowStockCount(): LiveData<Int> = medicineDao.getLowStockCount()
    fun getAidMedicineCount(): LiveData<Int> = medicineDao.getAidMedicineCount()

    suspend fun getAllMedicinesForSelection(): List<Medicine> = withContext(Dispatchers.IO) {
        medicineDao.getAllMedicinesForSelection()
    }

    suspend fun insertMedicine(medicine: Medicine): Long = withContext(Dispatchers.IO) {
        medicineDao.insertMedicine(medicine)
    }

    suspend fun updateMedicine(medicine: Medicine) = withContext(Dispatchers.IO) {
        medicineDao.updateMedicine(medicine)
    }

    suspend fun deleteMedicine(medicine: Medicine) = withContext(Dispatchers.IO) {
        medicineDao.deleteMedicine(medicine)
    }

    suspend fun deleteMedicineById(id: Long) = withContext(Dispatchers.IO) {
        medicineDao.deleteMedicineById(id)
    }

    /**
     * Xóa tất cả dữ liệu: thuốc và giao dịch
     * ⚠️ CẢNH BÁO: Hành động này không thể hoàn tác!
     */
    suspend fun resetAllData() = withContext(Dispatchers.IO) {
        stockTransactionDao.deleteAllTransactions()
        medicineDao.deleteAllMedicines()
    }

    // ==================== Stock Transactions ====================

    fun getAllTransactions(): LiveData<List<StockTransaction>> =
        stockTransactionDao.getAllTransactions()

    fun getTransactionsByMedicine(medicineId: Long): LiveData<List<StockTransaction>> =
        stockTransactionDao.getTransactionsByMedicine(medicineId)

    fun getTransactionsByType(type: String): LiveData<List<StockTransaction>> =
        stockTransactionDao.getTransactionsByType(type)

    fun getTransactionsByDateRange(startTime: Long, endTime: Long): LiveData<List<StockTransaction>> =
        stockTransactionDao.getTransactionsByDateRange(startTime, endTime)

    suspend fun getTransactionsByDateRangeList(startTime: Long, endTime: Long): List<StockTransaction> =
        withContext(Dispatchers.IO) {
            stockTransactionDao.getTransactionsByDateRangeList(startTime, endTime)
        }

    suspend fun getAllTransactionsList(): List<StockTransaction> = withContext(Dispatchers.IO) {
        stockTransactionDao.getAllTransactionsList()
    }

    fun getTotalTransactionCount(): LiveData<Int> = stockTransactionDao.getTotalTransactionCount()
    fun getImportCount(): LiveData<Int> = stockTransactionDao.getImportCount()
    fun getExportCount(): LiveData<Int> = stockTransactionDao.getExportCount()

    /**
     * Nhập kho: tạo transaction + cập nhật số lượng thuốc
     */
    suspend fun importStock(
        medicineId: Long,
        quantity: Int,
        batchNumber: String,
        expiryDate: Long,
        source: String,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        val medicine = medicineDao.getMedicineById(medicineId) ?: return@withContext

        // Tạo transaction
        val transaction = StockTransaction(
            medicineId = medicineId,
            medicineName = medicine.name,
            type = StockTransaction.TYPE_IMPORT,
            quantity = quantity,
            batchNumber = batchNumber,
            expiryDate = expiryDate,
            source = source,
            note = note
        )
        stockTransactionDao.insertTransaction(transaction)

        // Cập nhật số lượng thuốc & thông tin lô mới nhất
        val updatedMedicine = medicine.copy(
            quantity = medicine.quantity + quantity,
            batchNumber = batchNumber.ifEmpty { medicine.batchNumber },
            expiryDate = if (expiryDate > 0) expiryDate else medicine.expiryDate,
            source = source.ifEmpty { medicine.source }
        )
        medicineDao.updateMedicine(updatedMedicine)
    }

    /**
     * Xuất kho: tạo transaction + giảm số lượng thuốc
     */
    suspend fun exportStock(
        medicineId: Long,
        quantity: Int,
        type: String,
        reason: String,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        val medicine = medicineDao.getMedicineById(medicineId) ?: return@withContext

        // Tạo transaction
        val transaction = StockTransaction(
            medicineId = medicineId,
            medicineName = medicine.name,
            type = type,
            quantity = quantity,
            source = reason,
            note = note
        )
        stockTransactionDao.insertTransaction(transaction)

        // Giảm số lượng
        val newQuantity = maxOf(0, medicine.quantity - quantity)
        medicineDao.updateMedicine(medicine.copy(quantity = newQuantity))

        // Tự động cập nhật tốc độ sử dụng trung bình
        updateAvgDailyUsage(medicineId)
    }

    /**
     * Tính số ngày còn đủ thuốc dựa trên tốc độ sử dụng
     */
    suspend fun calculateDaysOfStock(medicineId: Long): Int = withContext(Dispatchers.IO) {
        val medicine = medicineDao.getMedicineById(medicineId) ?: return@withContext 0

        if (medicine.avgDailyUsage <= 0f) {
            // Tính từ dữ liệu 30 ngày gần nhất
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            val totalUsed = stockTransactionDao.getTotalUsedSince(medicineId, thirtyDaysAgo)

            if (totalUsed <= 0) return@withContext Int.MAX_VALUE // Không có dữ liệu sử dụng

            val daysTracked = 30
            val dailyUsage = totalUsed.toFloat() / daysTracked

            if (dailyUsage <= 0f) return@withContext Int.MAX_VALUE

            (medicine.quantity / dailyUsage).toInt()
        } else {
            (medicine.quantity / medicine.avgDailyUsage).toInt()
        }
    }

    /**
     * Tạo báo cáo tồn kho dạng text
     */
    suspend fun generateStockReport(): String = withContext(Dispatchers.IO) {
        val allMedicines = medicineDao.getAllMedicinesList()
        val expired = medicineDao.getExpiredMedicinesList()
        val lowStock = medicineDao.getLowStockMedicinesList()

        val sb = StringBuilder()
        sb.appendLine("═══════════════════════════════")
        sb.appendLine("  BÁO CÁO TỒN KHO THUỐC")
        sb.appendLine("  Trạm Xá Miền Núi")
        sb.appendLine("  Ngày: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
        sb.appendLine("═══════════════════════════════")
        sb.appendLine()

        sb.appendLine("📊 TỔNG QUAN:")
        sb.appendLine("  • Tổng số thuốc: ${allMedicines.size}")
        sb.appendLine("  • Đã hết hạn: ${expired.size}")
        sb.appendLine("  • Tồn kho thấp: ${lowStock.size}")
        sb.appendLine()

        if (expired.isNotEmpty()) {
            sb.appendLine("🔴 THUỐC ĐÃ HẾT HẠN:")
            expired.forEach { m ->
                sb.appendLine("  • ${m.name} - ${m.quantity} ${m.unit} - Lô: ${m.batchNumber}")
            }
            sb.appendLine()
        }

        if (lowStock.isNotEmpty()) {
            sb.appendLine("🟡 THUỐC TỒN KHO THẤP:")
            lowStock.forEach { m ->
                sb.appendLine("  • ${m.name} - Còn: ${m.quantity}/${m.minStock} ${m.unit}")
            }
            sb.appendLine()
        }

        sb.appendLine("📋 DANH SÁCH TOÀN BỘ:")
        allMedicines.forEachIndexed { index, m ->
            sb.appendLine("  ${index + 1}. ${m.name}")
            sb.appendLine("     SL: ${m.quantity} ${m.unit} | HSD: ${java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(m.expiryDate))}")
            sb.appendLine("     Nguồn: ${m.source} | Lô: ${m.batchNumber}")
        }

        sb.toString()
    }

    /**
     * Báo cáo thuốc viện trợ
     */
    suspend fun generateAidReport(): String = withContext(Dispatchers.IO) {
        val aidMedicines = medicineDao.getAidMedicinesList()

        val sb = StringBuilder()
        sb.appendLine("═══════════════════════════════")
        sb.appendLine("  BÁO CÁO THUỐC VIỆN TRỢ")
        sb.appendLine("  Ngày: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
        sb.appendLine("═══════════════════════════════")
        sb.appendLine()

        val bySource = aidMedicines.groupBy { it.sourceDetail.ifEmpty { it.source } }
        bySource.forEach { (source, medicines) ->
            sb.appendLine("📦 Nguồn: $source")
            medicines.forEach { m ->
                sb.appendLine("  • ${m.name} - ${m.quantity} ${m.unit}")
            }
            sb.appendLine()
        }

        sb.toString()
    }

    /**
     * Cập nhật tốc độ sử dụng trung bình từ dữ liệu 30 ngày gần nhất
     */
    suspend fun updateAvgDailyUsage(medicineId: Long) = withContext(Dispatchers.IO) {
        val medicine = medicineDao.getMedicineById(medicineId) ?: return@withContext
        val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        val totalUsed = stockTransactionDao.getTotalUsedSince(medicineId, thirtyDaysAgo)

        if (totalUsed > 0) {
            val dailyUsage = totalUsed.toFloat() / 30f
            medicineDao.updateMedicine(medicine.copy(avgDailyUsage = dailyUsage))
        }
    }

    /**
     * Dự báo nhu cầu theo mùa cho 1-3 tháng tới (ưu tiên mùa mưa/mùa lạnh)
     */
    suspend fun forecastSeasonalDemand(
        monthsAhead: Int = 3,
        rainyAdjust: Float = 1f,
        coldAdjust: Float = 1f
    ): List<SeasonalForecastItem> = withContext(Dispatchers.IO) {
        val horizon = monthsAhead.coerceIn(1, 3)
        val now = System.currentTimeMillis()
        val allMedicines = medicineDao.getAllMedicinesList()
        if (allMedicines.isEmpty()) return@withContext emptyList()

        // Lấy dữ liệu xuất dùng 15 tháng gần nhất để bắt được mùa năm trước
        val startTime = now - 15L * 30 * 24 * 60 * 60 * 1000
        val txs = stockTransactionDao.getTransactionsByDateRangeList(startTime, now)
            .filter { it.type == StockTransaction.TYPE_EXPORT_USE }

        // medicineId -> (yearMonth -> usedQty)
        val usageMap = mutableMapOf<Long, MutableMap<Int, Int>>()
        txs.forEach { tx ->
            val ym = yearMonthKey(tx.createdAt)
            val byMonth = usageMap.getOrPut(tx.medicineId) { mutableMapOf() }
            byMonth[ym] = (byMonth[ym] ?: 0) + tx.quantity
        }

        val items = mutableListOf<SeasonalForecastItem>()
        allMedicines.forEach { m ->
            val byMonth = usageMap[m.id] ?: emptyMap()
            val baseline = computeWeightedBaseline(byMonth, now, m.avgDailyUsage)
            if (baseline <= 0f && m.quantity <= 0) return@forEach

            var forecastSum = 0f
            val tags = mutableSetOf<String>()
            for (i in 1..horizon) {
                val monthTs = addMonths(now, i)
                val month = Calendar.getInstance().apply { timeInMillis = monthTs }[Calendar.MONTH] + 1
                val seasonFactor = seasonalFactorForGroup(m.group, month, rainyAdjust, coldAdjust).also {
                    if (it > 1f && month in 5..10) tags.add("Mùa mưa")
                    if (it > 1f && (month == 11 || month == 12 || month <= 2)) tags.add("Mùa lạnh")
                }
                val lastYearMonthTs = addMonths(monthTs, -12)
                val lyUsed = byMonth[yearMonthKey(lastYearMonthTs)] ?: 0
                val yearFactor = if (baseline > 0f && lyUsed > 0) {
                    val f = lyUsed.toFloat() / baseline
                    min(1.8f, max(0.8f, f))
                } else 1f
                forecastSum += baseline * seasonFactor * yearFactor
            }

            val forecastTotal = ceil(forecastSum.toDouble()).toInt().coerceAtLeast(0)
            val dailyDemand = (forecastTotal / (horizon * 30f)).coerceAtLeast(0f)

            // Miền núi: safety stock cao hơn (lead time 14 + buffer rủi ro 7 ngày)
            val safetyStock = ceil(dailyDemand * 21f).toInt()

            // Chỉ tính tồn khả dụng nếu còn hạn sau kỳ dự báo
            val minValidExpiry = now + horizon * 30L * 24 * 60 * 60 * 1000
            val availableStock = if (m.expiryDate > minValidExpiry) m.quantity else 0

            val recommend = max(0, forecastTotal + safetyStock - availableStock)
            val daysCover = if (dailyDemand > 0f) (m.quantity / dailyDemand).toInt() else Int.MAX_VALUE
            val risk = when {
                daysCover < 30 || recommend > forecastTotal -> "Cao"
                daysCover < 60 || recommend > 0 -> "Trung bình"
                else -> "Thấp"
            }

            items.add(
                SeasonalForecastItem(
                    medicine = m,
                    forecastTotal = forecastTotal,
                    safetyStock = safetyStock,
                    recommendImport = recommend,
                    daysCover = daysCover,
                    seasonTag = if (tags.isEmpty()) "Bình thường" else tags.joinToString(" + "),
                    riskLevel = risk
                )
            )
        }

        items.sortedWith(
            compareByDescending<SeasonalForecastItem> { it.recommendImport }
                .thenByDescending { it.riskLevel == "Cao" }
                .thenBy { it.medicine.name }
        )
    }

    suspend fun generateSeasonalForecastReport(
        monthsAhead: Int = 3,
        rainyAdjust: Float = 1f,
        coldAdjust: Float = 1f
    ): String = withContext(Dispatchers.IO) {
        val horizon = monthsAhead.coerceIn(1, 3)
        val forecast = forecastSeasonalDemand(horizon, rainyAdjust, coldAdjust)
        val now = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val sb = StringBuilder()
        sb.appendLine("═══════════════════════════════")
        sb.appendLine("  DỰ BÁO NHU CẦU THEO MÙA")
        sb.appendLine("  Kỳ dự báo: $horizon tháng tới")
        sb.appendLine("  Ngày tạo: $now")
        sb.appendLine("═══════════════════════════════")
        sb.appendLine()

        if (forecast.isEmpty()) {
            sb.appendLine("ℹ️ Chưa đủ dữ liệu xuất dùng để dự báo.")
            return@withContext sb.toString()
        }

        val highRisk = forecast.count { it.riskLevel == "Cao" }
        val totalRecommend = forecast.sumOf { it.recommendImport }
        sb.appendLine("📊 Tổng quan:")
        sb.appendLine("  • Thuốc được phân tích: ${forecast.size}")
        sb.appendLine("  • Thuốc rủi ro cao: $highRisk")
        sb.appendLine("  • Tổng đề xuất nhập: $totalRecommend đơn vị")
        sb.appendLine("  • Hệ số mùa mưa: x${"%.2f".format(Locale.getDefault(), rainyAdjust)}")
        sb.appendLine("  • Hệ số mùa lạnh: x${"%.2f".format(Locale.getDefault(), coldAdjust)}")
        sb.appendLine()

        sb.appendLine("🌧️❄️ Ưu tiên mùa mưa / mùa lạnh:")
        forecast.take(20).forEachIndexed { idx, it ->
            val m = it.medicine
            sb.appendLine("${idx + 1}. ${m.name} (${m.itemCode})")
            sb.appendLine("   • Dự báo dùng: ${it.forecastTotal} ${m.unit}")
            sb.appendLine("   • Tồn an toàn: ${it.safetyStock} ${m.unit}")
            sb.appendLine("   • Cần nhập: ${it.recommendImport} ${m.unit}")
            sb.appendLine("   • Tồn hiện tại: ${m.quantity} ${m.unit} | Đủ ~${if (it.daysCover == Int.MAX_VALUE) "∞" else it.daysCover} ngày")
            sb.appendLine("   • Mùa: ${it.seasonTag} | Rủi ro: ${it.riskLevel}")
        }
        sb.appendLine()
        sb.appendLine("Gợi ý thực địa miền núi:")
        sb.appendLine("  • Ưu tiên nhập sớm 2-3 tuần cho nhóm rủi ro Cao.")
        sb.appendLine("  • Kiểm tra hạn dùng trước khi dồn tồn an toàn.")
        sb.appendLine("  • Cập nhật dự báo mỗi tháng để bám thực tế bệnh theo mùa.")
        sb.toString()
    }

    suspend fun generateHighRiskForecastReport(
        monthsAhead: Int = 3,
        rainyAdjust: Float = 1f,
        coldAdjust: Float = 1f
    ): String = withContext(Dispatchers.IO) {
        val horizon = monthsAhead.coerceIn(1, 3)
        val forecast = forecastSeasonalDemand(horizon, rainyAdjust, coldAdjust)
        val high = forecast.filter { it.riskLevel == "Cao" || it.recommendImport > 0 }
        val sb = StringBuilder()
        sb.appendLine("═══════════════════════════════")
        sb.appendLine("  DANH SÁCH ĐỀ XUẤT NHẬP")
        sb.appendLine("  Kỳ: $horizon tháng tới")
        sb.appendLine("═══════════════════════════════")
        sb.appendLine()
        if (high.isEmpty()) {
            sb.appendLine("✅ Hiện chưa có thuốc rủi ro cao cần nhập thêm.")
            return@withContext sb.toString()
        }
        high.forEachIndexed { idx, it ->
            val m = it.medicine
            sb.appendLine("${idx + 1}. ${m.name} (${m.itemCode})")
            sb.appendLine("   • Cần nhập: ${it.recommendImport} ${m.unit}")
            sb.appendLine("   • Tồn hiện tại: ${m.quantity} ${m.unit} | Đủ ~${if (it.daysCover == Int.MAX_VALUE) "∞" else it.daysCover} ngày")
            sb.appendLine("   • Mùa: ${it.seasonTag} | Rủi ro: ${it.riskLevel}")
        }
        sb.toString()
    }

    suspend fun generateEssentialHighRiskForecastReport(
        monthsAhead: Int = 3,
        rainyAdjust: Float = 1f,
        coldAdjust: Float = 1f
    ): String = withContext(Dispatchers.IO) {
        val horizon = monthsAhead.coerceIn(1, 3)
        val forecast = forecastSeasonalDemand(horizon, rainyAdjust, coldAdjust)
        val focus = forecast.filter {
            it.medicine.essentialLevel == Medicine.ESSENTIAL_CRITICAL &&
                (it.riskLevel == "Cao" || it.recommendImport > 0)
        }
        val sb = StringBuilder()
        sb.appendLine("═══════════════════════════════")
        sb.appendLine("  ƯU TIÊN MUA SẮM NHANH")
        sb.appendLine("  (Thiết yếu + Rủi ro cao)")
        sb.appendLine("  Kỳ: $horizon tháng tới")
        sb.appendLine("═══════════════════════════════")
        sb.appendLine()
        if (focus.isEmpty()) {
            sb.appendLine("✅ Không có thuốc thiết yếu nào đang rủi ro cao.")
            return@withContext sb.toString()
        }
        focus.forEachIndexed { idx, it ->
            val m = it.medicine
            sb.appendLine("${idx + 1}. ${m.name} (${m.itemCode})")
            sb.appendLine("   • Cần nhập: ${it.recommendImport} ${m.unit}")
            sb.appendLine("   • Tồn hiện tại: ${m.quantity} ${m.unit}")
            sb.appendLine("   • Đủ khoảng: ${if (it.daysCover == Int.MAX_VALUE) "∞" else it.daysCover} ngày")
            sb.appendLine("   • Mùa: ${it.seasonTag} | Rủi ro: ${it.riskLevel}")
        }
        sb.toString()
    }

    suspend fun generateSeasonalForecastCsv(
        monthsAhead: Int = 3,
        rainyAdjust: Float = 1f,
        coldAdjust: Float = 1f
    ): String = withContext(Dispatchers.IO) {
        val horizon = monthsAhead.coerceIn(1, 3)
        val forecast = forecastSeasonalDemand(horizon, rainyAdjust, coldAdjust)
        val sb = StringBuilder()
        sb.appendLine("MaVT,TenThuoc,Nhom,DonVi,TonHienTai,DuBao,TonAnToan,DeXuatNhap,SoNgayDu,RuiRo,Mua")
        forecast.forEach { itf ->
            val m = itf.medicine
            sb.appendLine(
                "\"${m.itemCode}\"," +
                    "\"${m.name}\"," +
                    "\"${m.group}\"," +
                    "\"${m.unit}\"," +
                    "${m.quantity}," +
                    "${itf.forecastTotal}," +
                    "${itf.safetyStock}," +
                    "${itf.recommendImport}," +
                    "${if (itf.daysCover == Int.MAX_VALUE) -1 else itf.daysCover}," +
                    "\"${itf.riskLevel}\"," +
                    "\"${itf.seasonTag}\""
            )
        }
        sb.toString()
    }

    suspend fun generateSeasonalForecastXls(
        monthsAhead: Int = 3,
        rainyAdjust: Float = 1f,
        coldAdjust: Float = 1f
    ): String = withContext(Dispatchers.IO) {
        val horizon = monthsAhead.coerceIn(1, 3)
        val forecast = forecastSeasonalDemand(horizon, rainyAdjust, coldAdjust)

        fun String.xe(): String = replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;")

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"""")
        sb.appendLine(""" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"""")
        sb.appendLine(""" xmlns:x="urn:schemas-microsoft-com:office:excel">""")
        sb.appendLine("<Styles>")
        sb.appendLine("""<Style ss:ID="hdr"><Font ss:Bold="1" ss:Color="#FFFFFF"/><Interior ss:Color="#FF9800" ss:Pattern="Solid"/></Style>""")
        sb.appendLine("""<Style ss:ID="num"><NumberFormat ss:Format="#,##0"/></Style>""")
        sb.appendLine("</Styles>")

        // Sheet 1: đề xuất nhập
        sb.appendLine("""<Worksheet ss:Name="DeXuatNhapMua">""")
        sb.appendLine("<Table>")
        val headers = listOf("Mã VT", "Tên thuốc", "Nhóm", "Đơn vị", "Tồn hiện tại", "Dự báo", "Tồn an toàn", "Đề xuất nhập", "Số ngày đủ", "Rủi ro", "Mùa")
        sb.appendLine("<Row>")
        headers.forEach { h ->
            sb.appendLine("""<Cell ss:StyleID="hdr"><Data ss:Type="String">${h.xe()}</Data></Cell>""")
        }
        sb.appendLine("</Row>")
        forecast.forEach { itf ->
            val m = itf.medicine
            sb.appendLine("<Row>")
            sb.appendLine("""<Cell><Data ss:Type="String">${m.itemCode.xe()}</Data></Cell>""")
            sb.appendLine("""<Cell><Data ss:Type="String">${m.name.xe()}</Data></Cell>""")
            sb.appendLine("""<Cell><Data ss:Type="String">${m.group.xe()}</Data></Cell>""")
            sb.appendLine("""<Cell><Data ss:Type="String">${m.unit.xe()}</Data></Cell>""")
            sb.appendLine("""<Cell ss:StyleID="num"><Data ss:Type="Number">${m.quantity}</Data></Cell>""")
            sb.appendLine("""<Cell ss:StyleID="num"><Data ss:Type="Number">${itf.forecastTotal}</Data></Cell>""")
            sb.appendLine("""<Cell ss:StyleID="num"><Data ss:Type="Number">${itf.safetyStock}</Data></Cell>""")
            sb.appendLine("""<Cell ss:StyleID="num"><Data ss:Type="Number">${itf.recommendImport}</Data></Cell>""")
            val days = if (itf.daysCover == Int.MAX_VALUE) "-1" else itf.daysCover.toString()
            sb.appendLine("""<Cell ss:StyleID="num"><Data ss:Type="Number">$days</Data></Cell>""")
            sb.appendLine("""<Cell><Data ss:Type="String">${itf.riskLevel.xe()}</Data></Cell>""")
            sb.appendLine("""<Cell><Data ss:Type="String">${itf.seasonTag.xe()}</Data></Cell>""")
            sb.appendLine("</Row>")
        }
        sb.appendLine("</Table>")
        sb.appendLine("</Worksheet>")

        // Sheet 2: cấu hình mùa để có thể import lại
        sb.appendLine("""<Worksheet ss:Name="CAU_HINH_MUA">""")
        sb.appendLine("<Table>")
        sb.appendLine("<Row><Cell ss:StyleID=\"hdr\"><Data ss:Type=\"String\">KEY</Data></Cell><Cell ss:StyleID=\"hdr\"><Data ss:Type=\"String\">VALUE</Data></Cell></Row>")
        sb.appendLine("""<Row><Cell><Data ss:Type="String">HE_SO_MUA_MUA</Data></Cell><Cell><Data ss:Type="Number">${"%.2f".format(Locale.US, rainyAdjust)}</Data></Cell></Row>""")
        sb.appendLine("""<Row><Cell><Data ss:Type="String">HE_SO_MUA_LANH</Data></Cell><Cell><Data ss:Type="Number">${"%.2f".format(Locale.US, coldAdjust)}</Data></Cell></Row>""")
        sb.appendLine("""<Row><Cell><Data ss:Type="String">KY_DU_BAO_THANG</Data></Cell><Cell><Data ss:Type="Number">$horizon</Data></Cell></Row>""")
        sb.appendLine("</Table>")
        sb.appendLine("</Worksheet>")

        sb.appendLine("</Workbook>")
        sb.toString()
    }

    private fun yearMonthKey(ts: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return c[Calendar.YEAR] * 100 + (c[Calendar.MONTH] + 1)
    }

    private fun addMonths(ts: Long, months: Int): Long {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        c.add(Calendar.MONTH, months)
        return c.timeInMillis
    }

    private fun computeWeightedBaseline(byMonth: Map<Int, Int>, now: Long, avgDailyUsage: Float): Float {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        val keys = (1..3).map { i ->
            c.clone().let { cc ->
                (cc as Calendar).add(Calendar.MONTH, -i)
                yearMonthKey(cc.timeInMillis)
            }
        }
        val w = listOf(3f, 2f, 1f)
        var sum = 0f
        var weight = 0f
        keys.forEachIndexed { idx, k ->
            val used = byMonth[k] ?: 0
            if (used > 0) {
                sum += used * w[idx]
                weight += w[idx]
            }
        }
        if (weight > 0f) return sum / weight
        if (avgDailyUsage > 0f) return avgDailyUsage * 30f
        return 0f
    }

    private fun seasonalFactorForGroup(group: String, month: Int, rainyAdjust: Float, coldAdjust: Float): Float {
        val isRainy = month in 5..10
        val isCold = month == 11 || month == 12 || month <= 2
        val rAdj = rainyAdjust.coerceIn(0.7f, 1.8f)
        val cAdj = coldAdjust.coerceIn(0.7f, 1.8f)
        return when {
            isRainy && (group == Medicine.GROUP_ELECTROLYTE || group == Medicine.GROUP_STOMACH) -> 1.30f * rAdj
            isRainy && (group == Medicine.GROUP_SKIN || group == Medicine.GROUP_ANTIBIOTIC) -> 1.18f * rAdj
            isCold && (group == Medicine.GROUP_COLD || group == Medicine.GROUP_PAIN) -> 1.32f * cAdj
            isCold && (group == Medicine.GROUP_CARDIOVASCULAR || group == Medicine.GROUP_CHRONIC) -> 1.18f * cAdj
            isCold && group == Medicine.GROUP_PEDIATRIC -> 1.22f * cAdj
            else -> 1.0f
        }
    }

    /**
     * Xuất toàn bộ thuốc sang CSV string
     */
    suspend fun exportToCsv(): String = withContext(Dispatchers.IO) {
        val medicines = medicineDao.getAllMedicinesList()
        val sb = StringBuilder()
        sb.appendLine("Tên,Hoạt chất,Hàm lượng,Dạng,Danh mục,Nhóm,Nguồn,Chi tiết nguồn,Số lượng,Đơn vị,Tồn kho tối thiểu,HSD,Số lô,Mức thiết yếu,Mô tả,Ghi chú")
        medicines.forEach { m ->
            val expiryStr = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(m.expiryDate))
            sb.appendLine("\"${m.name}\",\"${m.activeIngredient}\",\"${m.dosage}\",\"${m.dosageForm}\",\"${m.category}\",\"${m.group}\",\"${m.source}\",\"${m.sourceDetail}\",${m.quantity},\"${m.unit}\",${m.minStock},\"$expiryStr\",\"${m.batchNumber}\",${m.essentialLevel},\"${m.description}\",\"${m.note}\"")
        }
        sb.toString()
    }
}
