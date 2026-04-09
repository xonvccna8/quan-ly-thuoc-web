package com.appyte.medicine.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MedicineRepository(application)

    val totalCount: LiveData<Int> = repository.getTotalCount()
    val expiredCount: LiveData<Int> = repository.getExpiredCount()
    val expiringSoonCount: LiveData<Int> = repository.getExpiringSoonCount()
    val lowStockCount: LiveData<Int> = repository.getLowStockCount()

    val expiringSoon30: LiveData<List<Medicine>> = repository.getExpiringSoon30Days()
    val expiredMedicines: LiveData<List<Medicine>> = repository.getExpiredMedicines()
    val lowStockMedicines: LiveData<List<Medicine>> = repository.getLowStockMedicines()

    // Legacy (keep for compatibility)
    val expiringSoonMedicines: LiveData<List<Medicine>> = repository.getExpiringSoonMedicines()
}
