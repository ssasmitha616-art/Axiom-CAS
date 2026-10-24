package com.axiom.studio.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object CloudBackupManager {

    fun createBackupJson(context: Context): String {
        val root = JSONObject()
        root.put("version", "1.0")
        root.put("timestamp", System.currentTimeMillis())
        root.put("app", "Axiom Studio Enterprise")

        // 1. History records
        val historyArr = JSONArray()
        for (item in CalculationHistoryManager.historyList) {
            val h = JSONObject()
            h.put("id", item.id)
            h.put("expression", item.expression)
            h.put("result", item.result)
            h.put("category", item.category)
            h.put("timestamp", item.timestamp)
            historyArr.put(h)
        }
        root.put("history", historyArr)

        return root.toString(2)
    }

    fun exportBackupFile(context: Context): File {
        val json = createBackupJson(context)
        val file = File(context.cacheDir, "Axiom_Studio_Backup_${System.currentTimeMillis()}.json")
        file.writeText(json)
        return file
    }

    fun restoreBackupJson(context: Context, jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)

            if (root.has("history")) {
                val historyArr = root.getJSONArray("history")
                val restoredList = mutableListOf<HistoryRecord>()
                for (i in 0 until historyArr.length()) {
                    val h = historyArr.getJSONObject(i)
                    restoredList.add(
                        HistoryRecord(
                            id = h.optString("id", System.currentTimeMillis().toString()),
                            expression = h.optString("expression", ""),
                            result = h.optString("result", ""),
                            category = h.optString("category", "Restored"),
                            timestamp = h.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
                CalculationHistoryManager.restoreFromBackup(context, restoredList)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
