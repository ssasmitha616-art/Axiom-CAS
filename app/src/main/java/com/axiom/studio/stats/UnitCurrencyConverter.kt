package com.axiom.studio.stats

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class UnitCategory(val title: String) {
    LENGTH("Length"),
    MASS("Mass"),
    TEMPERATURE("Temperature"),
    PRESSURE("Pressure"),
    SPEED("Speed"),
    POWER("Power"),
    CURRENCY("Currency"),
    TIMEZONE("Time Zones"),
    DATA_STORAGE("Data Storage"),
    ANGLE("Angle"),
    AREA("Area"),
    VOLUME("Volume")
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
            ConversionUnit("Inches", "in", 0.0254),
            ConversionUnit("Feet", "ft", 0.3048),
            ConversionUnit("Yards", "yd", 0.9144),
            ConversionUnit("Miles", "mi", 1609.34)
        ),
        UnitCategory.MASS to listOf(
            ConversionUnit("Kilograms", "kg", 1.0),
            ConversionUnit("Grams", "g", 0.001),
            ConversionUnit("Milligrams", "mg", 0.000001),
            ConversionUnit("Pounds", "lbs", 0.453592),
            ConversionUnit("Ounces", "oz", 0.0283495),
            ConversionUnit("Metric Tons", "t", 1000.0)
        ),
        UnitCategory.TEMPERATURE to listOf(
            ConversionUnit("Celsius", "°C", 1.0),
            ConversionUnit("Fahrenheit", "°F", 1.0),
            ConversionUnit("Kelvin", "K", 1.0)
        ),
        UnitCategory.PRESSURE to listOf(
            ConversionUnit("Pascals", "Pa", 1.0),
            ConversionUnit("Kilopascals", "kPa", 1000.0),
            ConversionUnit("Bar", "bar", 100000.0),
            ConversionUnit("PSI", "psi", 6894.76),
            ConversionUnit("Atmospheres", "atm", 101325.0)
        ),
        UnitCategory.SPEED to listOf(
            ConversionUnit("Meters/sec", "m/s", 1.0),
            ConversionUnit("Km/hour", "km/h", 0.277778),
            ConversionUnit("Miles/hour", "mph", 0.44704),
            ConversionUnit("Knots", "kn", 0.514444)
        ),
        UnitCategory.POWER to listOf(
            ConversionUnit("Watts", "W", 1.0),
            ConversionUnit("Kilowatts", "kW", 1000.0),
            ConversionUnit("Megawatts", "MW", 1000000.0),
            ConversionUnit("Horsepower", "hp", 745.7),
            ConversionUnit("BTU/hour", "BTU/h", 0.293071)
        ),
        UnitCategory.CURRENCY to listOf(
            ConversionUnit("US Dollar", "USD", 1.0),
            ConversionUnit("Euro", "EUR", 1.08),
            ConversionUnit("British Pound", "GBP", 1.28),
            ConversionUnit("Japanese Yen", "JPY", 0.0065),
            ConversionUnit("Sri Lankan Rupee", "LKR", 0.0033),
            ConversionUnit("Indian Rupee", "INR", 0.012),
            ConversionUnit("Swiss Franc", "CHF", 1.14),
            ConversionUnit("Canadian Dollar", "CAD", 0.74),
            ConversionUnit("Australian Dollar", "AUD", 0.65),
            ConversionUnit("Chinese Yuan", "CNY", 0.14),
            ConversionUnit("Singapore Dollar", "SGD", 0.75),
            ConversionUnit("UAE Dirham", "AED", 0.27)
        ),
        UnitCategory.DATA_STORAGE to listOf(
            ConversionUnit("Bytes", "B", 1.0),
            ConversionUnit("Kilobytes", "KB", 1024.0),
            ConversionUnit("Megabytes", "MB", 1048576.0),
            ConversionUnit("Gigabytes", "GB", 1073741824.0),
            ConversionUnit("Terabytes", "TB", 1099511627776.0)
        ),
        UnitCategory.ANGLE to listOf(
            ConversionUnit("Degrees", "deg", 1.0),
            ConversionUnit("Radians", "rad", 57.295779513),
            ConversionUnit("Gradians", "grad", 0.9)
        ),
        UnitCategory.AREA to listOf(
            ConversionUnit("Square Meters", "m²", 1.0),
            ConversionUnit("Square Kilometers", "km²", 1000000.0),
            ConversionUnit("Square Feet", "ft²", 0.092903),
            ConversionUnit("Acres", "acre", 4046.86),
            ConversionUnit("Hectares", "ha", 10000.0)
        ),
        UnitCategory.VOLUME to listOf(
            ConversionUnit("Liters", "L", 1.0),
            ConversionUnit("Milliliters", "mL", 0.001),
            ConversionUnit("Cubic Meters", "m³", 1000.0),
            ConversionUnit("Gallons (US)", "gal", 3.78541),
            ConversionUnit("Quarts", "qt", 0.946353)
        )
    )

    val TIMEZONES = listOf(
        Pair("UTC / GMT", "UTC"),
        Pair("US Eastern (EST)", "America/New_York"),
        Pair("US Pacific (PST)", "America/Los_Angeles"),
        Pair("Central Europe (CET)", "Europe/Paris"),
        Pair("Sri Lanka (SLST)", "Asia/Colombo"),
        Pair("India (IST)", "Asia/Kolkata"),
        Pair("Japan (JST)", "Asia/Tokyo"),
        Pair("Australia Eastern (AEST)", "Australia/Sydney"),
        Pair("Singapore (SGT)", "Asia/Singapore")
    )

    fun convert(value: Double, category: UnitCategory, fromUnit: String, toUnit: String): Double {
        if (category == UnitCategory.TEMPERATURE) {
            return convertTemperature(value, fromUnit, toUnit)
        }

        val catUnits = UNITS[category] ?: return value
        val from = catUnits.find { it.symbol == fromUnit || it.name == fromUnit } ?: return value
        val to = catUnits.find { it.symbol == toUnit || it.name == toUnit } ?: return value

        val baseVal = value * from.factorToBase
        return baseVal / to.factorToBase
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        val celsius = when (from) {
            "°C", "Celsius" -> value
            "°F", "Fahrenheit" -> (value - 32) * 5 / 9
            "K", "Kelvin" -> value - 273.15
            else -> value
        }
        return when (to) {
            "°C", "Celsius" -> celsius
            "°F", "Fahrenheit" -> celsius * 9 / 5 + 32
            "K", "Kelvin" -> celsius + 273.15
            else -> celsius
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

            sdf.timeZone = toTz
            val outputFormat = SimpleDateFormat("hh:mm a (EEE)", Locale.US)
            outputFormat.timeZone = toTz
            outputFormat.format(parsedDate)
        } catch (e: Exception) {
            "Error converting time"
        }
    }
}
