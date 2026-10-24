package com.axiom.studio.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.cas.Parser
import com.axiom.studio.cas.evaluate
import com.axiom.studio.ui.theme.AmberGold

@Composable
fun WearCompanionScreen() {
    val context = LocalContext.current
    var displayExpr by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Wear OS Watch Container Frame (Round)
        Box(
            modifier = Modifier
                .size(310.dp)
                .clip(CircleShape)
                .background(Color(0xFF121212))
                .border(3.dp, AmberGold, CircleShape)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                // Header Label
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Watch,
                        contentDescription = "Wear OS Companion",
                        tint = AmberGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "WEAR COMPANION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberGold
                    )
                }

                // Display
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = displayExpr.ifEmpty { "0" },
                        fontSize = 13.sp,
                        color = Color.LightGray,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = resultText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }

                // Mini Keypad Grid for Watch Screen
                val keys = listOf(
                    listOf("7", "8", "9", "/"),
                    listOf("4", "5", "6", "*"),
                    listOf("1", "2", "3", "-"),
                    listOf("C", "0", "=", "+")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    keys.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                val btnColor = when (key) {
                                    "=" -> AmberGold
                                    "C" -> MaterialTheme.colorScheme.error
                                    "+", "-", "*", "/" -> MaterialTheme.colorScheme.primary
                                    else -> Color(0xFF2C2C2C)
                                }
                                val txtColor = if (key == "=" || key == "C") Color.Black else Color.White

                                Box(
                                    modifier = Modifier
                                        .size(42.dp, 32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(btnColor)
                                        .clickable {
                                            when (key) {
                                                "C" -> {
                                                    displayExpr = ""
                                                    resultText = "0"
                                                }
                                                "=" -> {
                                                    if (displayExpr.isNotEmpty()) {
                                                        try {
                                                            val evalVal = Parser(displayExpr).parse().evaluate()
                                                            val res = if (evalVal == evalVal.toLong().toDouble()) {
                                                                evalVal.toLong().toString()
                                                            } else {
                                                                "%.4f".format(evalVal).trimEnd('0').trimEnd('.')
                                                            }
                                                            resultText = res
                                                        } catch (e: Exception) {
                                                            resultText = "Err"
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    displayExpr += key
                                                }
                                            }
                                        }
                                        .testTag("wear_key_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = txtColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
