package com.example.wealthflow

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.wealthflow.adapter.TransactionAdapter
import com.example.wealthflow.model.TransactionModel
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import java.io.FileOutputStream
import java.io.IOException
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.formatter.ValueFormatter




class MainActivity : AppCompatActivity() {

    private lateinit var totalBudgetText: TextView
    private lateinit var totalIncomeText: TextView
    private lateinit var totalExpenseText: TextView
    private lateinit var budgetProgressBar: ProgressBar
    private lateinit var budgetRemainingText: TextView
    private lateinit var recentTransactionRecycler: RecyclerView
    private lateinit var transactionAdapter: TransactionAdapter
    private val transactionList = mutableListOf<TransactionModel>()
    private val allTransactionData = mutableListOf<String>()
    private val notifiedThresholds = mutableSetOf<Int>()
    private lateinit var chartPlaceholder: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        totalBudgetText = findViewById(R.id.totalBudgetText)
        totalIncomeText = findViewById(R.id.totalIncomeText)
        totalExpenseText = findViewById(R.id.totalExpenseText)
        budgetProgressBar = findViewById(R.id.budgetProgressBar)
        budgetRemainingText = findViewById(R.id.budgetRemainingText)
        recentTransactionRecycler = findViewById(R.id.recentTransactionRecycler)
        chartPlaceholder = findViewById(R.id.chartPlaceholder)

        val menuIcon: ImageView = findViewById(R.id.menuIcon)
        val userProfileIcon: ImageView = findViewById(R.id.userProfileIcon)

        menuIcon.setOnClickListener {
            val popupMenu = PopupMenu(this, menuIcon)
            menuInflater.inflate(R.menu.main_menu, popupMenu.menu)
            popupMenu.setOnMenuItemClickListener { item: MenuItem ->
                when (item.itemId) {
                    R.id.menu_transactions -> {
                        startActivity(Intent(this, TransactionManagementActivity::class.java)); true
                    }
                    R.id.menu_budget -> {
                        startActivity(Intent(this, BudgetSetupActivity::class.java)); true
                    }
                    R.id.menu_calculator -> {
                        startActivity(Intent(this, CalculatorActivity::class.java)); true
                    }
                    R.id.menu_income -> {
                        startActivity(Intent(this, IncomeManagementActivity::class.java)); true
                    }
                    else -> false
                }
            }
            popupMenu.show()
        }

        userProfileIcon.setOnClickListener {
            startActivity(Intent(this, UserProfileActivity::class.java))
        }


        recentTransactionRecycler.layoutManager = LinearLayoutManager(this)
        val itemHeightDp = 80
        val visibleItems = 3
        val maxHeightPx = (itemHeightDp * visibleItems * resources.displayMetrics.density).toInt()
        recentTransactionRecycler.layoutParams.height = maxHeightPx
        recentTransactionRecycler.requestLayout()

        transactionAdapter = TransactionAdapter(
            transactionList,
            deleteTransaction = {},
            editTransaction = {},
            onLongPress = { transaction ->
                val intent = Intent(this, TransactionManagementActivity::class.java)
                intent.putExtra("editTransaction", transaction)
                startActivity(intent)
            },
            showDeleteIcon = false
        )
        recentTransactionRecycler.adapter = transactionAdapter
    }

    override fun onResume() {
        super.onResume()
        loadTotalBudget()
        loadTotalIncome()
        loadTotalExpense()
        loadRecentTransactions()
        loadDonutChart()
    }

    private fun loadTotalBudget() {
        try {
            val input = openFileInput("budget_data.txt")
            val data = input.readBytes().toString(Charsets.UTF_8)
            input.close()
            val totalBudget = data.substringAfter("totalBudget:").toFloatOrNull()
            totalBudgetText.text = "Total Budget: Rs. ${totalBudget ?: 0.00f}"
        } catch (e: IOException) {
            totalBudgetText.text = "Total Budget: Rs. 0.00"
        }
    }

    private fun loadTotalIncome() {
        try {
            val input = openFileInput("total_income.txt")
            val data = input.readBytes().toString(Charsets.UTF_8)
            input.close()
            val totalIncome = data.substringAfter("Total Income: Rs. ").toFloatOrNull()
            totalIncomeText.text = "Total Income: Rs. ${totalIncome ?: 0.00f}"
        } catch (e: IOException) {
            totalIncomeText.text = "Total Income: Rs. 0.00"
        }
    }

    private fun loadTotalExpense() {
        try {
            val input = openFileInput("total_expense.txt")
            val data = input.readBytes().toString(Charsets.UTF_8)
            input.close()
            val totalExpense = data.substringAfter("Total Expense: Rs. ").toFloatOrNull()
            totalExpenseText.text = "Total Expenses: Rs. ${totalExpense ?: 0.00f}"
            updateBudgetProgress()
        } catch (e: IOException) {
            totalExpenseText.text = "Total Expenses: Rs. 0.00"
        }
    }

    private fun updateBudgetProgress() {
        val budget = totalBudgetText.text.toString().substringAfter("Rs. ").toFloatOrNull() ?: 0f
        val income = totalIncomeText.text.toString().substringAfter("Rs. ").toFloatOrNull() ?: 0f
        val expense = totalExpenseText.text.toString().substringAfter("Rs. ").toFloatOrNull() ?: 0f
        val actualBudget = budget + income
        val remainingPercent = if (actualBudget > 0) ((actualBudget - expense) / actualBudget * 100).toInt().coerceIn(0, 100) else 0

        budgetProgressBar.progress = remainingPercent
        budgetRemainingText.text = "Remaining: $remainingPercent%"

        when {
            remainingPercent <= 5 && 5 !in notifiedThresholds -> showBudgetNotification("⚠️ Critical! Only 5% of your budget remains.").also { notifiedThresholds.add(5) }
            remainingPercent <= 15 && 15 !in notifiedThresholds -> showBudgetNotification("⚠️ Alert! Your budget level is very low at 15%.").also { notifiedThresholds.add(15) }
            remainingPercent <= 25 && 25 !in notifiedThresholds -> showBudgetNotification("⛔ Warning! Only 25% of your budget remains.").also { notifiedThresholds.add(25) }
            remainingPercent <= 50 && 50 !in notifiedThresholds -> showBudgetNotification("Heads up! You've used up half of your budget.").also { notifiedThresholds.add(50) }
        }

        if (remainingPercent > 50) notifiedThresholds.clear()
    }

    private fun showBudgetNotification(message: String) {
        val channelId = "budget_alerts"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Budget Alerts", NotificationManager.IMPORTANCE_HIGH)
            manager.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Budget Alert")
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_warning)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun loadRecentTransactions() {
        transactionList.clear()
        allTransactionData.clear()

        try {
            val input = openFileInput("transactions.txt")
            val data = input.readBytes().toString(Charsets.UTF_8)
            input.close()
            val transactions = data.split(";").filter { it.isNotBlank() }.reversed()
            allTransactionData.addAll(transactions)
            transactions.forEach {
                val parts = it.split(",")
                if (parts.size == 4) {
                    val model = TransactionModel(parts[0], parts[1], parts[2].toDoubleOrNull() ?: 0.0, parts[3])
                    transactionList.add(model)
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }

        transactionAdapter.notifyDataSetChanged()
    }



    private fun loadDonutChart() {
        val typeMap = mutableMapOf<String, Float>()
        try {
            val input = openFileInput("transactions.txt")
            val data = input.readBytes().toString(Charsets.UTF_8)
            input.close()

            val transactions = data.split(";").filter { it.isNotBlank() }
            for (entry in transactions) {
                val parts = entry.split(",")
                if (parts.size == 4) {
                    val type = parts[0]
                    val amount = parts[2].toFloatOrNull() ?: continue
                    typeMap[type] = typeMap.getOrDefault(type, 0f) + amount
                }
            }
        } catch (e: IOException) {
            return
        }

        val pieChart = PieChart(this)
        val entries = typeMap.map { PieEntry(it.value, it.key) }
        val total = typeMap.values.sum()

        val colors = listOf(
            ContextCompat.getColor(this, R.color.chart_blue),
            ContextCompat.getColor(this, R.color.chart_green),
            ContextCompat.getColor(this, R.color.chart_orange),
            ContextCompat.getColor(this, R.color.chart_yellow),
            ContextCompat.getColor(this, R.color.chart_purple),
            ContextCompat.getColor(this, R.color.chart_pink),
            ContextCompat.getColor(this, R.color.chart_gray)
        )

        val dataSet = PieDataSet(entries, "").apply {
            sliceSpace = 3f
            selectionShift = 8f
            this.colors = colors
            valueTextSize = 14f
            valueTextColor = Color.BLACK

            setDrawValues(true)
            yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
            valueLinePart1Length = 0.6f
            valueLinePart2Length = 0.4f
            valueLineColor = Color.DKGRAY
            isUsingSliceColorAsValueLineColor = false
        }

        val pieData = PieData(dataSet)
        pieData.setValueFormatter(object : ValueFormatter() {
            override fun getPieLabel(value: Float, pieEntry: PieEntry?): String {
                val actualValue = pieEntry?.value ?: 0f
                val percent = if (total > 0f) (actualValue / total * 100f) else 0f
                return "%.1f%%".format(percent)
            }
        })

        pieChart.apply {
            data = pieData
            setUsePercentValues(false)
            description.isEnabled = false
            isRotationEnabled = true
            isDrawHoleEnabled = true
            setHoleColor(Color.TRANSPARENT)
            holeRadius = 55f
            transparentCircleRadius = 60f
            setCenterText("Expense\nAnalyzation")
            setCenterTextSize(18f)
            setCenterTextColor(Color.DKGRAY)

            setEntryLabelColor(Color.TRANSPARENT)
            setEntryLabelTextSize(0f)

            legend.orientation = Legend.LegendOrientation.VERTICAL
            legend.verticalAlignment = Legend.LegendVerticalAlignment.CENTER
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
            legend.textColor = Color.DKGRAY
            legend.isWordWrapEnabled = true

            highlightValues(null)
            invalidate()
        }

        chartPlaceholder.removeAllViews()
        chartPlaceholder.addView(pieChart)
    }





    private fun saveTransactionsToFile() {
        try {
            val output: FileOutputStream = openFileOutput("transactions.txt", MODE_PRIVATE)
            output.write(allTransactionData.reversed().joinToString(";").toByteArray())
            output.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
