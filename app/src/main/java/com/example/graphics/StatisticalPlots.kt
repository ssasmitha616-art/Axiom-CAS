package com.example.graphics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.*

enum class DistributionType { NORMAL, BINOMIAL, POISSON }

@Composable
fun StatisticalDistributionPlot(
    type: DistributionType,
    param1: Double = 0.0, // mean mu or trials n or lambda
    param2: Double = 1.0, // std dev sigma or probability p
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize().padding(16.dp)) {
        val width = size.width
        val height = size.height

        when (type) {
            DistributionType.NORMAL -> {
                val mu = param1
                val sigma = if (param2 <= 0) 1.0 else param2
                val minX = mu - 4 * sigma
                val maxX = mu + 4 * sigma

                val path = Path()
                val fillPath = Path()
                var first = true

                val points = 200
                fillPath.moveTo(0f, height)

                for (i in 0..points) {
                    val x = minX + (i.toDouble() / points) * (maxX - minX)
                    val pdf = (1.0 / (sigma * sqrt(2 * PI))) * exp(-0.5 * ((x - mu) / sigma).pow(2))

                    val px = (i.toFloat() / points) * width
                    val py = height - (pdf.toFloat() * height * 0.8f * sigma.toFloat())

                    if (first) {
                        path.moveTo(px, py)
                        fillPath.lineTo(px, py)
                        first = false
                    } else {
                        path.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }
                fillPath.lineTo(width, height)
                fillPath.close()

                drawPath(fillPath, color = Color(0xFF00E5FF).copy(alpha = 0.2f))
                drawPath(path, color = Color(0xFF00E5FF), style = Stroke(width = 3f))
            }
            DistributionType.BINOMIAL -> {
                val n = param1.toInt().coerceIn(1, 50)
                val p = param2.coerceIn(0.01, 0.99)
                val barWidth = width / (n + 1)

                var maxP = 0.0
                val probs = DoubleArray(n + 1)
                for (k in 0..n) {
                    val nCr = nCr(n, k)
                    val prob = nCr * p.pow(k) * (1 - p).pow(n - k)
                    probs[k] = prob
                    if (prob > maxP) maxP = prob
                }

                for (k in 0..n) {
                    val barHeight = (probs[k] / maxP) * (height * 0.8)
                    val left = k * barWidth + barWidth * 0.1f
                    val top = height - barHeight.toFloat()

                    drawRect(
                        color = Color(0xFFFFB300),
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(barWidth * 0.8f, barHeight.toFloat())
                    )
                }
            }
            DistributionType.POISSON -> {
                val lambda = param1.coerceAtLeast(0.1)
                val maxK = (lambda * 3).toInt().coerceIn(10, 40)
                val barWidth = width / (maxK + 1)

                var maxP = 0.0
                val probs = DoubleArray(maxK + 1)
                for (k in 0..maxK) {
                    val prob = (lambda.pow(k) * exp(-lambda)) / factorial(k)
                    probs[k] = prob
                    if (prob > maxP) maxP = prob
                }

                for (k in 0..maxK) {
                    val barHeight = (probs[k] / maxP) * (height * 0.8)
                    val left = k * barWidth + barWidth * 0.1f
                    val top = height - barHeight.toFloat()

                    drawRect(
                        color = Color(0xFF7C4DFF),
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(barWidth * 0.8f, barHeight.toFloat())
                    )
                }
            }
        }
    }
}

private fun nCr(n: Int, r: Int): Double {
    if (r < 0 || r > n) return 0.0
    return factorial(n) / (factorial(r) * factorial(n - r))
}

private fun factorial(n: Int): Double {
    var res = 1.0
    for (i in 2..n) res *= i
    return res
}
