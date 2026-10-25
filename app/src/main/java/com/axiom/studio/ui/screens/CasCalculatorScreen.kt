package com.axiom.studio.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.axiom.studio.cas.*
import com.axiom.studio.history.CalculationHistoryManager
import com.axiom.studio.ui.components.*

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
            val exprString = expression.trim()
            val lower = exprString.lowercase()

            val resStr: String = when {
                // Derivative: d/dx(f(x)) or diff(f(x)) or derivative(...)
                lower.startsWith("d/dx(") || lower.startsWith("diff(") || lower.startsWith("derivative(") -> {
                    val inner = exprString.substring(exprString.indexOf('(') + 1, exprString.lastIndexOf(')'))
                    val parts = inner.split(",")
                    val fnStr = parts[0].trim()
                    val varName = if (parts.size >= 2) parts[1].trim() else "x"
                    val ast = Parser(fnStr).parse()
                    SymbolicCalculus.differentiate(ast, varName).simplify().toString()
                }

                // Integration: ∫(f(x)) or int(...) or integrate(...)
                lower.startsWith("∫(") || lower.startsWith("int(") || lower.startsWith("integrate(") -> {
                    val inner = exprString.substring(exprString.indexOf('(') + 1, exprString.lastIndexOf(')'))
                    val parts = inner.split(",")
                    if (parts.size >= 3) {
                        val fnExpr = Parser(parts[0]).parse()
                        val a = parts[1].trim().toDoubleOrNull() ?: 0.0
                        val b = parts[2].trim().toDoubleOrNull() ?: 1.0
                        val defVal = SymbolicCalculus.integrateDefinite(fnExpr, "x", a, b)
                        "%.6f".format(defVal).trimEnd('0').trimEnd('.')
                    } else {
                        val fnExpr = Parser(parts[0]).parse()
                        val ind = SymbolicCalculus.integrateSymbolic(fnExpr, "x").simplify()
                        "$ind + C"
                    }
                }

                // Limit: lim(expr, var, target) or lim(expr, target)
                lower.startsWith("lim(") || lower.startsWith("limit(") -> {
                    val inner = exprString.substring(exprString.indexOf('(') + 1, exprString.lastIndexOf(')'))
                    val parts = inner.split(",")
                    if (parts.size >= 3) {
                        val fnExpr = Parser(parts[0]).parse()
                        val varName = parts[1].trim()
                        val targetVal = parts[2].trim().toDoubleOrNull() ?: 0.0
                        val limVal = SymbolicCalculus.limit(fnExpr, varName, targetVal)
                        "%.6f".format(limVal).trimEnd('0').trimEnd('.')
                    } else if (parts.size == 2) {
                        val fnExpr = Parser(parts[0]).parse()
                        val targetVal = parts[1].trim().toDoubleOrNull() ?: 0.0
                        val limVal = SymbolicCalculus.limit(fnExpr, "x", targetVal)
                        "%.6f".format(limVal).trimEnd('0').trimEnd('.')
                    } else {
                        val ast = Parser(inner).parse()
                        ast.simplify().toString()
                    }
                }

                // Taylor Series: taylor(expr, x0, order) or taylor(expr)
                lower.startsWith("taylor(") -> {
                    val inner = exprString.substring(7, exprString.lastIndexOf(')'))
                    val parts = inner.split(",")
                    val fnExpr = Parser(parts[0]).parse()
                    val x0 = if (parts.size >= 2) parts[1].trim().toDoubleOrNull() ?: 0.0 else 0.0
                    val order = if (parts.size >= 3) parts[2].trim().toIntOrNull() ?: 4 else 4
                    SymbolicCalculus.taylorSeries(fnExpr, "x", x0, order).toString()
                }

                // Root Finding / Solve: root(f(x)) or solve(2x + 6 = 18)
                lower.startsWith("root(") || lower.startsWith("findroot(") -> {
                    val inner = exprString.substring(exprString.indexOf('(') + 1, exprString.lastIndexOf(')'))
                    val ast = Parser(inner).parse()
                    val r = SymbolicCalculus.findRoot(ast, "x")
                    "x = " + "%.6f".format(r).trimEnd('0').trimEnd('.')
                }

                lower.startsWith("solve(") -> {
                    val inner = exprString.substring(6, exprString.lastIndexOf(')'))
                    val ast = Parser(inner).parse()
                    SymbolicCalculus.solveEquation(ast, "x")
                }

                // Expansion, Factoring, Simplification
                lower.startsWith("expand(") -> {
                    val inner = exprString.substring(7, exprString.lastIndexOf(')'))
                    val ast = Parser(inner).parse()
                    ast.expand().toString()
                }

                lower.startsWith("factor(") -> {
                    val inner = exprString.substring(7, exprString.lastIndexOf(')'))
                    val ast = Parser(inner).parse()
                    ast.factor().toString()
                }

                lower.startsWith("simplify(") -> {
                    val inner = exprString.substring(9, exprString.lastIndexOf(')'))
                    val ast = Parser(inner).parse()
                    ast.simplify().toString()
                }

                // Matrix operations
                lower.startsWith("det(") -> {
                    val matStr = exprString.substring(4, exprString.lastIndexOf(')'))
                    val ast = Parser(matStr).parse()
                    if (ast is Expression.MatrixExpr) {
                        val matrix = LinearAlgebra.Matrix(ast.rows, ast.cols) { r, c -> ast.data[r][c].evaluate() }
                        "%.6f".format(matrix.determinant()).trimEnd('0').trimEnd('.')
                    } else throw IllegalArgumentException("Expected matrix inside det(...)")
                }

                lower.startsWith("inv(") -> {
                    val matStr = exprString.substring(4, exprString.lastIndexOf(')'))
                    val ast = Parser(matStr).parse()
                    if (ast is Expression.MatrixExpr) {
                        val matrix = LinearAlgebra.Matrix(ast.rows, ast.cols) { r, c -> ast.data[r][c].evaluate() }
                        val inv = matrix.inverse()
                        inv.data.joinToString("; ") { row -> row.joinToString(", ") { "%.3f".format(it).trimEnd('0').trimEnd('.') } }
                    } else throw IllegalArgumentException("Expected matrix inside inv(...)")
                }

                lower.startsWith("rref(") -> {
                    val matStr = exprString.substring(5, exprString.lastIndexOf(')'))
                    val ast = Parser(matStr).parse()
                    if (ast is Expression.MatrixExpr) {
                        val matrix = LinearAlgebra.Matrix(ast.rows, ast.cols) { r, c -> ast.data[r][c].evaluate() }
                        val rrefMat = matrix.rref()
                        rrefMat.data.joinToString("; ") { row -> row.joinToString(", ") { "%.3f".format(it).trimEnd('0').trimEnd('.') } }
                    } else throw IllegalArgumentException("Expected matrix inside rref(...)")
                }

                lower.startsWith("rank(") -> {
                    val matStr = exprString.substring(5, exprString.lastIndexOf(')'))
                    val ast = Parser(matStr).parse()
                    if (ast is Expression.MatrixExpr) {
                        val matrix = LinearAlgebra.Matrix(ast.rows, ast.cols) { r, c -> ast.data[r][c].evaluate() }
                        "Rank = ${matrix.rank()}"
                    } else throw IllegalArgumentException("Expected matrix inside rank(...)")
                }

                lower.startsWith("trace(") -> {
                    val matStr = exprString.substring(6, exprString.lastIndexOf(')'))
                    val ast = Parser(matStr).parse()
                    if (ast is Expression.MatrixExpr) {
                        val matrix = LinearAlgebra.Matrix(ast.rows, ast.cols) { r, c -> ast.data[r][c].evaluate() }
                        "Trace = " + "%.6f".format(matrix.trace()).trimEnd('0').trimEnd('.')
                    } else throw IllegalArgumentException("Expected matrix inside trace(...)")
                }

                lower.startsWith("eigen(") || lower.startsWith("eigenvalues(") -> {
                    val matStr = exprString.substring(exprString.indexOf('(') + 1, exprString.lastIndexOf(')'))
                    val ast = Parser(matStr).parse()
                    if (ast is Expression.MatrixExpr) {
                        val matrix = LinearAlgebra.Matrix(ast.rows, ast.cols) { r, c -> ast.data[r][c].evaluate() }
                        val ev = matrix.eigenvalues()
                        "λ = [" + ev.joinToString(", ") { "%.4f".format(it).trimEnd('0').trimEnd('.') } + "]"
                    } else throw IllegalArgumentException("Expected matrix inside eigen(...)")
                }

                // Equations with '='
                exprString.contains("=") && !exprString.startsWith("[") -> {
                    val ast = Parser(exprString).parse()
                    SymbolicCalculus.solveEquation(ast, "x")
                }

                // General Expression Evaluation
                else -> {
                    val ast = Parser(exprString).parse()
                    when {
                        ast is Expression.Eq -> SymbolicCalculus.solveEquation(ast, "x")
                        ast is Expression.MatrixExpr -> {
                            val rowStrs = ast.data.map { row ->
                                row.map { elem ->
                                    if (elem.hasVariable()) elem.simplify().toString()
                                    else "%.4f".format(elem.evaluate()).trimEnd('0').trimEnd('.')
                                }.joinToString(", ")
                            }
                            "[ " + rowStrs.joinToString(" ; ") + " ]"
                        }
                        ast.hasVariable() -> ast.simplify().toString()
                        else -> {
                            val valDouble = ast.evaluate()
                            "%.8f".format(valDouble).trimEnd('0').trimEnd('.')
                        }
                    }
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
                    "lim" -> expression += "lim("
                    "taylor" -> expression += "taylor("
                    "root" -> expression += "root("
                    "rank" -> expression += "rank("
                    "eigen" -> expression += "eigen("
                    "gamma" -> expression += "gamma("
                    "sqrt" -> expression += "sqrt("
                    "sin" -> expression += "sin("
                    "cos" -> expression += "cos("
                    "tan" -> expression += "tan("
                    "asin" -> expression += "asin("
                    "acos" -> expression += "acos("
                    "atan" -> expression += "atan("
                    "sinh" -> expression += "sinh("
                    "cosh" -> expression += "cosh("
                    "tanh" -> expression += "tanh("
                    "exp" -> expression += "exp("
                    "abs" -> expression += "abs("
                    "fact" -> expression += "fact("
                    "ln" -> expression += "ln("
                    "log10" -> expression += "log10("
                    "det" -> expression += "det("
                    "inv" -> expression += "inv("
                    "rref" -> expression += "rref("
                    "matrix" -> expression += "[[1, 2], [3, 4]]"
                    else -> expression += key
                }
            }
        )
    }
}

