package com.axiom.studio.financial

import kotlin.math.*

enum class TvmVariable { N, I_Y, PV, PMT, FV }

enum class Timing { END, BEGIN }

object TvmSolver {

    /**
     * Solves for the missing TVM variable given the other 4 parameters.
     * TVM equation: PV + PMT * [ (1 - (1+i)^-N)/i ] * (1 + i * type) + FV * (1+i)^-N = 0
     * where i = (I_Y / 100) / compoundingPerYear
     */
    fun solve(
        n: Double?,
        iY: Double?,
        pv: Double?,
        pmt: Double?,
        fv: Double?,
        compoundingPerYear: Int = 12,
        timing: Timing = Timing.END
    ): Double {
        val type = if (timing == Timing.BEGIN) 1.0 else 0.0

        return when {
            n == null -> solveN(iY!!, pv!!, pmt!!, fv!!, compoundingPerYear, type)
            iY == null -> solveIY(n, pv!!, pmt!!, fv!!, compoundingPerYear, type)
            pv == null -> solvePV(n, iY, pmt!!, fv!!, compoundingPerYear, type)
            pmt == null -> solvePMT(n, iY, pv, fv!!, compoundingPerYear, type)
            fv == null -> solveFV(n, iY, pv, pmt, compoundingPerYear, type)
            else -> pv
        }
    }

    private fun solvePV(n: Double, iY: Double, pmt: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (i == 0.0) return -(fv + pmt * n)
        val pvFactor = (1.0 + i).pow(-n)
        val pmtFactor = (1.0 - pvFactor) / i * (1.0 + i * type)
        return -(fv * pvFactor + pmt * pmtFactor)
    }

    private fun solveFV(n: Double, iY: Double, pv: Double, pmt: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (i == 0.0) return -(pv + pmt * n)
        val fvFactor = (1.0 + i).pow(n)
        val pmtFactor = (fvFactor - 1.0) / i * (1.0 + i * type)
        return -(pv * fvFactor + pmt * pmtFactor)
    }

    private fun solvePMT(n: Double, iY: Double, pv: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (i == 0.0) return -(pv + fv) / n
        val fvFactor = (1.0 + i).pow(n)
        val pmtFactor = (fvFactor - 1.0) / i * (1.0 + i * type)
        return -(pv * fvFactor + fv) / pmtFactor
    }

    private fun solveN(iY: Double, pv: Double, pmt: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (i == 0.0) return -(pv + fv) / pmt
        val pmtAdj = pmt * (1.0 + i * type)
        val num = pmtAdj - fv * i
        val den = pmtAdj + pv * i
        if (den == 0.0 || num / den <= 0) throw ArithmeticException("Invalid TVM parameters for solving N")
        return ln(num / den) / ln(1.0 + i)
    }

    private fun solveIY(n: Double, pv: Double, pmt: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        // Newton-Raphson iteration for interest rate
        var i = 0.05 / compoundingPerYear
        for (iter in 0 until 100) {
            val f = if (i == 0.0) pv + fv + pmt * n
            else pv * (1 + i).pow(n) + fv + pmt * (((1 + i).pow(n) - 1.0) / i) * (1 + i * type)

            if (abs(f) < 1e-7) return i * compoundingPerYear * 100.0

            val df = if (i == 0.0) n * pv + n * (n - 1) * pmt / 2.0
            else n * pv * (1 + i).pow(n - 1) + pmt * (1 + i * type) * ((n * (1 + i).pow(n - 1) * i - ((1 + i).pow(n) - 1)) / (i * i))

            if (abs(df) < 1e-12) break
            i -= f / df
        }
        return i * compoundingPerYear * 100.0
    }
}
