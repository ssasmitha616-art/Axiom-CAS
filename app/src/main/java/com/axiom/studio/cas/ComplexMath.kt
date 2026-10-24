package com.axiom.studio.cas

import kotlin.math.*

/**
 * Complex Number representation (a + bi)
 */
data class Complex(val real: Double, val imag: Double) {

    fun modulus(): Double = sqrt(real * real + imag * imag)
    fun argument(): Double = atan2(imag, real)

    operator fun plus(other: Complex): Complex = Complex(real + other.real, imag + other.imag)
    operator fun minus(other: Complex): Complex = Complex(real - other.real, imag - other.imag)
    operator fun times(other: Complex): Complex = Complex(
        real * other.real - imag * other.imag,
        real * other.imag + imag * other.real
    )
    operator fun times(scalar: Double): Complex = Complex(real * scalar, imag * scalar)

    operator fun div(other: Complex): Complex {
        val denom = other.real * other.real + other.imag * other.imag
        if (abs(denom) < 1e-12) throw ArithmeticException("Complex division by zero")
        return Complex(
            (real * other.real + imag * other.imag) / denom,
            (imag * other.real - real * other.imag) / denom
        )
    }

    fun conjugate(): Complex = Complex(real, -imag)

    fun pow(n: Double): Complex {
        val r = modulus().pow(n)
        val theta = argument() * n
        return Complex(r * cos(theta), r * sin(theta))
    }

    fun exp(): Complex {
        val eR = kotlin.math.exp(real)
        return Complex(eR * cos(imag), eR * sin(imag))
    }

    fun ln(): Complex {
        return Complex(kotlin.math.ln(modulus()), argument())
    }

    fun sin(): Complex = Complex(kotlin.math.sin(real) * cosh(imag), cos(real) * sinh(imag))
    fun cos(): Complex = Complex(kotlin.math.cos(real) * cosh(imag), -kotlin.math.sin(real) * sinh(imag))

    override fun toString(): String {
        return when {
            abs(imag) < 1e-10 -> "%.4f".format(real)
            abs(real) < 1e-10 -> "%.4fi".format(imag)
            imag < 0 -> "%.4f - %.4fi".format(real, abs(imag))
            else -> "%.4f + %.4fi".format(real, imag)
        }
    }

    fun toPolarString(): String = "%.4f ∠ %.4f°".format(modulus(), Math.toDegrees(argument()))
}

/**
 * Ordinary Differential Equations (ODE) Solvers
 */
object OdeSolver {
    /**
     * Runge-Kutta 4th Order (RK4) Solver for dy/dx = f(x, y)
     */
    fun solveRK4(
        f: (x: Double, y: Double) -> Double,
        x0: Double,
        y0: Double,
        xEnd: Double,
        stepSize: Double = 0.05
    ): List<Pair<Double, Double>> {
        val points = mutableListOf<Pair<Double, Double>>()
        var x = x0
        var y = y0
        points.add(Pair(x, y))

        val n = ((xEnd - x0) / stepSize).toInt()
        for (i in 0 until n) {
            val k1 = f(x, y)
            val k2 = f(x + stepSize / 2.0, y + (stepSize / 2.0) * k1)
            val k3 = f(x + stepSize / 2.0, y + (stepSize / 2.0) * k2)
            val k4 = f(x + stepSize, y + stepSize * k3)

            y += (stepSize / 6.0) * (k1 + 2 * k2 + 2 * k3 + k4)
            x += stepSize
            points.add(Pair(x, y))
        }
        return points
    }
}
