package com.bts.app.ui.currency

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.CurrencyRate
import com.bts.app.data.DataManager
import com.bts.app.utils.ValidationUtils
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.*

class CurrencyFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var currencyContainer: LinearLayout
    private lateinit var tvEmptyState: TextView
    private lateinit var fabRefresh: FloatingActionButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_currency, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())

        currencyContainer = view.findViewById(R.id.currency_container)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        fabRefresh = view.findViewById(R.id.fab_refresh)

        fabRefresh.setOnClickListener {
            refreshCurrencyRates()
        }

        loadCurrencyRates()
    }

    override fun onResume() {
        super.onResume()
        loadCurrencyRates()
    }

    private fun loadCurrencyRates() {
        currencyContainer.removeAllViews()

        val rates = dataManager.getAllCurrencyRates()

        if (rates.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            currencyContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            currencyContainer.visibility = View.VISIBLE

            rates.forEach { rate ->
                val itemView = layoutInflater.inflate(R.layout.item_currency, currencyContainer, false)

                val tvCode = itemView.findViewById<TextView>(R.id.tv_currency_code)
                val tvName = itemView.findViewById<TextView>(R.id.tv_currency_name)
                val tvBuyRate = itemView.findViewById<TextView>(R.id.tv_buy_rate)
                val tvSellRate = itemView.findViewById<TextView>(R.id.tv_sell_rate)
                val tvUpdated = itemView.findViewById<TextView>(R.id.tv_updated)

                tvCode.text = rate.code
                tvName.text = rate.name
                tvBuyRate.text = "Alış: ₺${String.format("%.2f", rate.buyRate)}"
                tvSellRate.text = "Satış: ₺${String.format("%.2f", rate.sellRate)}"

                val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR"))
                tvUpdated.text = "Güncelleme: ${dateFormat.format(Date(rate.lastUpdated))}"

                currencyContainer.addView(itemView)
            }
        }
    }

    private fun refreshCurrencyRates() {
        fabRefresh.isEnabled = false
        Toast.makeText(requireContext(), "Kurlar çekiliyor...", Toast.LENGTH_SHORT).show()

        Thread {
            var rates = listOf<CurrencyRate>()
            var dataSource = ""

            // Try Source 1: finans.truncgil.com
            try {
                android.util.Log.i("CurrencyFragment", "Trying truncgil API...")
                val url = java.net.URL("https://finans.truncgil.com/v4/today.json")
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10)")
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                if (connection.responseCode == 200) {
                    val jsonData = connection.inputStream.bufferedReader().use { it.readText() }
                    android.util.Log.d("CurrencyFragment", "Truncgil response length: ${jsonData.length}")

                    val tempRates = mutableListOf<CurrencyRate>()
                    
                    // Parse USD - more flexible regex
                    Regex("\"USD\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*\"?([0-9.]+)\"?[^}]*\"Selling\"\\s*:\\s*\"?([0-9.]+)\"?", RegexOption.IGNORE_CASE).find(jsonData)?.let {
                        val buy = it.groupValues[1].toDoubleOrNull() ?: 0.0
                        val sell = it.groupValues[2].toDoubleOrNull() ?: 0.0
                        if (buy > 30) {
                            tempRates.add(CurrencyRate("usd", "USD", "Amerikan Doları", buy, sell))
                            android.util.Log.i("CurrencyFragment", "✓ USD: $buy / $sell")
                        }
                    }
                    
                    // Parse EUR
                    Regex("\"EUR\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*\"?([0-9.]+)\"?[^}]*\"Selling\"\\s*:\\s*\"?([0-9.]+)\"?", RegexOption.IGNORE_CASE).find(jsonData)?.let {
                        val buy = it.groupValues[1].toDoubleOrNull() ?: 0.0
                        val sell = it.groupValues[2].toDoubleOrNull() ?: 0.0
                        if (buy > 30) {
                            tempRates.add(CurrencyRate("eur", "EUR", "Euro", buy, sell))
                            android.util.Log.i("CurrencyFragment", "✓ EUR: $buy / $sell")
                        }
                    }
                    
                    // Parse GBP
                    Regex("\"GBP\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*\"?([0-9.]+)\"?[^}]*\"Selling\"\\s*:\\s*\"?([0-9.]+)\"?", RegexOption.IGNORE_CASE).find(jsonData)?.let {
                        val buy = it.groupValues[1].toDoubleOrNull() ?: 0.0
                        val sell = it.groupValues[2].toDoubleOrNull() ?: 0.0
                        if (buy > 30) {
                            tempRates.add(CurrencyRate("gbp", "GBP", "İngiliz Sterlini", buy, sell))
                            android.util.Log.i("CurrencyFragment", "✓ GBP: $buy / $sell")
                        }
                    }

                    if (tempRates.isNotEmpty()) {
                        rates = tempRates
                        dataSource = "Truncgil"
                    }
                }
                connection.disconnect()
            } catch (e: Exception) {
                android.util.Log.e("CurrencyFragment", "Truncgil failed: ${e.message}")
            }

            // Try Source 2: TCMB (backup)
            if (rates.isEmpty()) {
                try {
                    android.util.Log.i("CurrencyFragment", "Trying TCMB...")
                    val url = java.net.URL("https://www.tcmb.gov.tr/kurlar/today.xml")
                    val connection = url.openConnection() as java.net.HttpURLConnection
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000

                    if (connection.responseCode == 200) {
                        val xmlData = connection.inputStream.bufferedReader().use { it.readText() }
                        val parsedRates = parseTCMBXml(xmlData)

                        if (parsedRates.isNotEmpty()) {
                            rates = parsedRates
                            dataSource = "TCMB"
                            android.util.Log.i("CurrencyFragment", "✓ TCMB: OK")
                        }
                    }
                    connection.disconnect()
                } catch (e: Exception) {
                    android.util.Log.e("CurrencyFragment", "TCMB failed: ${e.message}")
                }
            }

            // Try Source 3: ExchangeRate-API (free tier)
            if (rates.isEmpty()) {
                try {
                    android.util.Log.i("CurrencyFragment", "Trying exchangerate-api...")
                    val url = java.net.URL("https://open.er-api.com/v6/latest/TRY")
                    val connection = url.openConnection() as java.net.HttpURLConnection
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000

                    if (connection.responseCode == 200) {
                        val jsonData = connection.inputStream.bufferedReader().use { it.readText() }
                        val tempRates = mutableListOf<CurrencyRate>()
                        
                        // This API gives rates as TRY base, we need to invert
                        Regex("\"USD\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let {
                            val rate = it.groupValues[1].toDoubleOrNull() ?: 0.0
                            if (rate > 0) {
                                val tryPerUsd = 1.0 / rate
                                tempRates.add(CurrencyRate("usd", "USD", "Amerikan Doları", tryPerUsd, tryPerUsd * 1.01))
                            }
                        }
                        
                        Regex("\"EUR\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let {
                            val rate = it.groupValues[1].toDoubleOrNull() ?: 0.0
                            if (rate > 0) {
                                val tryPerEur = 1.0 / rate
                                tempRates.add(CurrencyRate("eur", "EUR", "Euro", tryPerEur, tryPerEur * 1.01))
                            }
                        }
                        
                        Regex("\"GBP\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let {
                            val rate = it.groupValues[1].toDoubleOrNull() ?: 0.0
                            if (rate > 0) {
                                val tryPerGbp = 1.0 / rate
                                tempRates.add(CurrencyRate("gbp", "GBP", "İngiliz Sterlini", tryPerGbp, tryPerGbp * 1.01))
                            }
                        }

                        if (tempRates.isNotEmpty()) {
                            rates = tempRates
                            dataSource = "ExchangeRate-API"
                        }
                    }
                    connection.disconnect()
                } catch (e: Exception) {
                    android.util.Log.e("CurrencyFragment", "ExchangeRate-API failed: ${e.message}")
                }
            }

            val finalRates = rates
            val finalSource = dataSource

            activity?.runOnUiThread {
                if (finalRates.isNotEmpty()) {
                    finalRates.forEach { dataManager.saveCurrencyRate(it) }
                    loadCurrencyRates()
                    Toast.makeText(requireContext(), "✓ Kurlar güncellendi ($finalSource)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "⚠ Kurlar alınamadı, internet bağlantınızı kontrol edin", Toast.LENGTH_LONG).show()
                }
                fabRefresh.isEnabled = true
            }
        }.start()
    }
    
    private fun parseTCMBXml(xml: String): List<CurrencyRate> {
        val rates = mutableListOf<CurrencyRate>()
        
        try {
            // Parse USD
            val usdMatch = Regex("<Currency[^>]*Code=\"USD\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>.*?<ForexSelling>([0-9.]+)</ForexSelling>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            if (usdMatch != null) {
                val buy = usdMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                val sell = usdMatch.groupValues[2].toDoubleOrNull() ?: 0.0
                rates.add(CurrencyRate("usd", "USD", "Amerikan Doları", buy, sell))
            }
            
            // Parse EUR
            val eurMatch = Regex("<Currency[^>]*Code=\"EUR\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>.*?<ForexSelling>([0-9.]+)</ForexSelling>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            if (eurMatch != null) {
                val buy = eurMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                val sell = eurMatch.groupValues[2].toDoubleOrNull() ?: 0.0
                rates.add(CurrencyRate("eur", "EUR", "Euro", buy, sell))
            }
            
            // Parse GBP
            val gbpMatch = Regex("<Currency[^>]*Code=\"GBP\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>.*?<ForexSelling>([0-9.]+)</ForexSelling>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            if (gbpMatch != null) {
                val buy = gbpMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                val sell = gbpMatch.groupValues[2].toDoubleOrNull() ?: 0.0
                rates.add(CurrencyRate("gbp", "GBP", "İngiliz Sterlini", buy, sell))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return rates
    }
}

