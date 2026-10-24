package com.axiom.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.stats.*
import com.axiom.studio.ui.theme.*

@Composable
fun StatsRegressionScreen(
    modifier: Modifier = Modifier
) {
    var rawDataText by remember { mutableStateOf("1,2\n2,3.8\n3,6.1\n4,8.2\n5,9.9") }
    var regType by remember { mutableStateOf(RegressionType.LINEAR) }
    var regResult by remember { mutableStateOf<RegressionResult?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text("Statistical Regression & Curve Fitting", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text("Enter dataset (x, y) coordinates per line.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(12.dp))

        // Regression Type Selector
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RegressionType.values().take(3).forEach { type ->
                FilterChip(
                    selected = regType == type,
                    onClick = { regType = type },
                    label = { Text(type.label) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RegressionType.values().drop(3).forEach { type ->
                FilterChip(
                    selected = regType == type,
                    onClick = { regType = type },
                    label = { Text(type.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = rawDataText,
            onValueChange = { rawDataText = it },
            label = { Text("Data Points (x, y)") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("data_points_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val lines = rawDataText.lines()
                val points = lines.mapNotNull { line ->
                    val parts = line.split(",")
                    if (parts.size == 2) {
                        val x = parts[0].trim().toDoubleOrNull()
                        val y = parts[1].trim().toDoubleOrNull()
                        if (x != null && y != null) Pair(x, y) else null
                    } else null
                }
                regResult = RegressionEngine.fit(points, regType)
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier.fillMaxWidth().testTag("fit_curve_button")
        ) {
            Text("Fit Regression Model", fontWeight = FontWeight.Bold)
        }

        regResult?.let { res ->
            val context = androidx.compose.ui.platform.LocalContext.current
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Model: ${res.formulaDisplay}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AmberGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("R² Determination Coefficient: %.4f".format(res.rSquared), fontSize = 16.sp, color = NeonEmerald)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val lines = rawDataText.lines()
                            val points = lines.mapNotNull { line ->
                                val parts = line.split(",")
                                if (parts.size == 2) {
                                    val x = parts[0].trim().toDoubleOrNull()
                                    val y = parts[1].trim().toDoubleOrNull()
                                    if (x != null && y != null) Pair(x, y) else null
                                } else null
                            }
                            val xList = points.map { it.first }
                            val yList = points.map { it.second }
                            val file = com.axiom.studio.export.ReportExporter.generateRegressionCsv(context, res, xList, yList)
                            com.axiom.studio.export.ReportExporter.shareFile(context, file, "text/csv")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export Regression CSV Data")
                    }
                }
            }
        }
    }
}
