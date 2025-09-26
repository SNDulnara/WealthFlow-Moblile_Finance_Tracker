package com.example.wealthflow

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.wealthflow.model.TransactionModel
import com.example.wealthflow.adapter.TransactionAdapter
import java.util.*

class TransactionManagementActivity : AppCompatActivity() {

    private lateinit var etItemName: EditText
    private lateinit var etAmount: EditText
    private lateinit var spinnerCategory: Spinner
    private lateinit var btnSelectDate: Button
    private lateinit var btnSave: Button
    private lateinit var btnExport: Button
    private lateinit var btnImport: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvTotalAmount: TextView

    private lateinit var transactionAdapter: TransactionAdapter
    private val transactions = mutableListOf<TransactionModel>()

    private var selectedDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_transaction_management)

        // Initialize UI elements
        etItemName = findViewById(R.id.etItemName)
        etAmount = findViewById(R.id.etAmount)
        spinnerCategory = findViewById(R.id.spinnerCategory)
        btnSelectDate = findViewById(R.id.btnSelectDate)
        btnSave = findViewById(R.id.btnSaveTransaction)
        btnExport = findViewById(R.id.btnExport)
        btnImport = findViewById(R.id.btnImport)
        recyclerView = findViewById(R.id.recyclerViewTransactions)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)

        loadTransactions()

        recyclerView.layoutManager = LinearLayoutManager(this)
        transactionAdapter = TransactionAdapter(
            transactions,
            deleteTransaction = { transaction -> showDeleteConfirmation(transaction) },
            editTransaction = { transaction -> editTransaction(transaction) }
        )
        recyclerView.adapter = transactionAdapter

        val categories = arrayOf("Electricity", "Loan", "Rental", "Groceries", "Entertainment", "Sanitary", "Other")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
        spinnerCategory.adapter = adapter

        btnSelectDate.setOnClickListener {
            showDatePicker()
        }

        btnSave.setOnClickListener {
            saveTransaction()
        }

        btnExport.setOnClickListener {
            exportTransactions()
        }

        btnImport.setOnClickListener {
            importTransactions()
        }
    }

    private fun saveTransaction() {
        val itemName = etItemName.text.toString().trim()
        val amountText = etAmount.text.toString().trim()
        val category = spinnerCategory.selectedItem.toString().trim()

        if (itemName.isEmpty() || amountText.isEmpty() || category.isEmpty() || selectedDate.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (amountText.length > 7) {
            Toast.makeText(this, "Amount can't exceed 7 digits", Toast.LENGTH_SHORT).show()
            return
        }

        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "Enter valid amount", Toast.LENGTH_SHORT).show()
            return
        }

        val transaction = TransactionModel(category, itemName, amount, selectedDate)
        transactions.add(transaction)



        saveTransactionsToInternalStorage()
        transactionAdapter.notifyDataSetChanged()

        updateTotalAmount()

        clearInputs()
        Toast.makeText(this, "Transaction Saved", Toast.LENGTH_SHORT).show()


        val intent = Intent("com.example.wealthflow.TRANSACTION_UPDATED")
        sendBroadcast(intent)
    }

    private fun updateTotalAmount() {

        val totalAmount = transactions.sumOf { it.amount }


        tvTotalAmount.text = "Total: Rs. %.2f".format(totalAmount)


        saveTotalExpenseToInternalStorage(totalAmount)
    }

    private fun saveTotalExpenseToInternalStorage(totalAmount: Double) {
        try {
            openFileOutput("total_expense.txt", Context.MODE_PRIVATE).use {
                it.write("Total Expense: Rs. %.2f".format(totalAmount).toByteArray())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveTransactionsToInternalStorage() {
        try {
            val transactionsJson = transactions.joinToString(separator = ";") {
                "${it.category},${it.itemName},${it.amount},${it.date}"
            }
            openFileOutput("transactions.txt", Context.MODE_PRIVATE).use {
                it.write(transactionsJson.toByteArray())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadTransactions() {
        try {
            val transactionsJson = openFileInput("transactions.txt").bufferedReader().use { it.readText() }
            if (transactionsJson.isNotEmpty()) {
                transactions.clear()
                transactionsJson.split(";").forEach {
                    val parts = it.split(",")
                    if (parts.size == 4) {
                        transactions.add(TransactionModel(parts[0], parts[1], parts[2].toDouble(), parts[3]))
                    }
                }
                updateTotalAmount()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun clearInputs() {
        etItemName.text.clear()
        etAmount.text.clear()
        spinnerCategory.setSelection(0)
        btnSelectDate.text = "Select Date"
        selectedDate = ""
        btnSave.text = "Save"
        btnSave.setOnClickListener { saveTransaction() }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val pickedCalendar = Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay)
            }

            if (pickedCalendar.after(Calendar.getInstance())) {
                showFutureDateError()
            } else {
                selectedDate = "$selectedYear-${selectedMonth + 1}-$selectedDay"
                btnSelectDate.text = selectedDate
            }
        }, year, month, day)

        datePickerDialog.show()
    }

    private fun showFutureDateError() {
        AlertDialog.Builder(this)
            .setTitle("Invalid Date")
            .setMessage("You cannot select a future date.")
            .setPositiveButton("Try Again") { dialog, _ ->
                dialog.dismiss()
                showDatePicker()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showDeleteConfirmation(transaction: TransactionModel) {
        AlertDialog.Builder(this)
            .setTitle("Confirm Delete")
            .setMessage("Are you sure you want to delete this transaction?")
            .setPositiveButton("Yes") { _, _ ->
                deleteTransaction(transaction)
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun deleteTransaction(transaction: TransactionModel) {
        transactions.remove(transaction)
        saveTransactionsToInternalStorage()
        updateTotalAmount()
        transactionAdapter.notifyDataSetChanged()
        Toast.makeText(this, "Transaction Deleted", Toast.LENGTH_SHORT).show()


        val intent = Intent("com.example.wealthflow.TRANSACTION_UPDATED")
        sendBroadcast(intent)
    }

    private fun editTransaction(transaction: TransactionModel) {
        etItemName.setText(transaction.itemName)
        etAmount.setText(transaction.amount.toString())
        val categoryPosition = (spinnerCategory.adapter as ArrayAdapter<String>).getPosition(transaction.category)
        spinnerCategory.setSelection(categoryPosition)

        selectedDate = transaction.date
        btnSelectDate.text = selectedDate

        btnSave.text = "Update"
        btnSave.setOnClickListener {
            updateTransaction(transaction)
        }
    }

    private fun updateTransaction(transaction: TransactionModel) {
        val itemName = etItemName.text.toString().trim()
        val amountText = etAmount.text.toString().trim()
        val category = spinnerCategory.selectedItem.toString().trim()

        if (itemName.isEmpty() || amountText.isEmpty() || category.isEmpty() || selectedDate.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (amountText.length > 7) {
            Toast.makeText(this, "Amount can't exceed 7 digits", Toast.LENGTH_SHORT).show()
            return
        }

        var amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "Enter valid amount", Toast.LENGTH_SHORT).show()
            return
        }

        transaction.itemName = itemName
        transaction.amount = amount
        transaction.category = category
        transaction.date = selectedDate

        saveTransactionsToInternalStorage()
        updateTotalAmount()
        transactionAdapter.notifyDataSetChanged()

        clearInputs()
        Toast.makeText(this, "Transaction Updated", Toast.LENGTH_SHORT).show()


        val intent = Intent("com.example.wealthflow.TRANSACTION_UPDATED")
        sendBroadcast(intent)
    }

    private fun exportTransactions() {
        try {
            val exportFileName = "exported_transactions.txt"
            val dataToExport = transactions.joinToString(separator = ";") {
                "${it.category},${it.itemName},${it.amount},${it.date}"
            }
            openFileOutput(exportFileName, Context.MODE_PRIVATE).use {
                it.write(dataToExport.toByteArray())
            }
            Toast.makeText(this, "Exported to $exportFileName", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun importTransactions() {
        try {
            val importFileName = "exported_transactions.txt"
            val data = openFileInput(importFileName).bufferedReader().use { it.readText() }

            if (data.isNotEmpty()) {
                val importedList = data.split(";").mapNotNull {
                    val parts = it.split(",")
                    if (parts.size == 4) {
                        try {
                            TransactionModel(parts[0], parts[1], parts[2].toDouble(), parts[3])
                        } catch (e: Exception) {
                            null
                        }
                    } else null
                }

                transactions.clear()
                transactions.addAll(importedList)
                saveTransactionsToInternalStorage()
                updateTotalAmount()
                transactionAdapter.notifyDataSetChanged()

                Toast.makeText(this, "Import Successful", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No data to import", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Import failed", Toast.LENGTH_SHORT).show()
        }
    }
}
