package com.axiom.studio.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.programmer.*
import com.axiom.studio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgrammerScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Base Conv, 1: IEEE 754 Float, 2: Bitwise Logic

    // Base Conv State
    var decInput by remember { mutableStateOf("255") }

    // IEEE 754 State
    var floatInput by remember { mutableStateOf("3.14159265") }

    // Bitwise Logic State
    var valA by remember { mutableStateOf("240") } // 0xF0
    var valB by remember { mutableStateOf("15") }  // 0x0F
    var bitwiseRes by remember { mutableStateOf("") }

    fun shareResult(text: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Programmer Suite:\n$text")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Result"))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Base Converter", fontWeight = FontWeight.Bold) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("IEEE 754 Float", fontWeight = FontWeight.Bold) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Bitwise Logic", fontWeight = FontWeight.Bold) })
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (selectedTab) {
                0 -> {
                    Text("Base Systems Converter", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = decInput,
                        onValueChange = { decInput = it },
                        label = { Text("Decimal Value (Base 10)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val numLong = decInput.toLongOrNull() ?: 0L
                    val bin = numLong.toString(2)
                    val oct = numLong.toString(8)
                    val hex = numLong.toString(16).uppercase()

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("BINARY (BIN):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                Text("0b $bin", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Divider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("OCTAL (OCT):", fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 13.sp)
                                Text("0o $oct", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Divider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("DECIMAL (DEC):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                                Text("$numLong", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Divider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("HEXADECIMAL (HEX):", fontWeight = FontWeight.Bold, color = CoralRed, fontSize = 13.sp)
                                Text("0x $hex", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { shareResult("DEC: $numLong\nBIN: 0b $bin\nHEX: 0x $hex\nOCT: 0o $oct") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Conversion")
                    }
                }
                1 -> {
                    Text("IEEE 754 Floating-Point Inspector", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Text("Inspect Sign, Exponent, and Mantissa bits.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = floatInput,
                        onValueChange = { floatInput = it },
                        label = { Text("Floating Point Number") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val valDouble = floatInput.toDoubleOrNull() ?: 0.0
                    val inspect = ProgrammerEngine.inspectFloat64(valDouble)

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("64-bit Double Precision Analysis", fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 14.sp)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sign Bit (1b):", fontWeight = FontWeight.Bold, color = CoralRed)
                                Text(inspect.signBit, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Exponent (11b):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(inspect.exponentBits, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Mantissa / Fraction (52b):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(inspect.mantissaBits, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                            }

                            Divider(modifier = Modifier.padding(vertical = 6.dp))

                            Text("Hex Representations:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Float32 Hex: 0x ${inspect.hex32}", fontFamily = FontFamily.Monospace)
                            Text("Float64 Hex: 0x ${inspect.hex64}", fontFamily = FontFamily.Monospace)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { shareResult("IEEE 754 [$valDouble]:\nSign: ${inspect.signBit}\nExp: ${inspect.exponentBits}\nMantissa: ${inspect.mantissaBits}\nHex64: 0x${inspect.hex64}") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Floating Point Inspection")
                    }
                }
                2 -> {
                    Text("Bitwise Logic Operations", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = valA, onValueChange = { valA = it }, label = { Text("Operand A") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = valB, onValueChange = { valB = it }, label = { Text("Operand B / Shift") }, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val a = valA.toLongOrNull() ?: 0L
                    val b = valB.toLongOrNull() ?: 0L

                    val ops = listOf("AND", "OR", "XOR", "NAND", "NOR", "NOT", "SHL", "SHR")

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ops.take(4).forEach { op ->
                                Button(
                                    onClick = {
                                        val res = ProgrammerEngine.bitwiseOp(a, b, op)
                                        bitwiseRes = "$op = $res (0x${res.toString(16).uppercase()}, 0b${res.toString(2)})"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(op, fontWeight = FontWeight.Bold) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ops.drop(4).forEach { op ->
                                Button(
                                    onClick = {
                                        val res = ProgrammerEngine.bitwiseOp(a, b, op)
                                        bitwiseRes = "$op = $res (0x${res.toString(16).uppercase()}, 0b${res.toString(2)})"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(op, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    if (bitwiseRes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("BITWISE RESULT:", fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(bitwiseRes, fontFamily = FontFamily.Monospace, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
