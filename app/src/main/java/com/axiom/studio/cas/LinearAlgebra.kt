package com.axiom.studio.cas

import kotlin.math.*

object LinearAlgebra {

    class Matrix(val rows: Int, val cols: Int, val data: Array<DoubleArray>) {
        constructor(rows: Int, cols: Int, init: (Int, Int) -> Double) : this(
            rows, cols, Array(rows) { r -> DoubleArray(cols) { c -> init(r, c) } }
        )

        operator fun get(r: Int, c: Int): Double = data[r][c]
        operator fun set(r: Int, c: Int, value: Double) { data[r][c] = value }

        operator fun plus(other: Matrix): Matrix {
            require(rows == other.rows && cols == other.cols) { "Matrix dimensions must match for addition" }
            return Matrix(rows, cols) { r, c -> data[r][c] + other.data[r][c] }
        }

        operator fun minus(other: Matrix): Matrix {
            require(rows == other.rows && cols == other.cols) { "Matrix dimensions must match for subtraction" }
            return Matrix(rows, cols) { r, c -> data[r][c] - other.data[r][c] }
        }

        operator fun times(other: Matrix): Matrix {
            require(cols == other.rows) { "Inner matrix dimensions must match for multiplication (${cols} vs ${other.rows})" }
            val res = Array(rows) { DoubleArray(other.cols) }
            for (i in 0 until rows) {
                for (k in 0 until cols) {
                    val r = data[i][k]
                    for (j in 0 until other.cols) {
                        res[i][j] += r * other.data[k][j]
                    }
                }
            }
            return Matrix(rows, other.cols, res)
        }

        operator fun times(scalar: Double): Matrix = Matrix(rows, cols) { r, c -> data[r][c] * scalar }

        fun transpose(): Matrix = Matrix(cols, rows) { r, c -> data[c][r] }

        fun trace(): Double {
            require(rows == cols) { "Trace requires a square matrix" }
            var sum = 0.0
            for (i in 0 until rows) sum += data[i][i]
            return sum
        }

        /**
         * Determinant via Gaussian Elimination LU decomposition
         */
        fun determinant(): Double {
            require(rows == cols) { "Determinant requires a square matrix" }
            val a = Array(rows) { data[it].clone() }
            var det = 1.0
            var swaps = 0

            for (i in 0 until rows) {
                var pivot = i
                for (j in i + 1 until rows) {
                    if (abs(a[j][i]) > abs(a[pivot][i])) pivot = j
                }
                if (pivot != i) {
                    val temp = a[i]
                    a[i] = a[pivot]
                    a[pivot] = temp
                    swaps++
                }
                if (abs(a[i][i]) < 1e-12) return 0.0
                det *= a[i][i]
                for (j in i + 1 until rows) {
                    val factor = a[j][i] / a[i][i]
                    for (k in i until cols) {
                        a[j][k] -= factor * a[i][k]
                    }
                }
            }
            return if (swaps % 2 == 0) det else -det
        }

        /**
         * Inverse via Gauss-Jordan Elimination with augmented matrix [A | I]
         */
        fun inverse(): Matrix {
            require(rows == cols) { "Inverse requires a square matrix" }
            val n = rows
            val aug = Array(n) { DoubleArray(2 * n) }
            for (i in 0 until n) {
                for (j in 0 until n) aug[i][j] = data[i][j]
                aug[i][n + i] = 1.0
            }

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
                val pivotVal = aug[i][i]
                if (abs(pivotVal) < 1e-12) throw ArithmeticException("Matrix is singular and non-invertible")
                for (j in 0 until 2 * n) aug[i][j] /= pivotVal

                for (j in 0 until n) {
                    if (j != i) {
                        val factor = aug[j][i]
                        for (k in 0 until 2 * n) {
                            aug[j][k] -= factor * aug[i][k]
                        }
                    }
                }
            }

            val invData = Array(n) { DoubleArray(n) }
            for (i in 0 until n) {
                for (j in 0 until n) {
                    invData[i][j] = aug[i][n + j]
                }
            }
            return Matrix(n, n, invData)
        }

        /**
         * Reduced Row Echelon Form (RREF)
         */
        fun rref(): Matrix {
            val a = Array(rows) { data[it].clone() }
            var lead = 0
            for (r in 0 until rows) {
                if (lead >= cols) break
                var i = r
                while (abs(a[i][lead]) < 1e-12) {
                    i++
                    if (i == rows) {
                        i = r
                        lead++
                        if (lead == cols) return Matrix(rows, cols, a)
                    }
                }
                val temp = a[i]
                a[i] = a[r]
                a[r] = temp

                val lv = a[r][lead]
                for (j in 0 until cols) a[r][j] /= lv

                for (k in 0 until rows) {
                    if (k != r) {
                        val factor = a[k][lead]
                        for (j in 0 until cols) {
                            a[k][j] -= factor * a[r][j]
                        }
                    }
                }
                lead++
            }
            return Matrix(rows, cols, a)
        }

        /**
         * Matrix Rank
         */
        fun rank(): Int {
            val rrefMat = rref()
            var count = 0
            for (r in 0 until rows) {
                if (rrefMat.data[r].any { abs(it) > 1e-10 }) count++
            }
            return count
        }

        /**
         * Approximate Eigenvalues for symmetric or general matrix using QR iteration
         */
        fun eigenvalues(maxIter: Int = 50): DoubleArray {
            require(rows == cols) { "Eigenvalues require square matrix" }
            var a = Matrix(rows, cols, Array(rows) { data[it].clone() })
            val n = rows

            for (iter in 0 until maxIter) {
                val (q, r) = a.qrDecomposition()
                a = r * q
            }
            val ev = DoubleArray(n)
            for (i in 0 until n) ev[i] = a[i, i]
            return ev
        }

        /**
         * QR Decomposition using Gram-Schmidt Process
         */
        fun qrDecomposition(): Pair<Matrix, Matrix> {
            val m = rows
            val n = cols
            val q = Array(m) { DoubleArray(n) }
            val r = Array(n) { DoubleArray(n) }

            for (j in 0 until n) {
                val v = DoubleArray(m) { data[it][j] }
                for (i in 0 until j) {
                    var dot = 0.0
                    for (k in 0 until m) dot += q[k][i] * data[k][j]
                    r[i][j] = dot
                    for (k in 0 until m) v[k] -= dot * q[k][i]
                }
                var norm = 0.0
                for (k in 0 until m) norm += v[k] * v[k]
                norm = sqrt(norm)
                r[j][j] = norm
                if (norm > 1e-12) {
                    for (k in 0 until m) q[k][j] = v[k] / norm
                }
            }
            return Pair(Matrix(m, n, q), Matrix(n, n, r))
        }

        companion object {
            fun identity(size: Int): Matrix = Matrix(size, size) { r, c -> if (r == c) 1.0 else 0.0 }
        }
    }

    fun dotProduct(v1: DoubleArray, v2: DoubleArray): Double {
        require(v1.size == v2.size) { "Vector lengths must match for dot product" }
        var sum = 0.0
        for (i in v1.indices) sum += v1[i] * v2[i]
        return sum
    }

    fun crossProduct3D(u: DoubleArray, v: DoubleArray): DoubleArray {
        require(u.size == 3 && v.size == 3) { "Cross product requires 3D vectors" }
        return doubleArrayOf(
            u[1] * v[2] - u[2] * v[1],
            u[2] * v[0] - u[0] * v[2],
            u[0] * v[1] - u[1] * v[0]
        )
    }

    fun vectorNorm(v: DoubleArray): Double = sqrt(dotProduct(v, v))
}
