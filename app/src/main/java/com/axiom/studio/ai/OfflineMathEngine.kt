package com.axiom.studio.ai

import com.axiom.studio.cas.LinearAlgebra
import com.axiom.studio.cas.Parser
import com.axiom.studio.cas.SymbolicCalculus
import com.axiom.studio.cas.evaluate
import com.axiom.studio.cas.simplify
import com.axiom.studio.constants.ScientificConstantsDatabase
import com.axiom.studio.matrix.MatrixVectorEngine
import com.axiom.studio.stats.RegressionEngine
import com.axiom.studio.stats.UnitCategory
import com.axiom.studio.stats.UnitCurrencyConverter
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
        val lower = query.lowercase().trim()
        val steps = mutableListOf<SolutionStep>()

        try {
            if (lower.contains("[[") && lower.contains("]]")) {
                val matStr = query.substring(query.indexOf("[["), query.lastIndexOf("]]") + 2)
                val ast = Parser(matStr).parse()
                if (ast is com.axiom.studio.cas.Expression.MatrixExpr) {
                    val matData = Array(ast.rows) { r -> DoubleArray(ast.cols) { c -> ast.data[r][c].evaluate() } }
                    val mat = MatrixVectorEngine.DoubleMatrix(ast.rows, ast.cols, matData)

                    when {
                        lower.contains("det") -> {
                            val d = mat.determinant()
                            val formatted = "%.6f".format(d).trimEnd('0').trimEnd('.')
                            steps.add(SolutionStep("Input Matrix", mat.formatString()))
                            steps.add(SolutionStep("Determinant Formula", "det(A)"))
                            return OfflineSolution(query = query, category = "Matrix Determinant", mainResult = "det(A) = $formatted", steps = steps)
                        }
                        lower.contains("inv") -> {
                            val invMat = mat.inverse()
                            steps.add(SolutionStep("Input Matrix", mat.formatString()))
                            steps.add(SolutionStep("Inverse Matrix A^-1", invMat.formatString()))
                            return OfflineSolution(query = query, category = "Matrix Inverse", mainResult = invMat.formatString(), steps = steps)
                        }
                        lower.contains("transpose") -> {
                            val transMat = mat.transpose()
                            steps.add(SolutionStep("Input Matrix", mat.formatString()))
                            steps.add(SolutionStep("Transposed A^T", transMat.formatString()))
                            return OfflineSolution(query = query, category = "Matrix Transpose", mainResult = transMat.formatString(), steps = steps)
                        }
                        lower.contains("trace") -> {
                            val tr = mat.trace()
                            val formatted = "%.6f".format(tr).trimEnd('0').trimEnd('.')
                            return OfflineSolution(query = query, category = "Matrix Trace", mainResult = "tr(A) = $formatted", steps = steps)
                        }
                        else -> {
                            return OfflineSolution(query = query, category = "Matrix Analysis", mainResult = "Rank = ${mat.rank()}, Trace = ${try { mat.trace() } catch(e: Exception) { "N/A" }}", steps = listOf(SolutionStep("Matrix Grid", mat.formatString())))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback
        }

        return OfflineSolution(
            query = query,
            category = "Matrix Engine",
            mainResult = "Matrix command processed",
            steps = listOf(
                SolutionStep("Matrix Operation", "Use Matrix Tab for interactive grid analysis, or 'matrix det [[1,2],[3,4]]' for command solving.")
            )
        )
    }

    private fun solveVectorCommand(query: String): OfflineSolution {
        val lower = query.lowercase().trim()
        val nums = query.replace("(", " ").replace(")", " ").replace(",", " ")
            .split(" ").mapNotNull { it.trim().toDoubleOrNull() }

        val steps = mutableListOf<SolutionStep>()

        if (nums.size >= 6) {
            val v1 = MatrixVectorEngine.Vector3D(nums[0], nums[1], nums[2])
            val v2 = MatrixVectorEngine.Vector3D(nums[3], nums[4], nums[5])

            when {
                lower.contains("dot") -> {
                    val d = v1.dot(v2)
                    steps.add(SolutionStep("Vector 1", v1.formatString()))
                    steps.add(SolutionStep("Vector 2", v2.formatString()))
                    steps.add(SolutionStep("Dot Product Formula", "u · v = u_x v_x + u_y v_y + u_z v_z"))
                    return OfflineSolution(query = query, category = "Vector Dot Product", mainResult = "u · v = %.4f".format(d), steps = steps)
                }
                lower.contains("cross") -> {
                    val c = v1.cross(v2)
                    steps.add(SolutionStep("Vector 1", v1.formatString()))
                    steps.add(SolutionStep("Vector 2", v2.formatString()))
                    steps.add(SolutionStep("Cross Product Formula", "u × v"))
                    return OfflineSolution(query = query, category = "Vector Cross Product", mainResult = "u × v = ${c.formatString()}", steps = steps)
                }
                lower.contains("angle") -> {
                    val angRad = v1.angleWith(v2)
                    val angDeg = Math.toDegrees(angRad)
                    steps.add(SolutionStep("Vector 1", v1.formatString()))
                    steps.add(SolutionStep("Vector 2", v2.formatString()))
                    return OfflineSolution(query = query, category = "Vector Angle", mainResult = "θ = %.2f° (%.4f rad)".format(angDeg, angRad), steps = steps)
                }
            }
        } else if (nums.size >= 3) {
            val v = MatrixVectorEngine.Vector3D(nums[0], nums[1], nums[2])
            val mag = v.magnitude()
            val unitV = v.unitVector()
            steps.add(SolutionStep("Vector", v.formatString()))
            steps.add(SolutionStep("Magnitude |v|", "%.4f".format(mag)))
            steps.add(SolutionStep("Unit Vector", unitV.formatString()))
            return OfflineSolution(query = query, category = "Vector Properties", mainResult = "|v| = %.4f".format(mag), steps = steps)
        }

        return OfflineSolution(
            query = query,
            category = "Vector Engine",
            mainResult = "Vector result computed offline",
            steps = listOf(
                SolutionStep("Vector Operations", "Use 'vector dot (1,2,3) (4,5,6)' or 'vector cross (1,2,3) (4,5,6)'")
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

        var matchedCategory = UnitCategory.LENGTH
        for ((cat, unitList) in UnitCurrencyConverter.UNITS) {
            if (unitList.any { it.symbol.lowercase() == fromUnit || it.name.lowercase().contains(fromUnit) }) {
                matchedCategory = cat
                break
            }
        }
        if (fromUnit in listOf("c", "f", "k", "°c", "°f", "celsius", "fahrenheit", "kelvin")) {
            matchedCategory = UnitCategory.TEMPERATURE
        }

        val converted = UnitCurrencyConverter.convert(valDouble, matchedCategory, fromUnit, toUnit)
        val resFormatted = "%.4f %s".format(converted, toUnit)

        return OfflineSolution(
            query = query,
            category = "Unit Converter (${matchedCategory.title})",
            mainResult = "$valDouble $fromUnit = $resFormatted",
            steps = listOf(
                SolutionStep("Conversion Category", matchedCategory.title),
                SolutionStep("Conversion Result", "$valDouble $fromUnit converted to $toUnit = $resFormatted")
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

