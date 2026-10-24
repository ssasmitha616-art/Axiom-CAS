package com.axiom.studio.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.export.ReportExporter
import com.axiom.studio.history.CalculationHistoryManager
import com.axiom.studio.history.CloudBackupManager
import com.axiom.studio.localization.AppLanguage
import com.axiom.studio.localization.LanguageManager
import com.axiom.studio.ui.theme.AccentTheme
import com.axiom.studio.ui.theme.ThemeMode
import com.axiom.studio.ui.theme.ThemeSettingsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showBackupDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(LanguageManager.getString("settings_title"), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Language Selector
                Text("App Language / භාෂාව:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppLanguage.values().forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (LanguageManager.currentLanguage == lang) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { LanguageManager.setLanguage(context, lang) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = LanguageManager.currentLanguage == lang,
                                onClick = { LanguageManager.setLanguage(context, lang) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${lang.flag} ${lang.displayName}", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                    }
                }

                HorizontalDivider()

                // Theme Mode Selection
                Text("UI Theme Mode:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ThemeMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (ThemeSettingsManager.themeMode == mode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { ThemeSettingsManager.updateThemeMode(context, mode) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = ThemeSettingsManager.themeMode == mode,
                                onClick = { ThemeSettingsManager.updateThemeMode(context, mode) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(mode.title, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                    }
                }

                HorizontalDivider()

                // Accent Color Selection
                Text("Primary Accent Color:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AccentTheme.values()) { accent ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent.color)
                                .clickable { ThemeSettingsManager.updateAccentTheme(context, accent) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (ThemeSettingsManager.accentTheme == accent) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Cloud Backup & Export Options
                Text("Cloud Backup & History Export:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Button(
                    onClick = {
                        val file = CloudBackupManager.exportBackupFile(context)
                        ReportExporter.shareFile(context, file, "application/json")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export Axiom Cloud Backup (.json)")
                }

                OutlinedButton(
                    onClick = {
                        val file = ReportExporter.generateHistoryCsv(context, CalculationHistoryManager.historyList)
                        ReportExporter.shareFile(context, file, "text/csv")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export Calculation History (.csv)")
                }

                HorizontalDivider()

                // Clear History Option
                OutlinedButton(
                    onClick = {
                        CalculationHistoryManager.clearHistory(context)
                        Toast.makeText(context, "Calculation history cleared!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Calculation History")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
