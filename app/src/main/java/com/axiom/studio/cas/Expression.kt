package com.axiom.studio.cas

import kotlin.math.*

/**
 * AST (Abstract Syntax Tree) representing symbolic mathematical expressions.
 */
sealed class Expression {
    data class Num(val value: Double) : Expression() {
        override fun toString(): String {
            return if (abs(value - value.toLong().toDouble()) < 1e-10) {
                value.toLong().toString()
            } else {
                val formatted = "%.6f".format(value).trimEnd('0').trimEnd('.')
                if (formatted.isEmpty() || formatted == "-0") "0" else formatted
            }
        }
    }

    data class Var(val name: String) : Expression() {
        override fun toString(): String = name
    }

    data class Add(val left: Expression, val right: Expression) : Expression() {
        override fun toString(): String = "($left + $right)"
    }

    data class Sub(val left: Expression, val right: Expression) : Expression() {
        override fun toString(): String = "($left - $right)"
    }

    data class Mul(val left: Expression, val right: Expression) : Expression() {
        override fun toString(): String = "($left * $right)"
    }

    data class Div(val left: Expression, val right: Expression) : Expression() {
        override fun toString(): String = "($left / $right)"
    }

    data class Mod(val left: Expression, val right: Expression) : Expression() {
        override fun toString(): String = "($left % $right)"
    }

    data class Pow(val base: Expression, val exponent: Expression) : Expression() {
        override fun toString(): String = "($base ^ $exponent)"
    }

    data class Neg(val expr: Expression) : Expression() {
        override fun toString(): String = "(-$expr)"
    }

    data class Func(val name: String, val args: List<Expression>) : Expression() {
        override fun toString(): String = "$name(${args.joinToString(", ")})"
    }

    data class MatrixExpr(val rows: Int, val cols: Int, val data: List<List<Expression>>) : Expression() {
        override fun toString(): String {
            val rowsStr = data.joinToString("; ") { row -> row.joinToString(", ") }
            return "[$rowsStr]"
        }
    }

    data class Eq(val left: Expression, val right: Expression) : Expression() {
        override fun toString(): String = "$left = $right"
    }
}

/**
 * Checks if the AST contains any symbolic variable (e.g. 'x', 'y').
 */
fun Expression.hasVariable(): Boolean {
    return when (this) {
        is Expression.Num -> false
        is Expression.Var -> true
        is Expression.Add -> left.hasVariable() || right.hasVariable()
        is Expression.Sub -> left.hasVariable() || right.hasVariable()
        is Expression.Mul -> left.hasVariable() || right.hasVariable()
        is Expression.Div -> left.hasVariable() || right.hasVariable()
        is Expression.Mod -> left.hasVariable() || right.hasVariable()
        is Expression.Pow -> base.hasVariable() || exponent.hasVariable()
        is Expression.Neg -> expr.hasVariable()
        is Expression.Func -> args.any { it.hasVariable() }
        is Expression.MatrixExpr -> data.any { row -> row.any { it.hasVariable() } }
        is Expression.Eq -> left.hasVariable() || right.hasVariable()
    }
}

/**
 * Evaluates an AST expression given a variable context map.
 */
fun Expression.evaluate(vars: Map<String, Double> = emptyMap()): Double {
    return when (this) {
        is Expression.Num -> value
        is Expression.Var -> vars[name] ?: throw IllegalArgumentException("Undefined variable: $name")
        is Expression.Add -> left.evaluate(vars) + right.evaluate(vars)
        is Expression.Sub -> left.evaluate(vars) - right.evaluate(vars)
        is Expression.Mul -> left.evaluate(vars) * right.evaluate(vars)
        is Expression.Div -> {
            val denom = right.evaluate(vars)
            if (abs(denom) < 1e-12) throw ArithmeticException("Division by zero")
            left.evaluate(vars) / denom
        }
        is Expression.Mod -> {
            val denom = right.evaluate(vars)
            if (abs(denom) < 1e-12) throw ArithmeticException("Modulo by zero")
            left.evaluate(vars) % denom
        }
        is Expression.Pow -> {
            val b = base.evaluate(vars)
            val e = exponent.evaluate(vars)
            b.pow(e)
        }
        is Expression.Neg -> -expr.evaluate(vars)
        is Expression.Func -> {
            val evaluatedArgs = args.map { it.evaluate(vars) }
            when (name.lowercase()) {
                "sin" -> sin(evaluatedArgs[0])
                "cos" -> cos(evaluatedArgs[0])
                "tan" -> tan(evaluatedArgs[0])
                "asin", "arcsin" -> asin(evaluatedArgs[0])
                "acos", "arccos" -> acos(evaluatedArgs[0])
                "atan", "arctan" -> atan(evaluatedArgs[0])
                "sinh" -> sinh(evaluatedArgs[0])
                "cosh" -> cosh(evaluatedArgs[0])
                "tanh" -> tanh(evaluatedArgs[0])
                "sec" -> 1.0 / cos(evaluatedArgs[0])
                "csc" -> 1.0 / sin(evaluatedArgs[0])
                "cot" -> 1.0 / tan(evaluatedArgs[0])
                "ln", "log" -> ln(evaluatedArgs[0])
                "log10" -> log10(evaluatedArgs[0])
                "sqrt" -> sqrt(evaluatedArgs[0])
                "abs" -> abs(evaluatedArgs[0])
                "exp" -> exp(evaluatedArgs[0])
                "fact", "factorial" -> factorial(evaluatedArgs[0].toInt())
                "gamma", "γ", "Γ" -> gamma(evaluatedArgs[0])
                "min" -> evaluatedArgs.minOrNull() ?: 0.0
                "max" -> evaluatedArgs.maxOrNull() ?: 0.0
                else -> throw IllegalArgumentException("Unknown function: $name")
            }
        }
        is Expression.MatrixExpr -> throw UnsupportedOperationException("Matrix expression cannot evaluate to scalar double directly")
        is Expression.Eq -> left.evaluate(vars) - right.evaluate(vars)
    }
}

private fun factorial(n: Int): Double {
    if (n < 0) throw IllegalArgumentException("Factorial undefined for negative numbers")
    var res = 1.0
    for (i in 2..n) res *= i
    return res
}

/**
 * Exact Factorial for positive integers & Lanczos approximation (g=7) for real numbers
 */
private fun gamma(x: Double): Double {
    if (x <= 0.0) {
        if (x == floor(x)) return Double.NaN
        return PI / (sin(PI * x) * gamma(1.0 - x))
    }
    if (x == floor(x) && x <= 170.0) {
        return factorial((x - 1.0).toInt())
    }
    val p = doubleArrayOf(
        0.99999999999980993,
        676.5203681218851,
        -1259.1392167228333,
        771.32342877765313,
        -176.61502916214059,
        12.507343278686905,
        -0.13857109526572012,
        9.9843695780195716e-6,
        1.5056327351493116e-7
    )
    val z = x - 1.0
    var xAcc = p[0]
    for (i in 1 until p.size) {
        xAcc += p[i] / (z + i)
    }
    val t = z + 7.5
    return sqrt(2 * PI) * t.pow(z + 0.5) * exp(-t) * xAcc
}

/**
 * Expands products and powers of sums recursively.
 */
fun Expression.expand(): Expression {
    return when (this) {
        is Expression.Mul -> {
            val l = left.expand()
            val r = right.expand()
            when {
                l is Expression.Add -> Expression.Add(Expression.Mul(l.left, r).expand(), Expression.Mul(l.right, r).expand()).simplify()
                r is Expression.Add -> Expression.Add(Expression.Mul(l, r.left).expand(), Expression.Mul(l, r.right).expand()).simplify()
                l is Expression.Sub -> Expression.Sub(Expression.Mul(l.left, r).expand(), Expression.Mul(l.right, r).expand()).simplify()
                r is Expression.Sub -> Expression.Sub(Expression.Mul(l, r.left).expand(), Expression.Mul(l, r.right).expand()).simplify()
                else -> Expression.Mul(l, r).simplify()
            }
        }
        is Expression.Pow -> {
            val b = base.expand()
            val e = exponent.simplify()
            if (e is Expression.Num && e.value == 2.0) {
                when (b) {
                    is Expression.Add -> {
                        // (x + y)^2 = x^2 + 2xy + y^2
                        val x = b.left
                        val y = b.right
                        Expression.Add(
                            Expression.Add(Expression.Pow(x, Expression.Num(2.0)), Expression.Mul(Expression.Num(2.0), Expression.Mul(x, y))),
                            Expression.Pow(y, Expression.Num(2.0))
                        ).expand()
                    }
                    is Expression.Sub -> {
                        // (x - y)^2 = x^2 - 2xy + y^2
                        val x = b.left
                        val y = b.right
                        Expression.Add(
                            Expression.Sub(Expression.Pow(x, Expression.Num(2.0)), Expression.Mul(Expression.Num(2.0), Expression.Mul(x, y))),
                            Expression.Pow(y, Expression.Num(2.0))
                        ).expand()
                    }
                    else -> Expression.Pow(b, e)
                }
            } else {
                Expression.Pow(b, e)
            }
        }
        is Expression.Add -> Expression.Add(left.expand(), right.expand()).simplify()
        is Expression.Sub -> Expression.Sub(left.expand(), right.expand()).simplify()
        is Expression.Neg -> Expression.Neg(expr.expand()).simplify()
        else -> this.simplify()
    }
}

/**
 * Factors quadratic and linear polynomial expressions.
 */
fun Expression.factor(): Expression {
    val expr = this.expand().simplify()
    // Quadratic factor check in variable 'x'
    val (a, b, c) = extractQuadraticCoeffs(expr, "x")
    if (a != null && b != null && c != null && a != 0.0) {
        val disc = b * b - 4 * a * c
        if (disc >= 0) {
            val r1 = (-b + sqrt(disc)) / (2 * a)
            val r2 = (-b - sqrt(disc)) / (2 * a)

            val x = Expression.Var("x")
            val factor1 = if (r1 == 0.0) x else Expression.Sub(x, Expression.Num(r1)).simplify()
            val factor2 = if (r2 == 0.0) x else Expression.Sub(x, Expression.Num(r2)).simplify()

            val prod = if (r1 == r2) Expression.Pow(factor1, Expression.Num(2.0)) else Expression.Mul(factor1, factor2)
            return if (a == 1.0) prod else Expression.Mul(Expression.Num(a), prod)
        }
    }
    return expr
}

private fun extractQuadraticCoeffs(expr: Expression, variable: String): Triple<Double?, Double?, Double?> {
    return try {
        val c = expr.evaluate(mapOf(variable to 0.0))
        val f1 = expr.evaluate(mapOf(variable to 1.0))
        val fMinus1 = expr.evaluate(mapOf(variable to -1.0))

        val a = (f1 + fMinus1 - 2 * c) / 2.0
        val b = (f1 - fMinus1) / 2.0

        // Verification check at x = 2
        val f2 = expr.evaluate(mapOf(variable to 2.0))
        val f2Expected = a * 4.0 + b * 2.0 + c
        if (abs(f2 - f2Expected) < 1e-6) {
            Triple(a, b, c)
        } else {
            Triple(null, null, null)
        }
    } catch (e: Exception) {
        Triple(null, null, null)
    }
}

/**
 * Simplifies an AST expression symbolically.
 */
fun Expression.simplify(): Expression {
    return when (this) {
        is Expression.Num, is Expression.Var -> this
        is Expression.Add -> {
            val l = left.simplify()
            val r = right.simplify()
            when {
                l is Expression.Num && l.value == 0.0 -> r
                r is Expression.Num && r.value == 0.0 -> l
                l is Expression.Num && r is Expression.Num -> Expression.Num(l.value + r.value)
                l == r -> Expression.Mul(Expression.Num(2.0), l).simplify()
                l is Expression.Mul && l.left is Expression.Num && l.right == r ->
                    Expression.Mul(Expression.Num(l.left.value + 1.0), r).simplify()
                r is Expression.Mul && r.left is Expression.Num && r.right == l ->
                    Expression.Mul(Expression.Num(r.left.value + 1.0), l).simplify()
                l is Expression.Mul && r is Expression.Mul && l.right == r.right && l.left is Expression.Num && r.left is Expression.Num ->
                    Expression.Mul(Expression.Num(l.left.value + r.left.value), l.right).simplify()
                else -> Expression.Add(l, r)
            }
        }
        is Expression.Sub -> {
            val l = left.simplify()
            val r = right.simplify()
            when {
                r is Expression.Num && r.value == 0.0 -> l
                l is Expression.Num && l.value == 0.0 -> Expression.Neg(r).simplify()
                l == r -> Expression.Num(0.0)
                l is Expression.Num && r is Expression.Num -> Expression.Num(l.value - r.value)
                l is Expression.Mul && l.left is Expression.Num && l.right == r ->
                    Expression.Mul(Expression.Num(l.left.value - 1.0), r).simplify()
                l is Expression.Mul && r is Expression.Mul && l.right == r.right && l.left is Expression.Num && r.left is Expression.Num ->
                    Expression.Mul(Expression.Num(l.left.value - r.left.value), l.right).simplify()
                else -> Expression.Sub(l, r)
            }
        }
        is Expression.Mul -> {
            val l = left.simplify()
            val r = right.simplify()
            when {
                (l is Expression.Num && l.value == 0.0) || (r is Expression.Num && r.value == 0.0) -> Expression.Num(0.0)
                l is Expression.Num && l.value == 1.0 -> r
                r is Expression.Num && r.value == 1.0 -> l
                l is Expression.Num && l.value == -1.0 -> Expression.Neg(r).simplify()
                r is Expression.Num && r.value == -1.0 -> Expression.Neg(l).simplify()
                l is Expression.Num && r is Expression.Num -> Expression.Num(l.value * r.value)
                l == r -> Expression.Pow(l, Expression.Num(2.0))
                l is Expression.Pow && l.base == r && l.exponent is Expression.Num ->
                    Expression.Pow(l.base, Expression.Num(l.exponent.value + 1.0))
                r is Expression.Pow && r.base == l && r.exponent is Expression.Num ->
                    Expression.Pow(r.base, Expression.Num(r.exponent.value + 1.0))
                else -> Expression.Mul(l, r)
            }
        }
        is Expression.Div -> {
            val l = left.simplify()
            val r = right.simplify()
            when {
                l is Expression.Num && l.value == 0.0 -> Expression.Num(0.0)
                r is Expression.Num && r.value == 1.0 -> l
                l is Expression.Num && r is Expression.Num && r.value != 0.0 -> Expression.Num(l.value / r.value)
                l == r -> Expression.Num(1.0)
                l is Expression.Mul && l.right == r -> l.left
                l is Expression.Mul && l.left == r -> l.right
                else -> Expression.Div(l, r)
            }
        }
        is Expression.Mod -> {
            val l = left.simplify()
            val r = right.simplify()
            when {
                l is Expression.Num && r is Expression.Num && r.value != 0.0 -> Expression.Num(l.value % r.value)
                else -> Expression.Mod(l, r)
            }
        }
        is Expression.Pow -> {
            val b = base.simplify()
            val e = exponent.simplify()
            when {
                e is Expression.Num && e.value == 0.0 -> Expression.Num(1.0)
                e is Expression.Num && e.value == 1.0 -> b
                b is Expression.Num && e is Expression.Num -> Expression.Num(b.value.pow(e.value))
                else -> Expression.Pow(b, e)
            }
        }
        is Expression.Neg -> {
            val inner = expr.simplify()
            if (inner is Expression.Num) Expression.Num(-inner.value)
            else if (inner is Expression.Neg) inner.expr
            else Expression.Neg(inner)
        }
        is Expression.Func -> {
            val simplifiedArgs = args.map { it.simplify() }
            if (simplifiedArgs.all { it is Expression.Num }) {
                try {
                    val res = Expression.Func(name, simplifiedArgs).evaluate()
                    Expression.Num(res)
                } catch (e: Exception) {
                    Expression.Func(name, simplifiedArgs)
                }
            } else {
                Expression.Func(name, simplifiedArgs)
            }
        }
        is Expression.MatrixExpr -> Expression.MatrixExpr(rows, cols, data.map { row -> row.map { it.simplify() } })
        is Expression.Eq -> Expression.Eq(left.simplify(), right.simplify())
    }
}

