package com.axiom.studio.matrix

import kotlin.math.*

object MatrixVectorEngine {

    fun parseExpr(str: String): Double {
        val s = str.trim().lowercase()
        if (s.isEmpty()) return 0.0
        s.toDoubleOrNull()?.let { return it }
        if (s == "pi" || s == "π") return Math.PI
        if (s == "e") return Math.E
        if (s.contains("/")) {
            val parts = s.split("/")
            if (parts.size == 2) {
                val num = parseExpr(parts[0])
                val den = parseExpr(parts[1])
                if (abs(den) > 1e-12) return num / den
            }
        }
        if (s.startsWith("sqrt(") && s.endsWith(")")) {
            val inner = parseExpr(s.substring(5, s.length - 1))
            if (inner >= 0) return sqrt(inner)
        }
        return 0.0
    }

    class DoubleMatrix(val rows: Int, val cols: Int, val data: Array<DoubleArray>) {
        constructor(rows: Int, cols: Int, init: (Int, Int) -> Double) : this(
            rows,
            cols,
            Array(rows) { r -> DoubleArray(cols) { c -> init(r, c) } }
        )

        fun isSquare(): Boolean = rows == cols

        fun transpose(): DoubleMatrix {
            return DoubleMatrix(cols, rows) { r, c -> data[c][r] }
        }

        fun trace(): Double {
            require(isSquare()) { "Trace is defined only for square matrices" }
            var sum = 0.0
            for (i in 0 until rows) sum += data[i][i]
            return sum
        }

        operator fun plus(other: DoubleMatrix): DoubleMatrix {
            require(rows == other.rows && cols == other.cols) { "Dimensions must match for addition ($rows x $cols vs ${other.rows} x ${other.cols})" }
            return DoubleMatrix(rows, cols) { r, c -> data[r][c] + other.data[r][c] }
        }

        operator fun minus(other: DoubleMatrix): DoubleMatrix {
            require(rows == other.rows && cols == other.cols) { "Dimensions must match for subtraction ($rows x $cols vs ${other.rows} x ${other.cols})" }
            return DoubleMatrix(rows, cols) { r, c -> data[r][c] - other.data[r][c] }
        }

        operator fun times(scalar: Double): DoubleMatrix {
            return DoubleMatrix(rows, cols) { r, c -> data[r][c] * scalar }
        }

        operator fun times(other: DoubleMatrix): DoubleMatrix {
            require(cols == other.rows) { "Inner dimensions must match for multiplication ($rows x $cols vs ${other.rows} x ${other.cols})" }
            return DoubleMatrix(rows, other.cols) { r, c ->
                var sum = 0.0
                for (k in 0 until cols) {
                    sum += data[r][k] * other.data[k][c]
                }
                sum
            }
        }

        fun power(k: Int): DoubleMatrix {
            require(isSquare()) { "Matrix power defined only for square matrices" }
            require(k >= 1) { "Exponent must be at least 1" }
            var result = this
            for (i in 2..k) {
                result *= this
            }
            return result
        }

        fun determinant(): Double {
            require(isSquare()) { "Determinant defined only for square matrices" }
            if (rows == 1) return data[0][0]
            if (rows == 2) return data[0][0] * data[1][1] - data[0][1] * data[1][0]
            if (rows == 3) {
                return data[0][0] * (data[1][1] * data[2][2] - data[1][2] * data[2][1]) -
                        data[0][1] * (data[1][0] * data[2][2] - data[1][2] * data[2][0]) +
                        data[0][2] * (data[1][0] * data[2][1] - data[1][1] * data[2][0])
            }

            val copy = Array(rows) { data[it].clone() }
            var det = 1.0
            for (i in 0 until rows) {
                var pivot = i
                for (j in i + 1 until rows) {
                    if (abs(copy[j][i]) > abs(copy[pivot][i])) pivot = j
                }
                if (abs(copy[pivot][i]) < 1e-12) return 0.0
                if (pivot != i) {
                    val temp = copy[i]
                    copy[i] = copy[pivot]
                    copy[pivot] = temp
                    det *= -1.0
                }
                det *= copy[i][i]
                for (j in i + 1 until rows) {
                    val factor = copy[j][i] / copy[i][i]
                    for (k in i until cols) {
                        copy[j][k] -= factor * copy[i][k]
                    }
                }
            }
            return det
        }

        fun minor(rowToRemove: Int, colToRemove: Int): DoubleMatrix {
            require(rows > 1 && cols > 1) { "Matrix must be larger than 1x1 for minor" }
            val resData = Array(rows - 1) { DoubleArray(cols - 1) }
            var rIdx = 0
            for (r in 0 until rows) {
                if (r == rowToRemove) continue
                var cIdx = 0
                for (c in 0 until cols) {
                    if (c == colToRemove) continue
                    resData[rIdx][cIdx] = data[r][c]
                    cIdx++
                }
                rIdx++
            }
            return DoubleMatrix(rows - 1, cols - 1, resData)
        }

        fun cofactor(): DoubleMatrix {
            require(isSquare()) { "Cofactor defined only for square matrices" }
            return DoubleMatrix(rows, cols) { r, c ->
                val sign = if ((r + c) % 2 == 0) 1.0 else -1.0
                sign * minor(r, c).determinant()
            }
        }

        fun adjugate(): DoubleMatrix {
            return cofactor().transpose()
        }

        fun inverse(): DoubleMatrix {
            require(isSquare()) { "Matrix must be square to calculate inverse" }
            val det = determinant()
            require(abs(det) > 1e-12) { "Matrix is singular (determinant is 0), inverse does not exist" }

            val n = rows
            val aug = Array(n) { r -> DoubleArray(2 * n) { c -> if (c < n) data[r][c] else if (c - n == r) 1.0 else 0.0 } }

            for (i in 0 until n) {
                var pivot = i
                for (j in i + 1 until n) {
                    if (abs(aug[j][i]) > abs(aug[pivot][i])) pivot = j
                }
                if (abs(aug[pivot][i]) < 1e-12) {
                    throw IllegalArgumentException("Matrix is singular or near-singular, inverse failed")
                }
                if (pivot != i) {
                    val temp = aug[i]
                    aug[i] = aug[pivot]
                    aug[pivot] = temp
                }
                val div = aug[i][i]
                for (j in 0 until 2 * n) aug[i][j] /= div
                for (j in 0 until n) {
                    if (j != i) {
                        val factor = aug[j][i]
                        for (k in 0 until 2 * n) {
                            aug[j][k] -= factor * aug[i][k]
                        }
                    }
                }
            }

            return DoubleMatrix(n, n) { r, c -> aug[r][c + n] }
        }

        fun rank(): Int {
            val rrefMat = rref()
            var rank = 0
            for (r in 0 until rrefMat.rows) {
                if (rrefMat.data[r].any { abs(it) > 1e-9 }) {
                    rank++
                }
            }
            return rank
        }

        fun rref(): DoubleMatrix {
            val copy = Array(rows) { data[it].clone() }
            var lead = 0
            for (r in 0 until rows) {
                if (cols <= lead) break
                var i = r
                while (abs(copy[i][lead]) < 1e-9) {
                    i++
                    if (rows == i) {
                        i = r
                        lead++
                        if (cols == lead) return DoubleMatrix(rows, cols, copy)
                    }
                }
                val temp = copy[i]
                copy[i] = copy[r]
                copy[r] = temp

                val valAtPivot = copy[r][lead]
                for (j in 0 until cols) copy[r][j] /= valAtPivot

                for (j in 0 until rows) {
                    if (j != r) {
                        val valAtCol = copy[j][lead]
                        for (k in 0 until cols) copy[j][k] -= valAtCol * copy[r][k]
                    }
                }
                lead++
            }
            return DoubleMatrix(rows, cols, copy)
        }

        fun luDecomposition(): Pair<DoubleMatrix, DoubleMatrix> {
            require(isSquare()) { "LU decomposition defined for square matrices" }
            val n = rows
            val lData = Array(n) { DoubleArray(n) }
            val uData = Array(n) { DoubleArray(n) }

            for (i in 0 until n) {
                for (k in i until n) {
                    var sum = 0.0
                    for (j in 0 until i) sum += lData[i][j] * uData[j][k]
                    uData[i][k] = data[i][k] - sum
                }
                for (k in i until n) {
                    if (i == k) {
                        lData[i][i] = 1.0
                    } else {
                        var sum = 0.0
                        for (j in 0 until i) sum += lData[k][j] * uData[j][i]
                        val uDiag = uData[i][i]
                        lData[k][i] = if (abs(uDiag) > 1e-12) (data[k][i] - sum) / uDiag else 0.0
                    }
                }
            }
            return Pair(DoubleMatrix(n, n, lData), DoubleMatrix(n, n, uData))
        }

        fun eigenvalues(): List<Double> {
            require(isSquare()) { "Eigenvalues defined only for square matrices" }
            if (rows == 2) {
                val a = data[0][0]
                val b = data[0][1]
                val c = data[1][0]
                val d = data[1][1]
                val tr = a + d
                val det = a * d - b * c
                val disc = tr * tr - 4 * det
                if (disc < 0) return emptyList()
                val l1 = (tr + sqrt(disc)) / 2.0
                val l2 = (tr - sqrt(disc)) / 2.0
                return listOf(l1, l2).sortedDescending()
            } else if (rows == 3) {
                val tr = trace()
                val det = determinant()
                // c1 = sum of principal 2x2 minors
                val m11 = data[1][1] * data[2][2] - data[1][2] * data[2][1]
                val m22 = data[0][0] * data[2][2] - data[0][2] * data[2][0]
                val m33 = data[0][0] * data[1][1] - data[0][1] * data[1][0]
                val c1 = m11 + m22 + m33

                val p = c1 - (tr * tr) / 3.0
                val q = -2.0 * (tr * tr * tr) / 27.0 + (tr * c1) / 3.0 - det

                val disc = (q * q) / 4.0 + (p * p * p) / 27.0
                if (disc > 1e-9) return emptyList() // Has complex roots

                val t = sqrt(-p / 3.0)
                if (t < 1e-12) return listOf(tr / 3.0, tr / 3.0, tr / 3.0)

                val valForAcos = (3.0 * q / (2.0 * p * t)).coerceIn(-1.0, 1.0)
                val theta = acos(valForAcos) / 3.0

                val l1 = 2.0 * t * cos(theta) + tr / 3.0
                val l2 = 2.0 * t * cos(theta + 2.0 * Math.PI / 3.0) + tr / 3.0
                val l3 = 2.0 * t * cos(theta + 4.0 * Math.PI / 3.0) + tr / 3.0

                return listOf(l1, l2, l3).sortedDescending()
            }
            return emptyList()
        }

        fun solveSystem(b: DoubleMatrix): DoubleMatrix {
            require(isSquare()) { "Coefficient matrix A must be square" }
            require(b.rows == rows) { "Vector/Matrix B must match row count of A" }
            return inverse() * b
        }

        private fun formatVal(v: Double): String {
            if (abs(v) < 1e-10) return "0"
            val formatted = "%.4f".format(v).trimEnd('0').trimEnd('.')
            return if (formatted == "-0") "0" else formatted
        }

        fun formatString(): String {
            return data.joinToString("\n") { row ->
                "[ " + row.joinToString(", ") { formatVal(it) } + " ]"
            }
        }
    }

    data class Vector3D(val x: Double, val y: Double, val z: Double) {
        fun magnitude(): Double = sqrt(x * x + y * y + z * z)

        operator fun plus(other: Vector3D) = Vector3D(x + other.x, y + other.y, z + other.z)
        operator fun minus(other: Vector3D) = Vector3D(x - other.x, y - other.y, z - other.z)
        operator fun times(scalar: Double) = Vector3D(x * scalar, y * scalar, z * scalar)

        fun dot(other: Vector3D): Double = x * other.x + y * other.y + z * other.z

        fun cross(other: Vector3D): Vector3D = Vector3D(
            y * other.z - z * other.y,
            z * other.x - x * other.z,
            x * other.y - y * other.x
        )

        fun unitVector(): Vector3D {
            val mag = magnitude()
            return if (mag > 1e-12) Vector3D(x / mag, y / mag, z / mag) else Vector3D(0.0, 0.0, 0.0)
        }

        fun angleWith(other: Vector3D): Double {
            val magProd = magnitude() * other.magnitude()
            if (magProd < 1e-12) return 0.0
            val cosTheta = (dot(other) / magProd).coerceIn(-1.0, 1.0)
            return acos(cosTheta)
        }

        fun projectionOnto(other: Vector3D): Vector3D {
            val magB2 = other.dot(other)
            if (magB2 < 1e-12) return Vector3D(0.0, 0.0, 0.0)
            val scale = dot(other) / magB2
            return other * scale
        }

        private fun formatVal(v: Double): String {
            if (abs(v) < 1e-10) return "0"
            val formatted = "%.3f".format(v).trimEnd('0').trimEnd('.')
            return if (formatted == "-0") "0" else formatted
        }

        fun formatString(): String = "(${formatVal(x)}, ${formatVal(y)}, ${formatVal(z)})"
    }
}

