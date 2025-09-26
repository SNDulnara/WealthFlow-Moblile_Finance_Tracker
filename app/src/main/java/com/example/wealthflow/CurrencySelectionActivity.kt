package com.example.wealthflow

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button

import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.content.SharedPreferences
import android.view.animation.AnimationUtils
import com.example.wealthflow.model.CurrencyAdapter

class CurrencySelectionActivity : AppCompatActivity() {

    private lateinit var currencyRecyclerView: RecyclerView
    private lateinit var continueButton: Button
    private var selectedCurrency: String = ""

    private val currencies = listOf(
        "USD - United States Dollar", "EUR - Euro", "INR - Indian Rupee", "GBP - British Pound",
        "LKR - Sri Lankan Rupee", "AUD - Australian Dollar", "CAD - Canadian Dollar", "JPY - Japanese Yen",
        "CHF - Swiss Franc", "CNY - Chinese Yuan", "KRW - South Korean Won", "MXN - Mexican Peso",
        "BRL - Brazilian Real", "RUB - Russian Ruble", "LKR - Sri Lankan Rupee", "ZAR - South African Rand", "MYR - Malaysian Ringgit",
        "SGD - Singapore Dollar", "HKD - Hong Kong Dollar", "NZD - New Zealand Dollar", "SEK - Swedish Krona",
        "NOK - Norwegian Krone", "DKK - Danish Krone", "IDR - Indonesian Rupiah", "THB - Thai Baht",
        "SAR - Saudi Riyal", "AED - UAE Dir-ham", "EGP - Egyptian Pound", "PHP - Philippine Peso"

    )


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_currency_selection)

        currencyRecyclerView = findViewById(R.id.currencyRecyclerView)
        continueButton = findViewById(R.id.continueButton)

        val adapter = CurrencyAdapter(currencies) { currency ->
            selectedCurrency = currency
            continueButton.visibility = View.VISIBLE
        }

        currencyRecyclerView.layoutManager = LinearLayoutManager(this)
        currencyRecyclerView.adapter = adapter

        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        currencyRecyclerView.startAnimation(fadeIn)


        continueButton.setOnClickListener {

            val sharedPreferences: SharedPreferences = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            with(sharedPreferences.edit()) {
                putString("selected_currency", selectedCurrency)
                apply()
            }

            startActivity(Intent(this, MainActivity::class.java))
        }
    }
}
