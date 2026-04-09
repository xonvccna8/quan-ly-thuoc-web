package com.appyte.medicine.ui.list

import android.app.Application
import androidx.lifecycle.*
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import kotlinx.coroutines.launch

class ListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MedicineRepository(application)

    val allMedicines: LiveData<List<Medicine>> = repository.getAllMedicines()
    val expiredMedicines: LiveData<List<Medicine>> = repository.getExpiredMedicines()
    val expiringSoonMedicines: LiveData<List<Medicine>> = repository.getExpiringSoonMedicines()
    val validMedicines: LiveData<List<Medicine>> = repository.getValidMedicines()

    // Essential Level filters
    val essentialCriticalMedicines: LiveData<List<Medicine>> =
        repository.getMedicinesByEssentialLevel(Medicine.ESSENTIAL_CRITICAL)
    val essentialNormalMedicines: LiveData<List<Medicine>> =
        repository.getMedicinesByEssentialLevel(Medicine.ESSENTIAL_NORMAL)
    val essentialSupplementMedicines: LiveData<List<Medicine>> =
        repository.getMedicinesByEssentialLevel(Medicine.ESSENTIAL_SUPPLEMENT)

    private val _searchQuery = MutableLiveData<String>("")
    val searchQuery: LiveData<String> = _searchQuery

    val searchResults: LiveData<List<Medicine>> = _searchQuery.switchMap { query ->
        if (query.isNullOrBlank()) {
            repository.getAllMedicines()
        } else {
            repository.searchMedicines(query)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun deleteMedicine(medicine: Medicine) {
        viewModelScope.launch {
            repository.deleteMedicine(medicine)
        }
    }
}
