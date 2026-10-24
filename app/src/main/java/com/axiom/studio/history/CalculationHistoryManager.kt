package com.axiom.studio.history

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

data class HistoryRecord(
    val id: String = System.currentTimeMillis().toString(),
    val expression: String,
    val result: String,
    val category: String = "CAS",
    val timestamp: Long = System.currentTimeMillis()
)

object CalculationHistoryManager {
    val historyList = mutableStateListOf<HistoryRecord>()

    private const val PREFS_NAME = "axiom_history_prefs"
    private const val KEY_HISTORY_JSON = "history_json"
    private const val MAX_HISTORY_SIZE = 100

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_HISTORY_JSON, null)
        historyList.clear()
        if (!jsonStr.isNull_or_Empty()) {
            try {
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    historyList.add(
                        HistoryRecord(
                            id = obj.optString("id", i.toString()),
                            expression = obj.optString("expression", ""),
                            result = obj.optString("result", ""),
                            category = obj.optString("category", "CAS"),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun CharSequence?.isNull_or_Empty(): Boolean {
        return this == null || this.isEmpty()
    }

    fun addRecord(context: Context, expression: String, result: String, category: String = "CAS") {
        if (expression.isBlank() || result.isBlank()) return
        val record = HistoryRecord(expression = expression, result = result, category = category)
        historyList.add(0, record) // Insert at top
        if (historyList.size > MAX_HISTORY_SIZE) {
            historyList.removeAt(historyList.lastIndex)
        }
        saveToPrefs(context)
    }

    fun removeRecord(context: Context, record: HistoryRecord) {
        historyList.remove(record)
        saveToPrefs(context)
    }

    fun clearHistory(context: Context) {
        historyList.clear()
        saveToPrefs(context)
    }

    fun restoreFromBackup(context: Context, items: List<HistoryRecord>) {
        historyList.clear()
        historyList.addAll(items)
        saveToPrefs(context)
    }

    private fun saveToPrefs(context: Context) {
        try {
            val array = JSONArray()
            for (item in historyList) {
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("expression", item.expression)
                    put("result", item.result)
                    put("category", item.category)
                    put("timestamp", item.timestamp)
                }
                array.put(obj)
            }
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_HISTORY_JSON, array.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
