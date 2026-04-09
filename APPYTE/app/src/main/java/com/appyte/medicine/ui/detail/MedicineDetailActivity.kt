package com.appyte.medicine.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.ui.add.AddMedicineActivity
import com.appyte.medicine.ui.stock.StockInActivity
import com.appyte.medicine.ui.stock.StockOutActivity
import com.appyte.medicine.util.DateUtils
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class MedicineDetailActivity : AppCompatActivity() {

    private var medicineId: Long = -1L
    private lateinit var repository: MedicineRepository
    private lateinit var transactionAdapter: TransactionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_medicine_detail)

        repository = MedicineRepository(application)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        medicineId = intent.getLongExtra("medicine_id", -1L)
        if (medicineId == -1L) {
            finish()
            return
        }

        // Setup transaction RecyclerView
        transactionAdapter = TransactionAdapter()
        val rvTransactions = findViewById<RecyclerView>(R.id.rvTransactions)
        rvTransactions.layoutManager = LinearLayoutManager(this)
        rvTransactions.adapter = transactionAdapter
        rvTransactions.isNestedScrollingEnabled = false

        // Observe transactions
        repository.getTransactionsByMedicine(medicineId).observe(this) { transactions ->
            val tvNoTransactions = findViewById<TextView>(R.id.tvNoTransactions)
            if (transactions.isNullOrEmpty()) {
                tvNoTransactions.visibility = View.VISIBLE
                rvTransactions.visibility = View.GONE
            } else {
                tvNoTransactions.visibility = View.GONE
                rvTransactions.visibility = View.VISIBLE
                transactionAdapter.submitList(transactions)
            }
        }

        // Stock action buttons
        findViewById<MaterialButton>(R.id.btnStockIn).setOnClickListener {
            val intent = Intent(this, StockInActivity::class.java)
            intent.putExtra("medicine_id", medicineId)
            startActivity(intent)
        }

        findViewById<MaterialButton>(R.id.btnStockOut).setOnClickListener {
            val intent = Intent(this, StockOutActivity::class.java)
            intent.putExtra("medicine_id", medicineId)
            startActivity(intent)
        }

        // Edit button
        findViewById<MaterialButton>(R.id.btnEdit).setOnClickListener {
            val intent = Intent(this, AddMedicineActivity::class.java)
            intent.putExtra("medicine_id", medicineId)
            startActivity(intent)
        }

        // Delete button
        findViewById<MaterialButton>(R.id.btnDelete).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc chắn muốn xóa thuốc này? Hành động này không thể hoàn tác.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa") { _, _ ->
                    lifecycleScope.launch {
                        repository.deleteMedicineById(medicineId)
                        Toast.makeText(this@MedicineDetailActivity, "Đã xóa thuốc", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        loadMedicineDetail()
    }

    private fun loadMedicineDetail() {
        lifecycleScope.launch {
            val medicine = repository.getMedicineById(medicineId)
            if (medicine == null) {
                Toast.makeText(this@MedicineDetailActivity, "Không tìm thấy thuốc", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            // Name & Status
            findViewById<TextView>(R.id.tvDetailName).text = medicine.name

            val statusCard = findViewById<LinearLayout>(R.id.statusCard)
            val ivStatusIcon = findViewById<ImageView>(R.id.ivStatusIcon)
            val tvStatus = findViewById<TextView>(R.id.tvDetailStatus)

            when {
                DateUtils.isExpired(medicine.expiryDate) -> {
                    statusCard.setBackgroundResource(R.drawable.bg_status_expired)
                    ivStatusIcon.setImageResource(R.drawable.ic_expired)
                    tvStatus.text = "❌ Đã hết hạn"
                    tvStatus.setTextColor(getColor(R.color.status_expired))
                }
                DateUtils.isExpiringSoon(medicine.expiryDate) -> {
                    statusCard.setBackgroundResource(R.drawable.bg_status_warning)
                    ivStatusIcon.setImageResource(R.drawable.ic_warning)
                    tvStatus.text = "⚠️ Sắp hết hạn"
                    tvStatus.setTextColor(getColor(R.color.status_warning))
                }
                else -> {
                    statusCard.setBackgroundResource(R.drawable.bg_status_valid)
                    ivStatusIcon.setImageResource(R.drawable.ic_valid)
                    tvStatus.text = "✅ Còn hạn"
                    tvStatus.setTextColor(getColor(R.color.status_valid))
                }
            }

            // Medicine image
            val cardMedicineImage = findViewById<MaterialCardView>(R.id.cardMedicineImage)
            val ivDetailImage = findViewById<ImageView>(R.id.ivDetailImage)
            if (!medicine.imageUri.isNullOrEmpty()) {
                cardMedicineImage.visibility = View.VISIBLE
                ivDetailImage.load(Uri.parse(medicine.imageUri)) {
                    crossfade(true)
                }
            } else {
                cardMedicineImage.visibility = View.GONE
            }

            // Info fields
            findViewById<TextView>(R.id.tvDetailCategory).text = medicine.category
            findViewById<TextView>(R.id.tvDetailExpiryDate).text = DateUtils.formatDate(medicine.expiryDate)
            findViewById<TextView>(R.id.tvDetailQuantity).text = "${medicine.quantity} ${medicine.unit}"
            findViewById<TextView>(R.id.tvDetailSource).text = medicine.source
            findViewById<TextView>(R.id.tvDetailMinStock).text = "${medicine.minStock} ${medicine.unit}"
            findViewById<TextView>(R.id.tvDetailEssentialLevel).text = Medicine.getEssentialLevelName(medicine.essentialLevel)

            // Group
            showFieldIfNotEmpty(R.id.rowGroup, R.id.tvDetailGroup, R.id.dividerGroup, medicine.group)

            // Source Detail
            val rowSourceDetail = findViewById<LinearLayout>(R.id.rowSourceDetail)
            val tvSourceDetail = findViewById<TextView>(R.id.tvDetailSourceDetail)
            if (medicine.sourceDetail.isNotEmpty()) {
                rowSourceDetail.visibility = View.VISIBLE
                tvSourceDetail.text = medicine.sourceDetail
            } else {
                rowSourceDetail.visibility = View.GONE
            }

            // Conditional fields
            showFieldIfNotEmpty(R.id.rowActiveIngredient, R.id.tvDetailActiveIngredient, R.id.dividerActiveIngredient, medicine.activeIngredient)
            showFieldIfNotEmpty(R.id.rowDosage, R.id.tvDetailDosage, R.id.dividerDosage,
                if (medicine.dosage.isNotEmpty()) "${medicine.dosage} (${medicine.dosageForm})" else "")
            showFieldIfNotEmpty(R.id.rowBatchNumber, R.id.tvDetailBatchNumber, R.id.dividerBatchNumber, medicine.batchNumber)

            // Days of stock
            val daysOfStock = repository.calculateDaysOfStock(medicineId)
            val rowDaysOfStock = findViewById<LinearLayout>(R.id.rowDaysOfStock)
            val tvDaysOfStock = findViewById<TextView>(R.id.tvDaysOfStock)
            val dividerDaysOfStock = findViewById<View>(R.id.dividerDaysOfStock)
            if (daysOfStock < Int.MAX_VALUE) {
                rowDaysOfStock.visibility = View.VISIBLE
                dividerDaysOfStock.visibility = View.VISIBLE
                tvDaysOfStock.text = "$daysOfStock ngày"
                if (daysOfStock <= 7) {
                    tvDaysOfStock.setTextColor(getColor(R.color.status_expired))
                } else if (daysOfStock <= 30) {
                    tvDaysOfStock.setTextColor(getColor(R.color.status_warning))
                }
            } else {
                rowDaysOfStock.visibility = View.GONE
                dividerDaysOfStock.visibility = View.GONE
            }

            // Created at
            findViewById<TextView>(R.id.tvDetailCreatedAt).text = "Thêm ngày: ${DateUtils.formatDate(medicine.createdAt)}"

            // Description
            val descSection = findViewById<MaterialCardView>(R.id.descriptionSection)
            if (medicine.description.isNotEmpty()) {
                descSection.visibility = View.VISIBLE
                findViewById<TextView>(R.id.tvDetailDescription).text = medicine.description
            } else {
                descSection.visibility = View.GONE
            }

            // Note
            val noteSection = findViewById<MaterialCardView>(R.id.noteSection)
            if (medicine.note.isNotEmpty()) {
                noteSection.visibility = View.VISIBLE
                findViewById<TextView>(R.id.tvDetailNote).text = medicine.note
            } else {
                noteSection.visibility = View.GONE
            }
        }
    }

    private fun showFieldIfNotEmpty(rowId: Int, textId: Int, dividerId: Int, value: String) {
        val row = findViewById<LinearLayout>(rowId)
        val text = findViewById<TextView>(textId)
        val divider = findViewById<View>(dividerId)

        if (value.isNotEmpty()) {
            row.visibility = View.VISIBLE
            divider.visibility = View.VISIBLE
            text.text = value
        } else {
            row.visibility = View.GONE
            divider.visibility = View.GONE
        }
    }
}
