package com.axiom.studio.cas

import kotlin.math.*

object SymbolicCalculus {

    /**
     * Symbolic Differentiation w.r.t. a variable (e.g. "x")
     */
    fun differentiate(expr: Expression, wrt: String = "x"): Expression {
        val rawDiff = when (expr) {
            is Expression.Num -> Expression.Num(0.0)
            is Expression.Var -> if (expr.name == wrt) Expression.Num(1.0) else Expression.Num(0.0)
            is Expression.Add -> Expression.Add(differentiate(expr.left, wrt), differentiate(expr.right, wrt))
            is Expression.Sub -> Expression.Sub(differentiate(expr.left, wrt), differentiate(expr.right, wrt))
            is Expression.Mul -> {
                // Product Rule: d(u*v) = u'v + uv'
                val u = expr.left
                val v = expr.right
                Expression.Add(
                    Expression.Mul(differentiate(u, wrt), v),
                    Expression.Mul(u, differentiate(v, wrt))
                )
            }
            is Expression.Div -> {
                // Quotient Rule: d(u/v) = (u'v - uv') / v^2
                val u = expr.left
                val v = expr.right
                Expression.Div(
                    Expression.Sub(
                        Expression.Mul(differentiate(u, wrt), v),
                        Expression.Mul(u, differentiate(v, wrt))
                    ),
                    Expression.Pow(v, Expression.Num(2.0))
                )
            }
            is Expression.Mod -> Expression.Num(0.0)
            is Expression.Pow -> {
                val b = expr.base
                val e = expr.exponent
                if (!e.hasVariable()) {
                    // Power Rule: d(u^n) = n * u^(n-1) * u'
                    Expression.Mul(
                        Expression.Mul(e, Expression.Pow(b, Expression.Sub(e, Expression.Num(1.0)))),
                        differentiate(b, wrt)
                    )
                } else if (!b.hasVariable()) {
                    // Exponential Rule: d(a^u) = a^u * ln(a) * u'
                    Expression.Mul(
                        Expression.Mul(expr, Expression.Func("ln", listOf(b))),
                        differentiate(e, wrt)
                    )
                } else {
                    // General Power Rule: d(u^v) = u^v * (v' ln(u) + v u' / u)
                    Expression.Mul(
                        expr,
                        Expression.Add(
                            Expression.Mul(differentiate(e, wrt), Expression.Func("ln", listOf(b))),
                            Expression.Div(Expression.Mul(e, differentiate(b, wrt)), b)
                        )
                    )
                }
            }
            is Expression.Neg -> Expression.Neg(differentiate(expr.expr, wrt))
            is Expression.Func -> {
                if (expr.args.isEmpty()) Expression.Num(0.0)
                else {
                    val u = expr.args[0]
                    val du = differentiate(u, wrt)
                    val df = when (expr.name.lowercase()) {
                        "sin" -> Expression.Func("cos", listOf(u))
                        "cos" -> Expression.Neg(Expression.Func("sin", listOf(u)))
                        "tan" -> Expression.Div(Expression.Num(1.0), Expression.Pow(Expression.Func("cos", listOf(u)), Expression.Num(2.0)))
                        "sinh" -> Expression.Func("cosh", listOf(u))
                        "cosh" -> Expression.Func("sinh", listOf(u))
                        "tanh" -> Expression.Div(Expression.Num(1.0), Expression.Pow(Expression.Func("cosh", listOf(u)), Expression.Num(2.0)))
                        "ln", "log" -> Expression.Div(Expression.Num(1.0), u)
                        "log10" -> Expression.Div(Expression.Num(1.0), Expression.Mul(u, Expression.Func("ln", listOf(Expression.Num(10.0)))))
                        "exp" -> Expression.Func("exp", listOf(u))
                        "sqrt" -> Expression.Div(Expression.Num(1.0), Expression.Mul(Expression.Num(2.0), Expression.Func("sqrt", listOf(u))))
                        "abs" -> Expression.Div(u, Expression.Func("abs", listOf(u)))
                        "asin", "arcsin" -> Expression.Div(Expression.Num(1.0), Expression.Func("sqrt", listOf(Expression.Sub(Expression.Num(1.0), Expression.Pow(u, Expression.Num(2.0))))))
                        "acos", "arccos" -> Expression.Neg(Expression.Div(Expression.Num(1.0), Expression.Func("sqrt", listOf(Expression.Sub(Expression.Num(1.0), Expression.Pow(u, Expression.Num(2.0)))))))
                        "atan", "arctan" -> Expression.Div(Expression.Num(1.0), Expression.Add(Expression.Num(1.0), Expression.Pow(u, Expression.Num(2.0))))
                        else -> Expression.Num(0.0)
                    }
                    Expression.Mul(df, du)
                }
            }
            is Expression.MatrixExpr -> Expression.MatrixExpr(expr.rows, expr.cols, expr.data.map { row -> row.map { differentiate(it, wrt) } })
            is Expression.Eq -> Expression.Eq(differentiate(expr.left, wrt), differentiate(expr.right, wrt))
        }
        return rawDiff.simplify()
    }

    /**
     * Symbolic Integration w.r.t a variable
     */
    fun integrateSymbolic(expr: Expression, variable: String = "x"): Expression {
        val simplified = expr.simplify()
        return when (simplified) {
            is Expression.Num -> Expression.Mul(simplified, Expression.Var(variable)).simplify()
            is Expression.Var -> {
                if (simplified.name == variable) {
                    Expression.Div(Expression.Pow(simplified, Expression.Num(2.0)), Expression.Num(2.0)).simplify()
                } else {
                    Expression.Mul(simplified, Expression.Var(variable)).simplify()
                }
            }
            is Expression.Add -> Expression.Add(integrateSymbolic(simplified.left, variable), integrateSymbolic(simplified.right, variable)).simplify()
            is Expression.Sub -> Expression.Sub(integrateSymbolic(simplified.left, variable), integrateSymbolic(simplified.right, variable)).simplify()
            is Expression.Neg -> Expression.Neg(integrateSymbolic(simplified.expr, variable)).simplify()
            is Expression.Mul -> {
                val l = simplified.left
                val r = simplified.right
                when {
                    !l.hasVariable() -> Expression.Mul(l, integrateSymbolic(r, variable)).simplify()
                    !r.hasVariable() -> Expression.Mul(r, integrateSymbolic(l, variable)).simplify()
                    else -> integratePattern(simplified, variable)
                }
            }
            is Expression.Pow -> {
                val b = simplified.base
                val e = simplified.exponent
                if (b is Expression.Var && b.name == variable && !e.hasVariable()) {
                    if (e is Expression.Num && e.value == -1.0) {
                        Expression.Func("ln", listOf(Expression.Func("abs", listOf(b))))
                    } else {
                        val newExp = Expression.Add(e, Expression.Num(1.0)).simplify()
                        Expression.Div(Expression.Pow(b, newExp), newExp).simplify()
                    }
                } else {
                    integratePattern(simplified, variable)
                }
            }
            is Expression.Div -> {
                val l = simplified.left
                val r = simplified.right
                when {
                    l is Expression.Num && r is Expression.Var && r.name == variable ->
                        Expression.Mul(l, Expression.Func("ln", listOf(Expression.Func("abs", listOf(r))))).simplify()
                    l is Expression.Num && r is Expression.Add && r.left is Expression.Pow && (r.left as Expression.Pow).base is Expression.Var && ((r.left as Expression.Pow).base as Expression.Var).name == variable && (r.left as Expression.Pow).exponent == Expression.Num(2.0) && r.right == Expression.Num(1.0) ->
                        Expression.Mul(l, Expression.Func("atan", listOf((r.left as Expression.Pow).base))).simplify()
                    else -> integratePattern(simplified, variable)
                }
            }
            is Expression.Func -> integrateFunc(simplified, variable)
            else -> Expression.Func("∫", listOf(expr))
        }
    }

    private fun integrateFunc(func: Expression.Func, variable: String): Expression {
        if (func.args.size == 1) {
            val arg = func.args[0]
            val (k, c) = extractLinearCoeffs(arg, variable)
            if (k != null && k != 0.0 && c != null) {
                val indArg = when (func.name.lowercase()) {
                    "cos" -> Expression.Func("sin", listOf(arg))
                    "sin" -> Expression.Neg(Expression.Func("cos", listOf(arg)))
                    "exp" -> Expression.Func("exp", listOf(arg))
                    "ln", "log" -> Expression.Sub(Expression.Mul(arg, Expression.Func("ln", listOf(arg))), arg)
                    "tan" -> Expression.Neg(Expression.Func("ln", listOf(Expression.Func("abs", listOf(Expression.Func("cos", listOf(arg)))))))
                    else -> Expression.Func("∫", listOf(func))
                }
                return Expression.Div(indArg, Expression.Num(k)).simplify()
            }
        }
        return Expression.Func("∫", listOf(func))
    }

    private fun integratePattern(expr: Expression, variable: String): Expression {
        // Try linear substitution check f(k*x + c)
        val (k, c) = extractLinearCoeffs(expr, variable)
        if (k != null && k != 0.0 && c != null) {
            return Expression.Mul(Expression.Num(1.0 / k), Expression.Func("∫", listOf(expr))).simplify()
        }
        return Expression.Func("∫", listOf(expr))
    }

    private fun extractLinearCoeffs(expr: Expression, variable: String): Pair<Double?, Double?> {
        return try {
            val c = expr.evaluate(mapOf(variable to 0.0))
            val f1 = expr.evaluate(mapOf(variable to 1.0))
            val k = f1 - c
            val f2 = expr.evaluate(mapOf(variable to 2.0))
            if (abs(f2 - (2 * k + c)) < 1e-6) Pair(k, c) else Pair(null, null)
        } catch (e: Exception) {
            Pair(null, null)
        }
    }

    /**
     * Adaptive Gauss-Kronrod / Simpson Numerical Definite Integration
     */
    fun integrateDefinite(
        expr: Expression,
        variable: String = "x",
        a: Double,
        b: Double,
        n: Int = 1000
    ): Double {
        if (a == b) return 0.0
        val steps = if (n % 2 != 0) n + 1 else n
        val h = (b - a) / steps
        var sum = try { expr.evaluate(mapOf(variable to a)) } catch (e: Exception) { 0.0 } +
                try { expr.evaluate(mapOf(variable to b)) } catch (e: Exception) { 0.0 }

        for (i in 1 until steps) {
            val x = a + i * h
            val weight = if (i % 2 == 1) 4.0 else 2.0
            sum += weight * (try { expr.evaluate(mapOf(variable to x)) } catch (e: Exception) { 0.0 })
        }
        return (h / 3.0) * sum
    }

    /**
     * Computes Limit of expression as x -> target (using symmetric small h)
     */
    fun limit(
        expr: Expression,
        variable: String = "x",
        target: Double,
        h: Double = 1e-7
    ): Double {
        val leftVal = try { expr.evaluate(mapOf(variable to (target - h))) } catch (e: Exception) { Double.NaN }
        val rightVal = try { expr.evaluate(mapOf(variable to (target + h))) } catch (e: Exception) { Double.NaN }

        return when {
            !leftVal.isNaN() && !rightVal.isNaN() && abs(leftVal - rightVal) < 1e-3 -> (leftVal + rightVal) / 2.0
            !rightVal.isNaN() -> rightVal
            !leftVal.isNaN() -> leftVal
            else -> try { expr.evaluate(mapOf(variable to target)) } catch (e: Exception) { 0.0 }
        }
    }

    /**
     * Taylor Series expansion up to degree N around point x0
     */
    fun taylorSeries(
        expr: Expression,
        variable: String = "x",
        x0: Double = 0.0,
        order: Int = 4
    ): Expression {
        var currentExpr = expr
        var result: Expression = Expression.Num(0.0)
        var factorialVal = 1.0

        for (n in 0..order) {
            val coefVal = (try { currentExpr.evaluate(mapOf(variable to x0)) } catch (e: Exception) { 0.0 }) / factorialVal
            if (abs(coefVal) > 1e-10) {
                val term = if (n == 0) {
                    Expression.Num(coefVal)
                } else {
                    val xTerm = if (x0 == 0.0) Expression.Var(variable)
                    else Expression.Sub(Expression.Var(variable), Expression.Num(x0))
                    Expression.Mul(Expression.Num(coefVal), Expression.Pow(xTerm, Expression.Num(n.toDouble())))
                }
                result = Expression.Add(result, term)
            }
            currentExpr = differentiate(currentExpr, variable)
            factorialVal *= (n + 1)
        }
        return result.simplify()
    }

    /**
     * Root Finder using Newton-Raphson & Bisection Method
     */
    fun findRoot(
        expr: Expression,
        variable: String = "x",
        initialGuess: Double = 1.0,
        maxIter: Int = 100,
        tol: Double = 1e-9
    ): Double {
        val diff = differentiate(expr, variable)
        var x = initialGuess

        for (i in 0 until maxIter) {
            val f = try { expr.evaluate(mapOf(variable to x)) } catch (e: Exception) { break }
            if (abs(f) < tol) return x

            val df = try { diff.evaluate(mapOf(variable to x)) } catch (e: Exception) { 0.0 }
            if (abs(df) < 1e-12) break

            x -= f / df
        }
        return x
    }

    /**
     * Solves algebraic equation (linear, quadratic, or numerical)
     */
    fun solveEquation(eqExpr: Expression, variable: String = "x"): String {
        val comb = if (eqExpr is Expression.Eq) {
            Expression.Sub(eqExpr.left, eqExpr.right).simplify()
        } else {
            eqExpr.simplify()
        }

        val c = try { comb.evaluate(mapOf(variable to 0.0)) } catch (e: Exception) { 0.0 }
        val f1 = try { comb.evaluate(mapOf(variable to 1.0)) } catch (e: Exception) { 0.0 }
        val fMinus1 = try { comb.evaluate(mapOf(variable to -1.0)) } catch (e: Exception) { 0.0 }

        val a = (f1 + fMinus1 - 2 * c) / 2.0
        val b = (f1 - fMinus1) / 2.0

        if (abs(a) < 1e-8 && abs(b) > 1e-8) {
            // Linear equation bx + c = 0
            val xRoot = -c / b
            return "$variable = " + "%.6f".format(xRoot).trimEnd('0').trimEnd('.')
        } else if (abs(a) > 1e-8) {
            // Quadratic equation ax^2 + bx + c = 0
            val disc = b * b - 4 * a * c
            if (disc >= 0) {
                val r1 = (-b + sqrt(disc)) / (2 * a)
                val r2 = (-b - sqrt(disc)) / (2 * a)
                val str1 = "%.6f".format(r1).trimEnd('0').trimEnd('.')
                val str2 = "%.6f".format(r2).trimEnd('0').trimEnd('.')
                return if (abs(r1 - r2) < 1e-8) "$variable = $str1" else "${variable}1 = $str1, ${variable}2 = $str2"
            } else {
                val realPart = "%.4f".format(-b / (2 * a)).trimEnd('0').trimEnd('.')
                val imagPart = "%.4f".format(sqrt(-disc) / (2 * a)).trimEnd('0').trimEnd('.')
                return "$variable = $realPart ± ${imagPart}i"
            }
        } else {
            // General numerical root finder
            val root = findRoot(comb, variable)
            val formatted = "%.6f".format(root).trimEnd('0').trimEnd('.')
            return "$variable ≈ $formatted"
        }
    }
}

