package com.axiom.studio.scripting

import com.axiom.studio.cas.Parser
import com.axiom.studio.cas.evaluate

data class ScriptPreset(
    val title: String,
    val description: String,
    val code: String
)

class ScriptInterpreter {

    private val stdout = StringBuilder()
    private val variables = mutableMapOf<String, Double>()

    fun execute(script: String): String {
        stdout.clear()
        variables.clear()

        val lines = script.lines()
        executeBlock(lines)

        return stdout.toString().ifEmpty { "Script executed successfully with no output." }
    }

    private fun executeBlock(lines: List<String>) {
        var lineIdx = 0

        while (lineIdx < lines.size) {
            val rawLine = lines[lineIdx]
            val trimmedLine = rawLine.trim()

            // Skip empty lines or comment lines
            if (trimmedLine.isEmpty() || trimmedLine.startsWith("#") || trimmedLine.startsWith("//")) {
                lineIdx++
                continue
            }

            // Strip trailing inline comments e.g. "x = 5 # comment"
            val lineWithoutComment = if (trimmedLine.contains("#")) {
                trimmedLine.substringBefore("#").trim()
            } else if (trimmedLine.contains("//")) {
                trimmedLine.substringBefore("//").trim()
            } else {
                trimmedLine
            }

            if (lineWithoutComment.isEmpty()) {
                lineIdx++
                continue
            }

            // Print statement: print(...)
            if (lineWithoutComment.startsWith("print(") && lineWithoutComment.endsWith(")")) {
                val content = lineWithoutComment.substring(6, lineWithoutComment.length - 1).trim()
                handlePrint(content)
                lineIdx++
                continue
            }

            // For loop: for i in range(start, end)
            if (lineWithoutComment.startsWith("for ") && lineWithoutComment.contains("in range(")) {
                val rangePart = lineWithoutComment.substringAfter("range(").substringBefore(")")
                val rangeArgs = rangePart.split(",").map { it.trim() }
                val varName = lineWithoutComment.substringAfter("for ").substringBefore("in").trim()

                val startVal = evaluateExpr(rangeArgs[0]).toInt()
                val endVal = evaluateExpr(rangeArgs.getOrElse(1) { "0" }).toInt()

                val baseIndent = getIndentLevel(rawLine)
                val blockLines = mutableListOf<String>()
                lineIdx++
                while (lineIdx < lines.size) {
                    val nextLine = lines[lineIdx]
                    if (nextLine.trim().isEmpty()) {
                        lineIdx++
                        continue
                    }
                    if (getIndentLevel(nextLine) > baseIndent) {
                        blockLines.add(nextLine)
                        lineIdx++
                    } else {
                        break
                    }
                }

                // Execute loop
                for (i in startVal until endVal) {
                    variables[varName] = i.toDouble()
                    executeBlock(blockLines)
                }
                continue
            }

            // If statement: if condition
            if (lineWithoutComment.startsWith("if ")) {
                val conditionStr = lineWithoutComment.substringAfter("if ").trimEnd(':').trim()

                val baseIndent = getIndentLevel(rawLine)
                val blockLines = mutableListOf<String>()
                lineIdx++
                while (lineIdx < lines.size) {
                    val nextLine = lines[lineIdx]
                    if (nextLine.trim().isEmpty()) {
                        lineIdx++
                        continue
                    }
                    if (getIndentLevel(nextLine) > baseIndent) {
                        blockLines.add(nextLine)
                        lineIdx++
                    } else {
                        break
                    }
                }

                if (evaluateCondition(conditionStr)) {
                    executeBlock(blockLines)
                }
                continue
            }

            // Variable assignment: x = 10 or y = sin(x) + 5
            if (lineWithoutComment.contains("=") && !lineWithoutComment.contains("==") &&
                !lineWithoutComment.contains("<=") && !lineWithoutComment.contains(">=") &&
                !lineWithoutComment.contains("!=")) {
                val parts = lineWithoutComment.split("=", limit = 2)
                val varName = parts[0].trim()
                val exprStr = parts[1].trim()
                val evaluatedVal = evaluateExpr(exprStr)
                variables[varName] = evaluatedVal
                lineIdx++
                continue
            }

            lineIdx++
        }
    }

    private fun getIndentLevel(line: String): Int {
        var count = 0
        for (ch in line) {
            if (ch == ' ') count++
            else if (ch == '\t') count += 4
            else break
        }
        return count
    }

    private fun handlePrint(content: String) {
        val parts = content.split(",").map { it.trim() }
        val outParts = mutableListOf<String>()

        for (part in parts) {
            when {
                (part.startsWith("\"") && part.endsWith("\"")) || (part.startsWith("'") && part.endsWith("'")) -> {
                    outParts.add(part.substring(1, part.length - 1))
                }
                else -> {
                    try {
                        val valRes = evaluateExpr(part)
                        val formatted = if (valRes == valRes.toLong().toDouble()) {
                            valRes.toLong().toString()
                        } else {
                            "%.6f".format(valRes).trimEnd('0').trimEnd('.')
                        }
                        outParts.add(formatted)
                    } catch (e: Exception) {
                        outParts.add(part)
                    }
                }
            }
        }

        stdout.appendLine(outParts.joinToString(" "))
    }

    private fun evaluateExpr(exprStr: String): Double {
        return try {
            val ast = Parser(exprStr).parse()
            ast.evaluate(variables)
        } catch (e: Exception) {
            exprStr.toDoubleOrNull() ?: 0.0
        }
    }

    private fun evaluateCondition(condStr: String): Boolean {
        return try {
            val op = when {
                condStr.contains("==") -> "=="
                condStr.contains("!=") -> "!="
                condStr.contains("<=") -> "<="
                condStr.contains(">=") -> ">="
                condStr.contains("<") -> "<"
                condStr.contains(">") -> ">"
                else -> return evaluateExpr(condStr) != 0.0
            }
            val parts = condStr.split(op, limit = 2)
            val left = evaluateExpr(parts[0].trim())
            val right = evaluateExpr(parts[1].trim())

            when (op) {
                "==" -> left == right
                "!=" -> left != right
                "<=" -> left <= right
                ">=" -> left >= right
                "<" -> left < right
                ">" -> left > right
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        val PRESETS = listOf(
            ScriptPreset(
                title = "Monte Carlo Pi Estimation",
                description = "Simulates 100 iterations to approximate Pi.",
                code = """
                    # Monte Carlo Pi Approximation
                    hits = 0
                    N = 100
                    for i in range(0, 100)
                        x = (i * 37) % 100 / 100
                        y = (i * 73) % 100 / 100
                        dist = x^2 + y^2
                        if dist <= 1
                            hits = hits + 1
                    pi_approx = 4 * (hits / N)
                    print("Total Samples:", N)
                    print("Successful Hits:", hits)
                    print("Estimated Pi Value:", pi_approx)
                """.trimIndent()
            ),
            ScriptPreset(
                title = "Fibonacci Generator",
                description = "Computes the first N terms of the Fibonacci sequence.",
                code = """
                    # Fibonacci Series
                    a = 0
                    b = 1
                    print("Fibonacci Terms:")
                    print(a)
                    print(b)
                    for i in range(2, 10)
                        c = a + b
                        a = b
                        b = c
                        print(c)
                """.trimIndent()
            ),
            ScriptPreset(
                title = "Compound Interest",
                description = "Simulates compound interest growth year by year.",
                code = """
                    # Investment Growth
                    principal = 10000
                    rate = 0.08
                    print("Initial Principal: $10,000 at 8% interest")
                    for year in range(1, 6)
                        principal = principal * (1 + rate)
                        print("Year", year, ":", principal)
                """.trimIndent()
            )
        )
    }
}
