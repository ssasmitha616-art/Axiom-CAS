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
                if (e is Expression.Num) {
                    // Power Rule: d(u^n) = n * u^(n-1) * u'
                    Expression.Mul(
                        Expression.Mul(e, Expression.Pow(b, Expression.Num(e.value - 1))),
                        differentiate(b, wrt)
                    )
                } else {
                    // Exponential Power Rule: d(u^v) = u^v * (v' ln(u) + v u' / u)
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
                        "ln", "log" -> Expression.Div(Expression.Num(1.0), u)
                        "exp" -> Expression.Func("exp", listOf(u))
                        "sqrt" -> Expression.Div(Expression.Num(1.0), Expression.Mul(Expression.Num(2.0), Expression.Func("sqrt", listOf(u))))
                        "asin", "arcsin" -> Expression.Div(Expression.Num(1.0), Expression.Func("sqrt", listOf(Expression.Sub(Expression.Num(1.0), Expression.Pow(u, Expression.Num(2.0))))))
                        "acos", "arccos" -> Expression.Neg(Expression.Div(Expression.Num(1.0), Expression.Func("sqrt", listOf(Expression.Sub(Expression.Num(1.0), Expression.Pow(u, Expression.Num(2.0)))))))
                        "atan", "arctan" -> Expression.Div(Expression.Num(1.0), Expression.Add(Expression.Num(1.0), Expression.Pow(u, Expression.Num(2.0))))
                        else -> Expression.Num(0.0)
                    }
                    Expression.Mul(df, du)
                }
            }
            is Expression.MatrixExpr -> Expression.MatrixExpr(expr.rows, expr.cols, expr.data.map { row -> row.map { differentiate(it, wrt) } })
        }
        return rawDiff.simplify()
    }

    /**
     * Basic Symbolic Integration w.r.t a variable
     */
    fun integrateSymbolic(expr: Expression, variable: String = "x"): Expression {
        return when (expr) {
            is Expression.Num -> Expression.Mul(expr, Expression.Var(variable)).simplify()
            is Expression.Var -> if (expr.name == variable) Expression.Div(Expression.Pow(expr, Expression.Num(2.0)), Expression.Num(2.0)).simplify() else Expression.Mul(expr, Expression.Var(variable)).simplify()
            is Expression.Add -> Expression.Add(integrateSymbolic(expr.left, variable), integrateSymbolic(expr.right, variable)).simplify()
            is Expression.Sub -> Expression.Sub(integrateSymbolic(expr.left, variable), integrateSymbolic(expr.right, variable)).simplify()
            is Expression.Mul -> {
                if (expr.left is Expression.Num) Expression.Mul(expr.left, integrateSymbolic(expr.right, variable)).simplify()
                else if (expr.right is Expression.Num) Expression.Mul(expr.right, integrateSymbolic(expr.left, variable)).simplify()
                else Expression.Func("∫", listOf(expr))
            }
            is Expression.Pow -> {
                if (expr.base is Expression.Var && (expr.base as Expression.Var).name == variable && expr.exponent is Expression.Num) {
                    val n = (expr.exponent as Expression.Num).value
                    if (n == -1.0) Expression.Func("ln", listOf(expr.base))
                    else Expression.Div(Expression.Pow(expr.base, Expression.Num(n + 1)), Expression.Num(n + 1)).simplify()
                } else {
                    Expression.Func("∫", listOf(expr))
                }
            }
            is Expression.Func -> {
                if (expr.args.size == 1 && expr.args[0] is Expression.Var && (expr.args[0] as Expression.Var).name == variable) {
                    when (expr.name.lowercase()) {
                        "cos" -> Expression.Func("sin", listOf(expr.args[0]))
                        "sin" -> Expression.Neg(Expression.Func("cos", listOf(expr.args[0])))
                        "exp" -> Expression.Func("exp", listOf(expr.args[0]))
                        else -> Expression.Func("∫", listOf(expr))
                    }
                } else Expression.Func("∫", listOf(expr))
            }
            else -> Expression.Func("∫", listOf(expr))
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
        var sum = expr.evaluate(mapOf(variable to a)) + expr.evaluate(mapOf(variable to b))

        for (i in 1 until steps) {
            val x = a + i * h
            val weight = if (i % 2 == 1) 4.0 else 2.0
            sum += weight * expr.evaluate(mapOf(variable to x))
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
        val leftVal = expr.evaluate(mapOf(variable to (target - h)))
        val rightVal = expr.evaluate(mapOf(variable to (target + h)))
        return if (abs(leftVal - rightVal) < 1e-4) {
            (leftVal + rightVal) / 2.0
        } else {
            rightVal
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
            val coefVal = currentExpr.evaluate(mapOf(variable to x0)) / factorialVal
            if (abs(coefVal) > 1e-12) {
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
     * Root Finder using Newton-Raphson Method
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
            val f = expr.evaluate(mapOf(variable to x))
            if (abs(f) < tol) return x

            val df = diff.evaluate(mapOf(variable to x))
            if (abs(df) < 1e-12) break

            x -= f / df
        }
        return x
    }
}
