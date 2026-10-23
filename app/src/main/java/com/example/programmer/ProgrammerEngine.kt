package com.example.programmer

enum class WordSize(val bits: Int, val maxUnsigned: Long) {
    QWORD(64, -1L),
    DWORD(32, 0xFFFFFFFFL),
    WORD(16, 0xFFFFL),
    BYTE(8, 0xFFL)
}

enum class Base(val radix: Int, val prefix: String) {
    HEX(16, "0x"),
    DEC(10, ""),
    OCT(8, "0o"),
    BIN(2, "0b")
}

data class ProgrammerState(
    val value: Long = 0L,
    val wordSize: WordSize = WordSize.QWORD,
    val currentBase: Base = Base.DEC,
    val isSigned: Boolean = true
) {
    fun maskValue(v: Long): Long {
        return when (wordSize) {
            WordSize.QWORD -> v
            WordSize.DWORD -> v and 0xFFFFFFFFL
            WordSize.WORD -> v and 0xFFFFL
            WordSize.BYTE -> v and 0xFFL
        }
    }

    fun formatted(base: Base): String {
        val masked = maskValue(value)
        return when (base) {
            Base.HEX -> masked.toString(16).uppercase().padStart(wordSize.bits / 4, '0')
            Base.DEC -> if (isSigned) signedValue().toString() else masked.toULong().toString()
            Base.OCT -> masked.toString(8)
            Base.BIN -> {
                val rawBin = masked.toString(2).padStart(wordSize.bits, '0')
                rawBin.chunked(4).joinToString(" ")
            }
        }
    }

    fun signedValue(): Long {
        val masked = maskValue(value)
        val shift = 64 - wordSize.bits
        return (masked shl shift) shr shift
    }
}

object ProgrammerEngine {

    fun applyBitwise(current: Long, wordSize: WordSize, op: String, operand: Long? = null): Long {
        val mask = wordSize.maxUnsigned
        return when (op.uppercase()) {
            "AND" -> (current and (operand ?: 0L)) and mask
            "OR" -> (current or (operand ?: 0L)) and mask
            "XOR" -> (current xor (operand ?: 0L)) and mask
            "NOT" -> current.inv() and mask
            "NAND" -> (current and (operand ?: 0L)).inv() and mask
            "NOR" -> (current or (operand ?: 0L)).inv() and mask
            "SHL" -> (current shl ((operand ?: 1L).toInt() % wordSize.bits)) and mask
            "SHR" -> (current ushr ((operand ?: 1L).toInt() % wordSize.bits)) and mask
            "ROL" -> {
                val shift = (operand ?: 1L).toInt() % wordSize.bits
                val masked = current and mask
                val left = (masked shl shift) and mask
                val right = (masked ushr (wordSize.bits - shift)) and mask
                left or right
            }
            "ROR" -> {
                val shift = (operand ?: 1L).toInt() % wordSize.bits
                val masked = current and mask
                val right = (masked ushr shift) and mask
                val left = (masked shl (wordSize.bits - shift)) and mask
                left or right
            }
            else -> current
        }
    }

    fun toggleBit(current: Long, bitIndex: Int): Long {
        require(bitIndex in 0..63)
        return current xor (1L shl bitIndex)
    }

    fun isBitSet(current: Long, bitIndex: Int): Boolean {
        return (current and (1L shl bitIndex)) != 0L
    }
}
