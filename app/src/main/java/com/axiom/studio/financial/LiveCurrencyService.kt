package com.axiom.studio.financial

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object LiveCurrencyService {

    private const val PREFS_NAME = "axiom_live_currency_prefs"
    private const val KEY_LAST_UPDATE = "last_update_ts"

    private val defaultRates = mapOf(
        "USD" to 1.0,
        "LKR" to 302.5,
        "EUR" to 0.92,
        "GBP" to 0.78,
        "JPY" to 154.2,
        "AUD" to 1.51,
        "CAD" to 1.36,
        "CHF" to 0.89,
        "INR" to 83.4,
        "CNY" to 7.24,
        "BRL" to 5.15,
        "SGD" to 1.35,
        "AED" to 3.67,
        "SAR" to 3.75,
        "KRW" to 1370.0
    )

    private val cachedRates = mutableMapOf<String, Double>().apply {
        putAll(defaultRates)
    }

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        for (code in defaultRates.keys) {
            val savedRate = prefs.getFloat(code, defaultRates[code]!!.toFloat()).toDouble()
            cachedRates[code] = savedRate
        }
    }

    suspend fun fetchLiveRates(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://open.er-api.com/v6/latest/USD")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            if (connection.responseCode == 200) {
                val stream = connection.inputStream
                val jsonStr = stream.bufferedReader().use { it.readText() }
                val jsonObj = JSONObject(jsonStr)
                val ratesObj = jsonObj.getJSONObject("rates")

                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()

                for (key in defaultRates.keys) {
                    if (ratesObj.has(key)) {
                        val rate = ratesObj.getDouble(key)
                        cachedRates[key] = rate
                        prefs.putFloat(key, rate.toFloat())
                    }
                }
                prefs.putLong(KEY_LAST_UPDATE, System.currentTimeMillis())
                prefs.apply()
                return@withContext true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext false
    }

    fun convertCurrency(amount: Double, fromCurrency: String, toCurrency: String): Double {
        val fromRate = cachedRates[fromCurrency.uppercase()] ?: 1.0
        val toRate = cachedRates[toCurrency.uppercase()] ?: 1.0
        val inUsd = amount / fromRate
        return inUsd * toRate
    }

    fun getSupportedCurrencies(): List<String> {
        return cachedRates.keys.toList().sorted()
    }

    fun getRate(currency: String): Double {
        return cachedRates[currency.uppercase()] ?: 1.0
    }
}
