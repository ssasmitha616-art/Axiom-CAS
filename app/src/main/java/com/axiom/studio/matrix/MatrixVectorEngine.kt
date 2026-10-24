package com.axiom.studio.matrix

import kotlin.math.*

object MatrixVectorEngine {

    class DoubleMatrix(val rows: Int, val cols: Int, val data: Array<DoubleArray>) {
        constructor(rows: Int, cols: Int, init: (Int, Int) -> Double) : this(
            rows,
            cols,
            Array(rows) { r -> DoubleArray(cols) { c -> init(r, c) } }
        )

        fun transpose(): DoubleMatrix {
            return DoubleMatrix(cols, rows) { r, c -> data[c][r] }
        }

        fun trace(): Double {
            if (rows != cols) throw IllegalArgumentException("Matrix must be square for trace")
            var sum = 0.0
            for (i in 0 until rows) sum += data[i][i]
            return sum
        }

        operator fun plus(other: DoubleMatrix): DoubleMatrix {
            require(rows == other.rows && cols == other.cols) { "Dimensions must match for addition" }
            return DoubleMatrix(rows, cols) { r, c -> data[r][c] + other.data[r][c] }
        }

        operator fun minus(other: DoubleMatrix): DoubleMatrix {
            require(rows == other.rows && cols == other.cols) { "Dimensions must match for subtraction" }
            return DoubleMatrix(rows, cols) { r, c -> data[r][c] - other.data[r][c] }
        }

        operator fun times(scalar: Double): DoubleMatrix {
            return DoubleMatrix(rows, cols) { r, c -> data[r][c] * scalar }
        }

        operator fun times(other: DoubleMatrix): DoubleMatrix {
            require(cols == other.rows) { "Inner dimensions must match for multiplication" }
            return DoubleMatrix(rows, other.cols) { r, c ->
                var sum = 0.0
                for (k in 0 until cols) {
                    sum += data[r][k] * other.data[k][c]
                }
                sum
            }
        }

        fun determinant(): Double {
            require(rows == cols) { "Determinant defined only for square matrices" }
            if (rows == 1) return data[0][0]
            if (rows == 2) return data[0][0] * data[1][1] - data[0][1] * data[1][0]
            if (rows == 3) {
                return data[0][0] * (data[1][1] * data[2][2] - data[1][2] * data[2][1]) -
                        data[0][1] * (data[1][0] * data[2][2] - data[1][2] * data[2][0]) +
                        data[0][2] * (data[1][0] * data[2][1] - data[1][1] * data[2][0])
            }

            // LU Decomposition or Row reduction for N x N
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

        fun inverse(): DoubleMatrix {
            val det = determinant()
            require(abs(det) > 1e-12) { "Matrix is singular (determinant is 0), inverse does not exist" }

            val n = rows
            val aug = Array(n) { r -> DoubleArray(2 * n) { c -> if (c < n) data[r][c] else if (c - n == r) 1.0 else 0.0 } }

            for (i in 0 until n) {
                var pivot = i
                for (j in i + 1 until n) {
                    if (abs(aug[j][i]) > abs(aug[pivot][i])) pivot = j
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

        fun eigenvalues2x2(): Pair<Double, Double>? {
            if (rows != 2 || cols != 2) return null
            val a = data[0][0]
            val b = data[0][1]
            val c = data[1][0]
            val d = data[1][1]
            val tr = a + d
            val det = a * d - b * c
            val disc = tr * tr - 4 * det
            if (disc < 0) return null // Complex eigenvalues
            val lambda1 = (tr + sqrt(disc)) / 2.0
            val lambda2 = (tr - sqrt(disc)) / 2.0
            return Pair(lambda1, lambda2)
        }

        fun formatString(): String {
            return data.joinToString("\n") { row ->
                "[ " + row.joinToString(", ") { "%.4f".format(it).trimEnd('0').trimEnd('.') } + " ]"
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
            return acos(cosTheta) // in radians
        }

        fun formatString(): String = "(%.3f, %.3f, %.3f)".format(x, y, z)
    }
}
