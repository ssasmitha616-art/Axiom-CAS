package com.axiom.studio.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.ui.theme.*

@Composable
fun Keypad(
    onKeyClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isShift by remember { mutableStateOf(false) }

    val rows = if (!isShift) {
        listOf(
            listOf("SHIFT", "d/dx", "∫", "x", "^", "CLEAR"),
            listOf("sin", "cos", "tan", "ln", "sqrt", "DEL"),
            listOf("7", "8", "9", "/", "(", ")"),
            listOf("4", "5", "6", "*", "e", "pi"),
            listOf("1", "2", "3", "-", "[", "]"),
            listOf("0", ".", "=", "+", ",", "SOLVE")
        )
    } else {
        listOf(
            listOf("SHIFT", "lim", "taylor", "y", "root", "CLEAR"),
            listOf("asin", "acos", "atan", "log10", "abs", "DEL"),
            listOf("det", "inv", "rref", "rank", "eigen", "matrix"),
            listOf("fact", "gamma", "sinh", "cosh", "tanh", "exp"),
            listOf("PV", "FV", "PMT", "I/Y", "N", "NPV"),
            listOf("HEX", "BIN", "AND", "OR", "XOR", "EQUAL")
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KeypadBackground)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { label ->
                    val isSpecial = label in listOf("CLEAR", "DEL", "=", "SOLVE", "EQUAL")
                    val isAction = label in listOf("+", "-", "*", "/", "^", "SHIFT")

                    val btnColor = when {
                        label == "SHIFT" && isShift -> AmberGold
                        label == "=" || label == "SOLVE" || label == "EQUAL" -> NeonCyan
                        label == "CLEAR" || label == "DEL" -> CoralRed.copy(alpha = 0.85f)
                        isAction -> KeypadButtonSpecial
                        isSpecial -> DeepViolet
                        else -> DarkSurfaceVariant
                    }

                    val textColor = when {
                        label == "SHIFT" && isShift -> DarkBackground
                        label == "=" || label == "SOLVE" || label == "EQUAL" -> DarkBackground
                        else -> TextPrimary
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(btnColor)
                            .testTag("key_$label")
                            .clickable {
                                if (label == "SHIFT") {
                                    isShift = !isShift
                                } else {
                                    onKeyClick(label)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
