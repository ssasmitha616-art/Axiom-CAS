package com.axiom.studio.programmer

data class FloatingPointInspectResult(
    val value: Double,
    val signBit: String,
    val exponentBits: String,
    val mantissaBits: String,
    val hex64: String,
    val hex32: String
)

object ProgrammerEngine {

    fun convertBase(valueStr: String, fromBase: Int, toBase: Int): String {
        return try {
            val num = valueStr.trim().toLong(fromBase)
            num.toString(toBase).uppercase()
        } catch (e: Exception) {
            "Invalid Input"
        }
    }

    fun inspectFloat64(value: Double): FloatingPointInspectResult {
        val bits = java.lang.Double.doubleToLongBits(value)
        val binaryStr = "%64s".format(java.lang.Long.toBinaryString(bits)).replace(' ', '0')

        val sign = binaryStr.substring(0, 1)
        val exp = binaryStr.substring(1, 12)
        val mantissa = binaryStr.substring(12, 64)

        val float32Bits = java.lang.Float.floatToIntBits(value.toFloat())
        val hex32Str = "%08X".format(float32Bits)
        val hex64Str = "%016X".format(bits)

        return FloatingPointInspectResult(
            value = value,
            signBit = sign,
            exponentBits = exp,
            mantissaBits = mantissa,
            hex64 = hex64Str,
            hex32 = hex32Str
        )
    }

    fun bitwiseOp(a: Long, b: Long, op: String): Long {
        return when (op.uppercase()) {
            "AND" -> a and b
            "OR" -> a or b
            "XOR" -> a xor b
            "NAND" -> (a and b).inv()
            "NOR" -> (a or b).inv()
            "NOT" -> a.inv()
            "SHL" -> a shl b.toInt()
            "SHR" -> a ushr b.toInt()
            else -> a
        }
    }
}
