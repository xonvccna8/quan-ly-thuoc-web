package com.appyte.medicine.ui.doctor

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DoctorHistoryAdapter(
    private val onEdit: (DoctorPrescription) -> Unit,
    private val onResend: (DoctorPrescription) -> Unit
) : RecyclerView.Adapter<DoctorHistoryAdapter.VH>() {

    private val items = mutableListOf<DoctorPrescription>()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun submitList(data: List<DoctorPrescription>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_doctor_history, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvPatient = itemView.findViewById<TextView>(R.id.tvHistoryPatient)
        private val tvInfo = itemView.findViewById<TextView>(R.id.tvHistoryInfo)
        private val tvDate = itemView.findViewById<TextView>(R.id.tvHistoryDate)
        private val btnEdit = itemView.findViewById<MaterialButton>(R.id.btnHistoryEdit)
        private val btnResend = itemView.findViewById<MaterialButton>(R.id.btnHistoryResend)

        fun bind(item: DoctorPrescription) {
            tvPatient.text = item.patientName
            val statusLabel = when (item.status) {
                PrescriptionStatus.DRAFT -> "NHÁP"
                PrescriptionStatus.DISPENSED -> "DÃ PHÁT"
                else -> "DÃ GỬI"
            }
            val recoveryLabel = when (item.patientRecoveryStatus) {
                PatientRecoveryStatus.IMPROVED -> "Bệnh nhân: ĐÃ ĐỠ"
                PatientRecoveryStatus.NOT_IMPROVED -> "Bệnh nhân: CHƯA ĐỠ"
                else -> "Bệnh nhân: CHƯA PHẢN HỒI"
            }
            tvInfo.text = "${item.patientGender}, ${item.patientAge} tuoi • ${item.medicines.size} thuoc • $statusLabel • $recoveryLabel"
            val ts = if (item.updatedAt > 0L) item.updatedAt else item.createdAt
            tvDate.text = "Cap nhat: ${dateFormat.format(Date(ts))}"
            btnEdit.setOnClickListener { onEdit(item) }
            btnResend.setOnClickListener { onResend(item) }
        }
    }
}

