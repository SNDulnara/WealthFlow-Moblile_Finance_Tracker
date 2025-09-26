package com.example.wealthflow

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.wealthflow.databinding.ActivityCalculatorBinding
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import java.text.DecimalFormat

class CalculatorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalculatorBinding
    private var expression = ""
    private val formatter = DecimalFormat("#.##")

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://open.er-api.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val exchangeApi = retrofit.create(ExchangeRateAPI::class.java)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalculatorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCurrencyConverter()
        setupCalculatorButtons()
    }

    private fun setupCurrencyConverter() {
        val currencies = arrayOf("LKR", "USD", "EUR", "JPY", "INR")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, currencies)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        binding.spinnerFromCurrency.adapter = adapter
        binding.spinnerToCurrency.adapter = adapter

        binding.spinnerFromCurrency.setSelection(0)
        binding.spinnerToCurrency.setSelection(1)

        binding.swapButton.setOnClickListener {
            val fromPos = binding.spinnerFromCurrency.selectedItemPosition
            val toPos = binding.spinnerToCurrency.selectedItemPosition
            binding.spinnerFromCurrency.setSelection(toPos)
            binding.spinnerToCurrency.setSelection(fromPos)
        }

        binding.etAmountInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = convertCurrency()
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding.spinnerFromCurrency.onItemSelectedListener = spinnerListener
        binding.spinnerToCurrency.onItemSelectedListener = spinnerListener
    }

    private val spinnerListener = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
            convertCurrency()
        }

        override fun onNothingSelected(parent: AdapterView<*>?) {}
    }

    private fun convertCurrency() {
        val amountStr = binding.etAmountInput.text.toString()
        if (amountStr.isEmpty()) {
            binding.tvConvertedResult.text = "Converted: Rs. 0.00"
            return
        }

        val amount = amountStr.toDoubleOrNull() ?: return
        val from = binding.spinnerFromCurrency.selectedItem.toString()
        val to = binding.spinnerToCurrency.selectedItem.toString()

        fetchExchangeRate(from, to, amount)
    }

    private fun fetchExchangeRate(from: String, to: String, amount: Double) {
        exchangeApi.getExchangeRate(from).enqueue(object : Callback<ExchangeRateResponse> {
            override fun onResponse(call: Call<ExchangeRateResponse>, response: Response<ExchangeRateResponse>) {
                val body = response.body()
                if (response.isSuccessful && body != null && body.rates.containsKey(to)) {
                    val rate = body.rates[to] ?: 1.0
                    val result = amount * rate
                    binding.tvConvertedResult.text = "Converted: $to ${formatter.format(result)}"
                } else {
                    Toast.makeText(this@CalculatorActivity, "Conversion failed. Check currencies or try again later.", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ExchangeRateResponse>, t: Throwable) {
                Toast.makeText(this@CalculatorActivity, "API Error: ${t.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun setupCalculatorButtons() {
        val buttons = mapOf(
            binding.btn0 to "0",
            binding.btn1 to "1",
            binding.btn2 to "2",
            binding.btn3 to "3",
            binding.btn4 to "4",
            binding.btn5 to "5",
            binding.btn6 to "6",
            binding.btn7 to "7",
            binding.btn8 to "8",
            binding.btn9 to "9",
            binding.btnDot to ".",
            binding.btnAdd to "+",
            binding.btnSubtract to "-",
            binding.btnMultiply to "*",
            binding.btnDivide to "/"
        )

        for ((btn, value) in buttons) {
            btn.setOnClickListener {
                expression += value
                binding.tvCalculatorExpression.text = expression
            }
        }

        binding.btnClear.setOnClickListener {
            expression = ""
            binding.tvCalculatorExpression.text = "0"
        }

        binding.btnBackspace.setOnClickListener {
            if (expression.isNotEmpty()) {
                expression = expression.dropLast(1)
                binding.tvCalculatorExpression.text = if (expression.isEmpty()) "0" else expression
            }
        }

        binding.btnEquals.setOnClickListener {
            try {
                val result = evalExpression(expression)
                binding.tvCalculatorExpression.text = formatter.format(result)
                expression = result.toString()
            } catch (e: Exception) {
                Toast.makeText(this, "Invalid expression", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun evalExpression(expr: String): Double {
        return object {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < expr.length) expr[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < expr.length) throw RuntimeException("Unexpected: " + expr[pos])
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    when {
                        eat('+'.code) -> x += parseTerm()
                        eat('-'.code) -> x -= parseTerm()
                        else -> return x
                    }
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    when {
                        eat('*'.code) -> x *= parseFactor()
                        eat('/'.code) -> x /= parseFactor()
                        else -> return x
                    }
                }
            }

            fun parseFactor(): Double {
                val startPos = pos
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                val number = expr.substring(startPos, pos)
                return number.toDoubleOrNull() ?: throw RuntimeException("Invalid number")
            }
        }.parse()
    }
}
