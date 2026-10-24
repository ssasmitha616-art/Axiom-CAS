package com.axiom.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.graphics.*
import com.axiom.studio.ui.theme.*

@Composable
fun GrapherScreen(
    modifier: Modifier = Modifier
) {
    var graphTab by remember { mutableStateOf(0) } // 0 = 2D, 1 = 3D, 2 = Stats Distributions

    // 2D State
    var f1Text by remember { mutableStateOf("sin(x) + 0.5*x") }
    var f2Text by remember { mutableStateOf("cos(x)") }
    var showDeriv by remember { mutableStateOf(false) }
    var isPolar by remember { mutableStateOf(false) }

    // 3D State
    var f3dText by remember { mutableStateOf("sin(sqrt(x^2 + y^2))") }

    // Stats State
    var distType by remember { mutableStateOf(DistributionType.NORMAL) }
    var param1 by remember { mutableStateOf("0.0") }
    var param2 by remember { mutableStateOf("1.0") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Mode Selector Row
        TabRow(
            selectedTabIndex = graphTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(selected = graphTab == 0, onClick = { graphTab = 0 }) {
                Text(
                    text = "2D Plotter",
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Tab(selected = graphTab == 1, onClick = { graphTab = 1 }) {
                Text(
                    text = "3D Surface",
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Tab(selected = graphTab == 2, onClick = { graphTab = 2 }) {
                Text(
                    text = "Distributions",
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (graphTab) {
                0 -> Graph2DView(
                    functions = listOf(
                        GraphFunction2D("1", f1Text, NeonCyan, showDeriv, isPolar),
                        GraphFunction2D("2", f2Text, AmberGold, false, isPolar)
                    )
                )
                1 -> Graph3DView(functionStr = f3dText)
                2 -> StatisticalDistributionPlot(
                    type = distType,
                    param1 = param1.toDoubleOrNull() ?: 0.0,
                    param2 = param2.toDoubleOrNull() ?: 1.0
                )
            }
        }

        // Controls Panel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                when (graphTab) {
                    0 -> {
                        OutlinedTextField(
                            value = f1Text,
                            onValueChange = { f1Text = it },
                            label = { Text(if (isPolar) "Polar Function r(theta)" else "Function f1(x)") },
                            modifier = Modifier.fillMaxWidth().testTag("graph_f1_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = showDeriv,
                                onClick = { showDeriv = !showDeriv },
                                label = { Text("Derivative Overlay") }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = isPolar,
                                onClick = {
                                    isPolar = !isPolar
                                    if (isPolar) {
                                        if (f1Text == "sin(x) + 0.5*x") f1Text = "2*sin(4*theta)"
                                    } else {
                                        if (f1Text == "2*sin(4*theta)") f1Text = "sin(x) + 0.5*x"
                                    }
                                },
                                label = { Text("Polar Mode r(θ)") }
                            )
                        }
                    }
                    1 -> {
                        OutlinedTextField(
                            value = f3dText,
                            onValueChange = { f3dText = it },
                            label = { Text("Surface z = f(x, y)") },
                            modifier = Modifier.fillMaxWidth().testTag("graph_3d_input"),
                            singleLine = true
                        )
                        Text(
                            "Drag to rotate 3D view around X and Y axes.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    2 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = distType == DistributionType.NORMAL,
                                onClick = { distType = DistributionType.NORMAL; param1 = "0.0"; param2 = "1.0" },
                                label = { Text("Normal (μ, σ)") }
                            )
                            FilterChip(
                                selected = distType == DistributionType.BINOMIAL,
                                onClick = { distType = DistributionType.BINOMIAL; param1 = "20"; param2 = "0.5" },
                                label = { Text("Binomial (n, p)") }
                            )
                            FilterChip(
                                selected = distType == DistributionType.POISSON,
                                onClick = { distType = DistributionType.POISSON; param1 = "5.0" },
                                label = { Text("Poisson (λ)") }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = param1,
                                onValueChange = { param1 = it },
                                label = { Text("Param 1 (μ / n / λ)") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = param2,
                                onValueChange = { param2 = it },
                                label = { Text("Param 2 (σ / p)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
