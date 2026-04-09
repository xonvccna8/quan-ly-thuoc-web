package com.appyte.medicine.ui.list

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.add.AddMedicineActivity
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.detail.MedicineDetailActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.chip.Chip
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton

class MedicineListFragment : Fragment() {

    private val viewModel: ListViewModel by viewModels()
    private lateinit var adapter: MedicineAdapter
    private var currentFilter = FilterType.ALL

    enum class FilterType {
        ALL, VALID, EXPIRING_SOON, EXPIRED,
        ESSENTIAL_CRITICAL, ESSENTIAL_NORMAL, ESSENTIAL_SUPPLEMENT
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_medicine_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val searchView = view.findViewById<SearchView>(R.id.searchView)
        val chipAll = view.findViewById<Chip>(R.id.chipAll)
        val chipValid = view.findViewById<Chip>(R.id.chipValid)
        val chipExpiringSoon = view.findViewById<Chip>(R.id.chipExpiringSoon)
        val chipExpired = view.findViewById<Chip>(R.id.chipExpired)
        val chipEssentialCritical = view.findViewById<Chip>(R.id.chipEssentialCritical)
        val chipEssentialNormal = view.findViewById<Chip>(R.id.chipEssentialNormal)
        val chipEssentialSupplement = view.findViewById<Chip>(R.id.chipEssentialSupplement)
        val rvMedicines = view.findViewById<RecyclerView>(R.id.rvMedicines)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmpty)
        val fabAdd = view.findViewById<ExtendedFloatingActionButton>(R.id.fabAdd)

        adapter = MedicineAdapter { medicine ->
            val intent = Intent(requireContext(), MedicineDetailActivity::class.java)
            intent.putExtra("medicine_id", medicine.id)
            startActivity(intent)
        }

        rvMedicines.layoutManager = LinearLayoutManager(requireContext())
        rvMedicines.adapter = adapter

        // Search
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.setSearchQuery(newText ?: "")
                return true
            }
        })

        // Filter chips
        chipAll.setOnClickListener { applyFilter(FilterType.ALL) }
        chipValid.setOnClickListener { applyFilter(FilterType.VALID) }
        chipExpiringSoon.setOnClickListener { applyFilter(FilterType.EXPIRING_SOON) }
        chipExpired.setOnClickListener { applyFilter(FilterType.EXPIRED) }
        chipEssentialCritical.setOnClickListener { applyFilter(FilterType.ESSENTIAL_CRITICAL) }
        chipEssentialNormal.setOnClickListener { applyFilter(FilterType.ESSENTIAL_NORMAL) }
        chipEssentialSupplement.setOnClickListener { applyFilter(FilterType.ESSENTIAL_SUPPLEMENT) }

        // Observe data based on filter
        observeData(rvMedicines, tvEmpty)

        fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), AddMedicineActivity::class.java))
        }

        applyRoleVisibility(view, fabAdd)
    }

    private fun applyFilter(filter: FilterType) {
        currentFilter = filter
        observeData(
            requireView().findViewById(R.id.rvMedicines),
            requireView().findViewById(R.id.tvEmpty)
        )
    }

    private fun observeData(recyclerView: RecyclerView, tvEmpty: TextView) {
        // Remove previous observers
        viewModel.allMedicines.removeObservers(viewLifecycleOwner)
        viewModel.validMedicines.removeObservers(viewLifecycleOwner)
        viewModel.expiringSoonMedicines.removeObservers(viewLifecycleOwner)
        viewModel.expiredMedicines.removeObservers(viewLifecycleOwner)
        viewModel.searchResults.removeObservers(viewLifecycleOwner)
        viewModel.essentialCriticalMedicines.removeObservers(viewLifecycleOwner)
        viewModel.essentialNormalMedicines.removeObservers(viewLifecycleOwner)
        viewModel.essentialSupplementMedicines.removeObservers(viewLifecycleOwner)

        val searchQuery = viewModel.searchQuery.value ?: ""
        if (searchQuery.isNotBlank()) {
            viewModel.searchResults.observe(viewLifecycleOwner) { medicines ->
                adapter.submitList(medicines)
                tvEmpty.visibility = if (medicines.isNullOrEmpty()) View.VISIBLE else View.GONE
                recyclerView.visibility = if (medicines.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            return
        }

        val liveData = when (currentFilter) {
            FilterType.ALL -> viewModel.allMedicines
            FilterType.VALID -> viewModel.validMedicines
            FilterType.EXPIRING_SOON -> viewModel.expiringSoonMedicines
            FilterType.EXPIRED -> viewModel.expiredMedicines
            FilterType.ESSENTIAL_CRITICAL -> viewModel.essentialCriticalMedicines
            FilterType.ESSENTIAL_NORMAL -> viewModel.essentialNormalMedicines
            FilterType.ESSENTIAL_SUPPLEMENT -> viewModel.essentialSupplementMedicines
        }

        liveData.observe(viewLifecycleOwner) { medicines ->
            adapter.submitList(medicines)
            tvEmpty.visibility = if (medicines.isNullOrEmpty()) View.VISIBLE else View.GONE
            recyclerView.visibility = if (medicines.isNullOrEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun applyRoleVisibility(root: View, fabAdd: ExtendedFloatingActionButton) {
        val uid = AuthService.currentUserId() ?: return
        AuthService.resolveRole(uid) { result ->
            activity?.runOnUiThread {
                val role = result.getOrNull() ?: AuthService.ROLE_PHARMACIST
                if (role == AuthService.ROLE_DOCTOR) {
                    fabAdd.visibility = View.GONE
                    UiNotifier.info(root, "Chế độ Bác sỹ: chỉ xem danh sách, không thêm thuốc.")
                }
            }
        }
    }
}
