package com.axiom.studio.graphics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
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
    val isPolar: Boolean = false,
    val isVisible: Boolean = true
)

@OptIn(ExperimentalTextApi::class)
@Composable
fun Graph2DView(
    functions: List<GraphFunction2D>,
    modifier: Modifier = Modifier
) {
    var scaleX by remember { mutableStateOf(40f) } // pixels per unit
    var scaleY by remember { mutableStateOf(40f) }
    var offsetX by remember { mutableStateOf(0f) } // offset in pixels from center
    var offsetY by remember { mutableStateOf(0f) }

    var tracePos by remember { mutableStateOf<Offset?>(null) }
    var isTracing by remember { mutableStateOf(false) }

    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val boxWidthPx = constraints.maxWidth.toFloat()
        val boxHeightPx = constraints.maxHeight.toFloat()
        val originX = boxWidthPx / 2f + offsetX
        val originY = boxHeightPx / 2f + offsetY

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScaleX = scaleX
                        val newScaleX = (scaleX * zoom).coerceIn(4f, 800f)
                        val newScaleY = (scaleY * zoom).coerceIn(4f, 800f)

                        // Pinch zoom relative to touch centroid
                        val cX = centroid.x - size.width / 2f
                        val cY = centroid.y - size.height / 2f

                        offsetX = (offsetX - cX) * (newScaleX / oldScaleX) + cX + pan.x
                        offsetY = (offsetY - cY) * (newScaleY / oldScaleX) + cY + pan.y

                        scaleX = newScaleX
                        scaleY = newScaleY
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            if (isTracing && tracePos != null && (tapOffset - tracePos!!).getDistance() < 30f) {
                                isTracing = false
                                tracePos = null
                            } else {
                                isTracing = true
                                tracePos = tapOffset
                            }
                        }
                    )
                }
        ) {
            val width = size.width
            val height = size.height
            if (width <= 0 || height <= 0) return@Canvas

            val activeFns = functions.filter { it.isVisible && it.expressionStr.isNotBlank() }
            val isAnyPolar = activeFns.any { it.isPolar }

            // 1. Polar Grid Background
            if (isAnyPolar) {
                val maxRadius = max(width, height) * 1.5f
                var rPx = scaleX
                while (rPx < maxRadius) {
                    drawCircle(
                        color = Color.Gray.copy(alpha = 0.12f),
                        radius = rPx,
                        center = Offset(originX, originY),
                        style = Stroke(width = 1f)
                    )
                    rPx += scaleX
                }

                for (angleDeg in 0 until 360 step 30) {
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val dx = (cos(rad) * maxRadius).toFloat()
                    val dy = (sin(rad) * maxRadius).toFloat()
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.12f),
                        start = Offset(originX, originY),
                        end = Offset(originX + dx, originY - dy),
                        strokeWidth = 1f
                    )
                }
            }

            // 2. Cartesian Grid Lines and Axes
            val minXUnit = floor((-originX) / scaleX).toInt() - 2
            val maxXUnit = ceil((width - originX) / scaleX).toInt() + 2
            val minYUnit = floor((originY - height) / scaleY).toInt() - 2
            val maxYUnit = ceil(originY / scaleY).toInt() + 2

            val gridStep = when {
                scaleX < 15f -> 5
                scaleX < 30f -> 2
                else -> 1
            }

            // Vertical grid lines
            for (u in minXUnit..maxXUnit) {
                if (gridStep > 1 && u % gridStep != 0 && u != 0) continue
                val xPx = originX + u * scaleX
                val isAxis = u == 0
                drawLine(
                    color = if (isAxis) Color.White.copy(alpha = 0.85f) else Color.Gray.copy(alpha = 0.18f),
                    start = Offset(xPx, 0f),
                    end = Offset(xPx, height),
                    strokeWidth = if (isAxis) 2.5f else 1f
                )
                if (!isAxis) {
                    val textX = (xPx + 4f).coerceIn(4f, width - 35f)
                    val textY = (originY + 4f).coerceIn(10f, height - 30f)
                    if (xPx in 0f..width) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = u.toString(),
                            style = TextStyle(color = Color.LightGray.copy(alpha = 0.7f), fontSize = 10.sp),
                            topLeft = Offset(textX, textY)
                        )
                    }
                }
            }

            // Horizontal grid lines
            for (u in minYUnit..maxYUnit) {
                if (gridStep > 1 && u % gridStep != 0 && u != 0) continue
                val yPx = originY - u * scaleY
                val isAxis = u == 0
                drawLine(
                    color = if (isAxis) Color.White.copy(alpha = 0.85f) else Color.Gray.copy(alpha = 0.18f),
                    start = Offset(0f, yPx),
                    end = Offset(width, yPx),
                    strokeWidth = if (isAxis) 2.5f else 1f
                )
                if (!isAxis) {
                    val textX = (originX + 4f).coerceIn(10f, width - 35f)
                    val textY = (yPx + 2f).coerceIn(4f, height - 30f)
                    if (yPx in 0f..height) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = u.toString(),
                            style = TextStyle(color = Color.LightGray.copy(alpha = 0.7f), fontSize = 10.sp),
                            topLeft = Offset(textX, textY)
                        )
                    }
                }
            }

            // Axis labels (X and Y)
            if (originY in 20f..height) {
                drawText(
                    textMeasurer = textMeasurer,
                    text = "X",
                    style = TextStyle(color = Color.White, fontSize = 12.sp),
                    topLeft = Offset(width - 25f, (originY - 22f).coerceAtLeast(10f))
                )
            }
            if (originX in 0f..(width - 20f)) {
                drawText(
                    textMeasurer = textMeasurer,
                    text = "Y",
                    style = TextStyle(color = Color.White, fontSize = 12.sp),
                    topLeft = Offset((originX + 8f).coerceAtMost(width - 20f), 10f)
                )
            }

            // 3. Plot Functions with Asymptote Detection
            val traceXValDouble = tracePos?.let { ((it.x - originX) / scaleX).toDouble() }

            for (fn in activeFns) {
                try {
                    val parsedExpr = Parser(fn.expressionStr).parse()

                    if (fn.isPolar) {
                        // Polar Plot r = f(theta)
                        val polarPath = Path()
                        var first = true
                        val thetaSteps = 1000
                        val maxTheta = 4.0 * PI

                        for (i in 0..thetaSteps) {
                            val theta = (i.toDouble() / thetaSteps) * maxTheta
                            val vars = mapOf("theta" to theta, "t" to theta, "x" to theta, "θ" to theta)
                            val r = try { parsedExpr.evaluate(vars) } catch (e: Exception) { Double.NaN }

                            if (!r.isNaN() && !r.isInfinite() && abs(r) < 1000.0) {
                                val xVal = r * cos(theta)
                                val yVal = r * sin(theta)
                                val px = originX + (xVal * scaleX).toFloat()
                                val py = originY - (yVal * scaleY).toFloat()

                                if (px in -1000f..(width + 1000f) && py in -1000f..(height + 1000f)) {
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
                        val stepPx = 1.5f
                        val totalSteps = (width / stepPx).toInt() + 1

                        var lastYVal: Double? = null
                        var lastPy: Float? = null

                        for (step in 0..totalSteps) {
                            val px = step * stepPx
                            val xVal = ((px - originX) / scaleX).toDouble()
                            val vars = mapOf("x" to xVal, "t" to xVal, "theta" to xVal, "θ" to xVal)
                            val yVal = try { parsedExpr.evaluate(vars) } catch (e: Exception) { Double.NaN }

                            if (!yVal.isNaN() && !yVal.isInfinite() && abs(yVal) < 1e6) {
                                val py = originY - (yVal * scaleY).toFloat()

                                // Asymptote / Discontinuity Detection
                                var isAsymptote = false
                                if (lastYVal != null && lastPy != null) {
                                    val deltaPy = abs(py - lastPy)
                                    val deltaY = abs(yVal - lastYVal)

                                    if (deltaPy > height * 0.5f || (lastYVal * yVal < 0 && deltaY > 10.0)) {
                                        isAsymptote = true
                                    }
                                }

                                if (isAsymptote) {
                                    first = true
                                }

                                if (py in -500f..(height + 500f)) {
                                    if (first) {
                                        path.moveTo(px, py)
                                        first = false
                                    } else {
                                        path.lineTo(px, py)
                                    }
                                } else {
                                    first = true
                                }

                                lastYVal = yVal
                                lastPy = py
                            } else {
                                first = true
                                lastYVal = null
                                lastPy = null
                            }
                        }
                        drawPath(path, color = fn.color, style = Stroke(width = 3.5f))

                        // Derivative Overlay
                        if (fn.showDerivative) {
                            val diffExpr = SymbolicCalculus.differentiate(parsedExpr, "x").simplify()
                            val derivPath = Path()
                            var derivFirst = true
                            var lastDerivY: Double? = null
                            var lastDerivPy: Float? = null

                            for (step in 0..totalSteps) {
                                val px = step * stepPx
                                val xVal = ((px - originX) / scaleX).toDouble()
                                val dyVal = try {
                                    diffExpr.evaluate(mapOf("x" to xVal, "t" to xVal, "theta" to xVal, "θ" to xVal))
                                } catch (e: Exception) { Double.NaN }

                                if (!dyVal.isNaN() && !dyVal.isInfinite() && abs(dyVal) < 1e6) {
                                    val py = originY - (dyVal * scaleY).toFloat()

                                    var isDerivAsymptote = false
                                    if (lastDerivY != null && lastDerivPy != null) {
                                        if (abs(py - lastDerivPy) > height * 0.5f) {
                                            isDerivAsymptote = true
                                        }
                                    }

                                    if (isDerivAsymptote) derivFirst = true

                                    if (py in -500f..(height + 500f)) {
                                        if (derivFirst) {
                                            derivPath.moveTo(px, py)
                                            derivFirst = false
                                        } else {
                                            derivPath.lineTo(px, py)
                                        }
                                    } else {
                                        derivFirst = true
                                    }
                                    lastDerivY = dyVal
                                    lastDerivPy = py
                                } else {
                                    derivFirst = true
                                    lastDerivY = null
                                    lastDerivPy = null
                                }
                            }
                            drawPath(derivPath, color = fn.color.copy(alpha = 0.5f), style = Stroke(width = 2f))
                        }

                        // Trace Point Marker on Curve
                        if (isTracing && traceXValDouble != null) {
                            val yAtTrace = try {
                                parsedExpr.evaluate(mapOf("x" to traceXValDouble, "t" to traceXValDouble, "theta" to traceXValDouble, "θ" to traceXValDouble))
                            } catch (e: Exception) { Double.NaN }

                            if (!yAtTrace.isNaN() && !yAtTrace.isInfinite()) {
                                val tracePx = originX + (traceXValDouble * scaleX).toFloat()
                                val tracePy = originY - (yAtTrace * scaleY).toFloat()

                                drawCircle(
                                    color = fn.color,
                                    radius = 7f,
                                    center = Offset(tracePx, tracePy)
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 3.5f,
                                    center = Offset(tracePx, tracePy)
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore syntax errors while user types
                }
            }

            // 4. Trace Vertical Guideline and Coordinate Badge
            if (isTracing && tracePos != null) {
                val linePx = tracePos!!.x
                drawLine(
                    color = Color.Yellow.copy(alpha = 0.7f),
                    start = Offset(linePx, 0f),
                    end = Offset(linePx, height),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            }
        }

        // Floating Trace Info Badge
        if (isTracing && tracePos != null) {
            val traceXValDouble = ((tracePos!!.x - originX) / scaleX).toDouble()

            Card(
                modifier = Modifier
                    .padding(12.dp)
                    .align(Alignment.TopStart),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = "Trace  X = %.3f".format(traceXValDouble),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    functions.filter { it.isVisible && it.expressionStr.isNotBlank() }.forEach { fn ->
                        val yVal = try {
                            val expr = Parser(fn.expressionStr).parse()
                            expr.evaluate(mapOf("x" to traceXValDouble, "theta" to traceXValDouble, "t" to traceXValDouble))
                        } catch (e: Exception) { Double.NaN }

                        if (!yVal.isNaN() && !yVal.isInfinite()) {
                            Text(
                                text = "${fn.id}: y = %.3f".format(yVal),
                                fontSize = 12.sp,
                                color = fn.color,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 5. Onscreen Floating Zoom & Reset Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    scaleX = (scaleX * 1.25f).coerceAtMost(800f)
                    scaleY = (scaleY * 1.25f).coerceAtMost(800f)
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape,
                modifier = Modifier.testTag("zoom_in_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In")
            }

            SmallFloatingActionButton(
                onClick = {
                    scaleX = (scaleX / 1.25f).coerceAtLeast(4f)
                    scaleY = (scaleY / 1.25f).coerceAtLeast(4f)
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape,
                modifier = Modifier.testTag("zoom_out_btn")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out")
            }

            SmallFloatingActionButton(
                onClick = {
                    scaleX = 40f
                    scaleY = 40f
                    offsetX = 0f
                    offsetY = 0f
                    tracePos = null
                    isTracing = false
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = CircleShape,
                modifier = Modifier.testTag("reset_view_btn")
            ) {
                Icon(Icons.Default.Home, contentDescription = "Reset View")
            }
        }
    }
}
