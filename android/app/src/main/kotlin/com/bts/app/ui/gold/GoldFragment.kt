package com.bts.app.ui.gold

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.DataManager
import com.bts.app.data.GoldPrice
import com.bts.app.data.GoldType
import com.bts.app.utils.ValidationUtils
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.*

class GoldFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var goldContainer: LinearLayout
    private lateinit var tvEmptyState: TextView
    private lateinit var fabRefresh: FloatingActionButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_gold, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())

        goldContainer = view.findViewById(R.id.gold_container)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        fabRefresh = view.findViewById(R.id.fab_refresh)

        fabRefresh.setOnClickListener {
            refreshGoldPrices()
        }

        loadGoldPrices()
    }

    override fun onResume() {
        super.onResume()
        loadGoldPrices()
    }

    private fun loadGoldPrices() {
        goldContainer.removeAllViews()

        val prices = dataManager.getAllGoldPrices()

        if (prices.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            goldContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            goldContainer.visibility = View.VISIBLE

            prices.forEach { gold ->
                val itemView = layoutInflater.inflate(R.layout.item_gold, goldContainer, false)

                val tvType = itemView.findViewById<TextView>(R.id.tv_gold_type)
                val tvBuyPrice = itemView.findViewById<TextView>(R.id.tv_buy_price)
                val tvSellPrice = itemView.findViewById<TextView>(R.id.tv_sell_price)
                val tvUpdated = itemView.findViewById<TextView>(R.id.tv_updated)

                tvType.text = when (gold.type) {
                    GoldType.GRAM_24 -> "Gram Has Altın (24 Ayar)"
                    GoldType.GRAM_22 -> "22 Ayar Bilezik"
                    GoldType.GRAM_14 -> "14 Ayar Altın"
                    GoldType.GRAM -> "Gram Has Altın (HAS)"
                    GoldType.QUARTER -> "Çeyrek Altın"
                    GoldType.HALF -> "Yarım Altın"
                    GoldType.FULL -> "Tam Altın"
                    GoldType.REPUBLIC -> "Cumhuriyet Altını"
                    GoldType.SILVER_GRAM -> "Gümüş (Gram)"
                }

                tvBuyPrice.text = "Alış: ₺${String.format("%,.2f", gold.buyPrice)}"
                tvSellPrice.text = "Satış: ₺${String.format("%,.2f", gold.sellPrice)}"

                val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR"))
                tvUpdated.text = "Güncelleme: ${dateFormat.format(Date(gold.lastUpdated))}"

                goldContainer.addView(itemView)
            }
        }
    }

    private fun refreshGoldPrices() {
        fabRefresh.isEnabled = false
        Toast.makeText(requireContext(), "Altın ve gümüş fiyatları çekiliyor...", Toast.LENGTH_SHORT).show()
        
        Thread {
            var gramPrice = 0.0
            var dataSource = ""
            val goldMap = mutableMapOf<GoldType, Pair<Double, Double>>()

            // ===== TRUNCGIL API (EN GÜVENİLİR) =====
            try {
                android.util.Log.i("GoldFragment", "Trying truncgil API...")
                val url = java.net.URL("https://finans.truncgil.com/v4/today.json")
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                if (connection.responseCode == 200) {
                    val jsonData = connection.inputStream.bufferedReader().use { it.readText() }
                    android.util.Log.d("GoldFragment", "Truncgil response: ${jsonData.take(1000)}")
                    
                    // GRAM HAS ALTIN
                    Regex("\"HAS\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let { match ->
                        val buy = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        if (buy > 2500) {
                            gramPrice = buy
                            goldMap[GoldType.GRAM_24] = Pair(buy, buy * 1.015)
                            dataSource = "Truncgil"
                            android.util.Log.i("GoldFragment", "✓ Gram Altın: $buy TL")
                        }
                    }
                    
                    // ÇEYREK ALTIN
                    Regex("\"CEYREK\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let { match ->
                        val buy = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        if (buy > 4000) {
                            goldMap[GoldType.QUARTER] = Pair(buy, buy * 1.02)
                            android.util.Log.i("GoldFragment", "✓ Çeyrek Altın: $buy TL")
                        }
                    }
                    
                    // YARIM ALTIN
                    Regex("\"YARIM\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let { match ->
                        val buy = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        if (buy > 8000) {
                            goldMap[GoldType.HALF] = Pair(buy, buy * 1.02)
                            android.util.Log.i("GoldFragment", "✓ Yarım Altın: $buy TL")
                        }
                    }
                    
                    // TAM ALTIN
                    Regex("\"TAM\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let { match ->
                        val buy = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        if (buy > 16000) {
                            goldMap[GoldType.FULL] = Pair(buy, buy * 1.02)
                            android.util.Log.i("GoldFragment", "✓ Tam Altın: $buy TL")
                        }
                    }
                    
                    // CUMHURİYET ALTINI
                    Regex("\"CUMHURIYET\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let { match ->
                        val buy = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        if (buy > 16000) {
                            goldMap[GoldType.REPUBLIC] = Pair(buy, buy * 1.02)
                            android.util.Log.i("GoldFragment", "✓ Cumhuriyet: $buy TL")
                        }
                    }
                    
                    // 22 AYAR
                    Regex("\"YIRMIIKIAYAR\"\\s*:\\s*\\{[^}]*\"Buying\"\\s*:\\s*([0-9.]+)").find(jsonData)?.let { match ->
                        val buy = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        if (buy > 2000) {
                            goldMap[GoldType.GRAM_22] = Pair(buy, buy * 1.02)
                            android.util.Log.i("GoldFragment", "✓ 22 Ayar: $buy TL")
                        }
                    }
                    
                    // GÜMÜŞ - İki aşamalı parsing
                    val gumusRegex = Regex("\"GUMUS\"\\s*:\\s*\\{([^}]+)\\}")
                    gumusRegex.find(jsonData)?.let { gumusMatch ->
                        val gumusContent = gumusMatch.groupValues[1]
                        android.util.Log.d("GoldFragment", "GUMUS içeriği: $gumusContent")
                        
                        Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(gumusContent)?.let { buyMatch ->
                            val buy = buyMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                            android.util.Log.i("GoldFragment", "Gümüş Buying: $buy")
                            if (buy in 10.0..500.0) {
                                goldMap[GoldType.SILVER_GRAM] = Pair(buy, buy * 1.01)
                                android.util.Log.i("GoldFragment", "✓ Gümüş: $buy TL")
                            }
                        }
                    } ?: android.util.Log.w("GoldFragment", "GUMUS objesi bulunamadı!")
                }
                connection.disconnect()
            } catch (e: Exception) {
                android.util.Log.e("GoldFragment", "Truncgil failed: ${e.message}")
            }

            // ===== HASALATCI API (YEDEK) =====
            if (gramPrice < 2500) {
                try {
                    android.util.Log.i("GoldFragment", "Trying hasalatci API...")
                    val url = java.net.URL("https://hasalatci.com.tr/api/altin-fiyatlari")
                    val connection = url.openConnection() as java.net.HttpURLConnection
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10)")
                    connection.setRequestProperty("Accept", "application/json")
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000

                    if (connection.responseCode == 200) {
                        val jsonData = connection.inputStream.bufferedReader().use { it.readText() }
                        
                        Regex("\"gram-altin\"[^}]*\"alis\"\\s*:\\s*\"?([0-9.,]+)\"?").find(jsonData)?.let { match ->
                            val buy = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (buy > 2500) {
                                gramPrice = buy
                                goldMap[GoldType.GRAM_24] = Pair(buy, buy * 1.015)
                                dataSource = "Hasalatci"
                                android.util.Log.i("GoldFragment", "✓ Gram Altın (Hasalatci): $buy")
                            }
                        }
                        
                        Regex("\"ceyrek-altin\"[^}]*\"alis\"\\s*:\\s*\"?([0-9.,]+)\"?").find(jsonData)?.let { match ->
                            val buy = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (buy > 4000 && !goldMap.containsKey(GoldType.QUARTER)) goldMap[GoldType.QUARTER] = Pair(buy, buy * 1.02)
                        }
                        
                        Regex("\"yarim-altin\"[^}]*\"alis\"\\s*:\\s*\"?([0-9.,]+)\"?").find(jsonData)?.let { match ->
                            val buy = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (buy > 8000 && !goldMap.containsKey(GoldType.HALF)) goldMap[GoldType.HALF] = Pair(buy, buy * 1.02)
                        }
                        
                        Regex("\"tam-altin\"[^}]*\"alis\"\\s*:\\s*\"?([0-9.,]+)\"?").find(jsonData)?.let { match ->
                            val buy = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (buy > 16000 && !goldMap.containsKey(GoldType.FULL)) goldMap[GoldType.FULL] = Pair(buy, buy * 1.02)
                        }
                    }
                    connection.disconnect()
                } catch (e: Exception) {
                    android.util.Log.e("GoldFragment", "Hasalatci failed: ${e.message}")
                }
            }

            // ===== ALTINKAYNAK (YEDEK) =====
            if (gramPrice < 2500) {
                try {
                    android.util.Log.i("GoldFragment", "Trying altinkaynak...")
                    val url = java.net.URL("https://www.altinkaynak.com/Doviz/Kur/Anlık")
                    val connection = url.openConnection() as java.net.HttpURLConnection
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000

                    if (connection.responseCode == 200) {
                        val htmlData = connection.inputStream.bufferedReader().use { it.readText() }
                        
                        Regex("Gram\\s*Altın[^0-9]*([0-9]{1,2}[.,][0-9]{3}[.,][0-9]{2}|[0-9]{4,5}[.,][0-9]{2})", RegexOption.IGNORE_CASE).find(htmlData)?.let { match ->
                            val priceStr = match.groupValues[1].replace(".", "").replace(",", ".")
                            val buy = priceStr.toDoubleOrNull() ?: 0.0
                            if (buy > 2500) {
                                gramPrice = buy
                                goldMap[GoldType.GRAM_24] = Pair(buy, buy * 1.015)
                                dataSource = "Altinkaynak"
                            }
                        }
                    }
                    connection.disconnect()
                } catch (e: Exception) {
                    android.util.Log.e("GoldFragment", "Altinkaynak failed: ${e.message}")
                }
            }

            // ===== FALLBACK =====
            if (gramPrice < 2500) {
                gramPrice = 3100.0
                dataSource = "Fallback"
                goldMap[GoldType.GRAM_24] = Pair(gramPrice, gramPrice * 1.015)
                android.util.Log.w("GoldFragment", "Altın fallback kullanıldı: $gramPrice")
            }
            
            if (!goldMap.containsKey(GoldType.SILVER_GRAM)) {
                goldMap[GoldType.SILVER_GRAM] = Pair(102.0, 103.0)
                android.util.Log.w("GoldFragment", "Gümüş fallback kullanıldı: 102.0")
            }

            // Build final price list
            val finalPrices = mutableListOf<GoldPrice>()
            
            val gram24 = goldMap[GoldType.GRAM_24]?.first ?: gramPrice
            val gram24Sell = goldMap[GoldType.GRAM_24]?.second ?: gram24 * 1.015
            
            finalPrices.add(GoldPrice("gram_24", GoldType.GRAM_24, gram24, gram24Sell))
            
            // 22 ayar
            goldMap[GoldType.GRAM_22]?.let {
                finalPrices.add(GoldPrice("gram_22", GoldType.GRAM_22, it.first, it.second))
            } ?: run {
                val gram22 = gram24 * 0.9167
                finalPrices.add(GoldPrice("gram_22", GoldType.GRAM_22, gram22, gram22 * 1.02))
            }
            
            // 14 ayar
            goldMap[GoldType.GRAM_14]?.let {
                finalPrices.add(GoldPrice("gram_14", GoldType.GRAM_14, it.first, it.second))
            } ?: run {
                val gram14 = gram24 * 0.5833
                finalPrices.add(GoldPrice("gram_14", GoldType.GRAM_14, gram14, gram14 * 1.02))
            }
            
            // Çeyrek
            goldMap[GoldType.QUARTER]?.let {
                finalPrices.add(GoldPrice("quarter", GoldType.QUARTER, it.first, it.second))
            } ?: run {
                val gram22 = gram24 * 0.9167
                finalPrices.add(GoldPrice("quarter", GoldType.QUARTER, gram22 * 1.75, gram22 * 1.75 * 1.02))
            }
            
            // Yarım
            goldMap[GoldType.HALF]?.let {
                finalPrices.add(GoldPrice("half", GoldType.HALF, it.first, it.second))
            } ?: run {
                val gram22 = gram24 * 0.9167
                finalPrices.add(GoldPrice("half", GoldType.HALF, gram22 * 3.50, gram22 * 3.50 * 1.02))
            }
            
            // Tam
            goldMap[GoldType.FULL]?.let {
                finalPrices.add(GoldPrice("full", GoldType.FULL, it.first, it.second))
            } ?: run {
                val gram22 = gram24 * 0.9167
                finalPrices.add(GoldPrice("full", GoldType.FULL, gram22 * 7.20, gram22 * 7.20 * 1.02))
            }
            
            // Cumhuriyet
            goldMap[GoldType.REPUBLIC]?.let {
                finalPrices.add(GoldPrice("republic", GoldType.REPUBLIC, it.first, it.second))
            } ?: run {
                val gram22 = gram24 * 0.9167
                finalPrices.add(GoldPrice("republic", GoldType.REPUBLIC, gram22 * 7.50, gram22 * 7.50 * 1.02))
            }
            
            // Gümüş
            goldMap[GoldType.SILVER_GRAM]?.let {
                finalPrices.add(GoldPrice("silver_gram", GoldType.SILVER_GRAM, it.first, it.second))
            } ?: run {
                finalPrices.add(GoldPrice("silver_gram", GoldType.SILVER_GRAM, 102.0, 105.0))
            }

            activity?.runOnUiThread {
                finalPrices.forEach { dataManager.saveGoldPrice(it) }
                loadGoldPrices()

                val apiCount = goldMap.size
                val totalCount = finalPrices.size
                val message = if (dataSource != "Fallback") {
                    "✓ $totalCount altın türü güncellendi ($dataSource)"
                } else {
                    "⚠ API'lerden alınamadı, tahmini değerler kullanıldı"
                }
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                fabRefresh.isEnabled = true
            }
        }.start()
    }
    
    private fun fetchGoldFromAlternativeAPI(): Double {
        // Try multiple reliable sources
        
        // Source 1: Doviz.com JSON endpoint
        try {
            val url = java.net.URL("https://www.doviz.com/api/v1/golds/all/latest")
            val connection = url.openConnection()
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            
            val jsonData = connection.getInputStream().bufferedReader().use { it.readText() }
            
            // Parse JSON for gram gold (24 ayar)
            val gramMatch = Regex("\"code\"\\s*:\\s*\"gram-altin\"[^}]*\"buying\"\\s*:\\s*([0-9.]+)").find(jsonData)
            if (gramMatch != null) {
                val price = gramMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                if (price > 4000) { // Sanity check: should be > 4000 TL in 2024
                    android.util.Log.i("GoldFragment", "Doviz.com API success: $price TL/gram")
                    return price
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GoldFragment", "Doviz.com API failed: ${e.message}")
        }
        
        // Source 2: Bigpara JSON (Hurriyet)
        try {
            val url = java.net.URL("https://bigpara.hurriyet.com.tr/api/v1/doviz/altin")
            val connection = url.openConnection()
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            
            val jsonData = connection.getInputStream().bufferedReader().use { it.readText() }
            
            // Parse: {"GA24": {"alis": 5400.50, ...}}
            val gramMatch = Regex("\"GRAM_ALTIN_24\"[^}]*\"ALIS\"\\s*:\\s*([0-9.]+)").find(jsonData)
            if (gramMatch != null) {
                val price = gramMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                if (price > 4000) {
                    android.util.Log.i("GoldFragment", "Bigpara API success: $price TL/gram")
                    return price
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GoldFragment", "Bigpara API failed: ${e.message}")
        }
        
        // Source 3: Direct HTML scraping from Doviz.com (last resort)
        try {
            val url = java.net.URL("https://www.doviz.com/altin-fiyatlari")
            val connection = url.openConnection()
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            
            val htmlData = connection.getInputStream().bufferedReader().use { it.readText() }
            
            // Look for gram gold price in HTML
            val priceMatch = Regex("Gram Altın[^0-9]*([0-9]{4,5})[.,]([0-9]{2})").find(htmlData)
            if (priceMatch != null) {
                val priceStr = "${priceMatch.groupValues[1]}.${priceMatch.groupValues[2]}"
                val price = priceStr.toDoubleOrNull() ?: 0.0
                if (price > 4000) {
                    android.util.Log.i("GoldFragment", "Doviz.com HTML scraping success: $price TL/gram")
                    return price
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GoldFragment", "HTML scraping failed: ${e.message}")
        }
        
        android.util.Log.e("GoldFragment", "All gold price sources failed!")
        return 0.0
    }
    
    private fun parseGoldFromTCMB(xml: String): Double {
        try {
            // Try XAU format
            var xauMatch = Regex("<Currency[^>]*Code=\"XAU\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            
            if (xauMatch != null) {
                val onsPrice = xauMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                if (onsPrice > 0) {
                    // 1 ons = 31.1035 gram
                    return onsPrice / 31.1035
                }
            }
            
            // Try alternative XAU format (Unit attribute)
            xauMatch = Regex("<Currency[^>]*Code=\"XAU\"[^>]*Unit=\"([0-9]+)\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            
            if (xauMatch != null) {
                val unit = xauMatch.groupValues[1].toIntOrNull() ?: 1
                val price = xauMatch.groupValues[2].toDoubleOrNull() ?: 0.0
                if (price > 0) {
                    // Convert to per-gram
                    val onsPrice = price / unit
                    return onsPrice / 31.1035
                }
            }
            
            // If TCMB doesn't have gold, return 0 to trigger alternative API
            android.util.Log.w("GoldFragment", "XAU not found in TCMB XML.")
            return 0.0
            
        } catch (e: Exception) {
            e.printStackTrace()
            android.util.Log.e("GoldFragment", "Error parsing gold: ${e.message}")
        }
        return 0.0
    }
    
    private fun calculateAllGoldPrices(gram24Price: Double): List<GoldPrice> {
        val prices = mutableListOf<GoldPrice>()
        
        // 24 Ayar Gram Altın (Külçe)
        prices.add(GoldPrice(
            "gram_24",
            GoldType.GRAM_24,
            gram24Price,
            gram24Price * 1.015 // %1.5 spread
        ))
        
        // 22 Ayar Gram Altın (Ziynet - 22/24 = 0.9167)
        val gram22Price = gram24Price * 0.9167
        prices.add(GoldPrice(
            "gram_22",
            GoldType.GRAM_22,
            gram22Price,
            gram22Price * 1.02
        ))
        
        // 14 Ayar Gram Altın (Bilezik - 14/24 = 0.5833)
        val gram14Price = gram24Price * 0.5833
        prices.add(GoldPrice(
            "gram_14",
            GoldType.GRAM_14,
            gram14Price,
            gram14Price * 1.02
        ))
        
        // Çeyrek altın (~1.65 gram, 22 ayar)
        val quarterPrice = gram22Price * 1.65
        prices.add(GoldPrice(
            "quarter",
            GoldType.QUARTER,
            quarterPrice,
            quarterPrice * 1.02
        ))
        
        // Yarım altın (~3.30 gram, 22 ayar)
        val halfPrice = gram22Price * 3.30
        prices.add(GoldPrice(
            "half",
            GoldType.HALF,
            halfPrice,
            halfPrice * 1.02
        ))
        
        // Tam altın (~7.20 gram, 22 ayar)
        val fullPrice = gram22Price * 7.20
        prices.add(GoldPrice(
            "full",
            GoldType.FULL,
            fullPrice,
            fullPrice * 1.02
        ))
        
        // Cumhuriyet altını (~7.50 gram, 22 ayar)
        val republicPrice = gram22Price * 7.50
        prices.add(GoldPrice(
            "republic",
            GoldType.REPUBLIC,
            republicPrice,
            republicPrice * 1.02
        ))
        
        // Legacy GRAM type (same as GRAM_24)
        prices.add(GoldPrice(
            "gram",
            GoldType.GRAM,
            gram24Price,
            gram24Price * 1.015
        ))
        
        return prices
    }
}

