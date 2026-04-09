package com.appyte.medicine.ui.patient

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorMedicineLine
import com.appyte.medicine.ui.doctor.PatientRecoveryStatus
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.firebase.database.FirebaseDatabase
import java.util.Locale

class PatientPrescriptionDetailActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var doctorUid: String = ""
    private var rxId: String = ""
    private var tts: TextToSpeech? = null
    private var lastGuideText: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_prescription_detail)

        doctorUid = intent.getStringExtra(EXTRA_DOCTOR_UID).orEmpty()
        rxId = intent.getStringExtra(EXTRA_RX_ID).orEmpty()
        if (doctorUid.isBlank() || rxId.isBlank()) {
            finish()
            return
        }

        tts = TextToSpeech(this, this)

        findViewById<MaterialToolbar>(R.id.toolbarPatientDetail).setNavigationOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnSpeakGuide).setOnClickListener { speakGuide() }
        findViewById<MaterialButton>(R.id.btnImproved).setOnClickListener {
            updateRecovery(PatientRecoveryStatus.IMPROVED)
        }
        findViewById<MaterialButton>(R.id.btnNotImproved).setOnClickListener {
            updateRecovery(PatientRecoveryStatus.NOT_IMPROVED)
        }
        loadDetail()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("vi", "VN")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun loadDetail() {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(doctorUid)
            .child(rxId)
            .get()
            .addOnSuccessListener { snap ->
                val map = snap.value as? Map<*, *> ?: return@addOnSuccessListener
                val patientName = map["patientName"]?.toString().orEmpty()
                val diagnosis = map["diagnosis"]?.toString().orEmpty()
                findViewById<TextView>(R.id.tvPatientDetailTitle).text =
                    "Đơn ${map["prescriptionNo"]?.toString().orEmpty().ifBlank { rxId.takeLast(6) }} - $patientName"
                findViewById<TextView>(R.id.tvPatientDetailDiagnosis).text = "Chẩn đoán: $diagnosis"
                val meds = (map["medicines"] as? List<*>)?.mapNotNull { m ->
                    val mm = m as? Map<*, *> ?: return@mapNotNull null
                    DoctorMedicineLine(
                        name = mm["name"]?.toString().orEmpty(),
                        timesPerDay = mm["timesPerDay"]?.toString()?.toIntOrNull() ?: 2,
                        dosePerTime = mm["dosePerTime"]?.toString().orEmpty().ifBlank { "1" },
                        unit = mm["unit"]?.toString().orEmpty().ifBlank { "vien" },
                        treatmentDays = mm["treatmentDays"]?.toString()?.toIntOrNull() ?: 3,
                        morning = mm["morning"] as? Boolean ?: false,
                        noon = mm["noon"] as? Boolean ?: false,
                        afternoon = mm["afternoon"] as? Boolean ?: false,
                        night = mm["night"] as? Boolean ?: false,
                        note = mm["note"]?.toString().orEmpty()
                    )
                } ?: emptyList()
                bindMedicines(meds)
                lastGuideText = buildGuideText(patientName, diagnosis, meds, map["doctorAdvice"]?.toString().orEmpty())
                speakGuide()
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không tải được đơn: ${e.message}")
            }
    }

    private fun bindMedicines(meds: List<DoctorMedicineLine>) {
        val container = findViewById<LinearLayout>(R.id.containerPatientMeds)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        meds.forEach { m ->
            val row = inflater.inflate(R.layout.item_patient_medicine_detail, container, false)
            row.findViewById<TextView>(R.id.tvPatientMedName).text = m.name
            val buoi = buildList {
                if (m.morning) add("sáng")
                if (m.noon) add("trưa")
                if (m.afternoon) add("chiều")
                if (m.night) add("tối")
            }.joinToString(", ").ifBlank { "theo chỉ định bác sỹ" }
            row.findViewById<TextView>(R.id.tvPatientMedUsage).text =
                "${m.timesPerDay} lần/ngày, mỗi lần ${m.dosePerTime} ${m.unit}, trong ${m.treatmentDays} ngày, uống ${buoi}"
            row.findViewById<TextView>(R.id.tvPatientMedNote).text = m.note.ifBlank { "Không có ghi chú thêm." }
            container.addView(row)
        }
    }

    private fun buildGuideText(
        patientName: String,
        diagnosis: String,
        meds: List<DoctorMedicineLine>,
        doctorAdvice: String
    ): String {
        val sb = StringBuilder()
        sb.append("Chào ").append(patientName.ifBlank { "bệnh nhân" }).append(". ")
        if (diagnosis.isNotBlank()) {
            sb.append("Chẩn đoán: ").append(diagnosis).append(". ")
        }
        sb.append("Hướng dẫn uống thuốc như sau. ")
        meds.forEachIndexed { index, m ->
            val buoi = buildList {
                if (m.morning) add("sáng")
                if (m.noon) add("trưa")
                if (m.afternoon) add("chiều")
                if (m.night) add("tối")
            }.joinToString(", ").ifBlank { "theo chỉ định bác sỹ" }
            sb.append("Thuốc số ").append(index + 1).append(", ")
                .append(m.name).append(", ")
                .append(m.timesPerDay).append(" lần mỗi ngày, ")
                .append("mỗi lần ").append(m.dosePerTime).append(" ").append(m.unit).append(", ")
                .append("uống vào ").append(buoi).append(", ")
                .append("trong ").append(m.treatmentDays).append(" ngày. ")
            if (m.note.isNotBlank()) {
                sb.append("Ghi chú: ").append(m.note).append(". ")
            }
        }
        if (doctorAdvice.isNotBlank()) {
            sb.append("Lời dặn bác sỹ: ").append(doctorAdvice).append(". ")
        }
        sb.append("Nếu đã đỡ thì bấm nút đã đỡ. Nếu chưa đỡ thì bấm nút chưa đỡ để bác sỹ điều chỉnh thuốc.")
        return sb.toString()
    }

    private fun speakGuide() {
        val text = lastGuideText
        if (text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "rx_guide")
    }

    private fun updateRecovery(status: String) {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(doctorUid)
            .child(rxId)
            .updateChildren(
                mapOf(
                    "patientRecoveryStatus" to status,
                    "patientFeedbackAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                val msg = if (status == PatientRecoveryStatus.IMPROVED) {
                    "Đã báo: ĐÃ ĐỠ. Bác sỹ sẽ nắm tình hình."
                } else {
                    "Đã báo: CHƯA ĐỠ. Bác sỹ sẽ xem lại đơn."
                }
                UiNotifier.success(findViewById(android.R.id.content), msg)
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không cập nhật được phản hồi: ${e.message}")
            }
    }

    companion object {
        const val EXTRA_DOCTOR_UID = "extra_doctor_uid"
        const val EXTRA_RX_ID = "extra_rx_id"
    }
}

