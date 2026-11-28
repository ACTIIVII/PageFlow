package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.model.SceneTheme

private data class ScenePalette(
    val skyTop: Color,
    val skyBottom: Color,
    val sunColor: Color,
    val ridge1: Color,
    val ridge2: Color,
    val ridge3: Color,
)

private val DayPalettes = listOf(
    // 0: Tog'lar
    ScenePalette(
        skyTop = Color(0xFFF6C58B),
        skyBottom = Color(0xFFBCD7D9),
        sunColor = Color(0xFFF9E7B3),
        ridge1 = Color(0xFF8FB3A8),
        ridge2 = Color(0xFF5F8F7C),
        ridge3 = Color(0xFF3E6B57),
    ),
    // 1: O'rmon
    ScenePalette(
        skyTop = Color(0xFFCFE3CF),
        skyBottom = Color(0xFF9CC7A4),
        sunColor = Color(0xFFF4EFC2),
        ridge1 = Color(0xFF5F9A72),
        ridge2 = Color(0xFF3D7A55),
        ridge3 = Color(0xFF25563B),
    ),
    // 2: Ko'l
    ScenePalette(
        skyTop = Color(0xFFF1B995),
        skyBottom = Color(0xFF8AA7C9),
        sunColor = Color(0xFFFFF0CF),
        ridge1 = Color(0xFF7E97B8),
        ridge2 = Color(0xFF5D7A9C),
        ridge3 = Color(0xFF3F5877),
    ),
)

private val NightPalettes = listOf(
    // 0: Tog'lar (Night)
    ScenePalette(
        skyTop = Color(0xFF16243A),
        skyBottom = Color(0xFF2C4A5A),
        sunColor = Color(0xFFE8ECF2),
        ridge1 = Color(0xFF27475A),
        ridge2 = Color(0xFF1C3646),
        ridge3 = Color(0xFF122736),
    ),
    // 1: O'rmon (Night)
    ScenePalette(
        skyTop = Color(0xFF0F2318),
        skyBottom = Color(0xFF1F4630),
        sunColor = Color(0xFFE7EFE0),
        ridge1 = Color(0xFF1F4A33),
        ridge2 = Color(0xFF163A28),
        ridge3 = Color(0xFF0D2A1C),
    ),
    // 2: Ko'l (Night)
    ScenePalette(
        skyTop = Color(0xFF1A2038),
        skyBottom = Color(0xFF3A4A73),
        sunColor = Color(0xFFE9ECF5),
        ridge1 = Color(0xFF2F3D66),
        ridge2 = Color(0xFF243055),
        ridge3 = Color(0xFF18223F),
    ),
)

private class DeterministicRng(initialSeed: Int) {
    private var seed: Long = initialSeed.toLong()
    fun nextFloat(): Float {
        seed = (seed * 16807L) % 2147483647L
        return seed.toFloat() / 2147483647f
    }
}

@Composable
fun ScenicBackground(
    scene: SceneTheme,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = (if (isDark) NightPalettes else DayPalettes)[scene.index.coerceIn(0, 2)]

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.skyTop, palette.skyBottom),
            ),
            size = size,
        )

        // Sun / Moon
        val sunX = w * ((300f + scene.index * 300f) / 1200f)
        val sunY = h * (170f / 700f)
        val sunRadius = minOf(w, h) * 0.085f
        drawCircle(
            color = palette.sunColor.copy(alpha = 0.25f),
            radius = sunRadius * 1.45f,
            center = Offset(sunX, sunY),
        )
        drawCircle(
            color = palette.sunColor,
            radius = sunRadius,
            center = Offset(sunX, sunY),
        )

        // Three layered mountain / hill ridges matching HTML SVG proportions (1200x700)
        fun drawRidge(seedOffset: Int, baseRatio: Float, ampRatio: Float, color: Color) {
            val rng = DeterministicRng(seedOffset + scene.index)
            val path = Path()
            val baseY = h * baseRatio
            val amp = h * ampRatio
            path.moveTo(0f, h)
            path.lineTo(0f, baseY)
            val steps = 20
            for (i in 0..steps) {
                val x = w * (i.toFloat() / steps)
                val y = baseY - rng.nextFloat() * amp
                path.lineTo(x, y)
            }
            path.lineTo(w, h)
            path.close()
            drawPath(path = path, color = color)
        }

        drawRidge(11, 430f / 700f, 230f / 700f, palette.ridge1)
        drawRidge(23, 500f / 700f, 190f / 700f, palette.ridge2)
        drawRidge(37, 580f / 700f, 140f / 700f, palette.ridge3)

        fun drawPines(seed: Int, yRatio: Float, color: Color, count: Int) {
            val rng = DeterministicRng(seed)
            val baseY = h * yRatio
            for (i in 0 until count) {
                val x = rng.nextFloat() * w
                val treeH = h * ((40f + rng.nextFloat() * 50f) / 700f)
                val halfW = treeH / 3f
                val path = Path().apply {
                    moveTo(x, baseY - treeH)
                    lineTo(x - halfW, baseY)
                    lineTo(x + halfW, baseY)
                    close()
                }
                drawPath(path = path, color = color)
            }
        }

        when (scene) {
            SceneTheme.FOREST -> {
                drawPines(5, 640f / 700f, palette.ridge3, 60)
            }
            SceneTheme.LAKE -> {
                val lakeTop = h * (600f / 700f)
                drawRect(
                    color = palette.ridge2.copy(alpha = 0.8f),
                    topLeft = Offset(0f, lakeTop),
                    size = Size(w, h - lakeTop),
                )
                drawPines(9, 600f / 700f, palette.ridge3, 14)
            }
            SceneTheme.MOUNTAINS -> Unit
        }
    }
}
