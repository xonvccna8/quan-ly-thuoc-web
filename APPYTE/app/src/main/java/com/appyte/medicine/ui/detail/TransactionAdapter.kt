package com.appyte.medicine.ui.detail

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.appyte.medicine.R
import com.appyte.medicine.data.StockTransaction
import com.appyte.medicine.util.DateUtils

class TransactionAdapter : ListAdapter<StockTransaction, TransactionAdapter.ViewHolder>(DiffCallback()) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvIcon: TextView = view.findViewById(R.id.tvTransactionIcon)
        val tvType: TextView = view.findViewById(R.id.tvTransactionType)
        val tvNote: TextView = view.findViewById(R.id.tvTransactionNote)
        val tvQuantity: TextView = view.findViewById(R.id.tvTransactionQuantity)
        val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val transaction = getItem(position)

        val isImport = transaction.type == StockTransaction.TYPE_IMPORT

        holder.tvIcon.text = if (isImport) "📥" else "📤"
        holder.tvType.text = StockTransaction.getTypeName(transaction.type)

        val noteText = if (transaction.source.isNotEmpty()) {
            transaction.source + if (transaction.note.isNotEmpty()) " - ${transaction.note}" else ""
        } else {
            transaction.note.ifEmpty { "Không có ghi chú" }
        }
        holder.tvNote.text = noteText

        val sign = if (isImport) "+" else "-"
        holder.tvQuantity.text = "$sign${transaction.quantity}"
        holder.tvQuantity.setTextColor(
            holder.itemView.context.getColor(
                if (isImport) R.color.status_valid else R.color.status_expired
            )
        )

        holder.tvDate.text = DateUtils.formatDate(transaction.createdAt)
    }

    class DiffCallback : DiffUtil.ItemCallback<StockTransaction>() {
        override fun areItemsTheSame(oldItem: StockTransaction, newItem: StockTransaction): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: StockTransaction, newItem: StockTransaction): Boolean {
            return oldItem == newItem
        }
    }
}
