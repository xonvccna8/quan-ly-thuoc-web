package com.appyte.medicine.ui.patient

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorPrescription
import com.appyte.medicine.ui.doctor.PatientRecoveryStatus
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PatientPrescriptionItem(
    val doctorUid: String,
    val prescription: DoctorPrescription
)

class PatientPrescriptionAdapter(
    private val onSpeak: (PatientPrescriptionItem) -> Unit,
    private val onImproved: (PatientPrescriptionItem) -> Unit,
    private val onNotImproved: (PatientPrescriptionItem) -> Unit
) : RecyclerView.Adapter<PatientPrescriptionAdapter.VH>() {

    private val items = mutableListOf<PatientPrescriptionItem>()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun submitList(data: List<PatientPrescriptionItem>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_patient_prescription, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle = itemView.findViewById<TextView>(R.id.tvPatientRxTitle)
        private val tvSub = itemView.findViewById<TextView>(R.id.tvPatientRxSub)
        private val tvRecovery = itemView.findViewById<TextView>(R.id.tvPatientRecovery)
        private val btnSpeak = itemView.findViewById<MaterialButton>(R.id.btnPatientSpeak)
        private val btnImproved = itemView.findViewById<MaterialButton>(R.id.btnPatientImproved)
        private val btnNotImproved = itemView.findViewById<MaterialButton>(R.id.btnPatientNotImproved)

        fun bind(item: PatientPrescriptionItem) {
            val p = item.prescription
            tvTitle.text = "Đơn ${p.prescriptionNo.ifBlank { p.id.takeLast(6) }} - BS: ${p.doctorName}"
            val ts = if (p.updatedAt > 0L) p.updatedAt else p.createdAt
            tvSub.text = "Cập nhật: ${dateFormat.format(Date(ts))} • ${p.medicines.size} thuốc"
            tvRecovery.text = when (p.patientRecoveryStatus) {
                PatientRecoveryStatus.IMPROVED -> "Tình trạng: ĐÃ ĐỠ"
                PatientRecoveryStatus.NOT_IMPROVED -> "Tình trạng: CHƯA ĐỠ"
                else -> "Tình trạng: CHƯA PHẢN HỒI"
            }
            btnSpeak.setOnClickListener { onSpeak(item) }
            btnImproved.setOnClickListener { onImproved(item) }
            btnNotImproved.setOnClickListener { onNotImproved(item) }
        }
    }
}

