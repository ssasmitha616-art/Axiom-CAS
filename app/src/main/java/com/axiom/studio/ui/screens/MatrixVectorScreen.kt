package com.axiom.studio.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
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
import com.axiom.studio.history.CalculationHistoryManager
import com.axiom.studio.matrix.MatrixVectorEngine
import com.axiom.studio.matrix.MatrixVectorEngine.DoubleMatrix
import com.axiom.studio.matrix.MatrixVectorEngine.Vector3D
import com.axiom.studio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatrixVectorScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Matrix, 1: Vector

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
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Matrix Calculator", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("3D Vector Calculator", fontWeight = FontWeight.Bold) }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (selectedTab == 0) {
                MatrixCalculatorView()
            } else {
                VectorCalculatorView()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatrixCalculatorView() {
    val context = LocalContext.current
    var size by remember { mutableStateOf(3) } // 2, 3, 4

    // Cell states for Matrix A and Matrix B
    val matrixAData = remember(size) { mutableStateListOf(*Array(size * size) { "0" }) }
    val matrixBData = remember(size) { mutableStateListOf(*Array(size * size) { "0" }) }

    var resultText by remember { mutableStateOf("") }
    var resultTitle by remember { mutableStateOf("RESULT") }

    fun parseMatrix(data: List<String>): DoubleMatrix {
        return DoubleMatrix(size, size) { r, c ->
            data[r * size + c].toDoubleOrNull() ?: 0.0
        }
    }

    fun shareResult(text: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Matrix Calculation:\n$text")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Calculation Result"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Matrix Dimension:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4).forEach { n ->
                    FilterChip(
                        selected = size == n,
                        onClick = { size = n },
                        label = { Text("${n}x${n}") }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Matrix A Input Grid
        Text("Matrix A (${size}x${size}):", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until size) {
                        val index = r * size + c
                        OutlinedTextField(
                            value = matrixAData.getOrElse(index) { "0" },
                            onValueChange = { if (index < matrixAData.size) matrixAData[index] = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Matrix B Input Grid
        Text("Matrix B (${size}x${size}):", fontWeight = FontWeight.SemiBold, color = AmberGold)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until size) {
                        val index = r * size + c
                        OutlinedTextField(
                            value = matrixBData.getOrElse(index) { "0" },
                            onValueChange = { if (index < matrixBData.size) matrixBData[index] = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Matrix Operations:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))

        // Operation Buttons Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(matrixAData)
                            val det = mA.determinant()
                            resultTitle = "det(A)"
                            resultText = "%.6f".format(det)
                            CalculationHistoryManager.addRecord(context, "det(A) [${size}x${size}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("det(A)") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(matrixAData)
                            val inv = mA.inverse()
                            resultTitle = "inv(A) [A⁻¹]"
                            resultText = inv.formatString()
                            CalculationHistoryManager.addRecord(context, "inv(A) [${size}x${size}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("inv(A)") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(matrixAData)
                            val tr = mA.transpose()
                            resultTitle = "Aᵀ (Transpose)"
                            resultText = tr.formatString()
                            CalculationHistoryManager.addRecord(context, "Aᵀ [${size}x${size}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Aᵀ") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(matrixAData)
                            val mB = parseMatrix(matrixBData)
                            val add = mA + mB
                            resultTitle = "A + B"
                            resultText = add.formatString()
                            CalculationHistoryManager.addRecord(context, "A + B [${size}x${size}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("A + B") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(matrixAData)
                            val mB = parseMatrix(matrixBData)
                            val mult = mA * mB
                            resultTitle = "A × B"
                            resultText = mult.formatString()
                            CalculationHistoryManager.addRecord(context, "A × B [${size}x${size}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("A × B") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(matrixAData)
                            val rref = mA.rref()
                            val rank = mA.rank()
                            val trace = mA.trace()
                            resultTitle = "A Analysis (RREF, Rank, Trace)"
                            resultText = "Rank = $rank\nTrace = %.4f\n\nRREF(A):\n${rref.formatString()}".format(trace)
                            CalculationHistoryManager.addRecord(context, "Rank & RREF(A)", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Rank/RREF") }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (resultText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(resultTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        IconButton(onClick = { shareResult("$resultTitle:\n$resultText") }) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = resultText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun VectorCalculatorView() {
    val context = LocalContext.current

    var ax by remember { mutableStateOf("1") }
    var ay by remember { mutableStateOf("2") }
    var az by remember { mutableStateOf("3") }

    var bx by remember { mutableStateOf("4") }
    var by by remember { mutableStateOf("5") }
    var bz by remember { mutableStateOf("6") }

    var resultText by remember { mutableStateOf("") }
    var resultTitle by remember { mutableStateOf("VECTOR RESULT") }

    fun parseVectorA() = Vector3D(ax.toDoubleOrNull() ?: 0.0, ay.toDoubleOrNull() ?: 0.0, az.toDoubleOrNull() ?: 0.0)
    fun parseVectorB() = Vector3D(bx.toDoubleOrNull() ?: 0.0, by.toDoubleOrNull() ?: 0.0, bz.toDoubleOrNull() ?: 0.0)

    fun shareResult(text: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Vector Result:\n$text")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Vector Calculation"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Vector A (ax, ay, az):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = ax, onValueChange = { ax = it }, label = { Text("ax") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = ay, onValueChange = { ay = it }, label = { Text("ay") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = az, onValueChange = { az = it }, label = { Text("az") }, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Vector B (bx, by, bz):", fontWeight = FontWeight.Bold, color = AmberGold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = bx, onValueChange = { bx = it }, label = { Text("bx") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = by, onValueChange = { by = it }, label = { Text("by") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = bz, onValueChange = { bz = it }, label = { Text("bz") }, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Vector Operations:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val dot = va.dot(vb)
                    resultTitle = "Dot Product (a · b)"
                    resultText = "a · b = %.6f".format(dot)
                    CalculationHistoryManager.addRecord(context, "a · b", resultText, "Vector")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Dot (a · b)") }

            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val cross = va.cross(vb)
                    resultTitle = "Cross Product (a × b)"
                    resultText = "a × b = ${cross.formatString()}"
                    CalculationHistoryManager.addRecord(context, "a × b", resultText, "Vector")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Cross (a × b)") }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val rad = va.angleWith(vb)
                    val deg = Math.toDegrees(rad)
                    resultTitle = "Angle Between Vectors"
                    resultText = "θ = %.4f° (%.4f rad)".format(deg, rad)
                    CalculationHistoryManager.addRecord(context, "Angle(a, b)", resultText, "Vector")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Angle (θ)") }

            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val magA = va.magnitude()
                    val magB = vb.magnitude()
                    val unitA = va.unitVector()
                    val unitB = vb.unitVector()
                    resultTitle = "Magnitudes & Unit Vectors"
                    resultText = "|a| = %.4f, Unit(a) = %s\n|b| = %.4f, Unit(b) = %s".format(magA, unitA.formatString(), magB, unitB.formatString())
                    CalculationHistoryManager.addRecord(context, "Magnitudes & Unit Vectors", resultText, "Vector")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Magnitude / Unit") }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (resultText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(resultTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        IconButton(onClick = { shareResult("$resultTitle:\n$resultText") }) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = resultText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
