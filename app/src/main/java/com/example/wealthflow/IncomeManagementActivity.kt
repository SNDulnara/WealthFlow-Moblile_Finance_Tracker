package com.example.wealthflow

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.wealthflow.adapter.IncomeAdapter
import com.example.wealthflow.model.IncomeModel
import java.io.*
import java.util.*

class IncomeManagementActivity : AppCompatActivity() {

    private lateinit var etIncomeTitle: EditText
    private lateinit var etIncomeAmount: EditText
    private lateinit var btnSelectIncomeDate: TextView
    private lateinit var btnSaveIncome: Button
    private lateinit var btnExportIncome: Button
    private lateinit var btnImportIncome: Button
    private lateinit var recyclerViewIncome: RecyclerView
    private lateinit var tvIncomeTotalAmount: TextView

    private lateinit var incomeAdapter: IncomeAdapter
    private val incomeList = mutableListOf<IncomeModel>()

    private var selectedIncomeDate: String = ""
    private var selectedEditId: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_income_management)

        etIncomeTitle = findViewById(R.id.et_income_title)
        etIncomeAmount = findViewById(R.id.et_income_amount)
        btnSelectIncomeDate = findViewById(R.id.tv_income_date)
        btnSaveIncome = findViewById(R.id.btn_save_income)
        btnExportIncome = findViewById(R.id.btn_export_income)
        btnImportIncome = findViewById(R.id.btn_import_income)
        recyclerViewIncome = findViewById(R.id.recycler_income)
        tvIncomeTotalAmount = findViewById(R.id.tv_total_income)

        loadIncome()

        recyclerViewIncome.layoutManager = LinearLayoutManager(this)
        incomeAdapter = IncomeAdapter(
            incomeList,
            onItemLongClick = { income -> showEditDeleteDialog(income) }
        )
        recyclerViewIncome.adapter = incomeAdapter

        btnSelectIncomeDate.setOnClickListener {
            showIncomeDatePicker()
        }

        btnSaveIncome.setOnClickListener {
            saveIncome()
        }

        btnExportIncome.setOnClickListener {
            exportIncome()
        }

        btnImportIncome.setOnClickListener {
            importIncome()
        }
    }

    private fun saveIncome() {
        val title = etIncomeTitle.text.toString().trim()
        val amountText = etIncomeAmount.text.toString().trim()

        if (title.isEmpty() || amountText.isEmpty() || selectedIncomeDate.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (amountText.length > 7) {
            Toast.makeText(this, "Amount too large", Toast.LENGTH_SHORT).show()
            return
        }

        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedEditId != null) {
            // Update
            val income = incomeList.find { it.id == selectedEditId }
            if (income != null) {
                income.title = title
                income.amount = amount
                income.date = selectedIncomeDate
                selectedEditId = null
                Toast.makeText(this, "Income updated", Toast.LENGTH_SHORT).show()
            }
        } else {

            val income = IncomeModel(
                id = System.currentTimeMillis(),
                title = title,
                amount = amount,
                date = selectedIncomeDate
            )
            incomeList.add(income)
            Toast.makeText(this, "Income saved", Toast.LENGTH_SHORT).show()
        }

        incomeAdapter.notifyDataSetChanged()
        saveIncomeToInternalStorage()
        updateIncomeTotalAmount()
        clearInputs()
    }

    private fun updateIncomeTotalAmount() {
        val total = incomeList.sumOf { it.amount }
        tvIncomeTotalAmount.text = "Total Income: Rs. %.2f".format(total)


        saveTotalIncomeToInternalStorage(total)
    }

    private fun saveTotalIncomeToInternalStorage(totalIncome: Double) {
        try {
            val totalIncomeText = "Total Income: Rs. %.2f".format(totalIncome)
            openFileOutput("total_income.txt", Context.MODE_PRIVATE).use {
                it.write(totalIncomeText.toByteArray())
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun saveIncomeToInternalStorage() {
        try {
            val data = incomeList.joinToString(";") {
                "${it.id},${it.title},${it.amount},${it.date}"
            }
            openFileOutput("income.txt", Context.MODE_PRIVATE).use {
                it.write(data.toByteArray())
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun loadIncome() {
        try {
            val data = openFileInput("income.txt").bufferedReader().use { it.readText() }
            if (data.isNotEmpty()) {
                incomeList.clear()
                data.split(";").forEach {
                    val parts = it.split(",")
                    if (parts.size == 4) {
                        val income = IncomeModel(
                            id = parts[0].toLong(),
                            title = parts[1],
                            amount = parts[2].toDouble(),
                            date = parts[3]
                        )
                        incomeList.add(income)
                    }
                }
                updateIncomeTotalAmount()
            }
        } catch (e: IOException) {

        }
    }

    private fun exportIncome() {
        try {
            val file = File(filesDir, "income_export.txt")
            val data = incomeList.joinToString(";") {
                "${it.id},${it.title},${it.amount},${it.date}"
            }
            file.writeText(data)
            Toast.makeText(this, "Exported to income_export.txt", Toast.LENGTH_SHORT).show()
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun importIncome() {
        try {
            val file = File(filesDir, "income_export.txt")
            if (!file.exists()) {
                Toast.makeText(this, "No export file found", Toast.LENGTH_SHORT).show()
                return
            }

            val data = file.readText()
            if (data.isNotEmpty()) {
                incomeList.clear()
                data.split(";").forEach {
                    val parts = it.split(",")
                    if (parts.size == 4) {
                        val income = IncomeModel(
                            id = parts[0].toLong(),
                            title = parts[1],
                            amount = parts[2].toDouble(),
                            date = parts[3]
                        )
                        incomeList.add(income)
                    }
                }
                incomeAdapter.notifyDataSetChanged()
                saveIncomeToInternalStorage()
                updateIncomeTotalAmount()
                Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "Import failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showEditDeleteDialog(income: IncomeModel) {
        val options = arrayOf("Edit", "Delete")
        AlertDialog.Builder(this)
            .setTitle("Select Action")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> populateForEdit(income)
                    1 -> confirmDelete(income)
                }
            }
            .show()
    }

    private fun populateForEdit(income: IncomeModel) {
        etIncomeTitle.setText(income.title)
        etIncomeAmount.setText(income.amount.toString())
        selectedIncomeDate = income.date
        btnSelectIncomeDate.text = selectedIncomeDate
        selectedEditId = income.id
    }

    private fun confirmDelete(income: IncomeModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete Entry")
            .setMessage("Are you sure you want to delete this income?")
            .setPositiveButton("Yes") { _, _ ->
                incomeList.remove(income)
                incomeAdapter.notifyDataSetChanged()
                saveIncomeToInternalStorage()
                updateIncomeTotalAmount()
                Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun showIncomeDatePicker() {
        val now = Calendar.getInstance()
        val dpd = DatePickerDialog(this, { _, year, month, dayOfMonth ->
            val selected = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }
            if (selected.after(Calendar.getInstance())) {
                showFutureIncomeDateError()
            } else {
                selectedIncomeDate = "$dayOfMonth/${month + 1}/$year"
                btnSelectIncomeDate.text = selectedIncomeDate
            }
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))
        dpd.show()
    }

    private fun showFutureIncomeDateError() {
        AlertDialog.Builder(this)
            .setTitle("Invalid Date")
            .setMessage("Future dates are not allowed.")
            .setPositiveButton("Try Again") { _, _ -> showIncomeDatePicker() }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun clearInputs() {
        etIncomeTitle.text.clear()
        etIncomeAmount.text.clear()
        btnSelectIncomeDate.text = "Select Date"
        selectedIncomeDate = ""
        selectedEditId = null
    }
}
