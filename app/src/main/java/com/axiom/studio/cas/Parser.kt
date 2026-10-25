package com.axiom.studio.cas

/**
 * Parser for mathematical expressions into AST Expression objects.
 */
class Parser(private val input: String) {
    private var pos = 0
    private val len = input.length

    companion object {
        val KNOWN_FUNCTIONS = setOf(
            "sin", "cos", "tan", "asin", "arcsin", "acos", "arccos", "atan", "arctan",
            "sinh", "cosh", "tanh", "sec", "csc", "cot", "ln", "log", "log10", "sqrt",
            "abs", "exp", "fact", "factorial", "gamma", "min", "max",
            "det", "inv", "rref", "rank", "trace", "eigen", "eigenvalues", "transpose",
            "diff", "differentiate", "int", "integrate", "lim", "limit",
            "taylor", "root", "findroot", "solve", "expand", "factor", "simplify",
            "dot", "cross", "norm"
        )
    }

    fun parse(): Expression {
        pos = 0
        skipWhitespace()
        if (pos >= len) throw IllegalArgumentException("Empty expression")
        val expr = parseEquation()
        skipWhitespace()
        if (pos < len) {
            throw IllegalArgumentException("Unexpected character '${input[pos]}' at position $pos")
        }
        return expr
    }

    private fun parseEquation(): Expression {
        val left = parseExpression()
        skipWhitespace()
        if (pos < len && input[pos] == '=') {
            pos++
            val right = parseExpression()
            return Expression.Eq(left, right)
        }
        return left
    }

    private fun parseExpression(): Expression {
        var left = parseTerm()
        while (true) {
            skipWhitespace()
            if (pos >= len) break
            when (input[pos]) {
                '+' -> {
                    pos++
                    left = Expression.Add(left, parseTerm())
                }
                '-' -> {
                    pos++
                    left = Expression.Sub(left, parseTerm())
                }
                else -> break
            }
        }
        return left
    }

    private fun parseTerm(): Expression {
        var left = parseUnary()
        while (true) {
            skipWhitespace()
            if (pos >= len) break
            when {
                input[pos] == '*' -> {
                    pos++
                    left = Expression.Mul(left, parseUnary())
                }
                input[pos] == '/' -> {
                    pos++
                    left = Expression.Div(left, parseUnary())
                }
                input[pos] == '%' -> {
                    pos++
                    left = Expression.Mod(left, parseUnary())
                }
                // Implicit multiplication: e.g. "3x", "2sin(x)", "(x+1)(x+2)"
                isImplicitMulStart() -> {
                    left = Expression.Mul(left, parseUnary())
                }
                else -> break
            }
        }
        return left
    }

    private fun isImplicitMulStart(): Boolean {
        if (pos >= len) return false
        val ch = input[pos]
        if (ch == '=') return false
        return ch == '(' || ch == '[' || ch.isLetter() || ch == 'π' || ch == 'e'
    }

    private fun parseUnary(): Expression {
        skipWhitespace()
        if (pos < len) {
            if (input[pos] == '-') {
                pos++
                return Expression.Neg(parseUnary())
            }
            if (input[pos] == '+') {
                pos++
                return parseUnary()
            }
        }
        return parsePower()
    }

    private fun parsePower(): Expression {
        val base = parseFactor()
        skipWhitespace()
        if (pos < len && input[pos] == '^') {
            pos++
            val exponent = parseUnary() // Right-associative exponentiation
            return Expression.Pow(base, exponent)
        }
        return base
    }

    private fun parseFactor(): Expression {
        skipWhitespace()
        if (pos >= len) throw IllegalArgumentException("Unexpected end of expression")

        val ch = input[pos]

        // Parentheses
        if (ch == '(') {
            pos++
            val inner = parseEquation()
            skipWhitespace()
            if (pos < len && input[pos] == ')') {
                pos++
            } else {
                throw IllegalArgumentException("Missing closing parenthesis at pos $pos")
            }
            return inner
        }

        // Matrix / Vector syntax: [[1, 2], [3, 4]] or [1, 2, 3]
        if (ch == '[') {
            return parseMatrixOrVector()
        }

        // Numbers (including scientific notation e.g. 1.2e-3)
        if (ch.isDigit() || ch == '.') {
            val start = pos
            var hasDot = ch == '.'
            var hasE = false
            pos++

            while (pos < len) {
                val curr = input[pos]
                if (curr.isDigit()) {
                    pos++
                } else if (curr == '.' && !hasDot && !hasE) {
                    hasDot = true
                    pos++
                } else if ((curr == 'e' || curr == 'E') && !hasE && pos + 1 < len) {
                    val next = input[pos + 1]
                    if (next.isDigit() || next == '+' || next == '-') {
                        hasE = true
                        pos += 2
                    } else break
                } else break
            }

            val numStr = input.substring(start, pos)
            val numVal = numStr.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $numStr")
            return Expression.Num(numVal)
        }

        // Identifiers (variables, constants, functions)
        if (ch.isLetter() || ch == 'π' || ch == 'e') {
            if (ch == 'π') {
                pos++
                return Expression.Num(Math.PI)
            }

            val start = pos
            while (pos < len && (input[pos].isLetterOrDigit() || input[pos] == '_')) {
                pos++
            }
            val name = input.substring(start, pos)

            // Known constants
            if (name == "pi" || name == "PI") return Expression.Num(Math.PI)
            if (name == "e" || name == "E") return Expression.Num(Math.E)

            skipWhitespace()
            // Function call only if followed by '(' AND name is in KNOWN_FUNCTIONS
            if (pos < len && input[pos] == '(' && KNOWN_FUNCTIONS.contains(name.lowercase())) {
                pos++ // skip '('
                val args = mutableListOf<Expression>()
                skipWhitespace()
                if (pos < len && input[pos] != ')') {
                    while (true) {
                        args.add(parseEquation())
                        skipWhitespace()
                        if (pos < len && input[pos] == ',') {
                            pos++
                        } else {
                            break
                        }
                    }
                }
                if (pos < len && input[pos] == ')') {
                    pos++
                } else {
                    throw IllegalArgumentException("Missing closing parenthesis for function $name")
                }
                return Expression.Func(name, args)
            }

            return Expression.Var(name)
        }

        throw IllegalArgumentException("Unexpected token '${input[pos]}' at position $pos")
    }

    private fun parseMatrixOrVector(): Expression {
        pos++ // skip '['
        skipWhitespace()
        val rows = mutableListOf<List<Expression>>()

        if (pos < len && input[pos] == '[') {
            // 2D Matrix: [[1, 2], [3, 4]]
            while (pos < len && input[pos] != ']') {
                skipWhitespace()
                if (pos < len && input[pos] == '[') {
                    pos++ // skip row '['
                    val rowExprs = mutableListOf<Expression>()
                    skipWhitespace()
                    while (pos < len && input[pos] != ']') {
                        rowExprs.add(parseEquation())
                        skipWhitespace()
                        if (pos < len && input[pos] == ',') {
                            pos++
                            skipWhitespace()
                        }
                    }
                    if (pos < len && input[pos] == ']') pos++
                    rows.add(rowExprs)
                }
                skipWhitespace()
                if (pos < len && input[pos] == ',') pos++
                skipWhitespace()
            }
            if (pos < len && input[pos] == ']') pos++

            val rowCount = rows.size
            val colCount = if (rowCount > 0) rows[0].size else 0
            return Expression.MatrixExpr(rowCount, colCount, rows)
        } else {
            // 1D Vector / Single Row: [1, 2, 3]
            val rowExprs = mutableListOf<Expression>()
            while (pos < len && input[pos] != ']') {
                rowExprs.add(parseEquation())
                skipWhitespace()
                if (pos < len && input[pos] == ',') {
                    pos++
                    skipWhitespace()
                }
            }
            if (pos < len && input[pos] == ']') pos++
            return Expression.MatrixExpr(1, rowExprs.size, listOf(rowExprs))
        }
    }

    private fun skipWhitespace() {
        while (pos < len && input[pos].isWhitespace()) {
            pos++
        }
    }
}

