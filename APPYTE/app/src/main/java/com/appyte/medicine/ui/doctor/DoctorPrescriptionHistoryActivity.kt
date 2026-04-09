package com.appyte.medicine.ui.doctor

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.database.FirebaseDatabase

class DoctorPrescriptionHistoryActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: DoctorHistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doctor_history)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        findViewById<MaterialToolbar>(R.id.toolbarHistory).setNavigationOnClickListener { finish() }
        rv = findViewById(R.id.rvDoctorHistory)
        tvEmpty = findViewById(R.id.tvHistoryEmpty)

        adapter = DoctorHistoryAdapter(
            onEdit = { item ->
                startActivity(
                    Intent(this, DoctorMainActivity::class.java).putExtra(
                        DoctorMainActivity.EXTRA_PRESCRIPTION_ID,
                        item.id
                    )
                )
            },
            onResend = { item ->
                FirebaseDatabase.getInstance().reference
                    .child("prescriptions")
                    .child(uid)
                    .child(item.id)
                    .updateChildren(
                        mapOf(
                            "status" to PrescriptionStatus.SENT,
                            "updatedAt" to System.currentTimeMillis()
                        )
                    )
                    .addOnSuccessListener {
                        UiNotifier.success(findViewById(android.R.id.content), "Da gui lai don thuoc.")
                        loadHistory(uid)
                    }
                    .addOnFailureListener { e ->
                        UiNotifier.error(findViewById(android.R.id.content), "Khong gui lai duoc: ${e.message}")
                    }
            }
        )
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        loadHistory(uid)
    }

    private fun loadHistory(uid: String) {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children.mapNotNull outer@{ node ->
                    val map = node.value as? Map<*, *> ?: return@outer null
                    val medList = (map["medicines"] as? List<*>)?.mapNotNull med@{ m ->
                        val mm = m as? Map<*, *> ?: return@med null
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
                    } ?: emptyList()

                    DoctorPrescription(
                        id = node.key.orEmpty(),
                        patientName = map["patientName"]?.toString().orEmpty(),
                        patientUid = map["patientUid"]?.toString().orEmpty(),
                        patientAge = map["patientAge"]?.toString().orEmpty(),
                        patientGender = map["patientGender"]?.toString().orEmpty().ifBlank { "Nam" },
                        patientPhone = map["patientPhone"]?.toString().orEmpty(),
                        patientAddress = map["patientAddress"]?.toString().orEmpty(),
                        diagnosis = map["diagnosis"]?.toString().orEmpty(),
                        doctorAdvice = map["doctorAdvice"]?.toString().orEmpty(),
                        doctorName = map["doctorName"]?.toString().orEmpty(),
                        totalAmount = map["totalAmount"]?.toString()?.toLongOrNull() ?: 0L,
                        insuranceApplied = map["insuranceApplied"] as? Boolean ?: false,
                        freeApplied = map["freeApplied"] as? Boolean ?: false,
                        patientPayAmount = map["patientPayAmount"]?.toString()?.toLongOrNull() ?: 0L,
                        patientPayInWords = map["patientPayInWords"]?.toString().orEmpty(),
                        patientRecoveryStatus = map["patientRecoveryStatus"]?.toString().orEmpty().ifBlank { PatientRecoveryStatus.UNKNOWN },
                        patientFeedbackAt = map["patientFeedbackAt"]?.toString()?.toLongOrNull() ?: 0L,
                        status = map["status"]?.toString().orEmpty().ifBlank { PrescriptionStatus.SENT },
                        createdAt = map["createdAt"]?.toString()?.toLongOrNull() ?: 0L,
                        updatedAt = map["updatedAt"]?.toString()?.toLongOrNull() ?: 0L,
                        medicines = medList
                    )
                }.sortedByDescending { if (it.updatedAt > 0L) it.updatedAt else it.createdAt }

                adapter.submitList(list)
                tvEmpty.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                rv.visibility = if (list.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Khong tai duoc lich su: ${e.message}")
            }
    }
}

