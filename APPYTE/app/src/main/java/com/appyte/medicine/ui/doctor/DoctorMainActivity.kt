package com.appyte.medicine.ui.doctor

import android.Manifest
import android.content.Intent
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.app.AlertDialog
import android.app.DownloadManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.util.Base64

class DoctorMainActivity : AppCompatActivity() {

    private lateinit var repository: MedicineRepository
    private lateinit var tvDoctorName: TextView
    private lateinit var etDoctorSignature: TextInputEditText
    private lateinit var etPatientName: TextInputEditText
    private lateinit var etPatientAge: TextInputEditText
    private lateinit var etPatientPhone: TextInputEditText
    private lateinit var etPatientEmail: TextInputEditText
    private lateinit var etPatientAddress: TextInputEditText
    private lateinit var etDiagnosis: TextInputEditText
    private lateinit var etDoctorAdvice: TextInputEditText
    private lateinit var actvGender: AutoCompleteTextView
    private lateinit var containerMedicineRows: LinearLayout
    private lateinit var tvMedicineCount: TextView
    private lateinit var tvPrescriptionTotal: TextView
    private lateinit var tvPatientPay: TextView
    private lateinit var tvPatientPayWords: TextView
    private lateinit var cbFree: MaterialCheckBox
    private lateinit var cbBHYT: MaterialCheckBox
    private val medicines = mutableListOf<Medicine>()
    private val medicineNames = mutableListOf<String>()
    private var editingPrescriptionId: String? = null
    private var currentPrescriptionNo: String = ""
    private var currentUid: String = ""
    private var doctorVoiceBase64: String = ""
    private var doctorVoiceMime: String = "audio/3gpp"
    private var isRecordingVoice: Boolean = false
    private var recorder: MediaRecorder? = null
    private var recorderTempFile: File? = null
    private var previewPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doctor_main)

        repository = MedicineRepository(application)
        tvDoctorName = findViewById(R.id.tvDoctorName)
        etDoctorSignature = findViewById(R.id.etDoctorSignature)
        etPatientName = findViewById(R.id.etPatientName)
        etPatientAge = findViewById(R.id.etPatientAge)
        etPatientPhone = findViewById(R.id.etPatientPhone)
        etPatientEmail = findViewById(R.id.etPatientEmail)
        etPatientAddress = findViewById(R.id.etPatientAddress)
        etDiagnosis = findViewById(R.id.etDiagnosis)
        etDoctorAdvice = findViewById(R.id.etDoctorAdvice)
        actvGender = findViewById(R.id.actvGender)
        containerMedicineRows = findViewById(R.id.containerMedicineRows)
        tvMedicineCount = findViewById(R.id.tvMedicineCount)
        tvPrescriptionTotal = findViewById(R.id.tvPrescriptionTotal)
        tvPatientPay = findViewById(R.id.tvPatientPay)
        tvPatientPayWords = findViewById(R.id.tvPatientPayWords)
        cbFree = findViewById(R.id.cbFree)
        cbBHYT = findViewById(R.id.cbBHYT)
        editingPrescriptionId = intent.getStringExtra(EXTRA_PRESCRIPTION_ID)

        actvGender.setAdapter(
            ArrayAdapter(this, R.layout.item_dropdown, listOf("Nam", "Nữ", "Khác"))
        )
        actvGender.setText("Nam", false)

        findViewById<MaterialButton>(R.id.btnAddMedicineRow).setOnClickListener { addMedicineRow() }
        findViewById<MaterialButton>(R.id.btnSendPrescription).setOnClickListener { savePrescription(PrescriptionStatus.SENT) }
        findViewById<MaterialButton>(R.id.btnSaveDraftPrescription).setOnClickListener { savePrescription(PrescriptionStatus.DRAFT) }
        findViewById<MaterialButton>(R.id.btnExportWordPrescription).setOnClickListener { exportPrescriptionWord() }
        findViewById<MaterialButton>(R.id.btnExportPdfPrescription).setOnClickListener { exportPrescriptionPdf() }
        findViewById<MaterialButton>(R.id.btnQuickZaloShare).setOnClickListener { exportPdfAndShareZaloQuick() }
        findViewById<MaterialButton>(R.id.btnRecordDoctorVoice).setOnClickListener { toggleRecordDoctorVoice() }
        findViewById<MaterialButton>(R.id.btnPlayDoctorVoice).setOnClickListener { playDoctorVoicePreview() }
        findViewById<MaterialButton>(R.id.btnDoctorHistory).setOnClickListener {
            startActivity(Intent(this, DoctorPrescriptionHistoryActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnDoctorLogout).setOnClickListener {
            AuthService.signOut()
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
            )
            finish()
        }
        cbFree.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && cbBHYT.isChecked) cbBHYT.isChecked = false
            updateMedicineCount()
        }
        cbBHYT.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && cbFree.isChecked) cbFree.isChecked = false
            updateMedicineCount()
        }

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        currentUid = uid
        AuthService.resolveRole(uid) { roleResult ->
            runOnUiThread {
                val role = roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST
                if (role != AuthService.ROLE_DOCTOR) {
                    UiNotifier.error(findViewById(android.R.id.content), "Tài khoản này thuộc Dược sỹ, chuyển về màn phù hợp.")
                    startActivity(Intent(this, com.appyte.medicine.MainActivity::class.java))
                    finish()
                }
            }
        }
        AuthService.resolveFullName(uid) { name ->
            runOnUiThread {
                val display = if (name.isBlank()) "Bác sỹ Chuyên khoa" else "BS. $name"
                tvDoctorName.text = display
                etDoctorSignature.setText(display)
            }
        }

        loadMedicineSuggestions {
            addMedicineRow()
            editingPrescriptionId?.let { loadPrescription(it) }
        }
    }

    override fun onDestroy() {
        tryStopRecordingIfNeeded()
        previewPlayer?.release()
        previewPlayer = null
        super.onDestroy()
    }

    private fun loadMedicineSuggestions(onDone: () -> Unit) {
        CoroutineScope(Dispatchers.Main).launch {
            val list = withContext(Dispatchers.IO) { repository.getAllMedicinesForSelection() }
            medicines.clear()
            medicines.addAll(list)
            medicineNames.clear()
            medicineNames.addAll(list.map { it.name })
            onDone()
        }
    }

    private fun addMedicineRow(prefill: DoctorMedicineLine? = null) {
        val rowView = LayoutInflater.from(this)
            .inflate(R.layout.item_doctor_medicine_row, containerMedicineRows, false)

        val medicineView = rowView.findViewById<AutoCompleteTextView>(R.id.actvMedicineName)
        val unitView = rowView.findViewById<AutoCompleteTextView>(R.id.actvDoseUnit)
        val timesView = rowView.findViewById<TextInputEditText>(R.id.etTimesPerDay)
        val doseView = rowView.findViewById<TextInputEditText>(R.id.etDosePerTime)
        val unitPriceView = rowView.findViewById<TextInputEditText>(R.id.etUnitPrice)
        val treatmentDaysView = rowView.findViewById<TextInputEditText>(R.id.etTreatmentDays)
        val noteView = rowView.findViewById<TextInputEditText>(R.id.etUsageNote)
        val tvLineTotal = rowView.findViewById<TextView>(R.id.tvLineTotal)
        val chipMorning = rowView.findViewById<Chip>(R.id.chipMorning)
        val chipNoon = rowView.findViewById<Chip>(R.id.chipNoon)
        val chipAfternoon = rowView.findViewById<Chip>(R.id.chipAfternoon)
        val chipNight = rowView.findViewById<Chip>(R.id.chipNight)

        medicineView.setAdapter(ArrayAdapter(this, R.layout.item_dropdown, medicineNames))
        medicineView.setOnItemClickListener { _, _, position, _ ->
            val m = medicines.getOrNull(position) ?: return@setOnItemClickListener
            unitView.setText(m.unit.ifBlank { "viên" }, false)
            unitPriceView.setText(m.unitPrice.toString())
            if (noteView.text.isNullOrBlank()) noteView.setText("Uống sau ăn")
            maybeAppendNewRow(rowView)
            updateRowPrice(rowView)
            updateMedicineCount()
        }
        medicineView.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                updateRowPrice(rowView)
                updateMedicineCount()
            }
        }

        val units = listOf("viên", "gói", "ống", "chai", "ml")
        unitView.setAdapter(ArrayAdapter(this, R.layout.item_dropdown, units))
        unitView.setText("viên", false)

        prefill?.let {
            medicineView.setText(it.name, false)
            timesView.setText(it.timesPerDay.toString())
            doseView.setText(it.dosePerTime)
            unitView.setText(it.unit, false)
            unitPriceView.setText(it.unitPrice.toString())
            treatmentDaysView.setText(it.treatmentDays.toString())
            chipMorning.isChecked = it.morning
            chipNoon.isChecked = it.noon
            chipAfternoon.isChecked = it.afternoon
            chipNight.isChecked = it.night
            noteView.setText(it.note)
        }

        val recalc = {
            updateRowPrice(rowView)
            updateMedicineCount()
        }
        timesView.addTextChangedListener { recalc() }
        doseView.addTextChangedListener { recalc() }
        unitPriceView.addTextChangedListener { recalc() }
        treatmentDaysView.addTextChangedListener { recalc() }
        chipMorning.setOnCheckedChangeListener { _, _ -> recalc() }
        chipNoon.setOnCheckedChangeListener { _, _ -> recalc() }
        chipAfternoon.setOnCheckedChangeListener { _, _ -> recalc() }
        chipNight.setOnCheckedChangeListener { _, _ -> recalc() }

        rowView.findViewById<View>(R.id.btnRemoveRow).setOnClickListener {
            if (containerMedicineRows.childCount <= 1) {
                rowView.findViewById<AutoCompleteTextView>(R.id.actvMedicineName).setText("")
                rowView.findViewById<TextInputEditText>(R.id.etUsageNote).setText("")
                unitPriceView.setText("0")
                treatmentDaysView.setText("3")
                tvLineTotal.text = "Thành tiền: 0 VNĐ"
                UiNotifier.info(findViewById(android.R.id.content), "Cần tối thiểu 1 dòng thuốc.")
                updateMedicineCount()
            } else {
                containerMedicineRows.removeView(rowView)
                updateOrderNumbers()
                updateMedicineCount()
            }
        }

        containerMedicineRows.addView(rowView)
        updateOrderNumbers()
        updateRowPrice(rowView)
        updateMedicineCount()
    }

    private fun updateOrderNumbers() {
        for (i in 0 until containerMedicineRows.childCount) {
            val row = containerMedicineRows.getChildAt(i)
            row.findViewById<TextView>(R.id.tvOrderNumber).text = (i + 1).toString()
        }
    }

    private fun maybeAppendNewRow(currentRow: View) {
        val isLast = containerMedicineRows.indexOfChild(currentRow) == containerMedicineRows.childCount - 1
        val name = currentRow.findViewById<AutoCompleteTextView>(R.id.actvMedicineName)
            .text?.toString()?.trim().orEmpty()
        if (isLast && name.isNotBlank()) {
            addMedicineRow()
        }
    }

    private fun updateMedicineCount() {
        val count = collectMedicineLines().size
        tvMedicineCount.text = "$count thuốc"
        val total = collectMedicineLines().sumOf { it.lineTotal }
        tvPrescriptionTotal.text = "Tổng tiền: ${formatMoney(total)} VNĐ"
        val pay = calculatePatientPay(total)
        tvPatientPay.text = "Bệnh nhân trả: ${formatMoney(pay)} VNĐ"
        tvPatientPayWords.text = "Bằng chữ: ${toVietnameseMoneyWords(pay)}"
    }

    private fun updateRowPrice(row: View) {
        val times = row.findViewById<TextInputEditText>(R.id.etTimesPerDay).text?.toString()?.toIntOrNull() ?: 0
        val dose = row.findViewById<TextInputEditText>(R.id.etDosePerTime).text?.toString()
            ?.replace(",", ".")?.toDoubleOrNull() ?: 0.0
        val unitPrice = row.findViewById<TextInputEditText>(R.id.etUnitPrice).text?.toString()
            ?.replace(",", "")?.toLongOrNull() ?: 0L
        val days = row.findViewById<TextInputEditText>(R.id.etTreatmentDays).text?.toString()?.toIntOrNull() ?: 0
        val lineTotal = (unitPrice.toDouble() * dose * times * days).toLong().coerceAtLeast(0L)
        row.findViewById<TextView>(R.id.tvLineTotal).text = "Thành tiền: ${formatMoney(lineTotal)} VNĐ"
    }

    private fun formatMoney(value: Long): String {
        return NumberFormat.getInstance(Locale("vi", "VN")).format(value)
    }

    private fun calculatePatientPay(total: Long): Long {
        return when {
            cbFree.isChecked -> 0L
            cbBHYT.isChecked -> (total * 20L) / 100L
            else -> total
        }
    }

    private fun toggleRecordDoctorVoice() {
        if (isRecordingVoice) {
            stopRecordingDoctorVoice()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            startRecordingDoctorVoice()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startRecordingDoctorVoice() {
        try {
            recorderTempFile = File.createTempFile("doctor_voice_", ".3gp", cacheDir)
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            rec.setOutputFile(recorderTempFile?.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            isRecordingVoice = true
            findViewById<MaterialButton>(R.id.btnRecordDoctorVoice).text = "⏹ Dừng ghi âm"
            UiNotifier.info(findViewById(android.R.id.content), "Đang ghi âm lời dặn bác sỹ...")
        } catch (e: Exception) {
            isRecordingVoice = false
            recorder?.release()
            recorder = null
            UiNotifier.error(findViewById(android.R.id.content), "Không thể bắt đầu ghi âm: ${e.message}")
        }
    }

    private fun stopRecordingDoctorVoice() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Ignore stop failure if recorder was interrupted.
        } finally {
            recorder?.release()
            recorder = null
            isRecordingVoice = false
            findViewById<MaterialButton>(R.id.btnRecordDoctorVoice).text = "🎙 Ghi âm lời dặn"
        }
        val file = recorderTempFile
        if (file != null && file.exists()) {
            doctorVoiceBase64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            doctorVoiceMime = "audio/3gpp"
            UiNotifier.success(findViewById(android.R.id.content), "Đã lưu giọng bác sỹ vào đơn.")
        } else {
            UiNotifier.error(findViewById(android.R.id.content), "Không lấy được file ghi âm.")
        }
    }

    private fun tryStopRecordingIfNeeded() {
        if (isRecordingVoice) {
            stopRecordingDoctorVoice()
        }
    }

    private fun playDoctorVoicePreview() {
        if (doctorVoiceBase64.isBlank()) {
            UiNotifier.info(findViewById(android.R.id.content), "Chưa có giọng bác sỹ. Bấm ghi âm trước.")
            return
        }
        try {
            previewPlayer?.release()
            previewPlayer = null
            val temp = File.createTempFile("doctor_voice_play_", ".3gp", cacheDir)
            temp.writeBytes(Base64.decode(doctorVoiceBase64, Base64.DEFAULT))
            val mp = MediaPlayer()
            mp.setDataSource(temp.absolutePath)
            mp.setOnCompletionListener {
                it.release()
                previewPlayer = null
            }
            mp.prepare()
            mp.start()
            previewPlayer = mp
        } catch (e: Exception) {
            UiNotifier.error(findViewById(android.R.id.content), "Không phát được giọng đã ghi: ${e.message}")
        }
    }

    private fun savePrescription(status: String) {
        val patientName = etPatientName.text?.toString()?.trim().orEmpty()
        if (patientName.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập họ tên bệnh nhân.")
            return
        }
        val lines = collectMedicineLines()
        if (lines.isEmpty()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập ít nhất 1 thuốc.")
            return
        }

        val now = System.currentTimeMillis()
        val prescriptionNo = currentPrescriptionNo.ifBlank { generatePrescriptionNo(now) }
        val id = editingPrescriptionId ?: FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(currentUid)
            .push()
            .key.orEmpty()
        if (id.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Không tạo được mã đơn thuốc.")
            return
        }

        val patientPhone = etPatientPhone.text?.toString()?.trim().orEmpty()
        val patientEmail = etPatientEmail.text?.toString()?.trim().orEmpty()
        resolvePatientUidByPhoneAndEmail(patientPhone, patientEmail) { patientUid ->
            val data = DoctorPrescription(
                id = id,
                prescriptionNo = prescriptionNo,
                patientName = patientName,
                patientUid = patientUid,
                patientAge = etPatientAge.text?.toString()?.trim().orEmpty(),
                patientGender = actvGender.text?.toString()?.trim().orEmpty().ifBlank { "Nam" },
                patientPhone = patientPhone,
                patientEmail = patientEmail,
                patientAddress = etPatientAddress.text?.toString()?.trim().orEmpty(),
                diagnosis = etDiagnosis.text?.toString()?.trim().orEmpty(),
                doctorAdvice = etDoctorAdvice.text?.toString()?.trim().orEmpty(),
                doctorVoiceBase64 = doctorVoiceBase64,
                doctorVoiceMime = doctorVoiceMime,
                doctorName = etDoctorSignature.text?.toString()?.trim().orEmpty().ifBlank { tvDoctorName.text.toString() },
                totalAmount = lines.sumOf { it.lineTotal },
                insuranceApplied = cbBHYT.isChecked,
                freeApplied = cbFree.isChecked,
                patientPayAmount = calculatePatientPay(lines.sumOf { it.lineTotal }),
                patientPayInWords = toVietnameseMoneyWords(calculatePatientPay(lines.sumOf { it.lineTotal })),
                patientRecoveryStatus = PatientRecoveryStatus.UNKNOWN,
                patientFeedbackAt = 0L,
                status = status,
                createdAt = if (editingPrescriptionId == null) now else 0L,
                updatedAt = now,
                medicines = lines
            )

            val ref = FirebaseDatabase.getInstance().reference
                .child("prescriptions")
                .child(currentUid)
                .child(id)

            ref.get().addOnSuccessListener { snap ->
                val createdAt = if (snap.exists()) snap.child("createdAt").getValue(Long::class.java) ?: now else now
                val payload = data.copy(createdAt = createdAt).toMap()
                ref.setValue(payload)
                    .addOnSuccessListener {
                        val msg = if (status == PrescriptionStatus.DRAFT) {
                            "Đã lưu nháp đơn cho $patientName."
                        } else if (editingPrescriptionId == null) {
                            "Đã gửi đơn cho $patientName với ${lines.size} thuốc."
                        } else {
                            "Đã cập nhật và gửi lại đơn cho $patientName."
                        }
                        UiNotifier.success(findViewById(android.R.id.content), msg)
                        editingPrescriptionId = id
                        currentPrescriptionNo = prescriptionNo
                    }
                    .addOnFailureListener { e ->
                        UiNotifier.error(findViewById(android.R.id.content), "Lưu đơn thất bại: ${e.message}")
                    }
            }.addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không kiểm tra được đơn hiện tại: ${e.message}")
            }
        }
    }

    private fun resolvePatientUidByPhone(phone: String, onDone: (String) -> Unit) {
        val normalized = phone.trim()
        if (normalized.isBlank()) {
            onDone("")
            return
        }
        FirebaseDatabase.getInstance().reference
            .child("users")
            .orderByChild("phone")
            .equalTo(normalized)
            .get()
            .addOnSuccessListener { snap ->
                val uid = snap.children.firstOrNull {
                    it.child("role").getValue(String::class.java)?.uppercase() == AuthService.ROLE_PATIENT
                }?.key.orEmpty()
                onDone(uid)
            }
            .addOnFailureListener { onDone("") }
    }

    private fun collectMedicineLines(): List<DoctorMedicineLine> {
        val lines = mutableListOf<DoctorMedicineLine>()
        for (i in 0 until containerMedicineRows.childCount) {
            val row = containerMedicineRows.getChildAt(i)
            val medicineName = row.findViewById<AutoCompleteTextView>(R.id.actvMedicineName)
                .text?.toString()?.trim().orEmpty()
            if (medicineName.isBlank()) continue
            lines.add(
                DoctorMedicineLine(
                    name = medicineName,
                    timesPerDay = row.findViewById<TextInputEditText>(R.id.etTimesPerDay).text?.toString()
                        ?.toIntOrNull() ?: 2,
                    dosePerTime = row.findViewById<TextInputEditText>(R.id.etDosePerTime).text?.toString()
                        ?.trim().orEmpty().ifBlank { "1" },
                    unit = row.findViewById<AutoCompleteTextView>(R.id.actvDoseUnit).text?.toString()
                        ?.trim().orEmpty().ifBlank { "viên" },
                    unitPrice = row.findViewById<TextInputEditText>(R.id.etUnitPrice).text?.toString()
                        ?.replace(",", "")?.toLongOrNull() ?: 0L,
                    treatmentDays = row.findViewById<TextInputEditText>(R.id.etTreatmentDays).text?.toString()
                        ?.toIntOrNull() ?: 3,
                    lineTotal = (
                        (row.findViewById<TextInputEditText>(R.id.etUnitPrice).text?.toString()?.replace(",", "")?.toLongOrNull() ?: 0L)
                            .toDouble() *
                            (row.findViewById<TextInputEditText>(R.id.etDosePerTime).text?.toString()?.replace(",", ".")?.toDoubleOrNull() ?: 1.0) *
                            (row.findViewById<TextInputEditText>(R.id.etTimesPerDay).text?.toString()?.toIntOrNull() ?: 2) *
                            (row.findViewById<TextInputEditText>(R.id.etTreatmentDays).text?.toString()?.toIntOrNull() ?: 3)
                        ).toLong().coerceAtLeast(0L),
                    morning = row.findViewById<Chip>(R.id.chipMorning).isChecked,
                    noon = row.findViewById<Chip>(R.id.chipNoon).isChecked,
                    afternoon = row.findViewById<Chip>(R.id.chipAfternoon).isChecked,
                    night = row.findViewById<Chip>(R.id.chipNight).isChecked,
                    note = row.findViewById<TextInputEditText>(R.id.etUsageNote).text?.toString()
                        ?.trim().orEmpty()
                )
            )
        }
        return lines
    }

    private fun exportPrescriptionWord() {
        val patientName = etPatientName.text?.toString()?.trim().orEmpty()
        if (patientName.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập họ tên bệnh nhân trước khi xuất đơn.")
            return
        }
        val lines = collectMedicineLines()
        if (lines.isEmpty()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập ít nhất 1 thuốc để xuất đơn.")
            return
        }
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val now = System.currentTimeMillis()
                val prescriptionNo = currentPrescriptionNo.ifBlank { generatePrescriptionNo(now) }
                currentPrescriptionNo = prescriptionNo
                val safeName = patientName.replace(Regex("[^\\p{L}\\p{N}\\s]"), "").trim()
                    .replace(Regex("\\s+"), "_")
                    .ifBlank { "benh_nhan" }
                val fileName = "don_thuoc_${prescriptionNo}_$safeName.doc"
                val html = buildPrescriptionWordHtml(lines)
                val uri = withContext(Dispatchers.IO) { saveWordToDownloads(fileName, html) }
                if (uri == null) {
                    UiNotifier.error(findViewById(android.R.id.content), "Không thể lưu file Word vào Download.")
                    return@launch
                }
                UiNotifier.success(findViewById(android.R.id.content), "Đã xuất đơn Word rõ ràng để in cho bệnh nhân.")
                showExportActions(
                    fileUri = uri,
                    mimeType = "application/msword",
                    subject = "Đơn thuốc - $patientName"
                )
            } catch (e: Exception) {
                UiNotifier.error(findViewById(android.R.id.content), "Lỗi xuất Word: ${e.message}")
            }
        }
    }

    private fun exportPrescriptionPdf() {
        val patientName = etPatientName.text?.toString()?.trim().orEmpty()
        if (patientName.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập họ tên bệnh nhân trước khi xuất PDF.")
            return
        }
        val lines = collectMedicineLines()
        if (lines.isEmpty()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập ít nhất 1 thuốc để xuất PDF.")
            return
        }
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val now = System.currentTimeMillis()
                val prescriptionNo = currentPrescriptionNo.ifBlank { generatePrescriptionNo(now) }
                currentPrescriptionNo = prescriptionNo
                val safeName = patientName.replace(Regex("[^\\p{L}\\p{N}\\s]"), "").trim()
                    .replace(Regex("\\s+"), "_")
                    .ifBlank { "benh_nhan" }
                val fileName = "don_thuoc_${prescriptionNo}_$safeName.pdf"
                val uri = withContext(Dispatchers.IO) { savePdfToDownloads(fileName, lines, prescriptionNo) }
                if (uri == null) {
                    UiNotifier.error(findViewById(android.R.id.content), "Không thể lưu file PDF vào Download.")
                    return@launch
                }
                UiNotifier.success(findViewById(android.R.id.content), "Đã xuất đơn PDF rõ ràng để in.")
                showExportActions(
                    fileUri = uri,
                    mimeType = "application/pdf",
                    subject = "Đơn thuốc - $patientName"
                )
            } catch (e: Exception) {
                UiNotifier.error(findViewById(android.R.id.content), "Lỗi xuất PDF: ${e.message}")
            }
        }
    }

    private fun exportPdfAndShareZaloQuick() {
        val patientName = etPatientName.text?.toString()?.trim().orEmpty()
        if (patientName.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập họ tên bệnh nhân trước khi gửi Zalo.")
            return
        }
        val lines = collectMedicineLines()
        if (lines.isEmpty()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập ít nhất 1 thuốc trước khi gửi Zalo.")
            return
        }
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val now = System.currentTimeMillis()
                val prescriptionNo = currentPrescriptionNo.ifBlank { generatePrescriptionNo(now) }
                currentPrescriptionNo = prescriptionNo
                val safeName = patientName.replace(Regex("[^\\p{L}\\p{N}\\s]"), "").trim()
                    .replace(Regex("\\s+"), "_")
                    .ifBlank { "benh_nhan" }
                val fileName = "don_thuoc_${prescriptionNo}_$safeName.pdf"
                val uri = withContext(Dispatchers.IO) { savePdfToDownloads(fileName, lines, prescriptionNo) }
                if (uri == null) {
                    UiNotifier.error(findViewById(android.R.id.content), "Không thể tạo file PDF để gửi Zalo.")
                    return@launch
                }
                UiNotifier.success(findViewById(android.R.id.content), "Đã lưu PDF vào Download. Đang mở Zalo...")
                shareToZalo(
                    fileUri = uri,
                    mimeType = "application/pdf",
                    subject = "Đơn thuốc - $patientName"
                )
            } catch (e: Exception) {
                UiNotifier.error(findViewById(android.R.id.content), "Lỗi gửi Zalo nhanh: ${e.message}")
            }
        }
    }

    private fun showExportActions(fileUri: Uri, mimeType: String, subject: String) {
        val actions = arrayOf(
            "Chia sẻ nhanh Zalo",
            "Chia sẻ ứng dụng khác",
            "Mở file để in",
            "Mở thư mục Download"
        )
        AlertDialog.Builder(this)
            .setTitle("Đã tạo đơn thành công")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> shareToZalo(fileUri, mimeType, subject)
                    1 -> shareGeneric(fileUri, mimeType, subject)
                    2 -> openFile(fileUri, mimeType)
                    3 -> startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                }
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private fun shareToZalo(fileUri: Uri, mimeType: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            `package` = "com.zing.zalo"
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            UiNotifier.info(findViewById(android.R.id.content), "Máy chưa cài Zalo. Đang mở chia sẻ chung.")
            shareGeneric(fileUri, mimeType, subject)
        }
    }

    private fun shareGeneric(fileUri: Uri, mimeType: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Chia sẻ đơn thuốc"))
    }

    private fun openFile(fileUri: Uri, mimeType: String) {
        val openIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(openIntent)
        } catch (_: Exception) {
            UiNotifier.error(findViewById(android.R.id.content), "Không có ứng dụng phù hợp để mở file.")
        }
    }

    private fun buildPrescriptionWordHtml(lines: List<DoctorMedicineLine>): String {
        val nowText = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val prescriptionNo = currentPrescriptionNo.ifBlank { generatePrescriptionNo(System.currentTimeMillis()) }
        val patientName = etPatientName.text?.toString().orEmpty().trim().ifBlank { "..." }
        val age = etPatientAge.text?.toString().orEmpty().trim().ifBlank { "..." }
        val gender = actvGender.text?.toString().orEmpty().trim().ifBlank { "..." }
        val phone = etPatientPhone.text?.toString().orEmpty().trim().ifBlank { "..." }
        val address = etPatientAddress.text?.toString().orEmpty().trim().ifBlank { "..." }
        val diagnosis = etDiagnosis.text?.toString().orEmpty().trim().ifBlank { "..." }
        val advice = etDoctorAdvice.text?.toString().orEmpty().trim().ifBlank { "Uống thuốc đúng giờ, tái khám theo lịch hẹn." }
        val doctorName = etDoctorSignature.text?.toString().orEmpty().trim().ifBlank { tvDoctorName.text.toString() }
        val logoData = loadLogoBase64()
        val signCode = "SIG-${prescriptionNo.takeLast(6)}-${SimpleDateFormat("HHmm", Locale.getDefault()).format(Date())}"

        val rows = lines.mapIndexed { index, m ->
            val times = buildList {
                if (m.morning) add("Sáng")
                if (m.noon) add("Trưa")
                if (m.afternoon) add("Chiều")
                if (m.night) add("Tối")
            }.joinToString(", ").ifBlank { "Theo chỉ định" }
            val lineTotal = if (m.lineTotal > 0) m.lineTotal else
                (m.unitPrice.toDouble() * (m.dosePerTime.replace(",", ".").toDoubleOrNull() ?: 1.0) * m.timesPerDay * m.treatmentDays).toLong()
            """
            <tr>
              <td>${index + 1}</td>
              <td>${m.name.escapeHtml()}</td>
              <td>${m.dosePerTime.escapeHtml()} ${m.unit.escapeHtml()} / lần</td>
              <td>${m.timesPerDay} lần/ngày</td>
              <td>${m.treatmentDays} ngày</td>
              <td>${formatMoney(m.unitPrice)} VNĐ</td>
              <td>${times.escapeHtml()}</td>
              <td>${m.note.escapeHtml()}</td>
              <td>${formatMoney(lineTotal)} VNĐ</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")
        val totalAmount = lines.sumOf {
            if (it.lineTotal > 0) it.lineTotal else
                (it.unitPrice.toDouble() * (it.dosePerTime.replace(",", ".").toDoubleOrNull() ?: 1.0) * it.timesPerDay * it.treatmentDays).toLong()
        }
        val patientPay = calculatePatientPay(totalAmount)
        val payWords = toVietnameseMoneyWords(patientPay)

        return """
            <html>
            <head>
              <meta charset="UTF-8" />
              <style>
                body { font-family: Arial, sans-serif; margin: 28px; color: #1A1C1E; }
                h1 { text-align: center; font-size: 24px; margin: 0 0 8px 0; }
                .sub { text-align: center; color: #555; margin-bottom: 18px; }
                .block { margin-bottom: 14px; line-height: 1.5; }
                table { width: 100%; border-collapse: collapse; margin-top: 10px; }
                th, td { border: 1px solid #9E9E9E; padding: 8px; vertical-align: top; }
                th { background: #F1F8E9; text-align: left; }
                .sig { margin-top: 24px; text-align: right; }
              </style>
            </head>
            <body>
              <h1>ĐƠN THUỐC</h1>
              <div style="text-align:center;margin-bottom:8px;">
                ${if (logoData.isNotBlank()) "<img src=\"data:image/png;base64,$logoData\" width=\"64\" height=\"64\"/>" else ""}
              </div>
              <div style="text-align:center;font-weight:bold;">TRẠM Y TẾ</div>
              <div class="sub">Ngày lập: ${nowText.escapeHtml()}</div>
              <div class="sub">Số đơn: <b>${prescriptionNo.escapeHtml()}</b></div>

              <div class="block">
                <b>Họ tên bệnh nhân:</b> ${patientName.escapeHtml()}<br/>
                <b>Tuổi:</b> ${age.escapeHtml()} &nbsp;&nbsp; <b>Giới tính:</b> ${gender.escapeHtml()}<br/>
                <b>Số điện thoại:</b> ${phone.escapeHtml()}<br/>
                <b>Địa chỉ:</b> ${address.escapeHtml()}<br/>
                <b>Chẩn đoán:</b> ${diagnosis.escapeHtml()}
              </div>

              <table>
                <tr>
                  <th>STT</th>
                  <th>Tên thuốc</th>
                  <th>Liều dùng</th>
                  <th>Số lần/ngày</th>
                  <th>Số ngày</th>
                  <th>Đơn giá</th>
                  <th>Thời điểm uống</th>
                  <th>Ghi chú / Cách dùng</th>
                  <th>Thành tiền</th>
                </tr>
                $rows
              </table>

              <div class="block" style="text-align:right;margin-top:8px;">
                <b>Tổng tiền: ${formatMoney(totalAmount)} VNĐ</b><br/>
                <b>Giảm trừ: ${if (cbFree.isChecked) "Miễn phí 100%" else if (cbBHYT.isChecked) "BHYT 80%" else "Không"}</b><br/>
                <b>Bệnh nhân chi trả: ${formatMoney(patientPay)} VNĐ</b><br/>
                <i>Bằng chữ: ${payWords.escapeHtml()}</i>
              </div>

              <div class="block" style="margin-top:14px;">
                <b>Lời dặn bác sỹ:</b><br/>
                ${advice.escapeHtml()}
              </div>

              <div class="sig">
                <b>Bác sỹ kê đơn</b><br/><br/>
                ${doctorName.escapeHtml()}<br/>
                <span style="font-size:11px;color:#777;">Ký số: ${signCode.escapeHtml()}</span><br/>
                <span style="display:inline-block;border:2px dashed #2E7D32;padding:8px 14px;margin-top:8px;color:#2E7D32;font-weight:bold;">ĐÓNG DẤU</span>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    private suspend fun saveWordToDownloads(fileName: String, htmlContent: String): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/msword")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext null
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(htmlContent.toByteArray(Charsets.UTF_8))
                    }
                    uri
                } else {
                    val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, fileName)
                    file.writeText(htmlContent, Charsets.UTF_8)
                    FileProvider.getUriForFile(
                        this@DoctorMainActivity,
                        "${packageName}.fileprovider",
                        file
                    )
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    private suspend fun savePdfToDownloads(
        fileName: String,
        lines: List<DoctorMedicineLine>,
        prescriptionNo: String
    ): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                val document = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(1240, 1754, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.BLACK
                    textSize = 26f
                }

                var y = 80f
                val left = 60f

                canvas.drawText("ĐƠN THUỐC", left, y, paint.apply { textSize = 42f; typeface = Typeface.DEFAULT_BOLD })
                y += 45f
                canvas.drawText("Trạm y tế", left, y, paint.apply { textSize = 24f; typeface = Typeface.DEFAULT_BOLD })
                y += 35f
                val nowText = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                paint.typeface = Typeface.DEFAULT
                paint.textSize = 22f
                canvas.drawText("Số đơn: $prescriptionNo", left, y, paint); y += 30f
                canvas.drawText("Ngày lập: $nowText", left, y, paint); y += 40f

                canvas.drawText("Họ tên BN: ${etPatientName.text?.toString().orEmpty()}", left, y, paint); y += 30f
                canvas.drawText("Tuổi: ${etPatientAge.text?.toString().orEmpty()}    Giới tính: ${actvGender.text?.toString().orEmpty()}", left, y, paint); y += 30f
                canvas.drawText("SĐT: ${etPatientPhone.text?.toString().orEmpty()}", left, y, paint); y += 30f
                canvas.drawText("Địa chỉ: ${etPatientAddress.text?.toString().orEmpty()}", left, y, paint); y += 30f
                canvas.drawText("Chẩn đoán: ${etDiagnosis.text?.toString().orEmpty()}", left, y, paint); y += 45f

                paint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("Danh sách thuốc:", left, y, paint); y += 30f
                paint.typeface = Typeface.DEFAULT
                lines.forEachIndexed { idx, m ->
                    val lineTotal = if (m.lineTotal > 0) m.lineTotal else
                        (m.unitPrice.toDouble() * (m.dosePerTime.replace(",", ".").toDoubleOrNull() ?: 1.0) * m.timesPerDay * m.treatmentDays).toLong()
                    canvas.drawText("${idx + 1}. ${m.name}", left, y, paint); y += 26f
                    canvas.drawText("   Liều: ${m.dosePerTime} ${m.unit}/lần • ${m.timesPerDay} lần/ngày • ${m.treatmentDays} ngày", left, y, paint); y += 24f
                    canvas.drawText("   Đơn giá: ${formatMoney(m.unitPrice)} VNĐ • Thành tiền: ${formatMoney(lineTotal)} VNĐ", left, y, paint); y += 24f
                    if (m.note.isNotBlank()) {
                        canvas.drawText("   Ghi chú: ${m.note}", left, y, paint); y += 24f
                    }
                    y += 8f
                }

                val totalAmount = lines.sumOf {
                    if (it.lineTotal > 0) it.lineTotal else
                        (it.unitPrice.toDouble() * (it.dosePerTime.replace(",", ".").toDoubleOrNull() ?: 1.0) * it.timesPerDay * it.treatmentDays).toLong()
                }
                val patientPay = calculatePatientPay(totalAmount)
                y += 8f
                paint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("Tổng tiền: ${formatMoney(totalAmount)} VNĐ", left, y, paint); y += 28f
                canvas.drawText("Giảm trừ: ${if (cbFree.isChecked) "Miễn phí 100%" else if (cbBHYT.isChecked) "BHYT 80%" else "Không"}", left, y, paint); y += 28f
                canvas.drawText("Bệnh nhân chi trả: ${formatMoney(patientPay)} VNĐ", left, y, paint); y += 28f
                paint.typeface = Typeface.DEFAULT
                canvas.drawText("Bằng chữ: ${toVietnameseMoneyWords(patientPay)}", left, y, paint)

                y += 20f
                paint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("Lời dặn bác sỹ:", left, y, paint); y += 30f
                paint.typeface = Typeface.DEFAULT
                canvas.drawText(etDoctorAdvice.text?.toString().orEmpty().ifBlank { "Uống thuốc đúng giờ, tái khám theo lịch hẹn." }, left, y, paint)
                y += 80f

                val doctor = etDoctorSignature.text?.toString().orEmpty().ifBlank { tvDoctorName.text.toString() }
                val signCode = "SIG-${prescriptionNo.takeLast(6)}-${SimpleDateFormat("HHmm", Locale.getDefault()).format(Date())}"
                canvas.drawText("Bác sỹ kê đơn: $doctor", 760f, y, paint); y += 30f
                canvas.drawText("Ký số: $signCode", 760f, y, paint); y += 30f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawRect(860f, y, 1120f, y + 100f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawText("ĐÓNG DẤU", 935f, y + 55f, paint)

                document.finishPage(page)

                val bytes = ByteArrayOutputStream().use { bos ->
                    document.writeTo(bos)
                    document.close()
                    bos.toByteArray()
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext null
                    contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                    uri
                } else {
                    val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, fileName)
                    file.outputStream().use { it.write(bytes) }
                    FileProvider.getUriForFile(
                        this@DoctorMainActivity,
                        "${packageName}.fileprovider",
                        file
                    )
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun loadLogoBase64(): String {
        return try {
            val drawable = ContextCompat.getDrawable(this, R.drawable.ic_app_logo) ?: return ""
            val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 128
            val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 128
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }

    private fun generatePrescriptionNo(now: Long): String {
        return "RX-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date(now))
    }

    private fun toVietnameseMoneyWords(amount: Long): String {
        if (amount <= 0L) return "không đồng"
        val units = arrayOf("", " nghìn", " triệu", " tỷ")
        fun readThreeDigits(n: Int): String {
            val hundred = n / 100
            val ten = (n % 100) / 10
            val one = n % 10
            val sb = StringBuilder()
            if (hundred > 0) sb.append("${digitWord(hundred)} trăm")
            if (ten > 1) {
                if (sb.isNotEmpty()) sb.append(" ")
                sb.append("${digitWord(ten)} mươi")
                if (one == 1) sb.append(" mốt")
                else if (one == 5) sb.append(" lăm")
                else if (one > 0) sb.append(" ${digitWord(one)}")
            } else if (ten == 1) {
                if (sb.isNotEmpty()) sb.append(" ")
                sb.append("mười")
                if (one == 5) sb.append(" lăm")
                else if (one > 0) sb.append(" ${digitWord(one)}")
            } else if (one > 0) {
                if (sb.isNotEmpty()) sb.append(" lẻ ")
                sb.append(digitWord(one))
            }
            return sb.toString().trim()
        }

        var value = amount
        var idx = 0
        val parts = mutableListOf<String>()
        while (value > 0 && idx < units.size) {
            val block = (value % 1000).toInt()
            if (block > 0) parts.add("${readThreeDigits(block)}${units[idx]}")
            value /= 1000
            idx++
        }
        return parts.asReversed().joinToString(" ").replace(Regex("\\s+"), " ").trim() + " đồng"
    }

    private fun digitWord(n: Int): String = when (n) {
        0 -> "không"
        1 -> "một"
        2 -> "hai"
        3 -> "ba"
        4 -> "bốn"
        5 -> "năm"
        6 -> "sáu"
        7 -> "bảy"
        8 -> "tám"
        else -> "chín"
    }

    private fun String.escapeHtml(): String {
        return this
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun loadPrescription(prescriptionId: String) {
        FirebaseDatabase.getInstance().reference
            .child("prescriptions")
            .child(currentUid)
            .child(prescriptionId)
            .get()
            .addOnSuccessListener { snapshot ->
                val map = snapshot.value as? Map<*, *> ?: return@addOnSuccessListener
                etPatientName.setText(map["patientName"]?.toString().orEmpty())
                etPatientAge.setText(map["patientAge"]?.toString().orEmpty())
                etPatientPhone.setText(map["patientPhone"]?.toString().orEmpty())
                etPatientAddress.setText(map["patientAddress"]?.toString().orEmpty())
                etDiagnosis.setText(map["diagnosis"]?.toString().orEmpty())
                etDoctorAdvice.setText(map["doctorAdvice"]?.toString().orEmpty())
                doctorVoiceBase64 = map["doctorVoiceBase64"]?.toString().orEmpty()
                doctorVoiceMime = map["doctorVoiceMime"]?.toString().orEmpty().ifBlank { "audio/3gpp" }
                cbFree.isChecked = map["freeApplied"] as? Boolean ?: false
                cbBHYT.isChecked = map["insuranceApplied"] as? Boolean ?: false
                currentPrescriptionNo = map["prescriptionNo"]?.toString().orEmpty()
                val gender = map["patientGender"]?.toString().orEmpty().ifBlank { "Nam" }
                actvGender.setText(gender, false)
                val doctorName = map["doctorName"]?.toString().orEmpty()
                if (doctorName.isNotBlank()) etDoctorSignature.setText(doctorName)

                containerMedicineRows.removeAllViews()
                val meds = (map["medicines"] as? List<*>)?.mapNotNull { m ->
                    val mm = m as? Map<*, *> ?: return@mapNotNull null
                    DoctorMedicineLine(
                        name = mm["name"]?.toString().orEmpty(),
                        timesPerDay = mm["timesPerDay"]?.toString()?.toIntOrNull() ?: 2,
                        dosePerTime = mm["dosePerTime"]?.toString().orEmpty().ifBlank { "1" },
                        unit = mm["unit"]?.toString().orEmpty().ifBlank { "viên" },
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
                if (meds.isEmpty()) addMedicineRow() else meds.forEach { addMedicineRow(it) }
                UiNotifier.info(findViewById(android.R.id.content), "Đã nạp đơn để chỉnh sửa.")
            }
            .addOnFailureListener { e ->
                UiNotifier.error(findViewById(android.R.id.content), "Không nạp được đơn: ${e.message}")
                if (containerMedicineRows.childCount == 0) addMedicineRow()
            }
    }

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingDoctorVoice()
        } else {
            UiNotifier.error(findViewById(android.R.id.content), "Cần quyền micro để ghi âm lời dặn.")
        }
    }

    companion object {
        const val EXTRA_PRESCRIPTION_ID = "extra_prescription_id"
    }
}

