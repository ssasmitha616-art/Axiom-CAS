package com.axiom.studio.localization

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppLanguage(val code: String, val displayName: String, val flag: String) {
    ENGLISH("en", "English", "🇺🇸"),
    SINHALA("si", "සිංහල (Sinhala)", "🇱🇰"),
    SPANISH("es", "Español (Spanish)", "🇪🇸"),
    FRENCH("fr", "Français (French)", "🇫🇷"),
    GERMAN("de", "Deutsch (German)", "🇩🇪"),
    JAPANESE("ja", "日本語 (Japanese)", "🇯🇵")
}

object LanguageManager {
    private const val PREFS_NAME = "axiom_lang_prefs"
    private const val KEY_LANG = "selected_language"

    var currentLanguage by mutableStateOf(AppLanguage.ENGLISH)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val code = prefs.getString(KEY_LANG, AppLanguage.ENGLISH.code)
        currentLanguage = AppLanguage.values().find { it.code == code } ?: AppLanguage.ENGLISH
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        currentLanguage = language
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANG, language.code).apply()
    }

    // Translation dictionary for core UI headings and screen names
    fun getString(key: String): String {
        return when (currentLanguage) {
            AppLanguage.SINHALA -> getSinhalaString(key)
            AppLanguage.SPANISH -> getSpanishString(key)
            AppLanguage.FRENCH -> getFrenchString(key)
            AppLanguage.GERMAN -> getGermanString(key)
            AppLanguage.JAPANESE -> getJapaneseString(key)
            else -> getEnglishString(key)
        }
    }

    private fun getEnglishString(key: String): String = when (key) {
        "nav_cas" -> "CAS"
        "nav_graph" -> "Graph"
        "nav_matrix" -> "Matrix"
        "nav_constants" -> "Constants"
        "nav_finance" -> "Finance"
        "nav_code" -> "Code"
        "nav_sandbox" -> "Sandbox"
        "nav_stats" -> "Stats"
        "nav_units" -> "Units"
        "nav_ai" -> "Offline AI"
        "nav_wear" -> "Wear OS"
        "settings_title" -> "App Settings & Localization"
        "export_pdf" -> "Export PDF Report"
        "export_csv" -> "Export CSV Data"
        "backup_cloud" -> "Backup & Restore Data"
        "live_rates" -> "Live Exchange Rates"
        else -> key
    }

    private fun getSinhalaString(key: String): String = when (key) {
        "nav_cas" -> "CAS ගණකය"
        "nav_graph" -> "ප්‍රස්ථාර"
        "nav_matrix" -> "මැට්‍රික්ස්"
        "nav_constants" -> "නියතයන්"
        "nav_finance" -> "මූල්‍ය"
        "nav_code" -> "ප්‍රෝග්‍රැමර්"
        "nav_sandbox" -> "ස්ක්‍රිප්ට්"
        "nav_stats" -> "සංඛ්‍යානය"
        "nav_units" -> "ඒකක"
        "nav_ai" -> "Offline AI"
        "nav_wear" -> "Wear OS"
        "settings_title" -> "ඇප් සැකසුම් සහ භාෂාව"
        "export_pdf" -> "PDF වාර්තාව අපනයනය"
        "export_csv" -> "CSV දත්ත අපනයනය"
        "backup_cloud" -> "දත්ත සුරැකීම / නැවත ලබාගැනීම"
        "live_rates" -> "සජීවී විනිමය අනුපාත"
        else -> key
    }

    private fun getSpanishString(key: String): String = when (key) {
        "nav_cas" -> "CAS"
        "nav_graph" -> "Gráficos"
        "nav_matrix" -> "Matriz"
        "nav_constants" -> "Constantes"
        "nav_finance" -> "Finanzas"
        "nav_code" -> "Código"
        "nav_sandbox" -> "Script"
        "nav_stats" -> "Estadística"
        "nav_units" -> "Unidades"
        "nav_ai" -> "IA Offline"
        "nav_wear" -> "Wear OS"
        "settings_title" -> "Ajustes y Localización"
        "export_pdf" -> "Exportar Informe PDF"
        "export_csv" -> "Exportar Datos CSV"
        "backup_cloud" -> "Copia de Seguridad"
        "live_rates" -> "Tipos de Cambio en Vivo"
        else -> key
    }

    private fun getFrenchString(key: String): String = when (key) {
        "nav_cas" -> "CAS"
        "nav_graph" -> "Graphe"
        "nav_matrix" -> "Matrice"
        "nav_constants" -> "Constantes"
        "nav_finance" -> "Finance"
        "nav_code" -> "Code"
        "nav_sandbox" -> "Sandbox"
        "nav_stats" -> "Stats"
        "nav_units" -> "Unités"
        "nav_ai" -> "IA Hors-ligne"
        "nav_wear" -> "Wear OS"
        "settings_title" -> "Paramètres et Langue"
        "export_pdf" -> "Exporter Rapport PDF"
        "export_csv" -> "Exporter Données CSV"
        "backup_cloud" -> "Sauvegarde et Restauration"
        "live_rates" -> "Taux de Change en Direct"
        else -> key
    }

    private fun getGermanString(key: String): String = when (key) {
        "nav_cas" -> "CAS"
        "nav_graph" -> "Graph"
        "nav_matrix" -> "Matrix"
        "nav_constants" -> "Konstanten"
        "nav_finance" -> "Finanzen"
        "nav_code" -> "Code"
        "nav_sandbox" -> "Sandbox"
        "nav_stats" -> "Statistik"
        "nav_units" -> "Einheiten"
        "nav_ai" -> "Offline KI"
        "nav_wear" -> "Wear OS"
        "settings_title" -> "Einstellungen & Sprache"
        "export_pdf" -> "PDF-Bericht Exportieren"
        "export_csv" -> "CSV-Daten Exportieren"
        "backup_cloud" -> "Sicherung & Wiederherstellung"
        "live_rates" -> "Live-Wechselkurse"
        else -> key
    }

    private fun getJapaneseString(key: String): String = when (key) {
        "nav_cas" -> "CAS"
        "nav_graph" -> "グラフ"
        "nav_matrix" -> "行列"
        "nav_constants" -> "定数"
        "nav_finance" -> "金融"
        "nav_code" -> "コード"
        "nav_sandbox" -> "サンドボックス"
        "nav_stats" -> "統計"
        "nav_units" -> "単位"
        "nav_ai" -> "オフラインAI"
        "nav_wear" -> "Wear OS"
        "settings_title" -> "設定と言語"
        "export_pdf" -> "PDFレポート出力"
        "export_csv" -> "CSVデータ出力"
        "backup_cloud" -> "バックアップと復元"
        "live_rates" -> "リアルタイム為替レート"
        else -> key
    }
}
