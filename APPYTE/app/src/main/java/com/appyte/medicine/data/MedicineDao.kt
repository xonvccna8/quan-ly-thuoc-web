package com.appyte.medicine.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface MedicineDao {

    @Query("SELECT * FROM medicines ORDER BY expiryDate ASC")
    fun getAllMedicines(): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines ORDER BY expiryDate ASC")
    suspend fun getAllMedicinesList(): List<Medicine>

    @Query("SELECT * FROM medicines WHERE expiryDate < :currentTime ORDER BY expiryDate ASC")
    fun getExpiredMedicines(currentTime: Long = System.currentTimeMillis()): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE expiryDate < :currentTime ORDER BY expiryDate ASC")
    suspend fun getExpiredMedicinesList(currentTime: Long = System.currentTimeMillis()): List<Medicine>

    // Sắp hết hạn trong 7 ngày
    @Query("SELECT * FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime ORDER BY expiryDate ASC")
    fun getExpiringSoonMedicines(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L
    ): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime ORDER BY expiryDate ASC")
    suspend fun getExpiringSoonMedicinesList(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L
    ): List<Medicine>

    // Sắp hết hạn trong 30 ngày
    @Query("SELECT * FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime ORDER BY expiryDate ASC")
    fun getExpiringSoon30Days(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 30 * 24 * 60 * 60 * 1000L
    ): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime ORDER BY expiryDate ASC")
    suspend fun getExpiringSoon30DaysList(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 30 * 24 * 60 * 60 * 1000L
    ): List<Medicine>

    // Sắp hết hạn trong 90 ngày
    @Query("SELECT * FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime ORDER BY expiryDate ASC")
    fun getExpiringSoon90Days(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000L
    ): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime ORDER BY expiryDate ASC")
    suspend fun getExpiringSoon90DaysList(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000L
    ): List<Medicine>

    @Query("SELECT * FROM medicines WHERE expiryDate > :warningTime ORDER BY expiryDate ASC")
    fun getValidMedicines(
        warningTime: Long = System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L
    ): LiveData<List<Medicine>>

    // Thuốc tồn kho thấp
    @Query("SELECT * FROM medicines WHERE quantity <= minStock AND quantity > 0 ORDER BY quantity ASC")
    fun getLowStockMedicines(): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE quantity <= minStock AND quantity > 0 ORDER BY quantity ASC")
    suspend fun getLowStockMedicinesList(): List<Medicine>

    // Thuốc hết hàng
    @Query("SELECT * FROM medicines WHERE quantity = 0 ORDER BY name ASC")
    fun getOutOfStockMedicines(): LiveData<List<Medicine>>

    // Lọc theo nguồn cấp
    @Query("SELECT * FROM medicines WHERE source = :source ORDER BY name ASC")
    fun getMedicinesBySource(source: String): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE source = :source ORDER BY name ASC")
    suspend fun getMedicinesBySourceList(source: String): List<Medicine>

    // Thuốc viện trợ (Viện trợ + Tài trợ)
    @Query("SELECT * FROM medicines WHERE source IN ('Viện trợ', 'Tài trợ') ORDER BY name ASC")
    fun getAidMedicines(): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE source IN ('Viện trợ', 'Tài trợ') ORDER BY name ASC")
    suspend fun getAidMedicinesList(): List<Medicine>

    // Lọc theo mức thiết yếu
    @Query("SELECT * FROM medicines WHERE essentialLevel = :level ORDER BY name ASC")
    fun getMedicinesByEssentialLevel(level: Int): LiveData<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun getMedicineById(id: Long): Medicine?

    @Query("SELECT * FROM medicines WHERE name LIKE '%' || :query || '%' OR activeIngredient LIKE '%' || :query || '%' ORDER BY expiryDate ASC")
    fun searchMedicines(query: String): LiveData<List<Medicine>>

    @Query("SELECT COUNT(*) FROM medicines")
    fun getTotalCount(): LiveData<Int>

    @Query("SELECT COUNT(*) FROM medicines WHERE expiryDate < :currentTime")
    fun getExpiredCount(currentTime: Long = System.currentTimeMillis()): LiveData<Int>

    @Query("SELECT COUNT(*) FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime")
    fun getExpiringSoonCount(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L
    ): LiveData<Int>

    @Query("SELECT COUNT(*) FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime")
    fun getExpiringSoon30Count(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 30 * 24 * 60 * 60 * 1000L
    ): LiveData<Int>

    @Query("SELECT COUNT(*) FROM medicines WHERE expiryDate >= :currentTime AND expiryDate <= :warningTime")
    fun getExpiringSoon90Count(
        currentTime: Long = System.currentTimeMillis(),
        warningTime: Long = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000L
    ): LiveData<Int>

    @Query("SELECT COUNT(*) FROM medicines WHERE quantity <= minStock AND quantity > 0")
    fun getLowStockCount(): LiveData<Int>

    @Query("SELECT COUNT(*) FROM medicines WHERE source IN ('Viện trợ', 'Tài trợ')")
    fun getAidMedicineCount(): LiveData<Int>

    // Tên thuốc cho autocomplete
    @Query("SELECT * FROM medicines ORDER BY name ASC")
    suspend fun getAllMedicinesForSelection(): List<Medicine>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: Medicine): Long

    @Update
    suspend fun updateMedicine(medicine: Medicine)

    @Delete
    suspend fun deleteMedicine(medicine: Medicine)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteMedicineById(id: Long)

    @Query("DELETE FROM medicines")
    suspend fun deleteAllMedicines()
}
