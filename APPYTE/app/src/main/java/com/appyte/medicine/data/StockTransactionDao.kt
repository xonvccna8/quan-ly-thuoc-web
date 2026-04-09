package com.appyte.medicine.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface StockTransactionDao {

    @Query("SELECT * FROM stock_transactions ORDER BY createdAt DESC")
    fun getAllTransactions(): LiveData<List<StockTransaction>>

    @Query("SELECT * FROM stock_transactions WHERE medicineId = :medicineId ORDER BY createdAt DESC")
    fun getTransactionsByMedicine(medicineId: Long): LiveData<List<StockTransaction>>

    @Query("SELECT * FROM stock_transactions WHERE type = :type ORDER BY createdAt DESC")
    fun getTransactionsByType(type: String): LiveData<List<StockTransaction>>

    @Query("SELECT * FROM stock_transactions WHERE createdAt >= :startTime AND createdAt <= :endTime ORDER BY createdAt DESC")
    fun getTransactionsByDateRange(startTime: Long, endTime: Long): LiveData<List<StockTransaction>>

    @Query("SELECT * FROM stock_transactions WHERE createdAt >= :startTime AND createdAt <= :endTime ORDER BY createdAt DESC")
    suspend fun getTransactionsByDateRangeList(startTime: Long, endTime: Long): List<StockTransaction>

    @Query("SELECT * FROM stock_transactions ORDER BY createdAt DESC")
    suspend fun getAllTransactionsList(): List<StockTransaction>

    @Query("SELECT * FROM stock_transactions WHERE medicineId = :medicineId ORDER BY createdAt DESC")
    suspend fun getTransactionsByMedicineList(medicineId: Long): List<StockTransaction>

    // Tổng nhập theo thuốc trong khoảng thời gian
    @Query("SELECT COALESCE(SUM(quantity), 0) FROM stock_transactions WHERE medicineId = :medicineId AND type = 'IMPORT' AND createdAt >= :startTime AND createdAt <= :endTime")
    suspend fun getTotalImported(medicineId: Long, startTime: Long, endTime: Long): Int

    // Tổng xuất theo thuốc trong khoảng thời gian
    @Query("SELECT COALESCE(SUM(quantity), 0) FROM stock_transactions WHERE medicineId = :medicineId AND type != 'IMPORT' AND createdAt >= :startTime AND createdAt <= :endTime")
    suspend fun getTotalExported(medicineId: Long, startTime: Long, endTime: Long): Int

    // Tổng xuất sử dụng (để tính tốc độ tiêu thụ)
    @Query("SELECT COALESCE(SUM(quantity), 0) FROM stock_transactions WHERE medicineId = :medicineId AND type = 'EXPORT_USE' AND createdAt >= :startTime")
    suspend fun getTotalUsedSince(medicineId: Long, startTime: Long): Int

    @Query("SELECT COUNT(*) FROM stock_transactions")
    fun getTotalTransactionCount(): LiveData<Int>

    @Query("SELECT COUNT(*) FROM stock_transactions WHERE type = 'IMPORT'")
    fun getImportCount(): LiveData<Int>

    @Query("SELECT COUNT(*) FROM stock_transactions WHERE type != 'IMPORT'")
    fun getExportCount(): LiveData<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: StockTransaction): Long

    @Delete
    suspend fun deleteTransaction(transaction: StockTransaction)

    @Query("DELETE FROM stock_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM stock_transactions")
    suspend fun deleteAllTransactions()
}
