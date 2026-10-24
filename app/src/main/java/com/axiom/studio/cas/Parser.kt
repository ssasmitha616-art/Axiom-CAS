package com.axiom.studio.cas

/**
 * Parser for mathematical expressions into AST Expression objects.
 */
class Parser(private val input: String) {
    private var pos = 0
    private val len = input.length

    fun parse(): Expression {
        pos = 0
        val expr = parseExpression()
        skipWhitespace()
        if (pos < len) {
            throw IllegalArgumentException("Unexpected character '${input[pos]}' at position $pos")
        }
        return expr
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
        var left = parsePower()
        while (true) {
            skipWhitespace()
            if (pos >= len) break
            when (input[pos]) {
                '*' -> {
                    pos++
                    left = Expression.Mul(left, parsePower())
                }
                '/' -> {
                    pos++
                    left = Expression.Div(left, parsePower())
                }
                '%' -> {
                    pos++
                    left = Expression.Mod(left, parsePower())
                }
                // Implicit multiplication: e.g. "3x", "2sin(x)"
                '(', in 'a'..'z', in 'A'..'Z' -> {
                    left = Expression.Mul(left, parsePower())
                }
                else -> break
            }
        }
        return left
    }

    private fun parsePower(): Expression {
        val base = parseFactor()
        skipWhitespace()
        if (pos < len && input[pos] == '^') {
            pos++
            val exponent = parsePower() // Right-associative
            return Expression.Pow(base, exponent)
        }
        return base
    }

    private fun parseFactor(): Expression {
        skipWhitespace()
        if (pos >= len) throw IllegalArgumentException("Unexpected end of expression")

        val ch = input[pos]

        // Unary minus
        if (ch == '-') {
            pos++
            return Expression.Neg(parseFactor())
        }
        if (ch == '+') {
            pos++
            return parseFactor()
        }

        // Parentheses
        if (ch == '(') {
            pos++
            val inner = parseExpression()
            skipWhitespace()
            if (pos < len && input[pos] == ')') {
                pos++
            } else {
                throw IllegalArgumentException("Missing closing parenthesis at pos $pos")
            }
            return inner
        }

        // Matrix syntax: [[1, 2], [3, 4]]
        if (ch == '[') {
            return parseMatrix()
        }

        // Numbers
        if (ch.isDigit() || ch == '.') {
            val start = pos
            while (pos < len && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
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
            // Function call
            if (pos < len && input[pos] == '(') {
                pos++ // skip '('
                val args = mutableListOf<Expression>()
                skipWhitespace()
                if (pos < len && input[pos] != ')') {
                    while (true) {
                        args.add(parseExpression())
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

    private fun parseMatrix(): Expression {
        pos++ // skip '['
        val rows = mutableListOf<List<Expression>>()
        skipWhitespace()
        while (pos < len && input[pos] != ']') {
            if (input[pos] == '[') {
                pos++ // skip row '['
                val rowExprs = mutableListOf<Expression>()
                while (pos < len && input[pos] != ']') {
                    rowExprs.add(parseExpression())
                    skipWhitespace()
                    if (pos < len && input[pos] == ',') {
                        pos++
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
    }

    private fun skipWhitespace() {
        while (pos < len && input[pos].isWhitespace()) {
            pos++
        }
    }
}
