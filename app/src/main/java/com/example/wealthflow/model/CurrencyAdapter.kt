package com.example.wealthflow.model

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.wealthflow.R

class CurrencyAdapter(private val currencies: List<String>, private val onCurrencySelected: (String) -> Unit) :
    RecyclerView.Adapter<CurrencyAdapter.CurrencyViewHolder>() {

    private var selectedPosition = -1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CurrencyViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_currency, parent, false)
        return CurrencyViewHolder(view)
    }

    override fun onBindViewHolder(holder: CurrencyViewHolder, position: Int) {
        val currency = currencies[position]
        holder.bind(currency, position)
    }

    override fun getItemCount(): Int = currencies.size

    inner class CurrencyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val currencyTextView: TextView = itemView.findViewById(R.id.currencyTextView)

        fun bind(currency: String, position: Int) {
            currencyTextView.text = currency
            itemView.setBackgroundColor(
                if (position == selectedPosition) Color.parseColor("#0066FF")
                else Color.TRANSPARENT
            )

            itemView.setOnClickListener {
                selectedPosition = position
                notifyDataSetChanged()
                onCurrencySelected(currency)
            }
        }
    }
}
