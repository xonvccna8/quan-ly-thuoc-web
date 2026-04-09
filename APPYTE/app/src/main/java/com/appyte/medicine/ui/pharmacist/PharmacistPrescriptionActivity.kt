package com.appyte.medicine.ui.pharmacist

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.ui.doctor.DoctorMedicineLine
import com.appyte.medicine.ui.doctor.DoctorPrescription
import com.appyte.medicine.ui.doctor.PrescriptionStatus
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayout
import com.google.firebase.database.FirebaseDatabase
import java.text.NumberFormat
import java.util.Locale

class PharmacistPrescriptionActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: PharmacistPrescriptionAdapter
    private val allItems = mutableListOf<PharmacistPrescriptionItem>()
    private var selectedTab = 1 // default: chờ phát

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pharmacist_prescriptions)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        findViewById<MaterialToolbar>(R.id.toolbarPharmacistRx).setNavigationOnClickListener { finish() }
        val modeLabel = if (PharmacistModeManager.isBHYT(this)) "BHYT miễn phí" else "Dịch vụ mất tiền"
        findViewById<MaterialToolbar>(R.id.toolbarPharmacistRx).subtitle = "Chế độ: $modeLabel"
        val tab = findViewById<TabLayout>(R.id.tabRxStatus)
        tab.addTab(tab.newTab().setText("Nháp"))
        tab.addTab(tab.newTab().setText("Chờ phát"))
        tab.addTab(tab.newTab().setText("Đã phát"))
        tab.getTabAt(1)?.select()
        tab.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(t: TabLayout.Tab?) {
                selectedTab = t?.position ?: 1
                applyFilter()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })

        rv = findViewById(R.id.rvPharmacistRx)
        tvEmpty = findViewById(R.id.tvPharmacistEmpty)
        adapter = PharmacistPrescriptionAdapter(
            onAction = { item -> handleAction(item) },
            onOpenDetail = { item ->
                detailLauncher.launch(
                    Intent(this, PharmacistPrescriptionDetailActivity::class.java).apply {
                        putExtra(PharmacistPrescriptionDetailActivity.EXTRA_DOCTOR_UID, item.doctorUid)
                        putExtra(PharmacistPrescriptionDetailActivity.EXTRA_RX_ID, item.prescription.id)
                    }
                )
            }
        )
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter
        loadPrescriptions()
    }

    private fun loadPrescriptions() {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .get()
            .addOnSuccessListener { root ->
                val items = mutableListOf<PharmacistPrescriptionItem>()
                root.children.forEach { doctorNode ->
                    val doctorUid = doctorNode.key.orEmpty()
                    doctorNode.children.forEach rxLoop@{ rxNode ->
                        val map = rxNode.value as? Map<*, *> ?: return@rxLoop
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
                        items.add(
                            PharmacistPrescriptionItem(
                                doctorUid = doctorUid,
                                prescription = DoctorPrescription(
                                    id = rxNode.key.orEmpty(),
                                    patientName = map["patientName"]?.toString().orEmpty(),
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
                                    status = map["status"]?.toString().orEmpty().ifBlank { PrescriptionStatus.SENT },
                                    createdAt = map["createdAt"]?.toString()?.toLongOrNull() ?: 0L,
                                    updatedAt = map["updatedAt"]?.toString()?.toLongOrNull() ?: 0L,
                                    medicines = medList
                                )
                            )
                        )
                    }
                }
                val sorted = items.sortedByDescending {
                    val p = it.prescription
                    if (p.updatedAt > 0L) p.updatedAt else p.createdAt
                }
                allItems.clear()
                allItems.addAll(sorted)
                applyFilter()
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Khong tai duoc don: ${e.message}")
            }
    }

    private fun handleAction(item: PharmacistPrescriptionItem) {
        val target = when (item.prescription.status) {
            PrescriptionStatus.SENT -> PrescriptionStatus.PROCESSING
            PrescriptionStatus.PROCESSING -> PrescriptionStatus.DISPENSED
            else -> return
        }
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(item.doctorUid)
            .child(item.prescription.id)
            .updateChildren(
                mapOf(
                    "status" to target,
                    "freeApplied" to PharmacistModeManager.isBHYT(this),
                    "insuranceApplied" to PharmacistModeManager.isBHYT(this),
                    "patientPayAmount" to if (PharmacistModeManager.isBHYT(this)) 0L else item.prescription.totalAmount,
                    "patientPayInWords" to if (PharmacistModeManager.isBHYT(this)) {
                        "không đồng"
                    } else {
                        NumberFormat.getInstance(Locale("vi", "VN")).format(item.prescription.totalAmount) + " đồng"
                    },
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                val msg = if (target == PrescriptionStatus.PROCESSING) {
                    "Đã chuyển đơn sang trạng thái ĐANG XỬ LÝ."
                } else {
                    "Đã xác nhận phát thuốc."
                }
                UiNotifier.success(findViewById(android.R.id.content), msg)
                loadPrescriptions()
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Khong cap nhat duoc: ${e.message}")
            }
    }

    private fun applyFilter() {
        val filtered = when (selectedTab) {
            0 -> allItems.filter { it.prescription.status == PrescriptionStatus.DRAFT }
            2 -> allItems.filter { it.prescription.status == PrescriptionStatus.DISPENSED }
            else -> allItems.filter {
                it.prescription.status == PrescriptionStatus.SENT ||
                    it.prescription.status == PrescriptionStatus.PROCESSING
            }
        }
        adapter.submitList(filtered)
        tvEmpty.visibility = if (filtered.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        rv.visibility = if (filtered.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
    }

    private val detailLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == RESULT_OK) loadPrescriptions()
    }
}

