package com.example.financial

import kotlin.math.pow

object CashFlowAnalytics {

    /**
     * Net Present Value (NPV)
     * NPV = sum(CF_t / (1 + r)^t)
     */
    fun calculateNPV(discountRatePercent: Double, initialInvestment: Double, cashFlows: List<Double>): Double {
        val r = discountRatePercent / 100.0
        var npv = -initialInvestment
        for ((t, cf) in cashFlows.withIndex()) {
            npv += cf / (1.0 + r).pow(t + 1)
        }
        return npv
    }

    /**
     * Internal Rate of Return (IRR) via Secant / Newton method
     */
    fun calculateIRR(initialInvestment: Double, cashFlows: List<Double>): Double {
        var rate = 0.1 // initial 10% guess
        for (iter in 0 until 100) {
            val npv = calculateNPV(rate * 100.0, initialInvestment, cashFlows)
            if (Math.abs(npv) < 1e-6) return rate * 100.0

            // Derivative d(NPV)/dr
            var dNpv = 0.0
            for ((t, cf) in cashFlows.withIndex()) {
                val period = t + 1
                dNpv -= period * cf / (1.0 + rate).pow(period + 1)
            }

            if (Math.abs(dNpv) < 1e-12) break
            rate -= npv / dNpv
        }
        return rate * 100.0
    }

    /**
     * Payback Period (in periods)
     */
    fun calculatePaybackPeriod(initialInvestment: Double, cashFlows: List<Double>): Double {
        var cumulative = 0.0
        for ((i, cf) in cashFlows.withIndex()) {
            val prev = cumulative
            cumulative += cf
            if (cumulative >= initialInvestment) {
                val fraction = (initialInvestment - prev) / cf
                return (i + 1) - 1 + fraction
            }
        }
        return Double.NaN
    }

    /**
     * Profitability Index (PI) = PV of Future Cash Flows / Initial Investment
     */
    fun calculateProfitabilityIndex(discountRatePercent: Double, initialInvestment: Double, cashFlows: List<Double>): Double {
        val pvCashFlows = calculateNPV(discountRatePercent, initialInvestment, cashFlows) + initialInvestment
        return pvCashFlows / initialInvestment
    }
}
