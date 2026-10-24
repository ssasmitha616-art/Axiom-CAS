package com.axiom.studio.graphics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.cas.Parser
import com.axiom.studio.cas.SymbolicCalculus
import com.axiom.studio.cas.evaluate
import com.axiom.studio.cas.simplify
import kotlin.math.*

data class GraphFunction2D(
    val id: String,
    val expressionStr: String,
    val color: Color,
    val showDerivative: Boolean = false,
    val isPolar: Boolean = false
)

@OptIn(ExperimentalTextApi::class)
@Composable
fun Graph2DView(
    functions: List<GraphFunction2D>,
    modifier: Modifier = Modifier
) {
    var scaleX by remember { mutableStateOf(40f) } // pixels per unit
    var scaleY by remember { mutableStateOf(40f) }
    var offsetX by remember { mutableStateOf(0f) } // offset in pixels
    var offsetY by remember { mutableStateOf(0f) }

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scaleX = (scaleX * zoom).coerceIn(5f, 500f)
                    scaleY = (scaleY * zoom).coerceIn(5f, 500f)
                    offsetX += pan.x
                    offsetY += pan.y
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            if (width <= 0 || height <= 0) return@Canvas

            val originX = width / 2f + offsetX
            val originY = height / 2f + offsetY

            val isAnyPolar = functions.any { it.isPolar }

            if (isAnyPolar) {
                // Draw Concentric Polar Grid Circles and Radial Rays
                val maxRadius = max(width, height)
                val radiusStep = scaleX
                var rPx = radiusStep
                while (rPx < maxRadius) {
                    drawCircle(
                        color = Color.Gray.copy(alpha = 0.15f),
                        radius = rPx,
                        center = Offset(originX, originY),
                        style = Stroke(width = 1f)
                    )
                    rPx += radiusStep
                }

                // Draw 12 radial spokes (every 30 degrees)
                for (angleDeg in 0 until 360 step 30) {
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val dx = (cos(rad) * maxRadius).toFloat()
                    val dy = (sin(rad) * maxRadius).toFloat()
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.15f),
                        start = Offset(originX, originY),
                        end = Offset(originX + dx, originY - dy),
                        strokeWidth = 1f
                    )
                }
            }

            // Draw Cartesian Grid Lines and Axes
            val minXUnit = floor((-originX) / scaleX).toInt() - 2
            val maxXUnit = ceil((width - originX) / scaleX).toInt() + 2
            val minYUnit = floor((originY - height) / scaleY).toInt() - 2
            val maxYUnit = ceil(originY / scaleY).toInt() + 2

            // Vertical grid lines
            for (u in minXUnit..maxXUnit) {
                val xPx = originX + u * scaleX
                drawLine(
                    color = if (u == 0) Color.White.copy(alpha = 0.8f) else Color.Gray.copy(alpha = 0.2f),
                    start = Offset(xPx, 0f),
                    end = Offset(xPx, height),
                    strokeWidth = if (u == 0) 2.5f else 1f
                )
                if (u != 0 && u % 2 == 0) {
                    val textX = (xPx + 4f).coerceIn(4f, (width - 40f).coerceAtLeast(10f))
                    val textY = (originY + 4f).coerceIn(10f, (height - 30f).coerceAtLeast(10f))
                    if (textX in 0f..(width - 20f) && textY in 0f..(height - 15f)) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = u.toString(),
                            style = TextStyle(color = Color.LightGray, fontSize = 10.sp),
                            topLeft = Offset(textX, textY)
                        )
                    }
                }
            }

            // Horizontal grid lines
            for (u in minYUnit..maxYUnit) {
                val yPx = originY - u * scaleY
                drawLine(
                    color = if (u == 0) Color.White.copy(alpha = 0.8f) else Color.Gray.copy(alpha = 0.2f),
                    start = Offset(0f, yPx),
                    end = Offset(width, yPx),
                    strokeWidth = if (u == 0) 2.5f else 1f
                )
                if (u != 0 && u % 2 == 0) {
                    val textX = (originX + 4f).coerceIn(10f, (width - 40f).coerceAtLeast(10f))
                    val textY = (yPx + 2f).coerceIn(4f, (height - 30f).coerceAtLeast(10f))
                    if (textX in 0f..(width - 20f) && textY in 0f..(height - 15f)) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = u.toString(),
                            style = TextStyle(color = Color.LightGray, fontSize = 10.sp),
                            topLeft = Offset(textX, textY)
                        )
                    }
                }
            }

            // Plot Functions
            for (fn in functions) {
                if (fn.expressionStr.isBlank()) continue
                try {
                    val parsedExpr = Parser(fn.expressionStr).parse()

                    if (fn.isPolar) {
                        // Polar Plot r = f(theta)
                        val polarPath = Path()
                        var first = true
                        val thetaSteps = 720 // High resolution 2 full turns (0 to 4π)
                        val maxTheta = 4.0 * PI

                        for (i in 0..thetaSteps) {
                            val theta = (i.toDouble() / thetaSteps) * maxTheta
                            // Map 'theta', 't', 'x', 'θ' so expressions like 'sin(x)', '2*sin(4*theta)', 'sin(t)' all work!
                            val vars = mapOf(
                                "theta" to theta,
                                "t" to theta,
                                "x" to theta,
                                "θ" to theta
                            )
                            val r = try { parsedExpr.evaluate(vars) } catch (e: Exception) { Double.NaN }

                            if (!r.isNaN() && !r.isInfinite()) {
                                val xVal = r * cos(theta)
                                val yVal = r * sin(theta)
                                val px = originX + (xVal * scaleX).toFloat()
                                val py = originY - (yVal * scaleY).toFloat()

                                if (px in -2000f..(width + 2000f) && py in -2000f..(height + 2000f)) {
                                    if (first) {
                                        polarPath.moveTo(px, py)
                                        first = false
                                    } else {
                                        polarPath.lineTo(px, py)
                                    }
                                } else {
                                    first = true
                                }
                            } else {
                                first = true
                            }
                        }
                        drawPath(polarPath, color = fn.color, style = Stroke(width = 3.5f))
                    } else {
                        // Cartesian Plot y = f(x)
                        val path = Path()
                        var first = true
                        val sampleCount = (width.toInt() / 2).coerceAtLeast(10)

                        for (pxStep in 0..sampleCount) {
                            val px = pxStep * 2f
                            val xVal = ((px - originX) / scaleX).toDouble()
                            val vars = mapOf("x" to xVal, "t" to xVal, "theta" to xVal, "θ" to xVal)
                            val yVal = try { parsedExpr.evaluate(vars) } catch (e: Exception) { Double.NaN }

                            if (!yVal.isNaN() && !yVal.isInfinite()) {
                                val py = originY - (yVal * scaleY).toFloat()
                                if (py in -1000f..(height + 1000f)) {
                                    if (first) {
                                        path.moveTo(px, py)
                                        first = false
                                    } else {
                                        path.lineTo(px, py)
                                    }
                                } else {
                                    first = true
                                }
                            } else {
                                first = true
                            }
                        }
                        drawPath(path, color = fn.color, style = Stroke(width = 3.5f))

                        // Derivative Overlay
                        if (fn.showDerivative) {
                            val diffExpr = SymbolicCalculus.differentiate(parsedExpr, "x").simplify()
                            val derivPath = Path()
                            var derivFirst = true
                            for (pxStep in 0..sampleCount) {
                                val px = pxStep * 2f
                                val xVal = ((px - originX) / scaleX).toDouble()
                                val dyVal = try { diffExpr.evaluate(mapOf("x" to xVal, "t" to xVal, "theta" to xVal, "θ" to xVal)) } catch (e: Exception) { Double.NaN }
                                if (!dyVal.isNaN() && !dyVal.isInfinite()) {
                                    val py = originY - (dyVal * scaleY).toFloat()
                                    if (py in -1000f..(height + 1000f)) {
                                        if (derivFirst) {
                                            derivPath.moveTo(px, py)
                                            derivFirst = false
                                        } else {
                                            derivPath.lineTo(px, py)
                                        }
                                    } else {
                                        derivFirst = true
                                    }
                                } else {
                                    derivFirst = true
                                }
                            }
                            drawPath(derivPath, color = fn.color.copy(alpha = 0.5f), style = Stroke(width = 2f))
                        }
                    }
                } catch (e: Exception) {
                    // Ignore syntax errors while typing
                }
            }
        }
    }
}
