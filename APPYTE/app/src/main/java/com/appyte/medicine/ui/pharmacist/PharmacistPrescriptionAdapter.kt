package com.appyte.medicine.ui.pharmacist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorPrescription
import com.appyte.medicine.ui.doctor.PrescriptionStatus
import com.google.android.material.button.MaterialButton

data class PharmacistPrescriptionItem(
    val doctorUid: String,
    val prescription: DoctorPrescription
)

class PharmacistPrescriptionAdapter(
    private val onAction: (PharmacistPrescriptionItem) -> Unit,
    private val onOpenDetail: (PharmacistPrescriptionItem) -> Unit
) : RecyclerView.Adapter<PharmacistPrescriptionAdapter.VH>() {

    private val items = mutableListOf<PharmacistPrescriptionItem>()

    fun submitList(data: List<PharmacistPrescriptionItem>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_pharmacist_prescription, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle = itemView.findViewById<TextView>(R.id.tvRxTitle)
        private val tvSub = itemView.findViewById<TextView>(R.id.tvRxSub)
        private val tvStatus = itemView.findViewById<TextView>(R.id.tvRxStatus)
        private val btnAction = itemView.findViewById<MaterialButton>(R.id.btnRxAction)
        private val btnDetail = itemView.findViewById<MaterialButton>(R.id.btnRxDetail)

        fun bind(item: PharmacistPrescriptionItem) {
            val p = item.prescription
            tvTitle.text = "${p.patientName} • BS: ${p.doctorName}"
            tvSub.text = "${p.patientGender}, ${p.patientAge} tuoi • ${p.medicines.size} thuoc"
            tvStatus.text = when (p.status) {
                PrescriptionStatus.DRAFT -> "NHÁP"
                PrescriptionStatus.PROCESSING -> "ĐANG XỬ LÝ"
                PrescriptionStatus.DISPENSED -> "DÃ PHÁT"
                else -> "CHO PHÁT"
            }
            val (enabled, actionText) = when (p.status) {
                PrescriptionStatus.SENT -> true to "Nhận xử lý"
                PrescriptionStatus.PROCESSING -> true to "Xác nhận phát"
                PrescriptionStatus.DISPENSED -> false to "Đã phát"
                else -> false to "Đơn nháp"
            }
            btnAction.isEnabled = enabled
            btnAction.text = actionText
            btnAction.setOnClickListener { if (enabled) onAction(item) }
            btnDetail.setOnClickListener { onOpenDetail(item) }
        }
    }
}

