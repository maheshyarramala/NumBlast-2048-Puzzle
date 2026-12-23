package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ActiveTool
import com.example.game.BoardSizeOption
import com.example.game.GameConstants
import com.example.game.GridPos
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameColors
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun TopGameHud(
    coins: Int,
    score: Int,
    bestScore: Int,
    scoreBumpToken: Long,
    onBestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scoreScale = remember { Animatable(1f) }
    LaunchedEffect(scoreBumpToken) {
        if (scoreBumpToken == 0L) return@LaunchedEffect
        scoreScale.snapTo(1.26f)
        scoreScale.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 420f))
    }

    val coinsCd = stringResource(R.string.cd_coins_badge)
    val bestCd = stringResource(R.string.cd_best_badge)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Coins Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GameColors.HudPillBg)
                .border(1.5.dp, GameColors.HudPillBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .semantics { contentDescription = coinsCd }
                .testTag("coins_pill"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinIcon(modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color.White,
                maxLines = 1,
            )
        }

        // Center Score Readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = scoreScale.value
                scaleY = scoreScale.value
            },
        ) {
            Text(
                text = score.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.testTag("score_value"),
            )
        }

        // Best Score Trophy Pill (opens Stats & Audio)
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .background(GameColors.HudPillBg)
                .border(1.5.dp, GameColors.HudPillBorder, RoundedCornerShape(50))
                .clickable(onClick = onBestClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .semantics { contentDescription = bestCd }
                .testTag("best_pill"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = bestScore.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color.White,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(6.dp))
            TrophyIcon(modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun GameQuickControlsRow(
    moves: Int,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val soundCd = stringResource(if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off)
    val hapticsCd = stringResource(if (hapticsEnabled) R.string.cd_haptics_on else R.string.cd_haptics_off)
    val statsCd = stringResource(R.string.cd_open_stats)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Live move count pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GameColors.HudPillBg)
                .border(1.dp, GameColors.HudPillBorder, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("moves_counter_pill"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.label_moves_count, moves),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = GameColors.TextSecondary,
                maxLines = 1,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickControlIconButton(
                active = soundEnabled,
                contentDesc = soundCd,
                testTag = "quick_mute_button",
                onClick = onToggleSound,
            ) {
                SoundIcon(enabled = soundEnabled, modifier = Modifier.size(20.dp))
            }

            QuickControlIconButton(
                active = hapticsEnabled,
                contentDesc = hapticsCd,
                testTag = "quick_haptics_button",
                onClick = onToggleHaptics,
            ) {
                HapticsIcon(enabled = hapticsEnabled, modifier = Modifier.size(20.dp))
            }

            QuickControlIconButton(
                active = true,
                contentDesc = statsCd,
                testTag = "open_stats_button",
                onClick = onOpenStats,
            ) {
                StatsChartIcon(modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun QuickControlIconButton(
    active: Boolean,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(CircleShape)
            .background(GameColors.HudPillBg)
            .border(
                width = 1.5.dp,
                color = if (active) GameColors.HudPillBorder else GameColors.EmptyCellBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

@Composable
fun BoardSizeSelector(
    selectedSize: BoardSizeOption,
    onSelectSize: (BoardSizeOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(GameColors.HudPillBg)
            .border(1.5.dp, GameColors.HudPillBorder, RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoardSizeOption.entries.forEach { option ->
            val isSelected = option == selectedSize
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) GameColors.CoinGold else Color.Transparent,
                    )
                    .clickable(enabled = !isSelected) { onSelectSize(option) }
                    .padding(vertical = 8.dp)
                    .testTag("board_size_${option.dimension}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isSelected) Color(0xFF332000) else GameColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ActiveToolBanner(
    activeTool: ActiveTool,
    swapSelection: GridPos?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = activeTool != ActiveTool.NONE,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        val (title, hint) = when (activeTool) {
            ActiveTool.HAMMER -> stringResource(R.string.tool_hammer) to stringResource(R.string.tool_hammer_hint)
            ActiveTool.SWAP -> stringResource(R.string.tool_swap) to stringResource(
                if (swapSelection == null) R.string.tool_swap_hint else R.string.tool_swap_second,
            )
            ActiveTool.NONE -> "" to ""
        }

        Surface(
            color = GameColors.HudPillBg,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, GameColors.MergeCyan.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (activeTool == ActiveTool.HAMMER) {
                        HammerToolIcon(modifier = Modifier.size(32.dp))
                    } else {
                        SwapToolIcon(modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                        )
                        Text(
                            text = hint,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = GameColors.TextSecondary,
                        )
                    }
                }
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_tool_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = GameColors.MergeCyan,
                    )
                }
            }
        }
    }
}

@Composable
fun BottomPowerUpDock(
    coins: Int,
    activeTool: ActiveTool,
    canUndo: Boolean,
    undoCount: Int,
    isAnimatingTool: Boolean,
    onHammerClick: () -> Unit,
    onSwapClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRestartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(50), ambientColor = Color.Black)
            .clip(RoundedCornerShape(50))
            .background(GameColors.DockBg)
            .border(3.5.dp, GameColors.DockBorderOuter, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockToolButton(
            label = stringResource(R.string.tool_hammer),
            cost = GameConstants.HAMMER_COST,
            isActive = activeTool == ActiveTool.HAMMER,
            enabled = !isAnimatingTool,
            affordable = coins >= GameConstants.HAMMER_COST,
            testTag = "tool_hammer_button",
            onClick = onHammerClick,
        ) {
            HammerToolIcon(modifier = Modifier.size(34.dp))
        }

        DockToolButton(
            label = stringResource(R.string.tool_swap),
            cost = GameConstants.SWAP_COST,
            isActive = activeTool == ActiveTool.SWAP,
            enabled = !isAnimatingTool,
            affordable = coins >= GameConstants.SWAP_COST,
            testTag = "tool_swap_button",
            onClick = onSwapClick,
        ) {
            SwapToolIcon(modifier = Modifier.size(34.dp))
        }

        DockToolButton(
            label = stringResource(R.string.tool_undo),
            cost = GameConstants.UNDO_COST,
            isActive = false,
            enabled = !isAnimatingTool && canUndo,
            affordable = coins >= GameConstants.UNDO_COST && canUndo,
            badgeCount = undoCount,
            testTag = "tool_undo_button",
            onClick = onUndoClick,
        ) {
            UndoToolIcon(modifier = Modifier.size(32.dp))
        }

        DockToolButton(
            label = stringResource(R.string.tool_restart),
            cost = null,
            isActive = false,
            enabled = !isAnimatingTool,
            affordable = true,
            testTag = "tool_restart_button",
            onClick = onRestartClick,
        ) {
            RestartToolIcon(modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun DockToolButton(
    label: String,
    cost: Int?,
    isActive: Boolean,
    enabled: Boolean,
    affordable: Boolean,
    testTag: String,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    icon: @Composable () -> Unit,
) {
    val bgColor = when {
        isActive -> GameColors.DockSlotActive
        else -> GameColors.DockSlotBg
    }
    val borderColor = when {
        isActive -> GameColors.DockBorderOuter
        else -> GameColors.DockBorderInner.copy(alpha = 0.7f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag)
            .graphicsLayer { alpha = if (affordable || isActive) 1f else 0.55f },
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .border(if (isActive) 3.dp else 1.5.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF7E22CE))
                        .border(1.5.dp, GameColors.DockBg, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .testTag("undo_count_badge"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        if (cost != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoinIcon(modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = cost.toString(),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF5D3A1A),
                    maxLines = 1,
                )
            }
        } else {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color(0xFF5D3A1A),
                maxLines = 1,
            )
        }
    }
}
