package com.appyte.medicine.ui.stock

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.data.StockTransaction
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class StockOutActivity : AppCompatActivity() {

    private lateinit var repository: MedicineRepository
    private var selectedMedicineId: Long = -1L
    private var selectedMedicine: Medicine? = null
    private var medicineList: List<Medicine> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stock_out)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            finish()
            return
        }
        AuthService.resolveRole(uid) { roleResult ->
            runOnUiThread {
                if ((roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST) == AuthService.ROLE_DOCTOR) {
                    UiNotifier.error(findViewById(android.R.id.content), "Bác sỹ không thao tác xuất kho.")
                    startActivity(android.content.Intent(this, DoctorMainActivity::class.java))
                    finish()
                }
            }
        }

        repository = MedicineRepository(application)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val spinnerMedicine = findViewById<AutoCompleteTextView>(R.id.spinnerMedicine)
        val etQuantity = findViewById<TextInputEditText>(R.id.etQuantity)
        val spinnerReason = findViewById<AutoCompleteTextView>(R.id.spinnerReason)
        val etNote = findViewById<TextInputEditText>(R.id.etNote)
        val btnExport = findViewById<MaterialButton>(R.id.btnExport)
        val cardCurrentStock = findViewById<MaterialCardView>(R.id.cardCurrentStock)
        val tvCurrentStock = findViewById<TextView>(R.id.tvCurrentStock)

        toolbar.setNavigationOnClickListener { finish() }

        // Load danh sách thuốc
        lifecycleScope.launch {
            medicineList = repository.getAllMedicinesForSelection()
            val medicineNames = medicineList.map { "${it.name} (${it.quantity} ${it.unit})" }
            val adapter = ArrayAdapter(this@StockOutActivity, R.layout.item_dropdown, medicineNames)
            spinnerMedicine.setAdapter(adapter)
        }

        spinnerMedicine.setOnItemClickListener { _, _, position, _ ->
            if (position < medicineList.size) {
                selectedMedicine = medicineList[position]
                selectedMedicineId = selectedMedicine!!.id
                cardCurrentStock.visibility = View.VISIBLE
                tvCurrentStock.text = "${selectedMedicine!!.quantity} ${selectedMedicine!!.unit}"
            }
        }

        // Lý do xuất
        val reasonAdapter = ArrayAdapter(this, R.layout.item_dropdown, StockTransaction.EXPORT_REASONS)
        spinnerReason.setAdapter(reasonAdapter)
        spinnerReason.setText(StockTransaction.EXPORT_REASONS[0], false)

        // Nếu mở từ chi tiết thuốc
        val preselectedId = intent.getLongExtra("medicine_id", -1L)
        if (preselectedId != -1L) {
            selectedMedicineId = preselectedId
            lifecycleScope.launch {
                val medicine = repository.getMedicineById(preselectedId)
                medicine?.let {
                    selectedMedicine = it
                    spinnerMedicine.setText("${it.name} (${it.quantity} ${it.unit})", false)
                    cardCurrentStock.visibility = View.VISIBLE
                    tvCurrentStock.text = "${it.quantity} ${it.unit}"
                }
            }
        }

        // Button xuất kho
        btnExport.setOnClickListener {
            val quantityStr = etQuantity.text.toString().trim()
            val reason = spinnerReason.text.toString().trim()
            val note = etNote.text.toString().trim()

            // Validation
            if (selectedMedicineId == -1L) {
                UiNotifier.error(findViewById(android.R.id.content), "Vui lòng chọn thuốc")
                return@setOnClickListener
            }
            val quantity = quantityStr.toIntOrNull()
            if (quantity == null || quantity <= 0) {
                etQuantity.error = "Nhập số lượng hợp lệ"
                return@setOnClickListener
            }
            if (selectedMedicine != null && quantity > selectedMedicine!!.quantity) {
                etQuantity.error = "Không đủ tồn kho (còn ${selectedMedicine!!.quantity})"
                return@setOnClickListener
            }

            // Xác định loại xuất
            val exportType = when {
                reason.contains("Hủy") -> StockTransaction.TYPE_EXPORT_DESTROY
                reason.contains("Hết hạn") -> StockTransaction.TYPE_EXPORT_EXPIRED
                else -> StockTransaction.TYPE_EXPORT_USE
            }

            lifecycleScope.launch {
                repository.exportStock(
                    medicineId = selectedMedicineId,
                    quantity = quantity,
                    type = exportType,
                    reason = reason,
                    note = note
                )
                UiNotifier.success(findViewById(android.R.id.content), "Đã xuất kho thành công!")
                finish()
            }
        }
    }
}
