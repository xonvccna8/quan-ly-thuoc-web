package com.appyte.medicine.ui.aid

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.ui.detail.MedicineDetailActivity
import com.appyte.medicine.ui.list.MedicineAdapter
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class AidFragment : Fragment() {

    private lateinit var repository: MedicineRepository
    private lateinit var adapter: MedicineAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_aid, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = MedicineRepository(requireActivity().application)

        val tvAidCount = view.findViewById<TextView>(R.id.tvAidCount)
        val chipAll = view.findViewById<Chip>(R.id.chipAll)
        val chipAid = view.findViewById<Chip>(R.id.chipAid)
        val chipDonated = view.findViewById<Chip>(R.id.chipDonated)
        val rvAidMedicines = view.findViewById<RecyclerView>(R.id.rvAidMedicines)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmpty)

        adapter = MedicineAdapter { medicine ->
            val intent = Intent(requireContext(), MedicineDetailActivity::class.java)
            intent.putExtra("medicine_id", medicine.id)
            startActivity(intent)
        }

        rvAidMedicines.layoutManager = LinearLayoutManager(requireContext())
        rvAidMedicines.adapter = adapter

        // Default: show all aid medicines
        loadAidMedicines(null, tvAidCount, tvEmpty, rvAidMedicines)

        chipAll.setOnClickListener {
            loadAidMedicines(null, tvAidCount, tvEmpty, rvAidMedicines)
        }

        chipAid.setOnClickListener {
            loadAidMedicines(Medicine.SOURCE_AID, tvAidCount, tvEmpty, rvAidMedicines)
        }

        chipDonated.setOnClickListener {
            loadAidMedicines(Medicine.SOURCE_DONATED, tvAidCount, tvEmpty, rvAidMedicines)
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload data when fragment resumes
        view?.let { v ->
            val tvAidCount = v.findViewById<TextView>(R.id.tvAidCount)
            val tvEmpty = v.findViewById<TextView>(R.id.tvEmpty)
            val rvAidMedicines = v.findViewById<RecyclerView>(R.id.rvAidMedicines)
            loadAidMedicines(null, tvAidCount, tvEmpty, rvAidMedicines)
        }
    }

    private fun loadAidMedicines(
        sourceFilter: String?,
        tvAidCount: TextView,
        tvEmpty: TextView,
        rvAidMedicines: RecyclerView
    ) {
        lifecycleScope.launch {
            val medicines = if (sourceFilter != null) {
                repository.getMedicinesBySourceList(sourceFilter)
            } else {
                repository.getAidMedicinesList()
            }

            adapter.submitList(medicines)
            tvAidCount.text = "${medicines.size} loại thuốc viện trợ"
            tvEmpty.visibility = if (medicines.isEmpty()) View.VISIBLE else View.GONE
            rvAidMedicines.visibility = if (medicines.isEmpty()) View.GONE else View.VISIBLE
        }
    }
}
