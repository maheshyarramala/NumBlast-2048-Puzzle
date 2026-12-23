package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.ActiveTool
import com.example.game.GameConstants
import com.example.game.GameStatus
import com.example.game.GameUiState
import com.example.game.GridPos
import com.example.game.MoveDirection
import com.example.game.Tile
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.tilePaletteFor
import kotlin.math.abs

@Composable
fun GameBoard(
    uiState: GameUiState,
    onMove: (MoveDirection) -> Unit,
    onTileTap: (GridPos) -> Unit,
    onPlayAgain: () -> Unit,
    onContinueAfterWin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardCd = stringResource(R.string.cd_game_board)
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(uiState.shakeToken) {
        if (uiState.shakeToken == 0L) return@LaunchedEffect
        val offsets = listOf(10f, -9f, 7f, -5f, 3f, 0f)
        offsets.forEach { target ->
            shakeX.animateTo(target, tween(durationMillis = 36))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = shakeX.value },
        contentAlignment = Alignment.Center,
    ) {
        val boardSize = minOf(maxWidth, maxHeight)
        if (boardSize <= 24.dp) return@BoxWithConstraints
        val gridCount = uiState.boardState.size.coerceAtLeast(1)
        val boardPadding = when {
            gridCount >= 6 -> 6.dp
            gridCount == 5 -> 7.dp
            else -> 8.dp
        }
        val cellGap = when {
            gridCount >= 6 -> 5.dp
            gridCount == 5 -> 6.dp
            else -> 8.dp
        }
        val cellCornerRadius = when {
            gridCount >= 6 -> 8.dp
            gridCount == 5 -> 10.dp
            else -> 12.dp
        }
        val cellSize = ((boardSize - boardPadding * 2 - cellGap * (gridCount - 1)) / gridCount)
            .coerceAtLeast(12.dp)

        val density = LocalDensity.current
        val cellSizePx = with(density) { cellSize.toPx() }
        val gapPx = with(density) { cellGap.toPx() }
        val boardPaddingPx = with(density) { boardPadding.toPx() }
        val boardSizePx = with(density) { boardSize.toPx() }

        val highestTileId = remember(uiState.boardState) { uiState.highestTileId }

        Box(
            modifier = Modifier
                .size(boardSize)
                .testTag("game_board")
                .semantics { contentDescription = boardCd },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black, spotColor = Color(0xFF4C1D95))
                    .clip(RoundedCornerShape(20.dp))
                    .background(GameColors.BoardFrame)
                    .border(2.dp, GameColors.BoardBorder, RoundedCornerShape(20.dp))
                    .pointerInput(uiState.activeTool, uiState.isAnimatingTool, gridCount, cellSizePx, gapPx, boardPaddingPx) {
                        if (uiState.activeTool != ActiveTool.NONE) {
                            detectTapGestures { offset ->
                                if (offset.x < boardPaddingPx || offset.y < boardPaddingPx) return@detectTapGestures
                                val col = ((offset.x - boardPaddingPx) / (cellSizePx + gapPx)).toInt()
                                val row = ((offset.y - boardPaddingPx) / (cellSizePx + gapPx)).toInt()
                                if (col in 0 until gridCount && row in 0 until gridCount) {
                                    onTileTap(GridPos(col, row))
                                }
                            }
                        }
                    }
                .pointerInput(uiState.activeTool, uiState.isAnimatingTool, uiState.boardState.status) {
                    if (uiState.activeTool != ActiveTool.NONE) return@pointerInput
                    var totalDx = 0f
                    var totalDy = 0f
                    var dispatched = false
                    val swipeThresholdPx = with(density) { 28.dp.toPx() }
                    detectDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            totalDy = 0f
                            dispatched = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (dispatched) return@detectDragGestures
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            if (abs(totalDx) >= swipeThresholdPx || abs(totalDy) >= swipeThresholdPx) {
                                dispatched = true
                                val dir = if (abs(totalDx) > abs(totalDy)) {
                                    if (totalDx > 0f) MoveDirection.RIGHT else MoveDirection.LEFT
                                } else {
                                    if (totalDy > 0f) MoveDirection.DOWN else MoveDirection.UP
                                }
                                onMove(dir)
                            }
                        },
                    )
                },
        ) {
            // Static dark 4x4 grid slots
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(boardPadding),
                verticalArrangement = Arrangement.spacedBy(cellGap),
            ) {
                repeat(gridCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(cellGap),
                    ) {
                        repeat(gridCount) {
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(cellCornerRadius))
                                    .background(GameColors.EmptyCell)
                                    .border(1.dp, GameColors.EmptyCellBorder, RoundedCornerShape(cellCornerRadius)),
                            )
                        }
                    }
                }
            }

            // Translucent slide trails behind moving tiles
            SlideTrailsCanvas(
                trails = uiState.slideTrails,
                cellSizePx = cellSizePx,
                gapPx = gapPx,
                boardPaddingPx = boardPaddingPx,
            )

            // Active animated jewel tiles
            uiState.visibleTiles.forEach { tile ->
                key(tile.id) {
                    val isSelectedForSwap = uiState.swapSelection == tile.position
                    val isToolSelectable = uiState.activeTool != ActiveTool.NONE
                    val showCrown = tile.id == highestTileId
                    AnimatedJewelTile(
                        tile = tile,
                        cellSize = cellSize,
                        cellGap = cellGap,
                        boardPadding = boardPadding,
                        isSelected = isSelectedForSwap,
                        isToolTargetable = isToolSelectable,
                        showCrown = showCrown,
                    )
                }
            }

            // Merge starburst particles & floating +score popups
            MergeBurstsCanvas(
                bursts = uiState.mergeBursts,
                cellSizePx = cellSizePx,
                gapPx = gapPx,
                boardPaddingPx = boardPaddingPx,
            )

            // Win / Lose splash overlay
            val showWon = uiState.boardState.status == GameStatus.WON && !uiState.hasContinuedAfterWin
            val showLost = uiState.boardState.status == GameStatus.LOST
            AnimatedVisibility(
                visible = showWon || showLost,
                enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.9f),
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(30f),
            ) {
                SplashOverlay(
                    isWin = showWon,
                    score = uiState.boardState.score,
                    onPlayAgain = onPlayAgain,
                    onContinue = onContinueAfterWin,
                )
            }
        }

        // Unclipped overlays so flying hammer, swap arcs, and MERGE! banner breathe over board edges
        SwapArcsOverlay(
            effect = uiState.swapEffect,
            cellSizePx = cellSizePx,
            gapPx = gapPx,
            boardPaddingPx = boardPaddingPx,
            modifier = Modifier.zIndex(18f),
        )

        HammerSmashOverlay(
            effect = uiState.hammerEffect,
            cellSizePx = cellSizePx,
            gapPx = gapPx,
            boardPaddingPx = boardPaddingPx,
            boardSizePx = boardSizePx,
            modifier = Modifier.zIndex(19f),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
                .zIndex(22f),
            contentAlignment = Alignment.Center,
        ) {
            MergeCalloutBanner(callout = uiState.mergeCallout)
        }
        }
    }
}

@Composable
private fun AnimatedJewelTile(
    tile: Tile,
    cellSize: Dp,
    cellGap: Dp,
    boardPadding: Dp,
    isSelected: Boolean,
    isToolTargetable: Boolean,
    showCrown: Boolean,
) {
    val targetX = boardPadding + (cellSize + cellGap) * tile.position.x
    val targetY = boardPadding + (cellSize + cellGap) * tile.position.y

    val animX by animateDpAsState(
        targetValue = targetX,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tileX",
    )
    val animY by animateDpAsState(
        targetValue = targetY,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tileY",
    )

    val scaleAnim = remember { Animatable(if (tile.isNew) 0.25f else 1f) }
    var previousValue by remember { mutableIntStateOf(tile.value) }
    LaunchedEffect(tile.isNew) {
        if (tile.isNew) {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
            )
        }
    }
    LaunchedEffect(tile.value) {
        if (tile.value != previousValue) {
            previousValue = tile.value
            scaleAnim.snapTo(1.22f)
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = 460f),
            )
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "selectPulse")
    val toolPulse by pulseInf.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSelected) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "toolPulse",
    )

    val palette = tilePaletteFor(tile.value)
    val fontSizeSp = when {
        tile.value < 100 -> (cellSize.value * 0.44f).coerceIn(16f, 40f)
        tile.value < 1000 -> (cellSize.value * 0.35f).coerceIn(13f, 32f)
        else -> (cellSize.value * 0.28f).coerceIn(11f, 25f)
    }.sp
    val crownCd = stringResource(R.string.cd_crown)

    Box(
        modifier = Modifier
            .offset { IntOffset(animX.roundToPx(), animY.roundToPx()) }
            .size(cellSize)
            .zIndex(if (isSelected) 12f else tile.value.toFloat() / 10f)
            .graphicsLayer {
                val s = scaleAnim.value * toolPulse
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        // Glossy rounded 3D jewel block drawn on Canvas for crisp bevel + inner highlight
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cr = CornerRadius(w * 0.16f, w * 0.16f)

            // Bottom bevel depth lip
            drawRoundRect(
                color = palette.bevelColor,
                topLeft = Offset(0f, h * 0.06f),
                size = Size(w, h * 0.94f),
                cornerRadius = cr,
            )
            // Main vivid glossy body
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(palette.topColor, palette.bottomColor)),
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 0.93f),
                cornerRadius = cr,
            )
            // Top crisp specular sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.42f,
                ),
                topLeft = Offset(w * 0.05f, h * 0.04f),
                size = Size(w * 0.90f, h * 0.38f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            )
            // Soft outer glow for high-value tiles (128+)
            if (tile.value >= 128) {
                drawRoundRect(
                    color = palette.glowColor.copy(alpha = 0.48f),
                    topLeft = Offset(-2f, -2f),
                    size = Size(w + 4f, h + 4f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = Stroke(width = 4f),
                )
            }
            // Dashed glowing selection border in Hammer / Swap modes
            if (isSelected || isToolTargetable) {
                val strokeColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.42f)
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(-3f, -3f),
                    size = Size(w + 6f, h + 6f),
                    cornerRadius = CornerRadius(w * 0.19f, w * 0.19f),
                    style = Stroke(
                        width = if (isSelected) 5.5f else 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                    ),
                )
            }
        }

        // Bold crisp white numeral
        Text(
            text = tile.value.toString(),
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp,
            color = palette.textColor,
            maxLines = 1,
            modifier = Modifier.offset(y = (-2).dp),
        )

        // Floating Golden Crown perched on top of the highest tile!
        if (showCrown) {
            CrownIcon(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-cellSize * 0.22f))
                    .size(cellSize * 0.44f)
                    .semantics { contentDescription = crownCd },
            )
        }
    }
}

@Composable
private fun SplashOverlay(
    isWin: Boolean,
    score: Int,
    onPlayAgain: () -> Unit,
    onContinue: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isWin) GameColors.WinOverlay else GameColors.LostOverlay),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            if (isWin) {
                CrownIcon(modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = stringResource(if (isWin) R.string.status_won_heading else R.string.status_lost_heading),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${stringResource(R.string.score_label)}: $score",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFFFFF5D1),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isWin) {
                    OutlinedButton(
                        onClick = onContinue,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("continue_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_continue),
                            color = Color.White,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GameColors.CoinGold,
                        contentColor = Color(0xFF332000),
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("play_again_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_play_again),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }
}
