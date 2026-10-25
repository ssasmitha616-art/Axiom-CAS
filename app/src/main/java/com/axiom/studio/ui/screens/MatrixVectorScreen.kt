package com.axiom.studio.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.history.CalculationHistoryManager
import com.axiom.studio.matrix.MatrixVectorEngine
import com.axiom.studio.matrix.MatrixVectorEngine.DoubleMatrix
import com.axiom.studio.matrix.MatrixVectorEngine.Vector3D
import com.axiom.studio.ui.theme.*
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatrixVectorScreen(
    modifier: Modifier = Modifier
) {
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
                text = { Text("Matrix Calculator", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_matrix_calculator")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("3D Vector Calculator", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_vector_calculator")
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
    val clipboardManager = LocalClipboardManager.current

    var rowsA by remember { mutableStateOf(3) }
    var colsA by remember { mutableStateOf(3) }

    var rowsB by remember { mutableStateOf(3) }
    var colsB by remember { mutableStateOf(3) }

    var scalarK by remember { mutableStateOf("2") }
    var powerK by remember { mutableStateOf("2") }

    // Grid data stored as mutable state list
    val matrixAData = remember { mutableStateListOf(*Array(25) { if (it % 6 == 0) "1" else "0" }) }
    val matrixBData = remember { mutableStateListOf(*Array(25) { if (it % 6 == 0) "1" else "0" }) }

    var lastResultMatrix by remember { mutableStateOf<DoubleMatrix?>(null) }
    var resultText by remember { mutableStateOf("") }
    var resultTitle by remember { mutableStateOf("RESULT") }

    fun parseMatrix(rows: Int, cols: Int, data: List<String>): DoubleMatrix {
        return DoubleMatrix(rows, cols) { r, c ->
            val idx = r * cols + c
            if (idx < data.size) MatrixVectorEngine.parseExpr(data[idx]) else 0.0
        }
    }

    fun copyToClipboard(text: String) {
        clipboardManager.setText(AnnotatedString(text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun shareResult(text: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Matrix Calculation:\n$text")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Calculation Result"))
    }

    fun fillIdentityA() {
        for (r in 0 until rowsA) {
            for (c in 0 until colsA) {
                val idx = r * colsA + c
                if (idx < matrixAData.size) {
                    matrixAData[idx] = if (r == c) "1" else "0"
                }
            }
        }
    }

    fun fillRandomA() {
        for (r in 0 until rowsA) {
            for (c in 0 until colsA) {
                val idx = r * colsA + c
                if (idx < matrixAData.size) {
                    matrixAData[idx] = Random.nextInt(-9, 10).toString()
                }
            }
        }
    }

    fun clearA() {
        for (i in 0 until matrixAData.size) matrixAData[i] = "0"
    }

    fun clearB() {
        for (i in 0 until matrixBData.size) matrixBData[i] = "0"
    }

    fun swapAandB() {
        for (i in 0 until 25) {
            val temp = matrixAData[i]
            matrixAData[i] = matrixBData[i]
            matrixBData[i] = temp
        }
        val tempR = rowsA
        val tempC = colsA
        rowsA = rowsB
        colsA = colsB
        rowsB = tempR
        colsB = tempC
    }

    fun copyResultToMatrixA() {
        val res = lastResultMatrix ?: return
        rowsA = res.rows.coerceIn(1, 5)
        colsA = res.cols.coerceIn(1, 5)
        for (r in 0 until rowsA) {
            for (c in 0 until colsA) {
                val idx = r * colsA + c
                val valStr = "%.4f".format(res.data[r][c]).trimEnd('0').trimEnd('.')
                if (idx < matrixAData.size) {
                    matrixAData[idx] = if (valStr == "-0") "0" else valStr
                }
            }
        }
        Toast.makeText(context, "Result loaded into Matrix A", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Matrix A Dimension Controls & Preset Chips
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Matrix A Dimension:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = rowsA == 2 && colsA == 2,
                            onClick = { rowsA = 2; colsA = 2 },
                            label = { Text("2x2") },
                            modifier = Modifier.testTag("dim_2x2_a")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        FilterChip(
                            selected = rowsA == 3 && colsA == 3,
                            onClick = { rowsA = 3; colsA = 3 },
                            label = { Text("3x3") },
                            modifier = Modifier.testTag("dim_3x3_a")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        FilterChip(
                            selected = rowsA == 4 && colsA == 4,
                            onClick = { rowsA = 4; colsA = 4 },
                            label = { Text("4x4") },
                            modifier = Modifier.testTag("dim_4x4_a")
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text("Rows: $rowsA", fontSize = 13.sp)
                    IconButton(onClick = { if (rowsA > 1) rowsA-- }, modifier = Modifier.size(32.dp)) {
                        Text("-", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { if (rowsA < 5) rowsA++ }, modifier = Modifier.size(32.dp)) {
                        Text("+", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Cols: $colsA", fontSize = 13.sp)
                    IconButton(onClick = { if (colsA > 1) colsA-- }, modifier = Modifier.size(32.dp)) {
                        Text("-", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { if (colsA < 5) colsA++ }, modifier = Modifier.size(32.dp)) {
                        Text("+", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Matrix A Input Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Matrix A (${rowsA}x${colsA}):", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Row {
                TextButton(onClick = { fillIdentityA() }, modifier = Modifier.testTag("btn_identity_a")) { Text("Identity", fontSize = 12.sp) }
                TextButton(onClick = { fillRandomA() }, modifier = Modifier.testTag("btn_random_a")) { Text("Random", fontSize = 12.sp) }
                TextButton(onClick = { clearA() }, modifier = Modifier.testTag("btn_clear_a")) { Text("Clear", fontSize = 12.sp) }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rowsA) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until colsA) {
                            val index = r * colsA + c
                            OutlinedTextField(
                                value = matrixAData.getOrElse(index) { "0" },
                                onValueChange = { newValue ->
                                    if (index < matrixAData.size) matrixAData[index] = newValue
                                },
                                modifier = Modifier
                                    .width(72.dp)
                                    .testTag("cell_a_${r}_${c}"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontSize = 14.sp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Matrix B Dimension & Input Grid
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Matrix B Dimension:", fontWeight = FontWeight.Bold, color = AmberGold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = rowsB == 2 && colsB == 2,
                            onClick = { rowsB = 2; colsB = 2 },
                            label = { Text("2x2") },
                            modifier = Modifier.testTag("dim_2x2_b")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        FilterChip(
                            selected = rowsB == 3 && colsB == 3,
                            onClick = { rowsB = 3; colsB = 3 },
                            label = { Text("3x3") },
                            modifier = Modifier.testTag("dim_3x3_b")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        FilterChip(
                            selected = rowsB == 4 && colsB == 4,
                            onClick = { rowsB = 4; colsB = 4 },
                            label = { Text("4x4") },
                            modifier = Modifier.testTag("dim_4x4_b")
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text("Rows: $rowsB", fontSize = 13.sp)
                    IconButton(onClick = { if (rowsB > 1) rowsB-- }, modifier = Modifier.size(32.dp)) {
                        Text("-", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { if (rowsB < 5) rowsB++ }, modifier = Modifier.size(32.dp)) {
                        Text("+", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Cols: $colsB", fontSize = 13.sp)
                    IconButton(onClick = { if (colsB > 1) colsB-- }, modifier = Modifier.size(32.dp)) {
                        Text("-", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { if (colsB < 5) colsB++ }, modifier = Modifier.size(32.dp)) {
                        Text("+", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Matrix B (${rowsB}x${colsB}):", fontWeight = FontWeight.SemiBold, color = AmberGold)
            Row {
                TextButton(onClick = { swapAandB() }, modifier = Modifier.testTag("btn_swap_ab")) { Text("Swap A↔B", fontSize = 12.sp) }
                TextButton(onClick = { clearB() }, modifier = Modifier.testTag("btn_clear_b")) { Text("Clear", fontSize = 12.sp) }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rowsB) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until colsB) {
                            val index = r * colsB + c
                            OutlinedTextField(
                                value = matrixBData.getOrElse(index) { "0" },
                                onValueChange = { newValue ->
                                    if (index < matrixBData.size) matrixBData[index] = newValue
                                },
                                modifier = Modifier
                                    .width(72.dp)
                                    .testTag("cell_b_${r}_${c}"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontSize = 14.sp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Single Matrix Operations (A):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))

        // Operation Buttons Grid for Matrix A
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val det = mA.determinant()
                            lastResultMatrix = null
                            resultTitle = "det(A)"
                            resultText = "det(A) = %.6f".format(det)
                            CalculationHistoryManager.addRecord(context, "det(A) [${rowsA}x${colsA}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_det")
                ) { Text("det(A)") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val inv = mA.inverse()
                            lastResultMatrix = inv
                            resultTitle = "Inverse (A⁻¹)"
                            resultText = inv.formatString()
                            CalculationHistoryManager.addRecord(context, "inv(A) [${rowsA}x${colsA}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_inv")
                ) { Text("A⁻¹") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val tr = mA.transpose()
                            lastResultMatrix = tr
                            resultTitle = "Aᵀ (Transpose)"
                            resultText = tr.formatString()
                            CalculationHistoryManager.addRecord(context, "Aᵀ [${rowsA}x${colsA}]", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_transpose")
                ) { Text("Aᵀ") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val adj = mA.adjugate()
                            lastResultMatrix = adj
                            resultTitle = "Adjugate / Cofactor (adj A)"
                            resultText = adj.formatString()
                            CalculationHistoryManager.addRecord(context, "adj(A)", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_adj")
                ) { Text("adj(A)") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val rref = mA.rref()
                            val rank = mA.rank()
                            val traceStr = if (mA.isSquare()) "Trace = %.4f\n".format(mA.trace()) else ""
                            lastResultMatrix = rref
                            resultTitle = "Rank & RREF(A)"
                            resultText = "Rank = $rank\n${traceStr}\nRREF(A):\n${rref.formatString()}"
                            CalculationHistoryManager.addRecord(context, "Rank & RREF(A)", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_rref")
                ) { Text("Rank/RREF") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val evs = mA.eigenvalues()
                            lastResultMatrix = null
                            resultTitle = "Eigenvalues λ(A)"
                            resultText = if (evs.isNotEmpty()) {
                                evs.mapIndexed { idx, v -> "λ%d = %.4f".format(idx + 1, v) }.joinToString("\n")
                            } else {
                                "No real eigenvalues found (or matrix > 3x3)"
                            }
                            CalculationHistoryManager.addRecord(context, "Eigenvalues λ(A)", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_eigen")
                ) { Text("Eigen λ") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val (L, U) = mA.luDecomposition()
                            lastResultMatrix = U
                            resultTitle = "LU Decomposition (A = L × U)"
                            resultText = "L Matrix:\n${L.formatString()}\n\nU Matrix:\n${U.formatString()}"
                            CalculationHistoryManager.addRecord(context, "LU Decomposition", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_lu")
                ) { Text("LU Decomp") }

                // Scalar Multiplication
                Row(
                    modifier = Modifier.weight(2f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = scalarK,
                        onValueChange = { scalarK = it },
                        label = { Text("k") },
                        modifier = Modifier.width(60.dp).testTag("input_scalar_k"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Button(
                        onClick = {
                            try {
                                val mA = parseMatrix(rowsA, colsA, matrixAData)
                                val k = scalarK.toDoubleOrNull() ?: 1.0
                                val scaled = mA * k
                                lastResultMatrix = scaled
                                resultTitle = "$k × A"
                                resultText = scaled.formatString()
                                CalculationHistoryManager.addRecord(context, "$k × A", resultText, "Matrix")
                            } catch (e: Exception) {
                                resultText = "Error: ${e.message}"
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("btn_scalar_mult")
                    ) { Text("k × A") }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Binary Operations (A & B):", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val mB = parseMatrix(rowsB, colsB, matrixBData)
                            val add = mA + mB
                            lastResultMatrix = add
                            resultTitle = "A + B"
                            resultText = add.formatString()
                            CalculationHistoryManager.addRecord(context, "A + B", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_add")
                ) { Text("A + B") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val mB = parseMatrix(rowsB, colsB, matrixBData)
                            val sub = mA - mB
                            lastResultMatrix = sub
                            resultTitle = "A - B"
                            resultText = sub.formatString()
                            CalculationHistoryManager.addRecord(context, "A - B", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_sub")
                ) { Text("A - B") }

                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val mB = parseMatrix(rowsB, colsB, matrixBData)
                            val mult = mA * mB
                            lastResultMatrix = mult
                            resultTitle = "A × B"
                            resultText = mult.formatString()
                            CalculationHistoryManager.addRecord(context, "A × B", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_mult")
                ) { Text("A × B") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val mA = parseMatrix(rowsA, colsA, matrixAData)
                            val mB = parseMatrix(rowsB, colsB, matrixBData)
                            val solved = mA.solveSystem(mB)
                            lastResultMatrix = solved
                            resultTitle = "Solve System (A X = B → X = A⁻¹ B)"
                            resultText = solved.formatString()
                            CalculationHistoryManager.addRecord(context, "A X = B", resultText, "Matrix")
                        } catch (e: Exception) {
                            resultText = "Error: ${e.message}"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("btn_solve_system")
                ) { Text("Solve A X = B") }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (resultText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().testTag("matrix_result_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(resultTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        Row {
                            if (lastResultMatrix != null) {
                                TextButton(onClick = { copyResultToMatrixA() }, modifier = Modifier.testTag("btn_result_to_a")) {
                                    Text("Copy to A", fontSize = 12.sp)
                                }
                            }
                            IconButton(onClick = { copyToClipboard("$resultTitle:\n$resultText") }, modifier = Modifier.testTag("btn_copy_result")) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { shareResult("$resultTitle:\n$resultText") }, modifier = Modifier.testTag("btn_share_result")) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = resultText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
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
    val clipboardManager = LocalClipboardManager.current

    var ax by remember { mutableStateOf("1") }
    var ay by remember { mutableStateOf("2") }
    var az by remember { mutableStateOf("3") }

    var bx by remember { mutableStateOf("4") }
    var by by remember { mutableStateOf("5") }
    var bz by remember { mutableStateOf("6") }

    var cx by remember { mutableStateOf("0") }
    var cy by remember { mutableStateOf("0") }
    var cz by remember { mutableStateOf("1") }

    var resultText by remember { mutableStateOf("") }
    var resultTitle by remember { mutableStateOf("VECTOR RESULT") }

    fun parseVectorA() = Vector3D(
        MatrixVectorEngine.parseExpr(ax),
        MatrixVectorEngine.parseExpr(ay),
        MatrixVectorEngine.parseExpr(az)
    )
    fun parseVectorB() = Vector3D(
        MatrixVectorEngine.parseExpr(bx),
        MatrixVectorEngine.parseExpr(by),
        MatrixVectorEngine.parseExpr(bz)
    )
    fun parseVectorC() = Vector3D(
        MatrixVectorEngine.parseExpr(cx),
        MatrixVectorEngine.parseExpr(cy),
        MatrixVectorEngine.parseExpr(cz)
    )

    fun copyToClipboard(text: String) {
        clipboardManager.setText(AnnotatedString(text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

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
            OutlinedTextField(
                value = ax, onValueChange = { ax = it }, label = { Text("ax") },
                modifier = Modifier.weight(1f).testTag("input_ax"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = ay, onValueChange = { ay = it }, label = { Text("ay") },
                modifier = Modifier.weight(1f).testTag("input_ay"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = az, onValueChange = { az = it }, label = { Text("az") },
                modifier = Modifier.weight(1f).testTag("input_az"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Vector B (bx, by, bz):", fontWeight = FontWeight.Bold, color = AmberGold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = bx, onValueChange = { bx = it }, label = { Text("bx") },
                modifier = Modifier.weight(1f).testTag("input_bx"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = by, onValueChange = { by = it }, label = { Text("by") },
                modifier = Modifier.weight(1f).testTag("input_by"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = bz, onValueChange = { bz = it }, label = { Text("bz") },
                modifier = Modifier.weight(1f).testTag("input_bz"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Vector C (cx, cy, cz) [Optional for Triple Product]:", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cx, onValueChange = { cx = it }, label = { Text("cx") },
                modifier = Modifier.weight(1f).testTag("input_cx"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = cy, onValueChange = { cy = it }, label = { Text("cy") },
                modifier = Modifier.weight(1f).testTag("input_cy"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = cz, onValueChange = { cz = it }, label = { Text("cz") },
                modifier = Modifier.weight(1f).testTag("input_cz"), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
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
                modifier = Modifier.weight(1f).testTag("btn_vec_dot")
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
                modifier = Modifier.weight(1f).testTag("btn_vec_cross")
            ) { Text("Cross (a × b)") }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val add = va + vb
                    val sub = va - vb
                    resultTitle = "a + b & a - b"
                    resultText = "a + b = ${add.formatString()}\na - b = ${sub.formatString()}"
                    CalculationHistoryManager.addRecord(context, "a ± b", resultText, "Vector")
                },
                modifier = Modifier.weight(1f).testTag("btn_vec_add_sub")
            ) { Text("a ± b") }

            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val proj = va.projectionOnto(vb)
                    resultTitle = "Projection of a onto b"
                    resultText = "proj_b(a) = ${proj.formatString()}"
                    CalculationHistoryManager.addRecord(context, "proj_b(a)", resultText, "Vector")
                },
                modifier = Modifier.weight(1f).testTag("btn_vec_proj")
            ) { Text("Proj(a → b)") }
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
                modifier = Modifier.weight(1f).testTag("btn_vec_angle")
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
                modifier = Modifier.weight(1f).testTag("btn_vec_mag")
            ) { Text("Mag / Unit") }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val va = parseVectorA()
                    val vb = parseVectorB()
                    val vc = parseVectorC()
                    val scalarTriple = va.dot(vb.cross(vc))
                    val vectorTriple = va.cross(vb.cross(vc))
                    resultTitle = "Triple Products (a, b, c)"
                    resultText = "a · (b × c) = %.6f\na × (b × c) = %s".format(scalarTriple, vectorTriple.formatString())
                    CalculationHistoryManager.addRecord(context, "Triple Product", resultText, "Vector")
                },
                modifier = Modifier.weight(1f).testTag("btn_vec_triple")
            ) { Text("Triple Product a·(b×c)") }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (resultText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().testTag("vector_result_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(resultTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        Row {
                            IconButton(onClick = { copyToClipboard("$resultTitle:\n$resultText") }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { shareResult("$resultTitle:\n$resultText") }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = resultText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

