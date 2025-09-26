package com.example.wealthflow.model
import java.io.Serializable

data class TransactionModel(
    var category: String,
    var itemName: String,
    var amount: Double,
    var date: String
) : Serializable


