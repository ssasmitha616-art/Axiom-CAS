package com.axiom.studio.financial

data class AmortizationScheduleRow(
    val month: Int,
    val payment: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val cumulativeInterest: Double,
    val remainingBalance: Double
)

object AmortizationCalculator {

    fun generateSchedule(
        principal: Double,
        annualInterestRatePercent: Double,
        totalMonths: Int
    ): List<AmortizationScheduleRow> {
        val schedule = mutableListOf<AmortizationScheduleRow>()
        val monthlyRate = (annualInterestRatePercent / 100.0) / 12.0

        val monthlyPayment = if (monthlyRate > 0) {
            principal * (monthlyRate * Math.pow(1.0 + monthlyRate, totalMonths.toDouble())) /
                    (Math.pow(1.0 + monthlyRate, totalMonths.toDouble()) - 1.0)
        } else {
            principal / totalMonths
        }

        var balance = principal
        var cumulativeInterest = 0.0

        for (month in 1..totalMonths) {
            val interestPaid = balance * monthlyRate
            val principalPaid = monthlyPayment - interestPaid
            balance -= principalPaid
            if (balance < 0) balance = 0.0
            cumulativeInterest += interestPaid

            schedule.add(
                AmortizationScheduleRow(
                    month = month,
                    payment = monthlyPayment,
                    principalPaid = principalPaid,
                    interestPaid = interestPaid,
                    cumulativeInterest = cumulativeInterest,
                    remainingBalance = balance
                )
            )
        }

        return schedule
    }
}
