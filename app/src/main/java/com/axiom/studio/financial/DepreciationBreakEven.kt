package com.axiom.studio.financial

data class DepreciationRow(
    val year: Int,
    val depreciationExpense: Double,
    val accumulatedDepreciation: Double,
    val bookValue: Double
)

enum class DepreciationMethod { STRAIGHT_LINE, DECLINING_BALANCE, SUM_OF_YEARS_DIGITS }

object DepreciationBreakEven {

    fun generateDepreciationSchedule(
        cost: Double,
        salvageValue: Double,
        lifeYears: Int,
        method: DepreciationMethod,
        decliningFactor: Double = 2.0 // 2.0 for double declining balance
    ): List<DepreciationRow> {
        val schedule = mutableListOf<DepreciationRow>()
        var bookValue = cost
        var accumDep = 0.0

        val depreciableBase = cost - salvageValue

        for (year in 1..lifeYears) {
            val expense = when (method) {
                DepreciationMethod.STRAIGHT_LINE -> depreciableBase / lifeYears
                DepreciationMethod.DECLINING_BALANCE -> {
                    val rate = (1.0 / lifeYears) * decliningFactor
                    val exp = bookValue * rate
                    if (bookValue - exp < salvageValue) (bookValue - salvageValue).coerceAtLeast(0.0)
                    else exp
                }
                DepreciationMethod.SUM_OF_YEARS_DIGITS -> {
                    val sumOfDigits = (lifeYears * (lifeYears + 1)) / 2.0
                    val remainingYears = (lifeYears - year + 1).toDouble()
                    depreciableBase * (remainingYears / sumOfDigits)
                }
            }

            accumDep += expense
            bookValue -= expense

            schedule.add(
                DepreciationRow(
                    year = year,
                    depreciationExpense = expense,
                    accumulatedDepreciation = accumDep,
                    bookValue = bookValue.coerceAtLeast(salvageValue)
                )
            )
        }
        return schedule
    }

    fun calculateBreakEvenUnits(fixedCosts: Double, pricePerUnit: Double, variableCostPerUnit: Double): Double {
        val margin = pricePerUnit - variableCostPerUnit
        if (margin <= 0) return Double.NaN
        return fixedCosts / margin
    }

    fun calculateBreakEvenRevenue(fixedCosts: Double, pricePerUnit: Double, variableCostPerUnit: Double): Double {
        val units = calculateBreakEvenUnits(fixedCosts, pricePerUnit, variableCostPerUnit)
        return units * pricePerUnit
    }
}
