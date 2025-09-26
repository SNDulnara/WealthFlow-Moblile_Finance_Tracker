package com.example.wealthflow.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.wealthflow.R
import com.example.wealthflow.model.IncomeModel

class IncomeAdapter(
    private val incomeList: MutableList<IncomeModel>,
    private val onItemLongClick: (IncomeModel) -> Unit
) : RecyclerView.Adapter<IncomeAdapter.IncomeViewHolder>() {

    inner class IncomeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvIncomeTitle)
        val tvAmount: TextView = view.findViewById(R.id.tvIncomeAmount)
        val tvDate: TextView = view.findViewById(R.id.tvIncomeDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IncomeViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_income, parent, false)
        return IncomeViewHolder(view)
    }

    override fun onBindViewHolder(holder: IncomeViewHolder, position: Int) {
        val income = incomeList[position]

        holder.tvTitle.text = income.title
        holder.tvAmount.text = "Rs. %.2f".format(income.amount)
        holder.tvDate.text = income.date


        holder.itemView.setOnLongClickListener {
            onItemLongClick(income)
            true
        }
    }

    override fun getItemCount(): Int = incomeList.size


}
