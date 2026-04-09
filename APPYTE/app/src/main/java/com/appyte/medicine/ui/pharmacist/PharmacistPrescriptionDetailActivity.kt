package com.appyte.medicine.ui.pharmacist

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorMedicineLine
import com.appyte.medicine.ui.doctor.PrescriptionStatus
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.firebase.database.FirebaseDatabase
import java.text.NumberFormat
import java.util.Locale

class PharmacistPrescriptionDetailActivity : AppCompatActivity() {

    private var currentTotalAmount: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pharmacist_prescription_detail)

        val doctorUid = intent.getStringExtra(EXTRA_DOCTOR_UID).orEmpty()
        val rxId = intent.getStringExtra(EXTRA_RX_ID).orEmpty()
        if (doctorUid.isBlank() || rxId.isBlank()) {
            finish()
            return
        }

        findViewById<MaterialToolbar>(R.id.toolbarRxDetail).apply {
            subtitle = if (PharmacistModeManager.isBHYT(this@PharmacistPrescriptionDetailActivity)) {
                "Chế độ BHYT miễn phí"
            } else {
                "Chế độ Dịch vụ mất tiền"
            }
            setNavigationOnClickListener { finish() }
        }
        loadDetail(doctorUid, rxId)
    }

    private fun loadDetail(doctorUid: String, rxId: String) {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(doctorUid)
            .child(rxId)
            .get()
            .addOnSuccessListener { snap ->
                val map = snap.value as? Map<*, *> ?: return@addOnSuccessListener
                val tvPatient = findViewById<TextView>(R.id.tvDetailPatient)
                val tvInfo = findViewById<TextView>(R.id.tvDetailInfo)
                val tvDiagnosis = findViewById<TextView>(R.id.tvDetailDiagnosis)
                val btnProcessing = findViewById<MaterialButton>(R.id.btnMarkProcessing)
                val btnDispensed = findViewById<MaterialButton>(R.id.btnMarkDispensed)

                val patient = map["patientName"]?.toString().orEmpty()
                val gender = map["patientGender"]?.toString().orEmpty().ifBlank { "Nam" }
                val age = map["patientAge"]?.toString().orEmpty()
                val phone = map["patientPhone"]?.toString().orEmpty()
                val doctor = map["doctorName"]?.toString().orEmpty()
                val diagnosis = map["diagnosis"]?.toString().orEmpty()
                val status = map["status"]?.toString().orEmpty().ifBlank { PrescriptionStatus.SENT }
                currentTotalAmount = map["totalAmount"]?.toString()?.toLongOrNull() ?: 0L
                tvPatient.text = patient
                tvInfo.text = "$gender, $age tuoi • SDT: $phone • BS: $doctor"
                tvDiagnosis.text = "Chẩn đoán: $diagnosis"

                bindMedicines(map["medicines"] as? List<*> ?: emptyList<Any?>())

                btnProcessing.isEnabled = status == PrescriptionStatus.SENT
                btnDispensed.isEnabled = status == PrescriptionStatus.PROCESSING || status == PrescriptionStatus.SENT
                btnProcessing.setOnClickListener {
                    updateStatus(doctorUid, rxId, PrescriptionStatus.PROCESSING)
                }
                btnDispensed.setOnClickListener {
                    updateStatus(doctorUid, rxId, PrescriptionStatus.DISPENSED)
                }
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không tải được chi tiết: ${e.message}")
            }
    }

    private fun bindMedicines(rawList: List<*>) {
        val container = findViewById<LinearLayout>(R.id.containerRxMedicines)
        container.removeAllViews()
        val meds = rawList.mapNotNull { m ->
            val mm = m as? Map<*, *> ?: return@mapNotNull null
            DoctorMedicineLine(
                name = mm["name"]?.toString().orEmpty(),
                timesPerDay = mm["timesPerDay"]?.toString()?.toIntOrNull() ?: 2,
                dosePerTime = mm["dosePerTime"]?.toString().orEmpty().ifBlank { "1" },
                unit = mm["unit"]?.toString().orEmpty().ifBlank { "vien" },
                unitPrice = mm["unitPrice"]?.toString()?.toLongOrNull() ?: 0L,
                treatmentDays = mm["treatmentDays"]?.toString()?.toIntOrNull() ?: 3,
                lineTotal = mm["lineTotal"]?.toString()?.toLongOrNull() ?: 0L,
                morning = mm["morning"] as? Boolean ?: false,
                noon = mm["noon"] as? Boolean ?: false,
                afternoon = mm["afternoon"] as? Boolean ?: false,
                night = mm["night"] as? Boolean ?: false,
                note = mm["note"]?.toString().orEmpty()
            )
        }
        val inflater = LayoutInflater.from(this)
        meds.forEach { m ->
            val row = inflater.inflate(R.layout.item_pharmacist_medicine_detail, container, false)
            row.findViewById<TextView>(R.id.tvMdName).text = m.name
            val times = buildList {
                if (m.morning) add("Sáng")
                if (m.noon) add("Trưa")
                if (m.afternoon) add("Chiều")
                if (m.night) add("Tối")
            }.joinToString(", ")
            row.findViewById<TextView>(R.id.tvMdDose).text =
                "${m.timesPerDay} lan/ngay • ${m.dosePerTime} ${m.unit} • $times"
            row.findViewById<TextView>(R.id.tvMdNote).text = m.note
            container.addView(row)
        }
    }

    private fun updateStatus(doctorUid: String, rxId: String, status: String) {
        val isBHYT = PharmacistModeManager.isBHYT(this)
        val payAmount = if (isBHYT) 0L else currentTotalAmount
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(doctorUid)
            .child(rxId)
            .updateChildren(
                mapOf(
                    "status" to status,
                    "freeApplied" to isBHYT,
                    "insuranceApplied" to isBHYT,
                    "patientPayAmount" to payAmount,
                    "patientPayInWords" to if (isBHYT) {
                        "không đồng"
                    } else {
                        NumberFormat.getInstance(Locale("vi", "VN")).format(payAmount) + " đồng"
                    },
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                UiNotifier.success(findViewById(android.R.id.content), "Đã cập nhật trạng thái đơn.")
                setResult(RESULT_OK)
                finish()
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Cập nhật thất bại: ${e.message}")
            }
    }

    companion object {
        const val EXTRA_DOCTOR_UID = "extra_doctor_uid"
        const val EXTRA_RX_ID = "extra_rx_id"
    }
}

