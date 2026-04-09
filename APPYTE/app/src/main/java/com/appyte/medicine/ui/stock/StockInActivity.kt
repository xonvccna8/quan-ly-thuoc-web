package com.appyte.medicine.ui.stock

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.data.StockTransaction
import com.appyte.medicine.util.DateUtils
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.util.*
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.doctor.DoctorMainActivity

class StockInActivity : AppCompatActivity() {

    private lateinit var repository: MedicineRepository
    private var selectedExpiryDate: Long = 0L
    private var selectedMedicineId: Long = -1L
    private var medicineList: List<Medicine> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stock_in)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            finish()
            return
        }
        AuthService.resolveRole(uid) { roleResult ->
            runOnUiThread {
                if ((roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST) == AuthService.ROLE_DOCTOR) {
                    UiNotifier.error(findViewById(android.R.id.content), "Bác sỹ không thao tác nhập kho.")
                    startActivity(android.content.Intent(this, DoctorMainActivity::class.java))
                    finish()
                }
            }
        }

        repository = MedicineRepository(application)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val spinnerMedicine = findViewById<AutoCompleteTextView>(R.id.spinnerMedicine)
        val etQuantity = findViewById<TextInputEditText>(R.id.etQuantity)
        val etBatchNumber = findViewById<TextInputEditText>(R.id.etBatchNumber)
        val etExpiryDate = findViewById<TextInputEditText>(R.id.etExpiryDate)
        val spinnerSource = findViewById<AutoCompleteTextView>(R.id.spinnerSource)
        val etNote = findViewById<TextInputEditText>(R.id.etNote)
        val btnImport = findViewById<MaterialButton>(R.id.btnImport)

        toolbar.setNavigationOnClickListener { finish() }

        // Load danh sách thuốc
        lifecycleScope.launch {
            medicineList = repository.getAllMedicinesForSelection()
            val medicineNames = medicineList.map { "${it.name} (${it.quantity} ${it.unit})" }
            val adapter = ArrayAdapter(this@StockInActivity, R.layout.item_dropdown, medicineNames)
            spinnerMedicine.setAdapter(adapter)
        }

        spinnerMedicine.setOnItemClickListener { _, _, position, _ ->
            if (position < medicineList.size) {
                selectedMedicineId = medicineList[position].id
            }
        }

        // Nguồn cấp
        val sourceAdapter = ArrayAdapter(this, R.layout.item_dropdown, StockTransaction.IMPORT_SOURCES)
        spinnerSource.setAdapter(sourceAdapter)
        spinnerSource.setText(StockTransaction.IMPORT_SOURCES[0], false)

        // Date picker
        etExpiryDate.setOnClickListener { showDatePicker(etExpiryDate) }
        etExpiryDate.isFocusable = false

        // Nếu mở từ chi tiết thuốc
        val preselectedId = intent.getLongExtra("medicine_id", -1L)
        if (preselectedId != -1L) {
            selectedMedicineId = preselectedId
            lifecycleScope.launch {
                val medicine = repository.getMedicineById(preselectedId)
                medicine?.let {
                    spinnerMedicine.setText("${it.name} (${it.quantity} ${it.unit})", false)
                }
            }
        }

        // Button nhập kho
        btnImport.setOnClickListener {
            val quantityStr = etQuantity.text.toString().trim()
            val batchNumber = etBatchNumber.text.toString().trim()
            val source = spinnerSource.text.toString().trim()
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

            lifecycleScope.launch {
                repository.importStock(
                    medicineId = selectedMedicineId,
                    quantity = quantity,
                    batchNumber = batchNumber,
                    expiryDate = selectedExpiryDate,
                    source = source,
                    note = note
                )
                UiNotifier.success(findViewById(android.R.id.content), "Đã nhập kho thành công!")
                finish()
            }
        }
    }

    private fun showDatePicker(etExpiryDate: TextInputEditText) {
        val calendar = Calendar.getInstance()
        if (selectedExpiryDate > 0) calendar.timeInMillis = selectedExpiryDate

        DatePickerDialog(
            this,
            R.style.DatePickerTheme,
            { _, year, month, dayOfMonth ->
                val selected = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 23, 59, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                selectedExpiryDate = selected.timeInMillis
                etExpiryDate.setText(DateUtils.formatDate(selectedExpiryDate))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}
