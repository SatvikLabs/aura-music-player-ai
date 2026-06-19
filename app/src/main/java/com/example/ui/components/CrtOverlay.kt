package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import com.example.util.AuraPalette

@Composable
fun AuraCrtContainer(
    palette: AuraPalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.darkBackground)
    ) {
        // 1. Ambient Dynamic Glow (radial glow from top right and bottom left matching the extracted theme colors)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Dynamic glow using extracted dominant colors
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.screenBacklight.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.8f, height * 0.15f),
                    radius = width * 0.75f
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryAccent.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.15f, height * 0.85f),
                    radius = width * 0.7f
                )
            )
        }

        // 2. Main content layer
        content()

        // 3. CRT Scanline Overlay
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val width = size.width
            val height = size.height

            // Thin horizontal retro scanlines
            val scanlineStep = 8f
            var y = 0f
            while (y < height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.15f),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.8f
                )
                y += scanlineStep
            }

            // High-tech matrix dot/grid pattern
            val gridXStep = 40f
            val gridYStep = 40f
            var x = 0f
            while (x < width) {
                var gy = 0f
                while (gy < height) {
                    drawCircle(
                        color = palette.neonAccent.copy(alpha = 0.04f),
                        radius = 1.0f,
                        center = Offset(x, gy)
                    )
                    gy += gridYStep
                }
                x += gridXStep
            }
        }
    }
}
