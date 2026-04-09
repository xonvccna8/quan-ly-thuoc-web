package com.appyte.medicine.ui.list

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.util.DateUtils
import com.google.android.material.card.MaterialCardView

class MedicineAdapter(
    private val onItemClick: (Medicine) -> Unit
) : ListAdapter<Medicine, MedicineAdapter.MedicineViewHolder>(MedicineDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicineViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_medicine, parent, false)
        return MedicineViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedicineViewHolder, position: Int) {
        val medicine = getItem(position)
        holder.bind(medicine)

        // Item animation
        holder.itemView.alpha = 0f
        holder.itemView.animate()
            .alpha(1f)
            .setDuration(300)
            .setStartDelay((position * 50).toLong())
            .start()
    }

    inner class MedicineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val card: MaterialCardView = itemView.findViewById(R.id.cardMedicine)
        private val ivCategory: ImageView = itemView.findViewById(R.id.ivCategory)
        private val tvName: TextView = itemView.findViewById(R.id.tvMedicineName)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvExpiryDate: TextView = itemView.findViewById(R.id.tvExpiryDate)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        private val statusIndicator: View = itemView.findViewById(R.id.statusIndicator)

        fun bind(medicine: Medicine) {
            tvName.text = medicine.name
            tvCategory.text = medicine.category
            tvExpiryDate.text = "HSD: ${DateUtils.formatDate(medicine.expiryDate)}"
            tvQuantity.text = "${medicine.quantity} ${medicine.unit}"
            tvStatus.text = DateUtils.getExpiryStatusText(medicine.expiryDate)

            val context = itemView.context

            // Set status colors
            when {
                DateUtils.isExpired(medicine.expiryDate) -> {
                    tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_expired))
                    statusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_expired))
                    card.strokeColor = ContextCompat.getColor(context, R.color.status_expired_light)
                }
                DateUtils.isExpiringSoon(medicine.expiryDate) -> {
                    tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_warning))
                    statusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_warning))
                    card.strokeColor = ContextCompat.getColor(context, R.color.status_warning_light)
                }
                else -> {
                    tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_valid))
                    statusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_valid))
                    card.strokeColor = ContextCompat.getColor(context, R.color.status_valid_light)
                }
            }

            // Set category icon
            val iconRes = when (medicine.category) {
                Medicine.CATEGORY_TABLET -> R.drawable.ic_tablet
                Medicine.CATEGORY_CAPSULE -> R.drawable.ic_capsule
                Medicine.CATEGORY_LIQUID -> R.drawable.ic_liquid
                Medicine.CATEGORY_INJECTION -> R.drawable.ic_injection
                Medicine.CATEGORY_CREAM -> R.drawable.ic_cream
                else -> R.drawable.ic_medicine_default
            }
            ivCategory.setImageResource(iconRes)

            card.setOnClickListener { onItemClick(medicine) }
        }
    }

    class MedicineDiffCallback : DiffUtil.ItemCallback<Medicine>() {
        override fun areItemsTheSame(oldItem: Medicine, newItem: Medicine): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Medicine, newItem: Medicine): Boolean {
            return oldItem == newItem
        }
    }
}
