package com.axiom.studio.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.stats.*
import com.axiom.studio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }

    var inputVal by remember { mutableStateOf("100") }

    val catUnits = UnitCurrencyConverter.UNITS[category] ?: emptyList()
    var fromUnit by remember(category) { mutableStateOf(catUnits.firstOrNull()?.symbol ?: "m") }
    var toUnit by remember(category) { mutableStateOf(catUnits.getOrNull(1)?.symbol ?: "km") }

    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }

    // Timezone specific states
    var timeInput by remember { mutableStateOf("14:30") } // HH:mm
    var fromTz by remember { mutableStateOf(UnitCurrencyConverter.TIMEZONES[0]) }
    var toTz by remember { mutableStateOf(UnitCurrencyConverter.TIMEZONES[4]) }
    var fromTzExpanded by remember { mutableStateOf(false) }
    var toTzExpanded by remember { mutableStateOf(false) }

    val valDouble = inputVal.toDoubleOrNull() ?: 0.0
    val convertedVal = UnitCurrencyConverter.convert(valDouble, category, fromUnit, toUnit)

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Unit Conversion Result", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Result Copied!", Toast.LENGTH_SHORT).show()
    }

    fun shareResult(text: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Conversion Result:\n$text")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Result"))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Smart Multi-Category Converter", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(12.dp))

        // Category Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(UnitCategory.values()) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = {
                        category = cat
                        val newUnits = UnitCurrencyConverter.UNITS[cat] ?: emptyList()
                        fromUnit = newUnits.firstOrNull()?.symbol ?: ""
                        toUnit = newUnits.getOrNull(1)?.symbol ?: ""
                    },
                    label = { Text(cat.title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (category == UnitCategory.TIMEZONE) {
            // Timezone Converter UI
            Text("Timezone Converter", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = timeInput,
                onValueChange = { timeInput = it },
                label = { Text("Time (24-hour HH:mm, e.g. 14:30)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // From Timezone Dropdown
                ExposedDropdownMenuBox(
                    expanded = fromTzExpanded,
                    onExpandedChange = { fromTzExpanded = !fromTzExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = fromTz.first,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("From Zone") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromTzExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = fromTzExpanded,
                        onDismissRequest = { fromTzExpanded = false }
                    ) {
                        UnitCurrencyConverter.TIMEZONES.forEach { tz ->
                            DropdownMenuItem(
                                text = { Text(tz.first) },
                                onClick = {
                                    fromTz = tz
                                    fromTzExpanded = false
                                }
                            )
                        }
                    }
                }

                // Swap Button
                IconButton(onClick = {
                    val temp = fromTz
                    fromTz = toTz
                    toTz = temp
                }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap Timezones", tint = MaterialTheme.colorScheme.primary)
                }

                // To Timezone Dropdown
                ExposedDropdownMenuBox(
                    expanded = toTzExpanded,
                    onExpandedChange = { toTzExpanded = !toTzExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = toTz.first,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To Zone") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toTzExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = toTzExpanded,
                        onDismissRequest = { toTzExpanded = false }
                    ) {
                        UnitCurrencyConverter.TIMEZONES.forEach { tz ->
                            DropdownMenuItem(
                                text = { Text(tz.first) },
                                onClick = {
                                    toTz = tz
                                    toTzExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val parts = timeInput.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 12
            val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val tzResult = UnitCurrencyConverter.convertTimezone(hour, min, fromTz.second, toTz.second)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CONVERTED TIME", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Row {
                            IconButton(onClick = { copyToClipboard(tzResult) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { shareResult("${timeInput} (${fromTz.first}) = $tzResult (${toTz.first})") }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tzResult,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        } else {
            // General Unit & Currency Converter UI
            OutlinedTextField(
                value = inputVal,
                onValueChange = { inputVal = it },
                label = { Text("Input Value") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // From Unit Dropdown
                ExposedDropdownMenuBox(
                    expanded = fromExpanded,
                    onExpandedChange = { fromExpanded = !fromExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = fromUnit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("From Unit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = fromExpanded,
                        onDismissRequest = { fromExpanded = false }
                    ) {
                        catUnits.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.name} (${u.symbol})") },
                                onClick = {
                                    fromUnit = u.symbol
                                    fromExpanded = false
                                }
                            )
                        }
                    }
                }

                // Swap Button
                IconButton(onClick = {
                    val temp = fromUnit
                    fromUnit = toUnit
                    toUnit = temp
                }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap Units", tint = MaterialTheme.colorScheme.primary)
                }

                // To Unit Dropdown
                ExposedDropdownMenuBox(
                    expanded = toExpanded,
                    onExpandedChange = { toExpanded = !toExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = toUnit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To Unit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = toExpanded,
                        onDismissRequest = { toExpanded = false }
                    ) {
                        catUnits.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.name} (${u.symbol})") },
                                onClick = {
                                    toUnit = u.symbol
                                    toExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val numFormatted = "%.6f".format(convertedVal).trimEnd('0').trimEnd('.')

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CONVERTED RESULT", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Row {
                            IconButton(onClick = { copyToClipboard("$numFormatted $toUnit") }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { shareResult("$inputVal $fromUnit = $numFormatted $toUnit") }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$numFormatted $toUnit",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
