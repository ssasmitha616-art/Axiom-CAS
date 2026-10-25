package com.axiom.studio.financial

import kotlin.math.pow

data class InvestmentYearDetail(
    val year: Int,
    val totalInvested: Double,
    val futureValue: Double,
    val wealthGained: Double,
    val inflationAdjustedValue: Double
)

data class InvestmentSummary(
    val totalInvested: Double,
    val estimatedReturns: Double,
    val totalValue: Double,
    val inflationAdjustedTotal: Double,
    val yearlyBreakdown: List<InvestmentYearDetail>
)

object InvestmentCalculator {

    /**
     * Calculates SIP (Systematic Investment Plan) or Lumpsum growth over time with annual step-up option
     * @param monthlyDeposit Monthly deposit amount (for SIP)
     * @param initialLumpsum Initial one-time investment
     * @param annualReturnPercent Expected annual return in percentage
     * @param durationYears Investment period in years
     * @param annualStepUpPercent Annual increase in monthly deposit (e.g. 5% or 10%)
     * @param annualInflationPercent Inflation rate percentage (for real purchasing power calculation)
     */
    fun calculateInvestment(
        monthlyDeposit: Double,
        initialLumpsum: Double,
        annualReturnPercent: Double,
        durationYears: Int,
        annualStepUpPercent: Double = 0.0,
        annualInflationPercent: Double = 0.0
    ): InvestmentSummary {
        val monthlyRate = (annualReturnPercent / 100.0) / 12.0
        val yearlyInflationRate = annualInflationPercent / 100.0

        val yearlyBreakdown = mutableListOf<InvestmentYearDetail>()

        var currentMonthlyDeposit = monthlyDeposit
        var runningTotalInvested = initialLumpsum
        var runningValue = initialLumpsum

        for (year in 1..durationYears) {
            for (month in 1..12) {
                runningValue = (runningValue + currentMonthlyDeposit) * (1.0 + monthlyRate)
                runningTotalInvested += currentMonthlyDeposit
            }

            val wealthGained = runningValue - runningTotalInvested
            val inflationDiscountFactor = (1.0 + yearlyInflationRate).pow(year)
            val realValue = runningValue / inflationDiscountFactor

            yearlyBreakdown.add(
                InvestmentYearDetail(
                    year = year,
                    totalInvested = runningTotalInvested,
                    futureValue = runningValue,
                    wealthGained = wealthGained,
                    inflationAdjustedValue = realValue
                )
            )

            // Apply step-up for next year
            currentMonthlyDeposit *= (1.0 + annualStepUpPercent / 100.0)
        }

        val finalTotalInvested = runningTotalInvested
        val finalTotalValue = runningValue
        val finalReturns = finalTotalValue - finalTotalInvested
        val finalRealValue = finalTotalValue / (1.0 + yearlyInflationRate).pow(durationYears)

        return InvestmentSummary(
            totalInvested = finalTotalInvested,
            estimatedReturns = finalReturns,
            totalValue = finalTotalValue,
            inflationAdjustedTotal = finalRealValue,
            yearlyBreakdown = yearlyBreakdown
        )
    }
}
