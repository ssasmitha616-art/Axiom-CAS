package com.axiom.studio.financial

import kotlin.math.abs
import kotlin.math.pow

data class CashFlowYearDetail(
    val year: Int,
    val cashFlow: Double,
    val discountedValue: Double,
    val cumulativeCashFlow: Double
)

object CashFlowAnalytics {

    /**
     * Net Present Value (NPV)
     * NPV = -I0 + sum(CF_t / (1 + r)^t)
     */
    fun calculateNPV(discountRatePercent: Double, initialInvestment: Double, cashFlows: List<Double>): Double {
        val r = discountRatePercent / 100.0
        val inv = abs(initialInvestment)
        var npv = -inv
        for ((t, cf) in cashFlows.withIndex()) {
            npv += cf / (1.0 + r).pow(t + 1)
        }
        return npv
    }

    /**
     * Internal Rate of Return (IRR) via Newton-Raphson method
     */
    fun calculateIRR(initialInvestment: Double, cashFlows: List<Double>): Double {
        val inv = abs(initialInvestment)
        if (inv <= 0.0 || cashFlows.isEmpty()) return 0.0

        var rate = 0.10 // 10% initial guess
        for (iter in 0 until 500) {
            var npv = -inv
            var dNpv = 0.0

            for ((t, cf) in cashFlows.withIndex()) {
                val period = t + 1
                val factor = (1.0 + rate).pow(period)
                npv += cf / factor
                dNpv -= period * cf / (1.0 + rate).pow(period + 1)
            }

            if (abs(npv) < 1e-7) return rate * 100.0
            if (abs(dNpv) < 1e-12) break

            val nextRate = rate - npv / dNpv
            if (nextRate <= -0.99) {
                rate = (rate + 0.01) / 2.0
            } else {
                rate = nextRate
            }
        }
        return rate * 100.0
    }

    /**
     * Generates year-by-year cash flow and discounted cash flow details
     */
    fun generateYearlyBreakdown(discountRatePercent: Double, initialInvestment: Double, cashFlows: List<Double>): List<CashFlowYearDetail> {
        val r = discountRatePercent / 100.0
        val inv = abs(initialInvestment)
        val result = mutableListOf<CashFlowYearDetail>()

        var cum = -inv
        result.add(CashFlowYearDetail(0, -inv, -inv, cum))

        for ((t, cf) in cashFlows.withIndex()) {
            val year = t + 1
            val pv = cf / (1.0 + r).pow(year)
            cum += cf
            result.add(CashFlowYearDetail(year, cf, pv, cum))
        }

        return result
    }

    /**
     * Payback Period (in years)
     */
    fun calculatePaybackPeriod(initialInvestment: Double, cashFlows: List<Double>): Double {
        val inv = abs(initialInvestment)
        var cumulative = 0.0
        for ((i, cf) in cashFlows.withIndex()) {
            val prev = cumulative
            cumulative += cf
            if (cumulative >= inv) {
                val fraction = (inv - prev) / cf
                return i.toDouble() + fraction
            }
        }
        return Double.NaN
    }

    /**
     * Profitability Index (PI) = PV of Inflows / Initial Investment
     */
    fun calculateProfitabilityIndex(discountRatePercent: Double, initialInvestment: Double, cashFlows: List<Double>): Double {
        val inv = abs(initialInvestment)
        if (inv <= 0.0) return 0.0
        val pvInflows = calculateNPV(discountRatePercent, initialInvestment, cashFlows) + inv
        return pvInflows / inv
    }
}
