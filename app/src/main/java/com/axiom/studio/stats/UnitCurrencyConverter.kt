package com.axiom.studio.stats

import com.axiom.studio.financial.LiveCurrencyService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class UnitCategory(val title: String) {
    LENGTH("Length"),
    MASS("Mass"),
    TEMPERATURE("Temperature"),
    AREA("Area"),
    VOLUME("Volume"),
    SPEED("Speed"),
    TIMEZONE("Time Zones"),
    CURRENCY("Currency"),
    DATA_STORAGE("Data Storage"),
    DATA_TRANSFER("Bandwidth"),
    ENERGY("Energy"),
    POWER("Power"),
    PRESSURE("Pressure"),
    FREQUENCY("Frequency"),
    ANGLE("Angle"),
    FUEL("Fuel Economy")
}

data class ConversionUnit(
    val name: String,
    val symbol: String,
    val factorToBase: Double // factor relative to base unit in category
)

object UnitCurrencyConverter {

    val UNITS = mapOf(
        UnitCategory.LENGTH to listOf(
            ConversionUnit("Meters", "m", 1.0),
            ConversionUnit("Kilometers", "km", 1000.0),
            ConversionUnit("Centimeters", "cm", 0.01),
            ConversionUnit("Millimeters", "mm", 0.001),
            ConversionUnit("Micrometers", "µm", 0.000001),
            ConversionUnit("Nanometers", "nm", 1e-9),
            ConversionUnit("Inches", "in", 0.0254),
            ConversionUnit("Feet", "ft", 0.3048),
            ConversionUnit("Yards", "yd", 0.9144),
            ConversionUnit("Miles", "mi", 1609.344),
            ConversionUnit("Nautical Miles", "nmi", 1852.0)
        ),
        UnitCategory.MASS to listOf(
            ConversionUnit("Kilograms", "kg", 1.0),
            ConversionUnit("Grams", "g", 0.001),
            ConversionUnit("Milligrams", "mg", 0.000001),
            ConversionUnit("Pounds", "lbs", 0.45359237),
            ConversionUnit("Ounces", "oz", 0.028349523125),
            ConversionUnit("Metric Tons", "t", 1000.0),
            ConversionUnit("Carats", "ct", 0.0002)
        ),
        UnitCategory.TEMPERATURE to listOf(
            ConversionUnit("Celsius", "°C", 1.0),
            ConversionUnit("Fahrenheit", "°F", 1.0),
            ConversionUnit("Kelvin", "K", 1.0)
        ),
        UnitCategory.AREA to listOf(
            ConversionUnit("Square Meters", "m²", 1.0),
            ConversionUnit("Square Kilometers", "km²", 1000000.0),
            ConversionUnit("Square Centimeters", "cm²", 0.0001),
            ConversionUnit("Square Feet", "ft²", 0.09290304),
            ConversionUnit("Square Inches", "in²", 0.00064516),
            ConversionUnit("Acres", "acre", 4046.8564224),
            ConversionUnit("Hectares", "ha", 10000.0)
        ),
        UnitCategory.VOLUME to listOf(
            ConversionUnit("Liters", "L", 1.0),
            ConversionUnit("Milliliters", "mL", 0.001),
            ConversionUnit("Cubic Meters", "m³", 1000.0),
            ConversionUnit("Gallons (US)", "gal", 3.785411784),
            ConversionUnit("Quarts (US)", "qt", 0.946352946),
            ConversionUnit("Pints (US)", "pt", 0.473176473),
            ConversionUnit("Cups (US)", "cup", 0.24),
            ConversionUnit("Fluid Ounces (US)", "fl oz", 0.0295735)
        ),
        UnitCategory.SPEED to listOf(
            ConversionUnit("Meters/sec", "m/s", 1.0),
            ConversionUnit("Km/hour", "km/h", 0.277777778),
            ConversionUnit("Miles/hour", "mph", 0.44704),
            ConversionUnit("Knots", "kn", 0.514444)
        ),
        UnitCategory.PRESSURE to listOf(
            ConversionUnit("Pascals", "Pa", 1.0),
            ConversionUnit("Kilopascals", "kPa", 1000.0),
            ConversionUnit("Bar", "bar", 100000.0),
            ConversionUnit("PSI", "psi", 6894.757293),
            ConversionUnit("Atmospheres", "atm", 101325.0),
            ConversionUnit("mmHg / Torr", "mmHg", 133.322)
        ),
        UnitCategory.POWER to listOf(
            ConversionUnit("Watts", "W", 1.0),
            ConversionUnit("Kilowatts", "kW", 1000.0),
            ConversionUnit("Megawatts", "MW", 1000000.0),
            ConversionUnit("Horsepower", "hp", 745.699872),
            ConversionUnit("BTU/hour", "BTU/h", 0.29307107)
        ),
        UnitCategory.ENERGY to listOf(
            ConversionUnit("Joules", "J", 1.0),
            ConversionUnit("Kilojoules", "kJ", 1000.0),
            ConversionUnit("Calories", "cal", 4.184),
            ConversionUnit("Kilocalories (Food)", "kcal", 4184.0),
            ConversionUnit("Watt-hours", "Wh", 3600.0),
            ConversionUnit("Kilowatt-hours", "kWh", 3600000.0),
            ConversionUnit("Electronvolts", "eV", 1.602176634e-19)
        ),
        UnitCategory.CURRENCY to listOf(
            ConversionUnit("US Dollar", "USD", 1.0),
            ConversionUnit("Sri Lankan Rupee", "LKR", 1.0),
            ConversionUnit("Euro", "EUR", 1.0),
            ConversionUnit("British Pound", "GBP", 1.0),
            ConversionUnit("Japanese Yen", "JPY", 1.0),
            ConversionUnit("Indian Rupee", "INR", 1.0),
            ConversionUnit("Australian Dollar", "AUD", 1.0),
            ConversionUnit("Canadian Dollar", "CAD", 1.0),
            ConversionUnit("Swiss Franc", "CHF", 1.0),
            ConversionUnit("Chinese Yuan", "CNY", 1.0),
            ConversionUnit("Singapore Dollar", "SGD", 1.0),
            ConversionUnit("UAE Dirham", "AED", 1.0),
            ConversionUnit("Saudi Riyal", "SAR", 1.0)
        ),
        UnitCategory.DATA_STORAGE to listOf(
            ConversionUnit("Bytes", "B", 1.0),
            ConversionUnit("Kilobytes", "KB", 1024.0),
            ConversionUnit("Megabytes", "MB", 1048576.0),
            ConversionUnit("Gigabytes", "GB", 1073741824.0),
            ConversionUnit("Terabytes", "TB", 1099511627776.0)
        ),
        UnitCategory.DATA_TRANSFER to listOf(
            ConversionUnit("Bits/sec", "bps", 1.0),
            ConversionUnit("Kilobits/sec", "Kbps", 1000.0),
            ConversionUnit("Megabits/sec", "Mbps", 1000000.0),
            ConversionUnit("Gigabits/sec", "Gbps", 1000000000.0),
            ConversionUnit("Bytes/sec", "B/s", 8.0),
            ConversionUnit("Megabytes/sec", "MB/s", 8000000.0)
        ),
        UnitCategory.FREQUENCY to listOf(
            ConversionUnit("Hertz", "Hz", 1.0),
            ConversionUnit("Kilohertz", "kHz", 1000.0),
            ConversionUnit("Megahertz", "MHz", 1000000.0),
            ConversionUnit("Gigahertz", "GHz", 1000000000.0)
        ),
        UnitCategory.ANGLE to listOf(
            ConversionUnit("Degrees", "deg", 1.0),
            ConversionUnit("Radians", "rad", 57.29577951308232),
            ConversionUnit("Gradians", "grad", 0.9),
            ConversionUnit("Arcminutes", "arcmin", 0.016666666666666666),
            ConversionUnit("Arcseconds", "arcsec", 0.0002777777777777778)
        ),
        UnitCategory.FUEL to listOf(
            ConversionUnit("Kilometers/Liter", "km/L", 1.0),
            ConversionUnit("Miles/Gallon (US)", "mpg", 0.425143707),
            ConversionUnit("Liters/100km", "L/100km", 1.0) // Handled specially
        )
    )

    val TIMEZONES = listOf(
        Pair("UTC / GMT", "UTC"),
        Pair("Sri Lanka (SLST)", "Asia/Colombo"),
        Pair("India (IST)", "Asia/Kolkata"),
        Pair("US Eastern (EST/EDT)", "America/New_York"),
        Pair("US Pacific (PST/PDT)", "America/Los_Angeles"),
        Pair("Central Europe (CET/CEST)", "Europe/Paris"),
        Pair("London (GMT/BST)", "Europe/London"),
        Pair("Japan (JST)", "Asia/Tokyo"),
        Pair("Australia Eastern (AEST)", "Australia/Sydney"),
        Pair("Singapore (SGT)", "Asia/Singapore"),
        Pair("UAE (GST)", "Asia/Dubai")
    )

    fun convert(value: Double, category: UnitCategory, fromUnit: String, toUnit: String): Double {
        if (category == UnitCategory.TEMPERATURE) {
            return convertTemperature(value, fromUnit, toUnit)
        }

        if (category == UnitCategory.CURRENCY) {
            return LiveCurrencyService.convertCurrency(value, fromUnit, toUnit)
        }

        if (category == UnitCategory.FUEL) {
            return convertFuelEconomy(value, fromUnit, toUnit)
        }

        val catUnits = UNITS[category] ?: return value
        val from = catUnits.find { it.symbol == fromUnit || it.name == fromUnit } ?: catUnits.firstOrNull() ?: return value
        val to = catUnits.find { it.symbol == toUnit || it.name == toUnit } ?: catUnits.getOrNull(1) ?: return value

        val baseVal = value * from.factorToBase
        return baseVal / to.factorToBase
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        val celsius = when (from) {
            "°C", "Celsius" -> value
            "°F", "Fahrenheit" -> (value - 32.0) * 5.0 / 9.0
            "K", "Kelvin" -> value - 273.15
            else -> value
        }
        return when (to) {
            "°C", "Celsius" -> celsius
            "°F", "Fahrenheit" -> (celsius * 9.0 / 5.0) + 32.0
            "K", "Kelvin" -> celsius + 273.15
            else -> celsius
        }
    }

    private fun convertFuelEconomy(value: Double, from: String, to: String): Double {
        if (from == to) return value
        // Base = km/L
        val kmPerL = when (from) {
            "km/L" -> value
            "mpg" -> value * 0.425143707
            "L/100km" -> if (value <= 0) 0.0 else 100.0 / value
            else -> value
        }

        return when (to) {
            "km/L" -> kmPerL
            "mpg" -> kmPerL / 0.425143707
            "L/100km" -> if (kmPerL <= 0) 0.0 else 100.0 / kmPerL
            else -> kmPerL
        }
    }

    fun convertTimezone(hour24: Int, minute: Int, fromZoneId: String, toZoneId: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val dateStr = "%s %02d:%02d".format(todayStr, hour24, minute)

            val fromTz = TimeZone.getTimeZone(fromZoneId)
            val toTz = TimeZone.getTimeZone(toZoneId)

            sdf.timeZone = fromTz
            val parsedDate = sdf.parse(dateStr) ?: return "Invalid Time"

            val outputFormat = SimpleDateFormat("hh:mm a (EEE, MMM d)", Locale.US)
            outputFormat.timeZone = toTz
            outputFormat.format(parsedDate)
        } catch (e: Exception) {
            "Error converting time"
        }
    }

    fun getFormulaDisplay(category: UnitCategory, fromUnit: String, toUnit: String): String {
        if (fromUnit == toUnit) return "1 $fromUnit = 1 $toUnit"

        return when (category) {
            UnitCategory.TEMPERATURE -> {
                when {
                    fromUnit == "°C" && toUnit == "°F" -> "°F = (°C × 9/5) + 32"
                    fromUnit == "°F" && toUnit == "°C" -> "°C = (°F - 32) × 5/9"
                    fromUnit == "°C" && toUnit == "K" -> "K = °C + 273.15"
                    fromUnit == "K" && toUnit == "°C" -> "°C = K - 273.15"
                    fromUnit == "°F" && toUnit == "K" -> "K = (°F - 32) × 5/9 + 273.15"
                    fromUnit == "K" && toUnit == "°F" -> "°F = (K - 273.15) × 9/5 + 32"
                    else -> ""
                }
            }
            UnitCategory.CURRENCY -> {
                val rate = LiveCurrencyService.convertCurrency(1.0, fromUnit, toUnit)
                "1 $fromUnit = %.4f $toUnit".format(rate)
            }
            else -> {
                val factor = convert(1.0, category, fromUnit, toUnit)
                "1 $fromUnit = %.6f $toUnit".format(factor).trimEnd('0').trimEnd('.')
            }
        }
    }
}
