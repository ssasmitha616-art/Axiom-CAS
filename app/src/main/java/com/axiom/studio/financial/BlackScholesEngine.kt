package com.axiom.studio.financial

import kotlin.math.*

data class OptionResult(
    val callPrice: Double,
    val putPrice: Double,
    val deltaCall: Double,
    val deltaPut: Double,
    val gamma: Double,
    val vega: Double,
    val thetaCall: Double,
    val thetaPut: Double
)

object BlackScholesEngine {

    /**
     * Standard Normal Cumulative Distribution Function N(x)
     */
    fun normCdf(x: Double): Double {
        val a1 = 0.254829592
        val a2 = -0.284496736
        val a3 = 1.421413741
        val a4 = -1.453152027
        val a5 = 1.061405429
        val p = 0.3275911

        val sign = if (x < 0) -1 else 1
        val absX = abs(x) / sqrt(2.0)

        val t = 1.0 / (1.0 + p * absX)
        val y = 1.0 - (((((a5 * t + a4) * t) + a3) * t + a2) * t + a1) * t * exp(-absX * absX)

        return 0.5 * (1.0 + sign * y)
    }

    /**
     * Standard Normal Probability Density Function N'(x)
     */
    fun normPdf(x: Double): Double {
        return (1.0 / sqrt(2.0 * PI)) * exp(-0.5 * x * x)
    }

    /**
     * Black-Scholes European Options Pricing Model & Greeks
     * @param S Spot price of underlying asset
     * @param K Strike price
     * @param T Time to expiration in years
     * @param r Risk-free annual interest rate (e.g. 0.05 for 5%)
     * @param sigma Volatility (e.g. 0.20 for 20%)
     */
    fun calculateOption(S: Double, K: Double, T: Double, r: Double, sigma: Double): OptionResult {
        if (S <= 0 || K <= 0 || T <= 0 || sigma <= 0) {
            return OptionResult(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        val d1 = (ln(S / K) + (r + 0.5 * sigma * sigma) * T) / (sigma * sqrt(T))
        val d2 = d1 - sigma * sqrt(T)

        val callPrice = S * normCdf(d1) - K * exp(-r * T) * normCdf(d2)
        val putPrice = K * exp(-r * T) * normCdf(-d2) - S * normCdf(-d1)

        val deltaCall = normCdf(d1)
        val deltaPut = deltaCall - 1.0

        val gamma = normPdf(d1) / (S * sigma * sqrt(T))
        val vega = S * normPdf(d1) * sqrt(T) / 100.0 // per 1% volatility change

        val thetaCall = (- (S * normPdf(d1) * sigma) / (2.0 * sqrt(T)) - r * K * exp(-r * T) * normCdf(d2)) / 365.0
        val thetaPut = (- (S * normPdf(d1) * sigma) / (2.0 * sqrt(T)) + r * K * exp(-r * T) * normCdf(-d2)) / 365.0

        return OptionResult(
            callPrice = callPrice,
            putPrice = putPrice,
            deltaCall = deltaCall,
            deltaPut = deltaPut,
            gamma = gamma,
            vega = vega,
            thetaCall = thetaCall,
            thetaPut = thetaPut
        )
    }
}
