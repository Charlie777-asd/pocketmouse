package com.example.pocketmouse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun BottomWave(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
    ) {
        val width = size.width
        val height = size.height

        // Draw wave 1 (top, thin)
        val path1 = Path().apply {
            moveTo(0f, height * 0.6f)
            cubicTo(
                width * 0.25f, height * 0.2f,
                width * 0.6f, height * 0.8f,
                width, height * 0.4f
            )
        }
        drawPath(
            path = path1,
            color = color.copy(alpha = 0.15f),
            style = Stroke(width = 4f)
        )

        // Draw wave 2 (bottom, thicker, slightly offset)
        val path2 = Path().apply {
            moveTo(0f, height * 0.75f)
            cubicTo(
                width * 0.35f, height * 0.95f,
                width * 0.7f, height * 0.45f,
                width, height * 0.65f
            )
        }
        drawPath(
            path = path2,
            color = color.copy(alpha = 0.25f),
            style = Stroke(width = 6f)
        )
    }
}
