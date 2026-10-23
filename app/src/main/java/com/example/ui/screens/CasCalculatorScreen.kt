package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.cas.*
import com.example.history.CalculationHistoryManager
import com.example.ui.components.*

@Composable
fun CasCalculatorScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    val history = CalculationHistoryManager.historyList

    fun evaluateCurrent() {
        if (expression.isBlank()) return
        try {
            val exprString = expression
            val resStr: String = when {
                exprString.startsWith("d/dx(") && exprString.endsWith(")") -> {
                    val inner = exprString.substring(5, exprString.length - 1)
                    val ast = Parser(inner).parse()
                    SymbolicCalculus.differentiate(ast, "x").simplify().toString()
                }
                exprString.startsWith("∫(") && exprString.endsWith(")") -> {
                    val inner = exprString.substring(2, exprString.length - 1)
                    val parts = inner.split(",")
                    val fnExpr = Parser(parts[0]).parse()
                    val a = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: 0.0
                    val b = parts.getOrNull(2)?.trim()?.toDoubleOrNull() ?: 1.0
                    "%.6f".format(SymbolicCalculus.integrateDefinite(fnExpr, "x", a, b))
                }
                exprString.startsWith("det(") -> {
                    val matStr = exprString.substring(4, exprString.length - 1)
                    val matExpr = Parser(matStr).parse() as Expression.MatrixExpr
                    val matrix = LinearAlgebra.Matrix(matExpr.rows, matExpr.cols) { r, c ->
                        matExpr.data[r][c].evaluate()
                    }
                    "%.6f".format(matrix.determinant())
                }
                exprString.startsWith("inv(") -> {
                    val matStr = exprString.substring(4, exprString.length - 1)
                    val matExpr = Parser(matStr).parse() as Expression.MatrixExpr
                    val matrix = LinearAlgebra.Matrix(matExpr.rows, matExpr.cols) { r, c ->
                        matExpr.data[r][c].evaluate()
                    }
                    val inv = matrix.inverse()
                    inv.data.joinToString(";") { row -> row.joinToString(",") { "%.3f".format(it) } }
                }
                exprString.startsWith("rref(") -> {
                    val matStr = exprString.substring(5, exprString.length - 1)
                    val matExpr = Parser(matStr).parse() as Expression.MatrixExpr
                    val matrix = LinearAlgebra.Matrix(matExpr.rows, matExpr.cols) { r, c ->
                        matExpr.data[r][c].evaluate()
                    }
                    val rrefMat = matrix.rref()
                    rrefMat.data.joinToString(";") { row -> row.joinToString(",") { "%.3f".format(it) } }
                }
                else -> {
                    val ast = Parser(expression).parse()
                    val valDouble = ast.evaluate()
                    "%.8f".format(valDouble).trimEnd('0').trimEnd('.')
                }
            }

            result = resStr
            CalculationHistoryManager.addRecord(context, expression, resStr, "CAS")
        } catch (e: Exception) {
            result = "Error: ${e.localizedMessage}"
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        MathDisplay(
            expression = expression,
            result = result,
            history = history,
            onSelectHistoryItem = { selectedExpr -> expression = selectedExpr },
            onDeleteHistoryItem = { item -> CalculationHistoryManager.removeRecord(context, item) },
            modifier = Modifier.weight(1f)
        )

        Keypad(
            onKeyClick = { key ->
                when (key) {
                    "CLEAR" -> {
                        expression = ""
                        result = ""
                    }
                    "DEL" -> {
                        if (expression.isNotEmpty()) expression = expression.dropLast(1)
                    }
                    "=", "SOLVE", "EQUAL" -> evaluateCurrent()
                    "d/dx" -> expression += "d/dx("
                    "∫" -> expression += "∫("
                    "sqrt" -> expression += "sqrt("
                    "sin" -> expression += "sin("
                    "cos" -> expression += "cos("
                    "tan" -> expression += "tan("
                    "asin" -> expression += "asin("
                    "acos" -> expression += "acos("
                    "atan" -> expression += "atan("
                    "ln" -> expression += "ln("
                    "log10" -> expression += "log10("
                    "det" -> expression += "det("
                    "inv" -> expression += "inv("
                    "rref" -> expression += "rref("
                    "matrix" -> expression += "[ [1, 2], [3, 4] ]"
                    else -> expression += key
                }
            }
        )
    }
}
