package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.HammerEffect
import com.example.game.MergeBurst
import com.example.game.MergeCallout
import com.example.game.SlideTrail
import com.example.game.SwapEffect
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameColors
import com.example.ui.theme.tilePaletteFor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class StarDot(val xFrac: Float, val yFrac: Float, val radiusDp: Float, val phase: Float)

@Composable
fun CosmicBackdrop(modifier: Modifier = Modifier) {
    val stars = remember {
        listOf(
            StarDot(0.08f, 0.06f, 1.8f, 0.0f),
            StarDot(0.22f, 0.14f, 1.2f, 1.3f),
            StarDot(0.84f, 0.09f, 2.0f, 0.7f),
            StarDot(0.92f, 0.22f, 1.3f, 2.1f),
            StarDot(0.12f, 0.34f, 1.5f, 3.0f),
            StarDot(0.75f, 0.19f, 1.1f, 4.2f),
            StarDot(0.05f, 0.72f, 1.6f, 1.8f),
            StarDot(0.93f, 0.68f, 1.8f, 0.4f),
            StarDot(0.18f, 0.88f, 1.4f, 2.7f),
            StarDot(0.81f, 0.84f, 1.9f, 3.5f),
            StarDot(0.49f, 0.04f, 1.2f, 5.0f),
            StarDot(0.36f, 0.94f, 1.5f, 1.1f),
        )
    }
    val inf = rememberInfiniteTransition(label = "stars")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "starPulse",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawRect(
            brush = Brush.verticalGradient(
                listOf(GameColors.BgTop, GameColors.BgMid, GameColors.BgBottom),
            ),
        )
        // Soft ambient nebula glow behind top score and bottom board
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GameColors.NebulaGlow.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.20f),
                radius = size.width * 0.75f,
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.5f, size.height * 0.20f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF4C1D95).copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.72f),
                radius = size.width * 0.65f,
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.5f, size.height * 0.72f),
        )
        stars.forEach { star ->
            val twinkle = 0.35f + 0.65f * ((sin(pulse + star.phase) + 1f) / 2f)
            drawCircle(
                color = Color(0xFFE9E2FF).copy(alpha = twinkle * 0.7f),
                radius = star.radiusDp.dp.toPx(),
                center = Offset(size.width * star.xFrac, size.height * star.yFrac),
            )
        }
    }
}

@Composable
fun SlideTrailsCanvas(
    trails: List<SlideTrail>,
    cellSizePx: Float,
    gapPx: Float,
    boardPaddingPx: Float,
    modifier: Modifier = Modifier,
) {
    trails.forEach { trail ->
        androidx.compose.runtime.key(trail.id) {
            SlideTrailItem(trail, cellSizePx, gapPx, boardPaddingPx, modifier)
        }
    }
}

@Composable
private fun SlideTrailItem(
    trail: SlideTrail,
    cellSizePx: Float,
    gapPx: Float,
    boardPaddingPx: Float,
    modifier: Modifier,
) {
    val alphaAnim = remember(trail.id) { Animatable(0.85f) }
    LaunchedEffect(trail.id) {
        alphaAnim.animateTo(0f, animationSpec = tween(250, easing = FastOutLinearInEasing))
    }
    val palette = tilePaletteFor(trail.value)
    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = alphaAnim.value
        if (alpha <= 0.01f || cellSizePx <= 0f) return@Canvas
        val step = cellSizePx + gapPx
        val fx = boardPaddingPx + trail.from.x * step
        val fy = boardPaddingPx + trail.from.y * step
        val tx = boardPaddingPx + trail.to.x * step
        val ty = boardPaddingPx + trail.to.y * step

        val minX = minOf(fx, tx)
        val maxX = maxOf(fx, tx) + cellSizePx
        val minY = minOf(fy, ty)
        val maxY = maxOf(fy, ty) + cellSizePx

        val brush = when {
            tx > fx -> Brush.horizontalGradient(
                listOf(Color.Transparent, palette.glowColor.copy(alpha = alpha * 0.75f)),
                startX = minX,
                endX = maxX,
            )
            tx < fx -> Brush.horizontalGradient(
                listOf(palette.glowColor.copy(alpha = alpha * 0.75f), Color.Transparent),
                startX = minX,
                endX = maxX,
            )
            ty > fy -> Brush.verticalGradient(
                listOf(Color.Transparent, palette.glowColor.copy(alpha = alpha * 0.75f)),
                startY = minY,
                endY = maxY,
            )
            else -> Brush.verticalGradient(
                listOf(palette.glowColor.copy(alpha = alpha * 0.75f), Color.Transparent),
                startY = minY,
                endY = maxY,
            )
        }

        drawRoundRect(
            brush = brush,
            topLeft = Offset(minX, minY),
            size = Size(maxX - minX, maxY - minY),
            cornerRadius = CornerRadius(cellSizePx * 0.18f, cellSizePx * 0.18f),
        )
    }
}

@Composable
fun MergeBurstsCanvas(
    bursts: List<MergeBurst>,
    cellSizePx: Float,
    gapPx: Float,
    boardPaddingPx: Float,
    modifier: Modifier = Modifier,
) {
    bursts.forEach { burst ->
        androidx.compose.runtime.key(burst.id) {
            SingleMergeBurst(burst, cellSizePx, gapPx, boardPaddingPx, modifier)
        }
    }
}

@Composable
private fun SingleMergeBurst(
    burst: MergeBurst,
    cellSizePx: Float,
    gapPx: Float,
    boardPaddingPx: Float,
    modifier: Modifier,
) {
    val progress = remember(burst.id) { Animatable(0f) }
    LaunchedEffect(burst.id) {
        progress.animateTo(1f, animationSpec = tween(580, easing = FastOutSlowInEasing))
    }
    val palette = tilePaletteFor(burst.newValue)
    val density = LocalDensity.current
    val step = cellSizePx + gapPx
    val cx = boardPaddingPx + burst.position.x * step + cellSizePx / 2f
    val cy = boardPaddingPx + burst.position.y * step + cellSizePx / 2f

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        if (p >= 1f || cellSizePx <= 0f) return@Canvas
        val inv = 1f - p

        // Expanding radial shockwave ring
        val ringR = cellSizePx * (0.45f + p * 0.95f)
        drawCircle(
            color = palette.glowColor.copy(alpha = inv * 0.8f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = (cellSizePx * 0.10f * inv).coerceAtLeast(1f)),
        )

        // Warm golden flash halo
        if (p < 0.45f) {
            val flashAlpha = (1f - p / 0.45f) * 0.65f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = flashAlpha), palette.glowColor.copy(alpha = flashAlpha * 0.6f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cellSizePx * 0.95f,
                ),
                radius = cellSizePx * 0.95f,
                center = Offset(cx, cy),
            )
        }

        // 8 flying confetti shards & 4-point sparkles
        val shardColors = listOf(Color(0xFFFFEE58), Color.White, palette.topColor, GameColors.MergeCyan)
        for (i in 0 until 10) {
            val angle = (i * (2 * PI / 10)).toFloat() + (burst.id % 5) * 0.25f
            val dist = cellSizePx * (0.25f + p * (0.85f + (i % 3) * 0.25f))
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist - (p * p * 18f)
            val color = shardColors[i % shardColors.size].copy(alpha = inv)
            if (i % 2 == 0) {
                drawSparkleStar(Offset(px, py), cellSizePx * (0.14f * inv + 0.03f), color)
            } else {
                rotate(degrees = p * 240f + i * 35f, pivot = Offset(px, py)) {
                    val s = cellSizePx * (0.10f * inv + 0.03f)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(px - s, py - s * 0.65f),
                        size = Size(s * 2f, s * 1.3f),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                }
            }
        }
    }

    // Floating "+points" popup rising from merged tile
    val floatY = with(density) { (cy - cellSizePx * 0.35f - progress.value * cellSizePx * 0.85f).roundToInt() }
    val floatX = with(density) { (cx - 48.dp.toPx()).roundToInt() }
    Box(modifier = modifier.fillMaxSize()) {
        Text(
            text = "+${burst.pointsEarned}",
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White,
            ),
            modifier = Modifier
                .width(96.dp)
                .offset { IntOffset(floatX, floatY) }
                .graphicsLayer {
                    val s = if (progress.value < 0.2f) 0.7f + progress.value * 2.2f else 1.14f - (progress.value - 0.2f) * 0.2f
                    scaleX = s
                    scaleY = s
                    alpha = (1f - progress.value).coerceIn(0f, 1f)
                },
        )
    }
}

@Composable
fun MergeCalloutBanner(
    callout: MergeCallout?,
    modifier: Modifier = Modifier,
) {
    if (callout == null) return
    val scale = remember(callout.id) { Animatable(0.3f) }
    val alpha = remember(callout.id) { Animatable(1f) }
    LaunchedEffect(callout.id) {
        scale.animateTo(
            targetValue = 1.08f,
            animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        )
        scale.animateTo(1.0f, animationSpec = tween(140))
    }
    LaunchedEffect(callout.id) {
        kotlinx.coroutines.delay(430L)
        alpha.animateTo(0f, animationSpec = tween(300, easing = FastOutLinearInEasing))
    }

    val calloutFontSize = when {
        callout.text.length >= 10 -> 30.sp
        callout.text.length >= 7 -> 35.sp
        else -> 42.sp
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = if (callout.isCombo) -8f else -6f
                this.alpha = alpha.value
            },
        contentAlignment = Alignment.Center,
    ) {
        // Dark crisp comic outline
        Text(
            text = callout.text,
            maxLines = 1,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = calloutFontSize,
                color = Color(0xFF140C2E),
                drawStyle = Stroke(width = 16f, join = StrokeJoin.Round),
            ),
        )
        // Bright white rim
        Text(
            text = callout.text,
            maxLines = 1,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = calloutFontSize,
                color = Color.White,
                drawStyle = Stroke(width = 7f, join = StrokeJoin.Round),
            ),
        )
        // Vivid mint-cyan / gold gradient fill
        Text(
            text = callout.text,
            maxLines = 1,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = calloutFontSize,
                brush = Brush.verticalGradient(
                    if (callout.isCombo) {
                        listOf(Color(0xFFFFF176), Color(0xFFFF9800))
                    } else {
                        listOf(Color(0xFF6EFFEA), GameColors.MergeCyan, GameColors.MergeCyanDark)
                    },
                ),
            ),
        )
    }
}

@Composable
fun HammerSmashOverlay(
    effect: HammerEffect?,
    cellSizePx: Float,
    gapPx: Float,
    boardPaddingPx: Float,
    boardSizePx: Float,
    modifier: Modifier = Modifier,
) {
    if (effect == null) return
    val swing = remember(effect.id) { Animatable(0f) }
    val shatter = remember(effect.id) { Animatable(0f) }

    LaunchedEffect(effect.id) {
        swing.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        shatter.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    }

    val palette = tilePaletteFor(effect.tileValue)
    val step = cellSizePx + gapPx
    val tx = boardPaddingPx + effect.target.x * step + cellSizePx / 2f
    val ty = boardPaddingPx + effect.target.y * step + cellSizePx / 2f

    Canvas(modifier = modifier.fillMaxSize()) {
        if (cellSizePx <= 0f || boardSizePx <= 0f) return@Canvas
        val startX = boardSizePx * 0.16f
        val startY = boardSizePx * 1.12f
        val p = swing.value

        if (shatter.value < 0.7f) {
            // Curved swoosh trail from dock to target block
            val ctrlX = (startX + tx) * 0.5f - boardSizePx * 0.16f
            val ctrlY = minOf(startY, ty) - boardSizePx * 0.10f
            val curX = (1 - p) * (1 - p) * startX + 2 * (1 - p) * p * ctrlX + p * p * tx
            val curY = (1 - p) * (1 - p) * startY + 2 * (1 - p) * p * ctrlY + p * p * ty

            val trailAlpha = (1f - shatter.value * 1.4f).coerceIn(0f, 0.5f)
            val swoosh = Path().apply {
                moveTo(startX, startY)
                quadraticTo(ctrlX, ctrlY, curX, curY)
            }
            drawPath(
                swoosh,
                color = Color.White.copy(alpha = trailAlpha),
                style = Stroke(width = cellSizePx * 0.35f * (0.4f + 0.6f * p), cap = StrokeCap.Round),
            )

            // Draw green-and-gold mallet rotating into strike!
            val malletScale = 0.9f + 0.55f * sin(p * PI).toFloat()
            val malletSize = cellSizePx * 1.15f * malletScale
            val malletAngle = if (!effect.impacted) -75f + p * 105f else 30f + shatter.value * 25f
            val malletAlpha = (1f - shatter.value * 1.5f).coerceIn(0f, 1f)

            rotate(degrees = malletAngle, pivot = Offset(curX, curY)) {
                val half = malletSize / 2f
                // Handle
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFF9A3412)),
                    ),
                    topLeft = Offset(curX - half * 0.18f, curY - half * 0.15f),
                    size = Size(half * 0.36f, half * 1.15f),
                    cornerRadius = CornerRadius(half * 0.14f, half * 0.14f),
                    alpha = malletAlpha,
                )
                // Gold barrel
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFD84D), Color(0xFFF59E0B))),
                    topLeft = Offset(curX - half * 0.68f, curY - half * 0.72f),
                    size = Size(half * 1.36f, half * 0.66f),
                    cornerRadius = CornerRadius(half * 0.18f, half * 0.18f),
                    alpha = malletAlpha,
                )
                // Green rim caps
                drawRoundRect(
                    color = Color(0xFF22C55E),
                    topLeft = Offset(curX - half * 0.78f, curY - half * 0.78f),
                    size = Size(half * 0.28f, half * 0.78f),
                    cornerRadius = CornerRadius(half * 0.14f, half * 0.14f),
                    alpha = malletAlpha,
                )
                drawRoundRect(
                    color = Color(0xFF22C55E),
                    topLeft = Offset(curX + half * 0.50f, curY - half * 0.78f),
                    size = Size(half * 0.28f, half * 0.78f),
                    cornerRadius = CornerRadius(half * 0.14f, half * 0.14f),
                    alpha = malletAlpha,
                )
            }
        }

        // Shatter block debris flying outward after impact!
        if (effect.impacted && shatter.value < 1f) {
            val sp = shatter.value
            val inv = 1f - sp
            drawCircle(
                color = Color.White.copy(alpha = inv * 0.7f),
                radius = cellSizePx * (0.3f + sp * 0.9f),
                center = Offset(tx, ty),
                style = Stroke(width = (cellSizePx * 0.12f * inv).coerceAtLeast(1f)),
            )
            for (i in 0 until 12) {
                val angle = (i * (2 * PI / 12)).toFloat() + 0.15f
                val dist = cellSizePx * (0.15f + sp * (0.95f + (i % 3) * 0.3f))
                val fx = tx + cos(angle) * dist
                val fy = ty + sin(angle) * dist + sp * sp * cellSizePx * 0.6f
                val shardSize = cellSizePx * (0.18f * inv + 0.04f)
                rotate(degrees = sp * 300f + i * 28f, pivot = Offset(fx, fy)) {
                    drawRoundRect(
                        color = if (i % 3 == 0) palette.topColor.copy(alpha = inv) else palette.bottomColor.copy(alpha = inv),
                        topLeft = Offset(fx - shardSize / 2f, fy - shardSize / 2f),
                        size = Size(shardSize, shardSize),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }
        }
    }
}

@Composable
fun SwapArcsOverlay(
    effect: SwapEffect?,
    cellSizePx: Float,
    gapPx: Float,
    boardPaddingPx: Float,
    modifier: Modifier = Modifier,
) {
    if (effect == null) return
    val progress = remember(effect.id) { Animatable(0f) }
    LaunchedEffect(effect.id) {
        progress.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }
    val step = cellSizePx + gapPx
    val x1 = boardPaddingPx + effect.first.x * step + cellSizePx / 2f
    val y1 = boardPaddingPx + effect.first.y * step + cellSizePx / 2f
    val x2 = boardPaddingPx + effect.second.x * step + cellSizePx / 2f
    val y2 = boardPaddingPx + effect.second.y * step + cellSizePx / 2f

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
        if (alpha <= 0.02f || cellSizePx <= 0f) return@Canvas

        val midX = (x1 + x2) / 2f
        val midY = (y1 + y2) / 2f
        val dx = x2 - x1
        val dy = y2 - y1
        val dist = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val nx = -dy / dist
        val ny = dx / dist
        val arch = minOf(dist * 0.42f, cellSizePx * 1.15f)

        val arcColor = Color.White.copy(alpha = alpha * 0.92f)
        val strokeW = (cellSizePx * 0.11f).coerceAtLeast(4f)

        // Upper curved swap arrow (first -> second)
        val path1 = Path().apply {
            moveTo(x1, y1)
            quadraticTo(midX + nx * arch, midY + ny * arch, x2, y2)
        }
        drawPath(path1, color = arcColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        drawArrowHead(
            tip = Offset(x2, y2),
            angleRad = atan2(y2 - (midY + ny * arch), x2 - (midX + nx * arch)),
            sizePx = strokeW * 2.2f,
            color = arcColor,
        )

        // Lower curved swap arrow (second -> first)
        val path2 = Path().apply {
            moveTo(x2, y2)
            quadraticTo(midX - nx * arch, midY - ny * arch, x1, y1)
        }
        drawPath(path2, color = arcColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        drawArrowHead(
            tip = Offset(x1, y1),
            angleRad = atan2(y1 - (midY - ny * arch), x1 - (midX - nx * arch)),
            sizePx = strokeW * 2.2f,
            color = arcColor,
        )
    }
}

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawArrowHead(
    tip: Offset,
    angleRad: Float,
    sizePx: Float,
    color: Color,
) {
    val p1 = Offset(
        tip.x - sizePx * cos(angleRad - 0.55f),
        tip.y - sizePx * sin(angleRad - 0.55f),
    )
    val p2 = Offset(
        tip.x - sizePx * cos(angleRad + 0.55f),
        tip.y - sizePx * sin(angleRad + 0.55f),
    )
    val head = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(tip.x, tip.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(head, color = color)
}
