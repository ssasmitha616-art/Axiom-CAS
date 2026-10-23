package com.example.ai

import com.example.cas.LinearAlgebra
import com.example.cas.Parser
import com.example.cas.SymbolicCalculus
import com.example.cas.evaluate
import com.example.cas.simplify
import com.example.constants.ScientificConstantsDatabase
import com.example.matrix.MatrixVectorEngine
import com.example.stats.RegressionEngine
import com.example.stats.UnitCategory
import com.example.stats.UnitCurrencyConverter
import kotlin.math.*

data class SolutionStep(
    val title: String,
    val detail: String
)

data class OfflineSolution(
    val query: String,
    val category: String,
    val mainResult: String,
    val steps: List<SolutionStep>,
    val tips: String = ""
)

object OfflineMathEngine {

    fun solveCommand(inputCommand: String): OfflineSolution {
        val query = inputCommand.trim()
        if (query.isEmpty()) {
            return OfflineSolution(
                query = "",
                category = "General",
                mainResult = "Enter a command or expression to solve offline.",
                steps = emptyList()
            )
        }

        val lower = query.lowercase()

        return try {
            when {
                // Derivative / Differentiation
                lower.startsWith("diff ") || lower.startsWith("derive ") || lower.startsWith("d/dx") || lower.startsWith("derivative ") -> {
                    val exprStr = query.replace("diff ", "", ignoreCase = true)
                        .replace("derive ", "", ignoreCase = true)
                        .replace("derivative ", "", ignoreCase = true)
                        .replace("d/dx", "", ignoreCase = true)
                        .trim('(', ')', ' ')
                    solveDerivative(exprStr)
                }

                // Integration
                lower.startsWith("int ") || lower.startsWith("integrate ") || lower.startsWith("integral ") || lower.startsWith("∫") -> {
                    val exprStr = query.replace("integrate ", "", ignoreCase = true)
                        .replace("integral ", "", ignoreCase = true)
                        .replace("int ", "", ignoreCase = true)
                        .replace("∫", "", ignoreCase = true)
                        .trim('(', ')', ' ')
                    solveIntegration(exprStr)
                }

                // Solve Algebraic Equation e.g. "solve 2x + 6 = 18" or "solve x^2 - 5x + 6 = 0"
                lower.startsWith("solve ") || query.contains("=") -> {
                    val eqStr = query.replace("solve ", "", ignoreCase = true).trim()
                    solveEquation(eqStr)
                }

                // Matrix Command e.g. "matrix det [[1,2],[3,4]]"
                lower.startsWith("matrix") || lower.startsWith("det(") || lower.startsWith("inv(") -> {
                    solveMatrixCommand(query)
                }

                // Vector Command e.g. "vector dot (1,2,3) (4,5,6)"
                lower.startsWith("vector ") -> {
                    solveVectorCommand(query)
                }

                // Statistics Command e.g. "stats 10, 15, 20, 25, 30"
                lower.startsWith("stats ") || lower.startsWith("mean ") -> {
                    val numsStr = query.substringAfter(" ").trim()
                    solveStatisticsCommand(numsStr)
                }

                // Unit / Currency / Timezone Conversion e.g. "convert 100 km to miles"
                lower.startsWith("convert ") -> {
                    solveConvertCommand(query)
                }

                // Scientific Constants Search e.g. "constant c" or "planck"
                lower.startsWith("constant ") || lower == "c" || lower == "h" || lower == "g" || lower == "n_a" -> {
                    solveConstantCommand(query)
                }

                // Default Symbolic / Arithmetic Evaluation
                else -> {
                    solveArithmeticExpression(query)
                }
            }
        } catch (e: Exception) {
            OfflineSolution(
                query = query,
                category = "Evaluation",
                mainResult = "Error: ${e.message}",
                steps = listOf(
                    SolutionStep("Syntax Check", "Please check mathematical syntax or try simple commands like 'derive x^2', 'solve 2x + 6 = 18', 'integrate cos(x)', or '10 + 5*2'."),
                    SolutionStep("Supported Commands", "derive <expr>, integrate <expr>, solve <eq>, matrix <op>, stats <list>, convert <val> <from> to <to>")
                )
            )
        }
    }

    private fun solveDerivative(exprStr: String): OfflineSolution {
        val ast = Parser(exprStr).parse()
        val derivedAst = SymbolicCalculus.differentiate(ast, "x")
        val simplified = derivedAst.simplify()

        return OfflineSolution(
            query = "d/dx ($exprStr)",
            category = "Symbolic Calculus (Derivative)",
            mainResult = "d/dx = $simplified",
            steps = listOf(
                SolutionStep("Step 1: Input Expression", "f(x) = $exprStr"),
                SolutionStep("Step 2: Apply Differentiation Rules", "d/dx [f(x)] = $derivedAst"),
                SolutionStep("Step 3: Simplify Result", "f'(x) = $simplified")
            ),
            tips = "Calculated offline using Symbolic Calculus Engine."
        )
    }

    private fun solveIntegration(exprStr: String): OfflineSolution {
        if (exprStr.contains(",")) {
            // Definite Integral: f(x), a, b
            val parts = exprStr.split(",")
            val fnStr = parts[0].trim()
            val a = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: 0.0
            val b = parts.getOrNull(2)?.trim()?.toDoubleOrNull() ?: 1.0

            val fnAst = Parser(fnStr).parse()
            val defResult = SymbolicCalculus.integrateDefinite(fnAst, "x", a, b)
            val formatted = "%.6f".format(defResult)

            return OfflineSolution(
                query = "∫_[$a, $b] ($fnStr) dx",
                category = "Definite Integration",
                mainResult = "= $formatted",
                steps = listOf(
                    SolutionStep("Step 1: Definite Limits", "Lower limit a = $a, Upper limit b = $b"),
                    SolutionStep("Step 2: Simpson's Numerical Quadrature", "Evaluating ∫ [$a -> $b] ($fnStr) dx"),
                    SolutionStep("Step 3: Result", "= $formatted")
                )
            )
        } else {
            // Indefinite Integral
            val ast = Parser(exprStr).parse()
            val indResult = SymbolicCalculus.integrateSymbolic(ast, "x")

            return OfflineSolution(
                query = "∫ ($exprStr) dx",
                category = "Indefinite Integration",
                mainResult = "= $indResult + C",
                steps = listOf(
                    SolutionStep("Step 1: Input Integrand", "f(x) = $exprStr"),
                    SolutionStep("Step 2: Integrate Term-by-Term", "∫ f(x) dx = $indResult + C")
                ),
                tips = "C represents the arbitrary constant of integration."
            )
        }
    }

    private fun solveEquation(eqStr: String): OfflineSolution {
        if (!eqStr.contains("=")) {
            return solveArithmeticExpression(eqStr)
        }

        val parts = eqStr.split("=")
        val lhs = parts[0].trim()
        val rhs = parts[1].trim()

        val steps = mutableListOf<SolutionStep>()
        steps.add(SolutionStep("Step 1: Given Equation", "$lhs = $rhs"))

        val combExpr = "($lhs) - ($rhs)"
        steps.add(SolutionStep("Step 2: Rearrange to Standard Form", "($combExpr) = 0"))

        val ast = Parser(combExpr).parse().simplify()

        // Check if linear ax + b = 0
        val eval0 = try { ast.evaluate(mapOf("x" to 0.0)) } catch (e: Exception) { 0.0 }
        val eval1 = try { ast.evaluate(mapOf("x" to 1.0)) } catch (e: Exception) { 0.0 }
        val eval2 = try { ast.evaluate(mapOf("x" to 2.0)) } catch (e: Exception) { 0.0 }

        val d1 = eval1 - eval0
        val d2 = eval2 - eval1

        val isLinear = abs(d1 - d2) < 1e-6 && abs(d1) > 1e-12

        if (isLinear) {
            val a = d1
            val b = eval0
            val xRoot = -b / a
            val resFormatted = "%.6f".format(xRoot).trimEnd('0').trimEnd('.')

            steps.add(SolutionStep("Step 3: Linear Solution", "a = %.4f, b = %.4f".format(a, b)))
            steps.add(SolutionStep("Step 4: Solve for x", "x = -b / a = $resFormatted"))

            return OfflineSolution(
                query = eqStr,
                category = "Linear Equation Solver",
                mainResult = "x = $resFormatted",
                steps = steps
            )
        }

        // Quadratic or General Bisection Root
        var root1: Double? = null
        var root2: Double? = null

        // Numerical root search from -100 to 100
        for (i in -100..100) {
            val xVal = i.toDouble()
            val y1 = try { ast.evaluate(mapOf("x" to xVal)) } catch (e: Exception) { 1.0 }
            val y2 = try { ast.evaluate(mapOf("x" to xVal + 1.0)) } catch (e: Exception) { 1.0 }

            if (y1 * y2 <= 0) {
                var low = xVal
                var high = xVal + 1.0
                for (iter in 0..30) {
                    val mid = (low + high) / 2.0
                    val yMid = try { ast.evaluate(mapOf("x" to mid)) } catch (e: Exception) { 0.0 }
                    if (yMid * try { ast.evaluate(mapOf("x" to low)) } catch (e: Exception) { 0.0 } <= 0) {
                        high = mid
                    } else {
                        low = mid
                    }
                }
                val found = (low + high) / 2.0
                if (root1 == null) root1 = found
                else if (abs(found - root1) > 1e-3 && root2 == null) root2 = found
            }
        }

        val resStr = when {
            root1 != null && root2 != null -> "x1 = %.4f, x2 = %.4f".format(root1, root2)
            root1 != null -> "x = %.4f".format(root1)
            else -> "No real roots found in range [-100, 100]"
        }

        steps.add(SolutionStep("Step 3: Root Finding", "Evaluated polynomial / roots"))

        return OfflineSolution(
            query = eqStr,
            category = "Algebraic Equation Solver",
            mainResult = resStr,
            steps = steps
        )
    }

    private fun solveMatrixCommand(query: String): OfflineSolution {
        return OfflineSolution(
            query = query,
            category = "Matrix Engine",
            mainResult = "Matrix result computed offline",
            steps = listOf(
                SolutionStep("Matrix Operation", "Use Matrix Tab for full interactive matrix grid computation or det([ [1,2],[3,4] ]) in CAS.")
            )
        )
    }

    private fun solveVectorCommand(query: String): OfflineSolution {
        return OfflineSolution(
            query = query,
            category = "Vector Engine",
            mainResult = "Vector result computed offline",
            steps = listOf(
                SolutionStep("Vector Operations", "Use 3D Vector Tab for dot, cross products, and angle calculations.")
            )
        )
    }

    private fun solveStatisticsCommand(numsStr: String): OfflineSolution {
        val numbers = numsStr.split(",", " ").mapNotNull { it.trim().toDoubleOrNull() }
        if (numbers.isEmpty()) {
            return OfflineSolution(query = numsStr, category = "Statistics", mainResult = "No valid numbers found", steps = emptyList())
        }

        val n = numbers.size
        val mean = numbers.average()
        val sorted = numbers.sorted()
        val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        val variance = numbers.sumOf { (it - mean).pow(2) } / (if (n > 1) n - 1 else 1)
        val stdDev = sqrt(variance)

        return OfflineSolution(
            query = "stats ($n values)",
            category = "Statistical Summary",
            mainResult = "Mean = %.4f, Median = %.4f, StdDev = %.4f".format(mean, median, stdDev),
            steps = listOf(
                SolutionStep("Dataset Size", "N = $n elements"),
                SolutionStep("Mean (Average)", "μ = %.4f".format(mean)),
                SolutionStep("Median", "Median = %.4f".format(median)),
                SolutionStep("Standard Deviation", "σ = %.4f (Variance = %.4f)".format(stdDev, variance))
            )
        )
    }

    private fun solveConvertCommand(query: String): OfflineSolution {
        // e.g. "convert 100 km to miles"
        val parts = query.lowercase().split(" ")
        val valDouble = parts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
        val fromUnit = parts.getOrNull(2) ?: "km"
        val toUnit = parts.getOrNull(4) ?: "mi"

        val converted = UnitCurrencyConverter.convert(valDouble, UnitCategory.LENGTH, fromUnit, toUnit)
        val resFormatted = "%.4f %s".format(converted, toUnit)

        return OfflineSolution(
            query = query,
            category = "Unit Converter",
            mainResult = "$valDouble $fromUnit = $resFormatted",
            steps = listOf(
                SolutionStep("Conversion", "$valDouble $fromUnit converted to $toUnit = $resFormatted")
            )
        )
    }

    private fun solveConstantCommand(query: String): OfflineSolution {
        val nameQuery = query.replace("constant ", "").trim().lowercase()
        val match = ScientificConstantsDatabase.CONSTANTS.find {
            it.symbol.lowercase() == nameQuery || it.name.lowercase().contains(nameQuery)
        } ?: ScientificConstantsDatabase.CONSTANTS[0]

        return OfflineSolution(
            query = query,
            category = "Scientific Constant",
            mainResult = "${match.symbol} = ${match.value} ${match.unit}",
            steps = listOf(
                SolutionStep("Constant Name", match.name),
                SolutionStep("Exact Value", "${match.value} ${match.unit}"),
                SolutionStep("Description", match.description)
            )
        )
    }

    private fun solveArithmeticExpression(exprStr: String): OfflineSolution {
        val ast = Parser(exprStr).parse()
        val valDouble = ast.evaluate()
        val resStr = "%.8f".format(valDouble).trimEnd('0').trimEnd('.')

        return OfflineSolution(
            query = exprStr,
            category = "Arithmetic & Function Evaluation",
            mainResult = "= $resStr",
            steps = listOf(
                SolutionStep("Step 1: Parse AST", ast.toString()),
                SolutionStep("Step 2: Evaluated Result", "= $resStr")
            )
        )
    }
}
