package com.example.wealthflow.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.wealthflow.R
import com.example.wealthflow.model.TransactionModel

class TransactionAdapter(
    private val transactions: MutableList<TransactionModel>,
    private val deleteTransaction: ((TransactionModel) -> Unit)? = null,
    private val editTransaction: ((TransactionModel) -> Unit)? = null,
    private val onLongPress: ((TransactionModel) -> Unit)? = null,
    private val showDeleteIcon: Boolean = true
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    private var onItemClickListener: ((TransactionModel) -> Unit)? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]
        holder.bind(transaction)
    }

    override fun getItemCount() = transactions.size

    inner class TransactionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val category: TextView = view.findViewById(R.id.tvCategory)
        private val itemName: TextView = view.findViewById(R.id.tvItemName)
        private val amount: TextView = view.findViewById(R.id.tvAmount)
        private val date: TextView = view.findViewById(R.id.tvDate)
        private val deleteButton: ImageView = view.findViewById(R.id.ivDelete)

        fun bind(transaction: TransactionModel) {
            category.text = transaction.category
            itemName.text = transaction.itemName
            amount.text = "Rs. ${transaction.amount}"
            date.text = transaction.date

            deleteButton.visibility = if (showDeleteIcon) View.VISIBLE else View.GONE

            deleteButton.setOnClickListener {
                deleteTransaction?.invoke(transaction)
            }

            itemView.setOnClickListener {
                onItemClickListener?.invoke(transaction)
            }

            itemView.setOnLongClickListener {
                editTransaction?.invoke(transaction)
                onLongPress?.invoke(transaction)
                true
            }
        }
    }


}
