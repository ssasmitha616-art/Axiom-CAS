package com.axiom.studio.graphics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.axiom.studio.cas.Parser
import com.axiom.studio.cas.evaluate
import kotlin.math.*

@Composable
fun Graph3DView(
    functionStr: String = "sin(sqrt(x^2 + y^2))",
    modifier: Modifier = Modifier
) {
    var angleX by remember { mutableStateOf(0.6f) } // pitch angle in radians
    var angleY by remember { mutableStateOf(0.78f) } // yaw angle in radians
    var scale by remember { mutableStateOf(35f) }

    val parsedExpr = remember(functionStr) {
        try { Parser(functionStr).parse() } catch (e: Exception) { null }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    angleY += dragAmount.x * 0.01f
                    angleX = (angleX + dragAmount.y * 0.01f).coerceIn(-1.5f, 1.5f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val cx = width / 2f
            val cy = height / 2f

            if (parsedExpr == null) return@Canvas

            val gridRange = 20
            val minCoord = -4.0
            val maxCoord = 4.0
            val step = (maxCoord - minCoord) / gridRange

            // Precompute 3D grid points
            val grid = Array(gridRange + 1) { Array(gridRange + 1) { FloatArray(3) } }
            var maxZ = 0.001f
            var minZ = -0.001f

            for (i in 0..gridRange) {
                val x = minCoord + i * step
                for (j in 0..gridRange) {
                    val y = minCoord + j * step
                    val z = try { parsedExpr.evaluate(mapOf("x" to x, "y" to y)) } catch (e: Exception) { 0.0 }
                    val zf = if (z.isNaN() || z.isInfinite()) 0f else z.toFloat()
                    grid[i][j][0] = x.toFloat()
                    grid[i][j][1] = y.toFloat()
                    grid[i][j][2] = zf

                    if (zf > maxZ) maxZ = zf
                    if (zf < minZ) minZ = zf
                }
            }

            // 3D Projection Matrix Transformation
            val cosX = cos(angleX)
            val sinX = sin(angleX)
            val cosY = cos(angleY)
            val sinY = sin(angleY)

            fun project(x: Float, y: Float, z: Float): Offset {
                // Rotate around Y axis
                val x1 = x * cosY + z * sinY
                val z1 = -x * sinY + z * cosY

                // Rotate around X axis
                val y2 = y * cosX - z1 * sinX
                val z2 = y * sinX + z1 * cosX

                // Isometric / Perspective scaling
                val px = cx + x1 * scale
                val py = cy - y2 * scale
                return Offset(px, py)
            }

            // Draw Wireframe Quads with Height-based Gradient Coloring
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
                    val normZ = ((avgZ - minZ) / (maxZ - minZ)).coerceIn(0f, 1f)

                    // Heatmap color: Cyan (0.0) -> Violet (0.5) -> Gold (1.0)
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
    }
}
