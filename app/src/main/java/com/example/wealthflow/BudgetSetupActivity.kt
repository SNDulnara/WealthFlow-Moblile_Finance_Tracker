package com.example.wealthflow

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

class BudgetSetupActivity : AppCompatActivity() {

    private lateinit var electricityInput: EditText
    private lateinit var loanInput: EditText
    private lateinit var mobileInput: EditText
    private lateinit var groceryInput: EditText
    private lateinit var insuranceInput: EditText
    private lateinit var totalBudgetText: TextView
    private lateinit var calculateButton: Button
    private lateinit var clearBudgetButton: Button


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget_setup)


        electricityInput = findViewById(R.id.electricityInput)
        loanInput = findViewById(R.id.loanInput)
        mobileInput = findViewById(R.id.mobileInput)
        groceryInput = findViewById(R.id.groceryInput)
        insuranceInput = findViewById(R.id.insuranceInput)
        totalBudgetText = findViewById(R.id.totalBudgetText)
        calculateButton = findViewById(R.id.calculateButton)


        loadBudgetData()


        calculateButton.setOnClickListener {
            calculateAndSaveBudget()
        }

        clearBudgetButton = findViewById(R.id.clearBudgetButton)
        clearBudgetButton.setOnClickListener {
            clearBudget()
        }

    }

    private fun calculateAndSaveBudget() {
        try {

            val electricity = electricityInput.text.toString().toFloatOrNull() ?: 0f
            val loan = loanInput.text.toString().toFloatOrNull() ?: 0f
            val mobile = mobileInput.text.toString().toFloatOrNull() ?: 0f
            val grocery = groceryInput.text.toString().toFloatOrNull() ?: 0f
            val insurance = insuranceInput.text.toString().toFloatOrNull() ?: 0f


            val newBudget = electricity + loan + mobile + grocery + insurance


            var existingBudget = 0f
            try {
                val fileInputStream: FileInputStream = openFileInput("budget_data.txt")
                val buffer = ByteArray(fileInputStream.available())
                fileInputStream.read(buffer)
                fileInputStream.close()
                val data = String(buffer)
                existingBudget = data.substringAfter("totalBudget:").toFloatOrNull() ?: 0f
            } catch (_: IOException) {
            }


            val totalBudget = existingBudget + newBudget


            totalBudgetText.text = "Total Budget Rs.$totalBudget"


            saveBudgetDataToInternalStorage(totalBudget)


            showBudgetNotification(totalBudget)

            Toast.makeText(this, "Budget added and notification sent.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error calculating budget", Toast.LENGTH_SHORT).show()
        }
    }

    private fun clearBudget() {
        try {
            val fileOutputStream: FileOutputStream = openFileOutput("budget_data.txt", Context.MODE_PRIVATE)
            val data = "totalBudget:0"
            fileOutputStream.write(data.toByteArray())
            fileOutputStream.close()

            totalBudgetText.text = "Total Budget Rs.0"
            Toast.makeText(this, "Budget cleared.", Toast.LENGTH_SHORT).show()
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "Error clearing budget", Toast.LENGTH_SHORT).show()
        }
    }



    private fun saveBudgetDataToInternalStorage(totalBudget: Float) {
        try {

            val fileOutputStream: FileOutputStream = openFileOutput("budget_data.txt", Context.MODE_PRIVATE)
            val data = "totalBudget:$totalBudget"
            fileOutputStream.write(data.toByteArray())
            fileOutputStream.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun loadBudgetData() {
        try {
            val fileInputStream: FileInputStream = openFileInput("budget_data.txt")
            val buffer = ByteArray(fileInputStream.available())
            fileInputStream.read(buffer)
            fileInputStream.close()
            val data = String(buffer)
            val totalBudget = data.substringAfter("totalBudget:").toFloatOrNull()
            totalBudget?.let {
                totalBudgetText.text = "Total Budget Rs.$it"
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun showBudgetNotification(totalBudget: Float) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "budget_channel"


        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Budget Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }


        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.applogo)  // Ensure this icon exists in your drawable folder
            .setContentTitle("Budget Set")
            .setContentText("Your total budget is Rs. $totalBudget")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()


        notificationManager.notify(1, notification)
    }
}
