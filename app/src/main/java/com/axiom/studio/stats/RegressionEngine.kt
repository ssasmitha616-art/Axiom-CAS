package com.axiom.studio.stats

import kotlin.math.*

enum class RegressionType(val label: String, val formulaStr: String) {
    LINEAR("Linear", "y = a·x + b"),
    QUADRATIC("Quadratic", "y = a·x² + b·x + c"),
    EXPONENTIAL("Exponential", "y = a·e^(b·x)"),
    LOGARITHMIC("Logarithmic", "y = a·ln(x) + b"),
    POWER("Power", "y = a·x^b")
}

data class RegressionResult(
    val type: RegressionType,
    val coefficients: List<Double>,
    val rSquared: Double,
    val formulaDisplay: String
)

object RegressionEngine {

    fun fit(points: List<Pair<Double, Double>>, type: RegressionType): RegressionResult {
        if (points.size < 2) {
            return RegressionResult(type, listOf(0.0, 0.0), 0.0, "Insufficient points")
        }

        return when (type) {
            RegressionType.LINEAR -> fitLinear(points)
            RegressionType.EXPONENTIAL -> fitExponential(points)
            RegressionType.LOGARITHMIC -> fitLogarithmic(points)
            RegressionType.POWER -> fitPower(points)
            RegressionType.QUADRATIC -> fitQuadratic(points)
        }
    }

    private fun fitLinear(points: List<Pair<Double, Double>>): RegressionResult {
        val n = points.size.toDouble()
        val sumX = points.sumOf { it.first }
        val sumY = points.sumOf { it.second }
        val sumXY = points.sumOf { it.first * it.second }
        val sumX2 = points.sumOf { it.first * it.first }
        val sumY2 = points.sumOf { it.second * it.second }

        val denom = n * sumX2 - sumX * sumX
        if (abs(denom) < 1e-12) {
            val meanY = sumY / n
            return RegressionResult(RegressionType.LINEAR, listOf(0.0, meanY), 1.0, "y = %.4f".format(meanY))
        }

        val a = (n * sumXY - sumX * sumY) / denom
        val b = (sumY - a * sumX) / n

        val meanY = sumY / n
        val ssTot = points.sumOf { (it.second - meanY).pow(2) }
        val ssRes = points.sumOf { (it.second - (a * it.first + b)).pow(2) }
        val r2 = if (ssTot != 0.0) 1.0 - (ssRes / ssTot) else 1.0

        val formula = "y = %.4fx + %.4f".format(a, b)
        return RegressionResult(RegressionType.LINEAR, listOf(a, b), r2.coerceIn(0.0, 1.0), formula)
    }

    private fun fitExponential(points: List<Pair<Double, Double>>): RegressionResult {
        // Transform y -> ln(y)
        val validPoints = points.filter { it.second > 0 }
        if (validPoints.size < 2) return fitLinear(points)
        val transformed = validPoints.map { Pair(it.first, ln(it.second)) }
        val linRes = fitLinear(transformed)
        val b = linRes.coefficients[0]
        val a = exp(linRes.coefficients[1])

        val formula = "y = %.4fe^(%.4fx)".format(a, b)
        return RegressionResult(RegressionType.EXPONENTIAL, listOf(a, b), linRes.rSquared, formula)
    }

    private fun fitLogarithmic(points: List<Pair<Double, Double>>): RegressionResult {
        // Transform x -> ln(x)
        val validPoints = points.filter { it.first > 0 }
        if (validPoints.size < 2) return fitLinear(points)
        val transformed = validPoints.map { Pair(ln(it.first), it.second) }
        val linRes = fitLinear(transformed)
        val a = linRes.coefficients[0]
        val b = linRes.coefficients[1]

        val formula = "y = %.4fln(x) + %.4f".format(a, b)
        return RegressionResult(RegressionType.LOGARITHMIC, listOf(a, b), linRes.rSquared, formula)
    }

    private fun fitPower(points: List<Pair<Double, Double>>): RegressionResult {
        // Transform x -> ln(x), y -> ln(y)
        val validPoints = points.filter { it.first > 0 && it.second > 0 }
        if (validPoints.size < 2) return fitLinear(points)
        val transformed = validPoints.map { Pair(ln(it.first), ln(it.second)) }
        val linRes = fitLinear(transformed)
        val b = linRes.coefficients[0]
        val a = exp(linRes.coefficients[1])

        val formula = "y = %.4fx^(%.4f)".format(a, b)
        return RegressionResult(RegressionType.POWER, listOf(a, b), linRes.rSquared, formula)
    }

    private fun fitQuadratic(points: List<Pair<Double, Double>>): RegressionResult {
        val n = points.size.toDouble()
        val sx = points.sumOf { it.first }
        val sx2 = points.sumOf { it.first.pow(2) }
        val sx3 = points.sumOf { it.first.pow(3) }
        val sx4 = points.sumOf { it.first.pow(4) }
        val sy = points.sumOf { it.second }
        val sxy = points.sumOf { it.first * it.second }
        val sx2y = points.sumOf { it.first.pow(2) * it.second }

        // Solve system of 3 linear equations using Cramer's rule
        val d = n * (sx2 * sx4 - sx3 * sx3) - sx * (sx * sx4 - sx2 * sx3) + sx2 * (sx * sx3 - sx2 * sx2)
        if (abs(d) < 1e-12) return fitLinear(points)

        val da = sy * (sx2 * sx4 - sx3 * sx3) - sx * (sxy * sx4 - sx2y * sx3) + sx2 * (sxy * sx3 - sx2y * sx2)
        val db = n * (sxy * sx4 - sx2y * sx3) - sy * (sx * sx4 - sx2 * sx3) + sx2 * (sx * sx2y - sxy * sx2)
        val dc = n * (sx2 * sx2y - sx3 * sxy) - sx * (sx * sx2y - sx3 * sy) + sx2 * (sx * sxy - sx2 * sy)

        val c = da / d
        val b = db / d
        val a = dc / d

        val meanY = sy / n
        val ssTot = points.sumOf { (it.second - meanY).pow(2) }
        val ssRes = points.sumOf { (it.second - (a * it.first.pow(2) + b * it.first + c)).pow(2) }
        val r2 = if (ssTot != 0.0) 1.0 - (ssRes / ssTot) else 1.0

        val formula = "y = %.4fx² + %.4fx + %.4f".format(a, b, c)
        return RegressionResult(RegressionType.QUADRATIC, listOf(a, b, c), r2.coerceIn(0.0, 1.0), formula)
    }
}
