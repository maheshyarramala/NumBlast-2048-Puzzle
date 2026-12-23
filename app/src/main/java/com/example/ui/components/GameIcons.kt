package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CoinIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFE46B), Color(0xFFF59E0B)),
            ),
            radius = r,
            center = center,
        )
        drawCircle(
            color = Color(0xFFB45309),
            radius = r * 0.96f,
            center = center,
            style = Stroke(width = r * 0.14f),
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFFFF3A1), Color(0xFFF59E0B)),
            ),
            radius = r * 0.72f,
            center = center,
        )

        // 5-point star inside coin
        val star = Path()
        val outerR = r * 0.45f
        val innerR = r * 0.21f
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2 + i * PI / 5
            val px = center.x + (cos(angle) * rad).toFloat()
            val py = center.y + (sin(angle) * rad).toFloat()
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        drawPath(star, color = Color(0xFFFFFBEB))
    }
}

@Composable
fun TrophyIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val goldBrush = Brush.verticalGradient(
            listOf(Color(0xFFFFEA70), Color(0xFFF59E0B)),
        )

        // Handles
        drawArc(
            color = Color(0xFFF59E0B),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0xFFF59E0B),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.66f, h * 0.18f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round),
        )

        // Cup bowl
        val cup = Path().apply {
            moveTo(w * 0.22f, h * 0.12f)
            lineTo(w * 0.78f, h * 0.12f)
            cubicTo(w * 0.78f, h * 0.56f, w * 0.60f, h * 0.64f, w * 0.50f, h * 0.64f)
            cubicTo(w * 0.40f, h * 0.64f, w * 0.22f, h * 0.56f, w * 0.22f, h * 0.12f)
            close()
        }
        drawPath(cup, brush = goldBrush)
        drawPath(
            cup,
            color = Color(0xFFB45309),
            style = Stroke(width = w * 0.05f, join = StrokeJoin.Round),
        )

        // Shine stripe
        drawLine(
            color = Color(0x99FFFFFF),
            start = Offset(w * 0.34f, h * 0.20f),
            end = Offset(w * 0.36f, h * 0.46f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
        )

        // Stem & base
        drawRect(
            brush = goldBrush,
            topLeft = Offset(w * 0.43f, h * 0.62f),
            size = Size(w * 0.14f, h * 0.18f),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFB45309))),
            topLeft = Offset(w * 0.26f, h * 0.78f),
            size = Size(w * 0.48f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
    }
}

@Composable
fun CrownIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * 0.10f, h * 0.80f)
            lineTo(w * 0.06f, h * 0.26f)
            lineTo(w * 0.30f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.70f, h * 0.48f)
            lineTo(w * 0.94f, h * 0.26f)
            lineTo(w * 0.90f, h * 0.80f)
            close()
        }
        drawPath(
            crown,
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFEE7A), Color(0xFFFFB300)),
            ),
        )
        drawPath(
            crown,
            color = Color(0xFF92400E),
            style = Stroke(width = w * 0.055f, join = StrokeJoin.Round),
        )
        // Band
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.10f, h * 0.72f),
            size = Size(w * 0.80f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        // Ruby center jewel
        drawCircle(
            color = Color(0xFFEF4444),
            radius = w * 0.075f,
            center = Offset(w * 0.50f, h * 0.62f),
        )
        // Crown point pearls
        drawCircle(Color(0xFFFFFBEB), radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.12f))
        drawCircle(Color(0xFFFFFBEB), radius = w * 0.055f, center = Offset(w * 0.06f, h * 0.24f))
        drawCircle(Color(0xFFFFFBEB), radius = w * 0.055f, center = Offset(w * 0.94f, h * 0.24f))
    }
}

@Composable
fun HammerToolIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -34f, pivot = Offset(w * 0.5f, h * 0.55f)) {
            // Wooden handle
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFF9A3412)),
                ),
                topLeft = Offset(w * 0.43f, h * 0.36f),
                size = Size(w * 0.14f, h * 0.52f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            )
            // Gold mallet barrel
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFD84D), Color(0xFFF59E0B), Color(0xFFB45309)),
                ),
                topLeft = Offset(w * 0.20f, h * 0.18f),
                size = Size(w * 0.60f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            // Green rim caps
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))),
                topLeft = Offset(w * 0.16f, h * 0.15f),
                size = Size(w * 0.14f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))),
                topLeft = Offset(w * 0.70f, h * 0.15f),
                size = Size(w * 0.14f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            )
            // Highlight sheen
            drawRoundRect(
                color = Color(0x77FFFFFF),
                topLeft = Offset(w * 0.32f, h * 0.22f),
                size = Size(w * 0.36f, h * 0.06f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            )
        }
    }
}

@Composable
fun SwapToolIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Red upper-left block
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFF5A5A), Color(0xFFDC2626))),
            topLeft = Offset(w * 0.12f, h * 0.16f),
            size = Size(w * 0.42f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
        )
        // Blue lower-right block
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
            topLeft = Offset(w * 0.46f, h * 0.42f),
            size = Size(w * 0.42f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
        )
        // Twin white curved arrows
        val topArrow = Path().apply {
            moveTo(w * 0.62f, h * 0.22f)
            quadraticTo(w * 0.80f, h * 0.22f, w * 0.78f, h * 0.36f)
        }
        drawPath(
            topArrow,
            color = Color.White,
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
        )
        val topHead = Path().apply {
            moveTo(w * 0.68f, h * 0.30f)
            lineTo(w * 0.79f, h * 0.39f)
            lineTo(w * 0.88f, h * 0.28f)
        }
        drawPath(
            topHead,
            color = Color.White,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val botArrow = Path().apply {
            moveTo(w * 0.38f, h * 0.78f)
            quadraticTo(w * 0.20f, h * 0.78f, w * 0.22f, h * 0.64f)
        }
        drawPath(
            botArrow,
            color = Color.White,
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
        )
        val botHead = Path().apply {
            moveTo(w * 0.12f, h * 0.72f)
            lineTo(w * 0.21f, h * 0.61f)
            lineTo(w * 0.32f, h * 0.70f)
        }
        drawPath(
            botHead,
            color = Color.White,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun UndoToolIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val brush = Brush.linearGradient(
            listOf(Color(0xFFE879F9), Color(0xFF9333EA)),
        )
        val arcPath = Path().apply {
            moveTo(w * 0.24f, h * 0.44f)
            cubicTo(w * 0.44f, h * 0.16f, w * 0.82f, h * 0.26f, w * 0.80f, h * 0.60f)
            cubicTo(w * 0.78f, h * 0.78f, w * 0.56f, h * 0.84f, w * 0.38f, h * 0.78f)
        }
        drawPath(
            arcPath,
            brush = brush,
            style = Stroke(width = w * 0.14f, cap = StrokeCap.Round),
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.18f, h * 0.22f)
            lineTo(w * 0.20f, h * 0.50f)
            lineTo(w * 0.48f, h * 0.44f)
        }
        drawPath(
            arrowHead,
            brush = brush,
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(
            color = Color(0x88FFFFFF),
            radius = w * 0.055f,
            center = Offset(w * 0.58f, h * 0.30f),
        )
    }
}

@Composable
fun RestartToolIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Roof
        val roof = Path().apply {
            moveTo(w * 0.12f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.48f)
            close()
        }
        drawPath(
            roof,
            brush = Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C))),
        )
        drawPath(
            roof,
            color = Color(0xFF9A3412),
            style = Stroke(width = w * 0.045f, join = StrokeJoin.Round),
        )
        // House body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFF7ED), Color(0xFFFED7AA))),
            topLeft = Offset(w * 0.22f, h * 0.46f),
            size = Size(w * 0.56f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
        // Door
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
            topLeft = Offset(w * 0.41f, h * 0.60f),
            size = Size(w * 0.18f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
    }
}

@Composable
fun SoundIcon(enabled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tint = if (enabled) Color(0xFF25F2CE) else Color(0xFF948AB8)

        // Speaker cone
        val speaker = Path().apply {
            moveTo(w * 0.14f, h * 0.38f)
            lineTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.54f, h * 0.18f)
            lineTo(w * 0.54f, h * 0.82f)
            lineTo(w * 0.32f, h * 0.62f)
            lineTo(w * 0.14f, h * 0.62f)
            close()
        }
        drawPath(speaker, color = tint)

        if (enabled) {
            drawArc(
                color = tint,
                startAngle = -48f,
                sweepAngle = 96f,
                useCenter = false,
                topLeft = Offset(w * 0.48f, h * 0.30f),
                size = Size(w * 0.24f, h * 0.40f),
                style = Stroke(width = w * 0.09f, cap = StrokeCap.Round),
            )
            drawArc(
                color = tint.copy(alpha = 0.72f),
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(w * 0.52f, h * 0.16f),
                size = Size(w * 0.36f, h * 0.68f),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round),
            )
        } else {
            // Muted diagonal slash
            drawLine(
                color = Color(0xFFFF6B57),
                start = Offset(w * 0.64f, h * 0.34f),
                end = Offset(w * 0.88f, h * 0.66f),
                strokeWidth = w * 0.10f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFFFF6B57),
                start = Offset(w * 0.88f, h * 0.34f),
                end = Offset(w * 0.64f, h * 0.66f),
                strokeWidth = w * 0.10f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun HapticsIcon(enabled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tint = if (enabled) Color(0xFFFFD036) else Color(0xFF948AB8)

        // Phone body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.33f, h * 0.18f),
            size = Size(w * 0.34f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = w * 0.09f),
        )
        // Small screen bar
        drawRoundRect(
            color = tint.copy(alpha = 0.7f),
            topLeft = Offset(w * 0.43f, h * 0.66f),
            size = Size(w * 0.14f, h * 0.06f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        )

        if (enabled) {
            // Left & right vibration zig-waves
            val leftWave = Path().apply {
                moveTo(w * 0.20f, h * 0.28f)
                lineTo(w * 0.12f, h * 0.40f)
                lineTo(w * 0.20f, h * 0.50f)
                lineTo(w * 0.12f, h * 0.60f)
                lineTo(w * 0.20f, h * 0.72f)
            }
            drawPath(
                leftWave,
                color = tint,
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val rightWave = Path().apply {
                moveTo(w * 0.80f, h * 0.28f)
                lineTo(w * 0.88f, h * 0.40f)
                lineTo(w * 0.80f, h * 0.50f)
                lineTo(w * 0.88f, h * 0.60f)
                lineTo(w * 0.80f, h * 0.72f)
            }
            drawPath(
                rightWave,
                color = tint,
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        } else {
            drawLine(
                color = Color(0xFFFF6B57),
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = w * 0.095f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun StatsChartIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Three rising bars with jewel colors
        drawRoundRect(
            color = Color(0xFF25F2CE),
            topLeft = Offset(w * 0.12f, h * 0.50f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
        drawRoundRect(
            color = Color(0xFFFFD036),
            topLeft = Offset(w * 0.40f, h * 0.18f),
            size = Size(w * 0.20f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
        drawRoundRect(
            color = Color(0xFFEC4899),
            topLeft = Offset(w * 0.68f, h * 0.34f),
            size = Size(w * 0.20f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
    }
}
