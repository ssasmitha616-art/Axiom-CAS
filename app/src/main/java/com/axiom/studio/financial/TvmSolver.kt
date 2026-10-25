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
        target: TvmVariable,
        n: Double,
        iY: Double,
        pv: Double,
        pmt: Double,
        fv: Double,
        compoundingPerYear: Int = 12,
        timing: Timing = Timing.END
    ): Double {
        val type = if (timing == Timing.BEGIN) 1.0 else 0.0

        return when (target) {
            TvmVariable.N -> solveN(iY, pv, pmt, fv, compoundingPerYear, type)
            TvmVariable.I_Y -> solveIY(n, pv, pmt, fv, compoundingPerYear, type)
            TvmVariable.PV -> solvePV(n, iY, pmt, fv, compoundingPerYear, type)
            TvmVariable.PMT -> solvePMT(n, iY, pv, fv, compoundingPerYear, type)
            TvmVariable.FV -> solveFV(n, iY, pv, pmt, compoundingPerYear, type)
        }
    }

    private fun solvePV(n: Double, iY: Double, pmt: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (abs(i) < 1e-10) return -(fv + pmt * n)
        val pvFactor = (1.0 + i).pow(-n)
        val pmtFactor = (1.0 - pvFactor) / i * (1.0 + i * type)
        return -(fv * pvFactor + pmt * pmtFactor)
    }

    private fun solveFV(n: Double, iY: Double, pv: Double, pmt: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (abs(i) < 1e-10) return -(pv + pmt * n)
        val fvFactor = (1.0 + i).pow(n)
        val pmtFactor = (fvFactor - 1.0) / i * (1.0 + i * type)
        return -(pv * fvFactor + pmt * pmtFactor)
    }

    private fun solvePMT(n: Double, iY: Double, pv: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (abs(i) < 1e-10) {
            if (n == 0.0) throw ArithmeticException("N cannot be zero")
            return -(pv + fv) / n
        }
        val fvFactor = (1.0 + i).pow(n)
        val pmtFactor = (fvFactor - 1.0) / i * (1.0 + i * type)
        if (abs(pmtFactor) < 1e-12) throw ArithmeticException("PMT factor zero")
        return -(pv * fvFactor + fv) / pmtFactor
    }

    private fun solveN(iY: Double, pv: Double, pmt: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        val i = (iY / 100.0) / compoundingPerYear
        if (abs(i) < 1e-10) {
            if (pmt == 0.0) throw ArithmeticException("PMT cannot be zero when rate is zero")
            return -(pv + fv) / pmt
        }
        val pmtAdj = pmt * (1.0 + i * type)
        val num = pmtAdj - fv * i
        val den = pmtAdj + pv * i
        if (den == 0.0 || num / den <= 0) throw ArithmeticException("Invalid TVM parameters for solving N (cash flow directions must contrast)")
        return ln(num / den) / ln(1.0 + i)
    }

    private fun tvmFunc(i: Double, n: Double, pv: Double, pmt: Double, fv: Double, type: Double): Double {
        return if (abs(i) < 1e-10) {
            pv + fv + pmt * n
        } else {
            pv * (1.0 + i).pow(n) + fv + pmt * (((1.0 + i).pow(n) - 1.0) / i) * (1.0 + i * type)
        }
    }

    private fun solveIY(n: Double, pv: Double, pmt: Double, fv: Double, compoundingPerYear: Int, type: Double): Double {
        if (n <= 0) throw ArithmeticException("N must be greater than zero")

        // Try Newton-Raphson first
        var i = 0.05 / compoundingPerYear
        for (iter in 0 until 100) {
            val f = tvmFunc(i, n, pv, pmt, fv, type)
            if (abs(f) < 1e-7) return i * compoundingPerYear * 100.0

            val df = if (abs(i) < 1e-10) {
                n * pv + n * (n - 1) * pmt / 2.0
            } else {
                n * pv * (1.0 + i).pow(n - 1) + pmt * (1.0 + i * type) * ((n * (1.0 + i).pow(n - 1) * i - ((1.0 + i).pow(n) - 1.0)) / (i * i))
            }

            if (abs(df) < 1e-12 || i.isNaN() || i.isInfinite()) break
            val nextI = i - f / df
            if (nextI <= -0.99) break
            i = nextI
        }

        // Fallback to Bisection search if Newton-Raphson failed or gave invalid result
        var low = 0.0000001
        var high = 5.0 // up to 500% rate per period
        var lowF = tvmFunc(low, n, pv, pmt, fv, type)
        var highF = tvmFunc(high, n, pv, pmt, fv, type)

        if (lowF * highF > 0) {
            // Search negative rates down to -0.9
            low = -0.99
            high = 0.0000001
            lowF = tvmFunc(low, n, pv, pmt, fv, type)
            highF = tvmFunc(high, n, pv, pmt, fv, type)
        }

        if (lowF * highF <= 0) {
            for (iter in 0 until 100) {
                val mid = (low + high) / 2.0
                val midF = tvmFunc(mid, n, pv, pmt, fv, type)
                if (abs(midF) < 1e-7 || (high - low) < 1e-8) return mid * compoundingPerYear * 100.0
                if (lowF * midF < 0) {
                    high = mid
                    highF = midF
                } else {
                    low = mid
                    lowF = midF
                }
            }
            return ((low + high) / 2.0) * compoundingPerYear * 100.0
        }

        throw ArithmeticException("Could not converge to a valid interest rate. Check PV, PMT, and FV signs.")
    }
}

