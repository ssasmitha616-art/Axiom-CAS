package com.axiom.studio.graphics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.cas.Parser
import com.axiom.studio.cas.evaluate
import kotlin.math.*

@OptIn(ExperimentalTextApi::class)
@Composable
fun Graph3DView(
    functionStr: String = "sin(sqrt(x^2 + y^2))",
    modifier: Modifier = Modifier
) {
    var angleX by remember { mutableStateOf(0.6f) } // pitch angle
    var angleY by remember { mutableStateOf(0.78f) } // yaw angle
    var scale by remember { mutableStateOf(35f) }

    val textMeasurer = rememberTextMeasurer()

    val parsedExpr = remember(functionStr) {
        try { Parser(functionStr).parse() } catch (e: Exception) { null }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    angleY += dragAmount.x * 0.008f
                    angleX = (angleX + dragAmount.y * 0.008f).coerceIn(-1.5f, 1.5f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val cx = width / 2f
            val cy = height / 2f

            if (parsedExpr == null) return@Canvas

            val gridRange = 22
            val minCoord = -4.0
            val maxCoord = 4.0
            val step = (maxCoord - minCoord) / gridRange

            val grid = Array(gridRange + 1) { Array(gridRange + 1) { FloatArray(3) } }
            var maxZ = 0.001f
            var minZ = -0.001f

            for (i in 0..gridRange) {
                val x = minCoord + i * step
                for (j in 0..gridRange) {
                    val y = minCoord + j * step
                    val z = try { parsedExpr.evaluate(mapOf("x" to x, "y" to y)) } catch (e: Exception) { 0.0 }
                    val zf = if (z.isNaN() || z.isInfinite()) 0f else z.toFloat().coerceIn(-10f, 10f)
                    grid[i][j][0] = x.toFloat()
                    grid[i][j][1] = y.toFloat()
                    grid[i][j][2] = zf

                    if (zf > maxZ) maxZ = zf
                    if (zf < minZ) minZ = zf
                }
            }

            val cosX = cos(angleX)
            val sinX = sin(angleX)
            val cosY = cos(angleY)
            val sinY = sin(angleY)

            fun project(x: Float, y: Float, z: Float): Offset {
                val x1 = x * cosY + z * sinY
                val z1 = -x * sinY + z * cosY

                val y2 = y * cosX - z1 * sinX
                val z2 = y * sinX + z1 * cosX

                val px = cx + x1 * scale
                val py = cy - y2 * scale
                return Offset(px, py)
            }

            // Draw 3D Coordinate Axes (X = Red, Y = Green, Z = Blue)
            val origin = project(0f, 0f, 0f)
            val xAxisEnd = project(5f, 0f, 0f)
            val yAxisEnd = project(0f, 5f, 0f)
            val zAxisEnd = project(0f, 0f, 5f)

            drawLine(color = Color(0xFFFF5252), start = origin, end = xAxisEnd, strokeWidth = 2.5f)
            drawText(textMeasurer, "X", style = TextStyle(color = Color(0xFFFF5252), fontSize = 12.sp), topLeft = xAxisEnd)

            drawLine(color = Color(0xFF69F0AE), start = origin, end = yAxisEnd, strokeWidth = 2.5f)
            drawText(textMeasurer, "Y", style = TextStyle(color = Color(0xFF69F0AE), fontSize = 12.sp), topLeft = yAxisEnd)

            drawLine(color = Color(0xFF448AFF), start = origin, end = zAxisEnd, strokeWidth = 2.5f)
            drawText(textMeasurer, "Z", style = TextStyle(color = Color(0xFF448AFF), fontSize = 12.sp), topLeft = zAxisEnd)

            // Draw Wireframe Quads with Height-based Color Gradient
            for (i in 0 until gridRange) {
                for (j in 0 until gridRange) {
                    val p1 = grid[i][j]
                    val p2 = grid[i + 1][j]
                    val p3 = grid[i + 1][j + 1]
                    val p4 = grid[i][j + 1]

                    val o1 = project(p1[0], p1[1], p1[2])
                    val o2 = project(p2[0], p2[1], p2[2])
                    val o3 = project(p3[0], p3[1], p3[2])
                    val o4 = project(p4[0], p4[1], p4[2])

                    val avgZ = (p1[2] + p2[2] + p3[2] + p4[2]) / 4f
                    val rangeZ = if (maxZ == minZ) 1f else maxZ - minZ
                    val normZ = ((avgZ - minZ) / rangeZ).coerceIn(0f, 1f)

                    val color = Color(
                        red = normZ,
                        green = (1f - abs(normZ - 0.5f) * 2f).coerceIn(0f, 1f),
                        blue = 1f - normZ,
                        alpha = 0.85f
                    )

                    val path = Path().apply {
                        moveTo(o1.x, o1.y)
                        lineTo(o2.x, o2.y)
                        lineTo(o3.x, o3.y)
                        lineTo(o4.x, o4.y)
                        close()
                    }

                    drawPath(path, color = color, style = Stroke(width = 1.5f))
                }
            }
        }

        // Onscreen Zoom & Reset Controls for 3D View
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scale = (scale * 1.2f).coerceAtMost(200f) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In 3D")
            }

            SmallFloatingActionButton(
                onClick = { scale = (scale / 1.2f).coerceAtLeast(10f) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out 3D")
            }

            SmallFloatingActionButton(
                onClick = {
                    angleX = 0.6f
                    angleY = 0.78f
                    scale = 35f
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Home, contentDescription = "Reset 3D View")
            }
        }
    }
}
