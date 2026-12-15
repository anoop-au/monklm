package com.example.litertsm8850

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate

/** Symmetrical lotus mark for the MonkLM header. Stroke-free fill, no bitmap. */
@Composable
fun LotusLogo(modifier: Modifier = Modifier, tint: Color = Lr.Accent) {
    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height * 0.62f)
        val h = size.minDimension
        fun petal(degrees: Float, length: Float, color: Color) {
            rotate(degrees, c) {
                drawOval(
                    color = color,
                    topLeft = Offset(c.x - length * 0.28f, c.y - length),
                    size = androidx.compose.ui.geometry.Size(length * 0.56f, length)
                )
            }
        }
        petal(-90f, h * 0.46f, tint)
        petal(-52f, h * 0.38f, tint.copy(alpha = 0.82f))
        petal(-128f, h * 0.38f, tint.copy(alpha = 0.82f))
        petal(-18f, h * 0.30f, tint.copy(alpha = 0.55f))
        petal(-162f, h * 0.30f, tint.copy(alpha = 0.55f))
        drawCircle(color = Lr.Gold, radius = h * 0.07f, center = Offset(c.x, c.y - h * 0.04f))
    }
}
