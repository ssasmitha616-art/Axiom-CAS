package com.axiom.studio.graphics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

enum class DistributionType { NORMAL, BINOMIAL, POISSON }

@OptIn(ExperimentalTextApi::class)
@Composable
fun StatisticalDistributionPlot(
    type: DistributionType,
    param1: Double = 0.0, // mean mu or trials n or lambda
    param2: Double = 1.0, // std dev sigma or probability p
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize().padding(16.dp)) {
        val width = size.width
        val height = size.height

        when (type) {
            DistributionType.NORMAL -> {
                val mu = param1
                val sigma = if (param2 <= 0) 1.0 else param2

                // Fixed coordinate bounds [-10, 10] on X axis so mu shifts visibly
                val minX = -10.0
                val maxX = 10.0
                val rangeX = maxX - minX

                // Draw X Axis Baseline
                val axisY = height * 0.85f
                drawLine(
                    color = Color.White.copy(alpha = 0.6f),
                    start = Offset(0f, axisY),
                    end = Offset(width, axisY),
                    strokeWidth = 2f
                )

                // Tick marks on X axis at -10, -5, 0, 5, 10 and mu
                listOf(-10.0, -5.0, 0.0, 5.0, 10.0).forEach { xMark ->
                    val xPx = ((xMark - minX) / rangeX * width).toFloat()
                    if (xPx in 0f..width) {
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.5f),
                            start = Offset(xPx, axisY - 5f),
                            end = Offset(xPx, axisY + 5f),
                            strokeWidth = 1.5f
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = xMark.toInt().toString(),
                            style = TextStyle(color = Color.LightGray, fontSize = 10.sp),
                            topLeft = Offset(xPx - 10f, axisY + 8f)
                        )
                    }
                }

                // Draw Mean mu line
                val muPx = ((mu - minX) / rangeX * width).toFloat()
                if (muPx in 0f..width) {
                    drawLine(
                        color = Color(0xFFFFB300),
                        start = Offset(muPx, 0f),
                        end = Offset(muPx, axisY),
                        strokeWidth = 2f
                    )
                    drawText(
                        textMeasurer = textMeasurer,
                        text = "μ = %.2f".format(mu),
                        style = TextStyle(color = Color(0xFFFFB300), fontSize = 11.sp),
                        topLeft = Offset((muPx + 4f).coerceAtMost(width - 60f), 10f)
                    )
                }

                val path = Path()
                val fillPath = Path()
                var first = true

                val points = 300
                fillPath.moveTo(0f, axisY)

                val maxPdfY = 1.0 / (sigma * sqrt(2 * PI))

                for (i in 0..points) {
                    val x = minX + (i.toDouble() / points) * rangeX
                    val pdf = (1.0 / (sigma * sqrt(2 * PI))) * exp(-0.5 * ((x - mu) / sigma).pow(2))

                    val px = (i.toFloat() / points) * width
                    // Scale height relative to maximum theoretical PDF
                    val py = axisY - (pdf / maxPdfY * axisY * 0.85).toFloat()

                    if (first) {
                        path.moveTo(px, py)
                        fillPath.lineTo(px, py)
                        first = false
                    } else {
                        path.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }
                fillPath.lineTo(width, axisY)
                fillPath.close()

                drawPath(fillPath, color = Color(0xFF00E5FF).copy(alpha = 0.2f))
                drawPath(path, color = Color(0xFF00E5FF), style = Stroke(width = 3.5f))

                // Legend Text
                drawText(
                    textMeasurer = textMeasurer,
                    text = "Normal Distribution: μ = %.2f, σ = %.2f (Peak Height = %.4f)".format(mu, sigma, maxPdfY),
                    style = TextStyle(color = Color(0xFF00E5FF), fontSize = 12.sp),
                    topLeft = Offset(10f, axisY - 30f)
                )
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
