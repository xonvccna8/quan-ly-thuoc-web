package com.appyte.medicine.ui.patient

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.ui.doctor.DoctorMedicineLine
import com.appyte.medicine.ui.doctor.DoctorPrescription
import com.appyte.medicine.ui.doctor.PatientRecoveryStatus
import com.appyte.medicine.ui.doctor.PrescriptionStatus
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.database.FirebaseDatabase
import java.util.Locale

class PatientMainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var rv: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var btnCallDoctorHelp: MaterialButton
    private lateinit var adapter: PatientPrescriptionAdapter
    private var currentPhone: String = ""
    private var currentName: String = ""
    private var currentUid: String = ""
    private var tts: TextToSpeech? = null
    private var autoSpokenOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_main)
        tts = TextToSpeech(this, this)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        currentUid = uid

        findViewById<MaterialToolbar>(R.id.toolbarPatient).setNavigationOnClickListener {
            AuthService.signOut()
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
            )
            finish()
        }

        rv = findViewById(R.id.rvPatientRx)
        tvEmpty = findViewById(R.id.tvPatientEmpty)
        btnCallDoctorHelp = findViewById(R.id.btnCallDoctorHelp)
        tvEmpty.text = "📋\nĐang tìm đơn thuốc..."
        tvEmpty.visibility = View.VISIBLE
        rv.visibility = View.GONE
        btnCallDoctorHelp.setOnClickListener { callDoctorSupport() }
        adapter = PatientPrescriptionAdapter(
            onSpeak = { item ->
                vibrateShort()
                speakPrescriptionGuide(item.prescription)
            },
            onImproved = { item ->
                vibrateShort()
                updateRecovery(item, PatientRecoveryStatus.IMPROVED)
            },
            onNotImproved = { item ->
                vibrateShort()
                updateRecovery(item, PatientRecoveryStatus.NOT_IMPROVED)
            }
        )
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        AuthService.resolveFullName(uid) { name ->
            runOnUiThread { currentName = name.trim() }
            AuthService.resolvePhone(uid) { phone ->
                runOnUiThread {
                    currentPhone = phone.trim()
                    loadPrescriptions()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (currentUid.isNotBlank()) loadPrescriptions()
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

    private fun loadPrescriptions() {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .get()
            .addOnSuccessListener { root ->
                val items = mutableListOf<PatientPrescriptionItem>()
                root.children.forEach { doctorNode ->
                    val doctorUid = doctorNode.key.orEmpty()
                    doctorNode.children.forEach rxLoop@{ rxNode ->
                        val map = rxNode.value as? Map<*, *> ?: return@rxLoop
                        val patientUid = map["patientUid"]?.toString().orEmpty()
                        val patientPhone = map["patientPhone"]?.toString().orEmpty().trim()
                        val patientName = map["patientName"]?.toString().orEmpty().trim()
                        val matched = matchesCurrentPatient(
                            patientUid = patientUid,
                            patientPhone = patientPhone,
                            patientName = patientName
                        )
                        if (!matched) return@rxLoop

                        val status = map["status"]?.toString().orEmpty().ifBlank { PrescriptionStatus.SENT }
                        if (status == PrescriptionStatus.DRAFT) return@rxLoop

                        val meds = (map["medicines"] as? List<*>)?.mapNotNull med@{ m ->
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
                            PatientPrescriptionItem(
                                doctorUid = doctorUid,
                                prescription = DoctorPrescription(
                                    id = rxNode.key.orEmpty(),
                                    prescriptionNo = map["prescriptionNo"]?.toString().orEmpty(),
                                    patientName = map["patientName"]?.toString().orEmpty(),
                                    patientUid = patientUid,
                                    patientAge = map["patientAge"]?.toString().orEmpty(),
                                    patientGender = map["patientGender"]?.toString().orEmpty().ifBlank { "Nam" },
                                    patientPhone = patientPhone,
                                    patientAddress = map["patientAddress"]?.toString().orEmpty(),
                                    diagnosis = map["diagnosis"]?.toString().orEmpty(),
                                    doctorAdvice = map["doctorAdvice"]?.toString().orEmpty(),
                                    doctorVoiceBase64 = map["doctorVoiceBase64"]?.toString().orEmpty(),
                                    doctorVoiceMime = map["doctorVoiceMime"]?.toString().orEmpty().ifBlank { "audio/3gpp" },
                                    doctorName = map["doctorName"]?.toString().orEmpty(),
                                    totalAmount = map["totalAmount"]?.toString()?.toLongOrNull() ?: 0L,
                                    insuranceApplied = map["insuranceApplied"] as? Boolean ?: false,
                                    freeApplied = map["freeApplied"] as? Boolean ?: false,
                                    patientPayAmount = map["patientPayAmount"]?.toString()?.toLongOrNull() ?: 0L,
                                    patientPayInWords = map["patientPayInWords"]?.toString().orEmpty(),
                                    patientRecoveryStatus = map["patientRecoveryStatus"]?.toString().orEmpty()
                                        .ifBlank { PatientRecoveryStatus.UNKNOWN },
                                    patientFeedbackAt = map["patientFeedbackAt"]?.toString()?.toLongOrNull() ?: 0L,
                                    status = status,
                                    createdAt = map["createdAt"]?.toString()?.toLongOrNull() ?: 0L,
                                    updatedAt = map["updatedAt"]?.toString()?.toLongOrNull() ?: 0L,
                                    medicines = meds
                                )
                            )
                        )
                    }
                }
                val sorted = items.sortedByDescending {
                    val p = it.prescription
                    if (p.updatedAt > 0L) p.updatedAt else p.createdAt
                }
                adapter.submitList(sorted)
                tvEmpty.text = if (sorted.isEmpty()) {
                    "📭\nChưa thấy đơn thuốc.\nNhờ bác sỹ kiểm tra lại số điện thoại hoặc họ tên."
                } else {
                    ""
                }
                tvEmpty.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
                rv.visibility = if (sorted.isEmpty()) View.GONE else View.VISIBLE
                btnCallDoctorHelp.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
                if (sorted.isNotEmpty() && !autoSpokenOnce) {
                    autoSpokenOnce = true
                    speakPrescriptionGuide(sorted.first().prescription)
                }
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không tải được đơn: ${e.message}")
                tvEmpty.text = "⚠\nKhông tải được đơn.\nVui lòng thử lại."
                tvEmpty.visibility = View.VISIBLE
                rv.visibility = View.GONE
                btnCallDoctorHelp.visibility = View.VISIBLE
            }
    }

    private fun callDoctorSupport() {
        FirebaseDatabase.getInstance().reference
            .child("users")
            .get()
            .addOnSuccessListener { snapshot ->
                val phone = snapshot.children.firstOrNull { node ->
                    node.child("role").getValue(String::class.java)?.uppercase() == AuthService.ROLE_DOCTOR &&
                        node.child("phone").getValue(String::class.java).orEmpty().isNotBlank()
                }?.child("phone")?.getValue(String::class.java).orEmpty()

                if (phone.isBlank()) {
                    UiNotifier.info(findViewById(android.R.id.content), "Chưa có số bác sỹ trong hệ thống.")
                    return@addOnSuccessListener
                }
                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}"))
                startActivity(dial)
            }
            .addOnFailureListener {
                UiNotifier.error(findViewById(android.R.id.content), "Không lấy được số bác sỹ.")
            }
    }

    private fun matchesCurrentPatient(patientUid: String, patientPhone: String, patientName: String): Boolean {
        if (patientUid.isNotBlank() && patientUid == currentUid) return true
        val p1 = normalizePhone(currentPhone)
        val p2 = normalizePhone(patientPhone)
        if (p1.isNotBlank() && p2.isNotBlank() && p1 == p2) return true
        val n1 = currentName.trim().lowercase()
        val n2 = patientName.trim().lowercase()
        return n1.isNotBlank() && n2.isNotBlank() && (n1 == n2 || n2.contains(n1) || n1.contains(n2))
    }

    private fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        if (digits.length <= 9) return digits
        return digits.takeLast(9)
    }

    private fun speakPrescriptionGuide(p: DoctorPrescription) {
        if (p.doctorVoiceBase64.isNotBlank() && playDoctorVoice(p.doctorVoiceBase64)) {
            return
        }
        val text = buildGuideText(p)
        if (text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "patient_rx_${p.id}")
    }

    private fun playDoctorVoice(base64Audio: String): Boolean {
        return try {
            val bytes = android.util.Base64.decode(base64Audio, android.util.Base64.DEFAULT)
            val temp = kotlin.io.path.createTempFile("patient_doctor_voice_", ".3gp").toFile()
            temp.writeBytes(bytes)
            val player = android.media.MediaPlayer()
            player.setDataSource(temp.absolutePath)
            player.setOnCompletionListener { it.release() }
            player.prepare()
            player.start()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun buildGuideText(p: DoctorPrescription): String {
        val sb = StringBuilder()
        sb.append("Xin chào ").append(p.patientName.ifBlank { "bệnh nhân" }).append(". ")
        sb.append("Hướng dẫn uống thuốc. ")
        p.medicines.forEachIndexed { index, m ->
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
            if (m.note.isNotBlank()) sb.append("Ghi chú: ").append(m.note).append(". ")
        }
        if (p.doctorAdvice.isNotBlank()) {
            sb.append("Lời dặn bác sỹ: ").append(p.doctorAdvice).append(". ")
        }
        sb.append("Nếu đã đỡ bấm nút đã đỡ. Nếu chưa đỡ bấm nút chưa đỡ để bác sỹ hỗ trợ.")
        return sb.toString()
    }

    private fun updateRecovery(item: PatientPrescriptionItem, status: String) {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(item.doctorUid)
            .child(item.prescription.id)
            .updateChildren(
                mapOf(
                    "patientRecoveryStatus" to status,
                    "patientFeedbackAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                val msg = if (status == PatientRecoveryStatus.IMPROVED) {
                    "Đã gửi: ĐÃ ĐỠ."
                } else {
                    "Đã gửi: CHƯA ĐỠ. Bác sỹ sẽ xem lại đơn."
                }
                UiNotifier.success(findViewById(android.R.id.content), msg)
                loadPrescriptions()
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không cập nhật được: ${e.message}")
            }
    }

    private fun vibrateShort() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(70)
            }
        } catch (_: Exception) {
            // no-op
        }
    }
}

