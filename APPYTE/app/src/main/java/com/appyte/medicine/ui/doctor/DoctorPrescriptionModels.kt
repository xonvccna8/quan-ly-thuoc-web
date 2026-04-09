package com.appyte.medicine.ui.doctor

object PrescriptionStatus {
    const val DRAFT = "DRAFT"
    const val SENT = "SENT"
    const val PROCESSING = "PROCESSING"
    const val DISPENSED = "DISPENSED"
}

object PatientRecoveryStatus {
    const val UNKNOWN = "UNKNOWN"
    const val IMPROVED = "IMPROVED"
    const val NOT_IMPROVED = "NOT_IMPROVED"
}

data class DoctorMedicineLine(
    val name: String = "",
    val timesPerDay: Int = 2,
    val dosePerTime: String = "1",
    val unit: String = "vien",
    val unitPrice: Long = 0L,
    val treatmentDays: Int = 3,
    val lineTotal: Long = 0L,
    val morning: Boolean = true,
    val noon: Boolean = false,
    val afternoon: Boolean = true,
    val night: Boolean = false,
    val note: String = "Uong sau an"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "timesPerDay" to timesPerDay,
        "dosePerTime" to dosePerTime,
        "unit" to unit,
        "unitPrice" to unitPrice,
        "treatmentDays" to treatmentDays,
        "lineTotal" to lineTotal,
        "morning" to morning,
        "noon" to noon,
        "afternoon" to afternoon,
        "night" to night,
        "note" to note
    )
}

data class DoctorPrescription(
    val id: String = "",
    val prescriptionNo: String = "",
    val patientName: String = "",
    val patientUid: String = "",
    val patientAge: String = "",
    val patientGender: String = "Nam",
    val patientPhone: String = "",
    val patientEmail: String = "",
    val patientAddress: String = "",
    val diagnosis: String = "",
    val doctorAdvice: String = "",
    val doctorVoiceBase64: String = "",
    val doctorVoiceMime: String = "audio/3gpp",
    val doctorName: String = "",
    val totalAmount: Long = 0L,
    val insuranceApplied: Boolean = false,
    val freeApplied: Boolean = false,
    val patientPayAmount: Long = 0L,
    val patientPayInWords: String = "",
    val patientRecoveryStatus: String = PatientRecoveryStatus.UNKNOWN,
    val patientFeedbackAt: Long = 0L,
    val status: String = PrescriptionStatus.SENT,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val medicines: List<DoctorMedicineLine> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "prescriptionNo" to prescriptionNo,
        "patientName" to patientName,
        "patientUid" to patientUid,
        "patientAge" to patientAge,
        "patientGender" to patientGender,
        "patientPhone" to patientPhone,
        "patientEmail" to patientEmail,
        "patientAddress" to patientAddress,
        "diagnosis" to diagnosis,
        "doctorAdvice" to doctorAdvice,
        "doctorVoiceBase64" to doctorVoiceBase64,
        "doctorVoiceMime" to doctorVoiceMime,
        "doctorName" to doctorName,
        "totalAmount" to totalAmount,
        "insuranceApplied" to insuranceApplied,
        "freeApplied" to freeApplied,
        "patientPayAmount" to patientPayAmount,
        "patientPayInWords" to patientPayInWords,
        "patientRecoveryStatus" to patientRecoveryStatus,
        "patientFeedbackAt" to patientFeedbackAt,
        "status" to status,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "medicines" to medicines.map { it.toMap() }
    )
}

