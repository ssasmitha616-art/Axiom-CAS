package com.axiom.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    var graphTab by remember { mutableStateOf(0) } // 0 = 2D Plotter, 1 = 3D Surface, 2 = Distributions

    // Vibrant Function Color Palette
    val colorPalette = remember { listOf(NeonCyan, AmberGold, DeepViolet, NeonEmerald, CoralRed) }

    // Dynamic 2D Functions List
    val functionList = remember {
        mutableStateListOf(
            GraphFunction2D(id = "F1", expressionStr = "sin(x) + 0.5*x", color = NeonCyan, showDerivative = false, isPolar = false, isVisible = true),
            GraphFunction2D(id = "F2", expressionStr = "cos(x)", color = AmberGold, showDerivative = false, isPolar = false, isVisible = true)
        )
    }

    var isPolarGlobal by remember { mutableStateOf(false) }

    // 3D Function State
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
        // Mode Selector Tab Row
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

        // Graph Plot Canvas Viewport
        Box(modifier = Modifier.weight(1.2f)) {
            when (graphTab) {
                0 -> Graph2DView(
                    functions = functionList.map { it.copy(isPolar = isPolarGlobal) }
                )
                1 -> Graph3DView(functionStr = f3dText)
                2 -> StatisticalDistributionPlot(
                    type = distType,
                    param1 = param1.toDoubleOrNull() ?: 0.0,
                    param2 = param2.toDoubleOrNull() ?: 1.0
                )
            }
        }

        // Bottom Function & Parameter Controls Drawer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.8f),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                when (graphTab) {
                    0 -> {
                        // Global 2D Mode Controls (Polar / Cartesian, Add Function)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = isPolarGlobal,
                                onClick = {
                                    isPolarGlobal = !isPolarGlobal
                                    if (isPolarGlobal) {
                                        if (functionList.isNotEmpty() && functionList[0].expressionStr == "sin(x) + 0.5*x") {
                                            functionList[0] = functionList[0].copy(expressionStr = "2*sin(4*theta)")
                                        }
                                    } else {
                                        if (functionList.isNotEmpty() && functionList[0].expressionStr == "2*sin(4*theta)") {
                                            functionList[0] = functionList[0].copy(expressionStr = "sin(x) + 0.5*x")
                                        }
                                    }
                                },
                                label = { Text(if (isPolarGlobal) "Polar Mode r(θ)" else "Cartesian y=f(x)", fontSize = 12.sp) }
                            )

                            Button(
                                onClick = {
                                    val nextIndex = functionList.size + 1
                                    val newColor = colorPalette[(nextIndex - 1) % colorPalette.size]
                                    val defaultExpr = if (isPolarGlobal) "3*cos(2*theta)" else "0.2*x^2 - 1"
                                    functionList.add(
                                        GraphFunction2D(
                                            id = "F$nextIndex",
                                            expressionStr = defaultExpr,
                                            color = newColor,
                                            showDerivative = false,
                                            isPolar = isPolarGlobal,
                                            isVisible = true
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("add_function_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Function", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dynamic Functions List
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(functionList) { index, fn ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Color Indicator Badge
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .background(fn.color, shape = CircleShape)
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Expression Text Field
                                        OutlinedTextField(
                                            value = fn.expressionStr,
                                            onValueChange = { newExpr ->
                                                functionList[index] = fn.copy(expressionStr = newExpr)
                                            },
                                            label = { Text("${fn.id}${if (isPolarGlobal) "(θ)" else "(x)"}", fontSize = 10.sp) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("graph_fn_input_${index + 1}"),
                                            singleLine = true,
                                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                                        )

                                        Spacer(modifier = Modifier.width(4.dp))

                                        // Derivative Overlay Toggle
                                        FilterChip(
                                            selected = fn.showDerivative,
                                            onClick = {
                                                functionList[index] = fn.copy(showDerivative = !fn.showDerivative)
                                            },
                                            label = { Text("f'", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.height(32.dp)
                                        )

                                        // Visibility Toggle
                                        IconButton(
                                            onClick = {
                                                functionList[index] = fn.copy(isVisible = !fn.isVisible)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (fn.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle Visibility",
                                                tint = if (fn.isVisible) MaterialTheme.colorScheme.primary else Color.Gray,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        // Delete Function Button
                                        if (functionList.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    functionList.removeAt(index)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Function",
                                                    tint = CoralRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = f3dText,
                            onValueChange = { f3dText = it },
                            label = { Text("Surface z = f(x, y)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("graph_3d_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Drag surface with one finger to rotate axes. Use floating + / - controls to zoom into features.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    2 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = distType == DistributionType.NORMAL,
                                onClick = { distType = DistributionType.NORMAL; param1 = "0.0"; param2 = "1.0" },
                                label = { Text("Normal (μ, σ)", fontSize = 12.sp) }
                            )
                            FilterChip(
                                selected = distType == DistributionType.BINOMIAL,
                                onClick = { distType = DistributionType.BINOMIAL; param1 = "20"; param2 = "0.5" },
                                label = { Text("Binomial (n, p)", fontSize = 12.sp) }
                            )
                            FilterChip(
                                selected = distType == DistributionType.POISSON,
                                onClick = { distType = DistributionType.POISSON; param1 = "5.0" },
                                label = { Text("Poisson (λ)", fontSize = 12.sp) }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = param1,
                                onValueChange = { param1 = it },
                                label = { Text("Param 1 (μ / n / λ)", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = param2,
                                onValueChange = { param2 = it },
                                label = { Text("Param 2 (σ / p)", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
