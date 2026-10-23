package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.programmer.*
import com.example.ui.theme.*

@Composable
fun ProgrammerScreen(
    modifier: Modifier = Modifier
) {
    var state by remember { mutableStateOf(ProgrammerState()) }
    var operandInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        // Base Display Table
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Base.values().forEach { base ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { state = state.copy(currentBase = base) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = base.name,
                            color = if (state.currentBase == base) AmberGold else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${base.prefix}${state.formatted(base)}",
                            color = if (state.currentBase == base) NeonCyan else TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 64-Bit Interactive Bit Toggles Grid
        Text("64-Bit Toggle Matrix", color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(DarkSurfaceVariant)
                .padding(8.dp)
        ) {
            for (row in 7 downTo 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (col in 7 downTo 0) {
                        val bitIdx = row * 8 + col
                        val isSet = ProgrammerEngine.isBitSet(state.value, bitIdx)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSet) NeonCyan else DarkSurface)
                                .clickable {
                                    val newVal = ProgrammerEngine.toggleBit(state.value, bitIdx)
                                    state = state.copy(value = newVal)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isSet) "1" else "0",
                                color = if (isSet) DarkBackground else TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Word Size & Signed Toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            WordSize.values().forEach { ws ->
                FilterChip(
                    selected = state.wordSize == ws,
                    onClick = { state = state.copy(wordSize = ws) },
                    label = { Text(ws.name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bitwise Logic Gates
        OutlinedTextField(
            value = operandInput,
            onValueChange = { operandInput = it },
            label = { Text("Operand Value (Decimal / Hex)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        val ops = listOf("AND", "OR", "XOR", "NOT", "SHL", "SHR", "ROL", "ROR")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ops.take(4).forEach { op ->
                    Button(
                        onClick = {
                            val opVal = operandInput.toLongOrNull() ?: operandInput.toLongOrNull(16) ?: 0L
                            val res = ProgrammerEngine.applyBitwise(state.value, state.wordSize, op, opVal)
                            state = state.copy(value = res)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepViolet),
                        modifier = Modifier.weight(1f).testTag("op_$op")
                    ) {
                        Text(op, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ops.drop(4).forEach { op ->
                    Button(
                        onClick = {
                            val opVal = operandInput.toLongOrNull() ?: 1L
                            val res = ProgrammerEngine.applyBitwise(state.value, state.wordSize, op, opVal)
                            state = state.copy(value = res)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepViolet),
                        modifier = Modifier.weight(1f).testTag("op_$op")
                    ) {
                        Text(op, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
