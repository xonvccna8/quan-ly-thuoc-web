package com.appyte.medicine.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.add.AddMedicineActivity
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.ui.auth.ProfileActivity
import com.appyte.medicine.ui.detail.MedicineDetailActivity
import com.appyte.medicine.ui.pharmacist.PharmacistPrescriptionActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeManager
import com.appyte.medicine.ui.list.MedicineAdapter
import com.appyte.medicine.ui.pharmacist.PharmacistModeActivity
import com.appyte.medicine.ui.stock.StockInActivity
import com.appyte.medicine.ui.stock.StockOutActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton

class HomeFragment : Fragment() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvTotalCount = view.findViewById<TextView>(R.id.tvTotalCount)
        val tvExpiringSoonCount = view.findViewById<TextView>(R.id.tvExpiringSoonCount)
        val tvExpiredCount = view.findViewById<TextView>(R.id.tvExpiredCount)
        val tvLowStockCount = view.findViewById<TextView>(R.id.tvLowStockCount)
        val tvMode = view.findViewById<TextView>(R.id.tvPharmacistMode)

        val rvExpiringSoon = view.findViewById<RecyclerView>(R.id.rvExpiringSoon)
        val rvExpired = view.findViewById<RecyclerView>(R.id.rvExpired)
        val rvLowStock = view.findViewById<RecyclerView>(R.id.rvLowStock)

        val tvNoExpiringSoon = view.findViewById<TextView>(R.id.tvNoExpiringSoon)
        val tvNoExpired = view.findViewById<TextView>(R.id.tvNoExpired)
        val tvNoLowStock = view.findViewById<TextView>(R.id.tvNoLowStock)

        val fabAdd = view.findViewById<ExtendedFloatingActionButton>(R.id.fabAdd)
        val cardQuickImport = view.findViewById<MaterialCardView>(R.id.cardQuickImport)
        val cardQuickExport = view.findViewById<MaterialCardView>(R.id.cardQuickExport)
        val cardProfile = view.findViewById<MaterialCardView>(R.id.cardProfile)
        val cardLogout = view.findViewById<MaterialCardView>(R.id.cardLogout)
        val cardDoctorRx = view.findViewById<MaterialCardView>(R.id.cardDoctorRx)

        // Stats cards animation
        val cardTotal = view.findViewById<View>(R.id.cardTotal)
        val cardLowStock = view.findViewById<View>(R.id.cardLowStock)
        val cardExpiringSoon = view.findViewById<View>(R.id.cardExpiringSoon)
        val cardExpired = view.findViewById<View>(R.id.cardExpired)

        animateCards(cardTotal, cardLowStock, cardExpiringSoon, cardExpired)

        // Setup RecyclerViews
        val onItemClick: (com.appyte.medicine.data.Medicine) -> Unit = { medicine ->
            val intent = Intent(requireContext(), MedicineDetailActivity::class.java)
            intent.putExtra("medicine_id", medicine.id)
            startActivity(intent)
        }

        val expiringSoonAdapter = MedicineAdapter(onItemClick)
        rvExpiringSoon.layoutManager = LinearLayoutManager(requireContext())
        rvExpiringSoon.adapter = expiringSoonAdapter

        val expiredAdapter = MedicineAdapter(onItemClick)
        rvExpired.layoutManager = LinearLayoutManager(requireContext())
        rvExpired.adapter = expiredAdapter

        val lowStockAdapter = MedicineAdapter(onItemClick)
        rvLowStock.layoutManager = LinearLayoutManager(requireContext())
        rvLowStock.adapter = lowStockAdapter

        // Observe data
        viewModel.totalCount.observe(viewLifecycleOwner) { count ->
            tvTotalCount.text = count?.toString() ?: "0"
        }

        viewModel.expiringSoonCount.observe(viewLifecycleOwner) { count ->
            tvExpiringSoonCount.text = count?.toString() ?: "0"
        }

        viewModel.expiredCount.observe(viewLifecycleOwner) { count ->
            tvExpiredCount.text = count?.toString() ?: "0"
        }

        viewModel.lowStockCount.observe(viewLifecycleOwner) { count ->
            tvLowStockCount.text = count?.toString() ?: "0"
        }

        viewModel.lowStockMedicines.observe(viewLifecycleOwner) { medicines ->
            lowStockAdapter.submitList(medicines)
            tvNoLowStock.visibility = if (medicines.isNullOrEmpty()) View.VISIBLE else View.GONE
            rvLowStock.visibility = if (medicines.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.expiringSoon30.observe(viewLifecycleOwner) { medicines ->
            expiringSoonAdapter.submitList(medicines)
            tvNoExpiringSoon.visibility = if (medicines.isNullOrEmpty()) View.VISIBLE else View.GONE
            rvExpiringSoon.visibility = if (medicines.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.expiredMedicines.observe(viewLifecycleOwner) { medicines ->
            expiredAdapter.submitList(medicines)
            tvNoExpired.visibility = if (medicines.isNullOrEmpty()) View.VISIBLE else View.GONE
            rvExpired.visibility = if (medicines.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        // Quick actions
        cardQuickImport.setOnClickListener {
            startActivity(Intent(requireContext(), StockInActivity::class.java))
        }

        cardQuickExport.setOnClickListener {
            startActivity(Intent(requireContext(), StockOutActivity::class.java))
        }

        fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), AddMedicineActivity::class.java))
        }

        cardProfile.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileActivity::class.java))
        }

        cardLogout.setOnClickListener {
            AuthService.signOut()
            startActivity(
                Intent(requireContext(), LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
            )
            requireActivity().finish()
        }

        cardDoctorRx.setOnClickListener {
            startActivity(Intent(requireContext(), PharmacistPrescriptionActivity::class.java))
        }

        val modeLabel = if (PharmacistModeManager.isBHYT(requireContext())) {
            "Chế độ: Thuốc BHYT (miễn phí)"
        } else {
            "Chế độ: Thuốc dịch vụ (mất tiền)"
        }
        tvMode.text = modeLabel
        tvMode.setOnClickListener {
            startActivity(Intent(requireContext(), PharmacistModeActivity::class.java))
        }

        applyRoleBasedVisibility(
            root = view,
            fabAdd = fabAdd,
            cardQuickImport = cardQuickImport,
            cardQuickExport = cardQuickExport,
            cardDoctorRx = cardDoctorRx
        )
    }

    private fun animateCards(vararg cards: View) {
        cards.forEachIndexed { index, card ->
            card.alpha = 0f
            card.translationY = 50f
            card.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(500)
                .setStartDelay((index * 100).toLong())
                .start()
        }
    }

    private fun applyRoleBasedVisibility(
        root: View,
        fabAdd: ExtendedFloatingActionButton,
        cardQuickImport: MaterialCardView,
        cardQuickExport: MaterialCardView,
        cardDoctorRx: MaterialCardView
    ) {
        val uid = AuthService.currentUserId() ?: return
        AuthService.resolveRole(uid) { result ->
            activity?.runOnUiThread {
                val role = result.getOrNull() ?: AuthService.ROLE_PHARMACIST
                val isDoctor = role == AuthService.ROLE_DOCTOR
                // Defensive UI policy: hide pharmacist-only stock actions for doctor role.
                fabAdd.visibility = if (isDoctor) View.GONE else View.VISIBLE
                cardQuickImport.visibility = if (isDoctor) View.GONE else View.VISIBLE
                cardQuickExport.visibility = if (isDoctor) View.GONE else View.VISIBLE
                cardDoctorRx.visibility = if (isDoctor) View.GONE else View.VISIBLE
                if (isDoctor) {
                    UiNotifier.info(root, "Đang ở chế độ Bác sỹ: ẩn thao tác nhập/xuất kho.")
                }
            }
        }
    }
}
