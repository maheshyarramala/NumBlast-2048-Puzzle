package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.game.BoardSizeOption
import com.example.game.BoardStats
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.tilePaletteFor

@Composable
fun StatsAndAudioDialog(
    initialSize: BoardSizeOption,
    allStats: Map<BoardSizeOption, BoardStats>,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedSize by remember(initialSize) { mutableStateOf(initialSize) }
    val stats = allStats[selectedSize] ?: BoardStats()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF241B4B), GameColors.BoardFrame),
                    ),
                )
                .border(2.dp, GameColors.BoardBorder, RoundedCornerShape(26.dp))
                .padding(20.dp)
                .testTag("stats_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                StatsChartIcon(modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.stats_dialog_title),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Board size tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(GameColors.HudPillBg)
                    .border(1.5.dp, GameColors.HudPillBorder, RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BoardSizeOption.entries.forEach { option ->
                    val isSelected = option == selectedSize
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) GameColors.MergeCyan else Color.Transparent)
                            .clickable { selectedSize = option }
                            .padding(vertical = 8.dp)
                            .testTag("stats_size_tab_${option.dimension}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isSelected) Color(0xFF0A1D1B) else GameColors.TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2x2 stats cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatMetricCard(
                    label = stringResource(R.string.stats_best_score),
                    value = stats.bestScore.toString(),
                    accent = GameColors.CoinGold,
                    modifier = Modifier.weight(1f),
                )
                HighestTileCard(
                    label = stringResource(R.string.stats_highest_tile),
                    tileValue = stats.highestTile,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatMetricCard(
                    label = stringResource(R.string.stats_games_played),
                    value = stats.gamesPlayed.toString(),
                    accent = GameColors.MergeCyan,
                    modifier = Modifier.weight(1f),
                )
                StatMetricCard(
                    label = stringResource(R.string.stats_total_moves),
                    value = stats.totalMoves.toString(),
                    subtitle = stringResource(R.string.stats_current_moves, stats.currentMoves),
                    accent = Color.White,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sound & Haptics toggle rows
            ToggleSettingRow(
                title = stringResource(R.string.setting_sound_title),
                description = stringResource(R.string.setting_sound_desc),
                checked = soundEnabled,
                testTag = "stats_sound_switch",
                onToggle = onToggleSound,
                icon = { SoundIcon(enabled = soundEnabled, modifier = Modifier.size(22.dp)) },
            )

            Spacer(modifier = Modifier.height(8.dp))

            ToggleSettingRow(
                title = stringResource(R.string.setting_haptics_title),
                description = stringResource(R.string.setting_haptics_desc),
                checked = hapticsEnabled,
                testTag = "stats_haptics_switch",
                onToggle = onToggleHaptics,
                icon = { HapticsIcon(enabled = hapticsEnabled, modifier = Modifier.size(22.dp)) },
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameColors.CoinGold,
                    contentColor = Color(0xFF332000),
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("stats_done_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_done),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GameColors.HudPillBg)
            .border(1.dp, GameColors.HudPillBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = GameColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = accent,
            maxLines = 1,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 10.sp,
                color = GameColors.TextSecondary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HighestTileCard(
    label: String,
    tileValue: Int,
    modifier: Modifier = Modifier,
) {
    val hasTile = tileValue >= 2
    val palette = if (hasTile) tilePaletteFor(tileValue) else null
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GameColors.HudPillBg)
            .border(1.dp, GameColors.HudPillBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = GameColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (palette != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(palette.topColor, palette.bottomColor)))
                    .border(1.5.dp, palette.bevelColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tileValue.toString(),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = palette.textColor,
                    maxLines = 1,
                )
            }
        } else {
            Text(
                text = "—",
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = GameColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GameColors.HudPillBg)
            .border(1.dp, GameColors.HudPillBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                )
                Text(
                    text = description,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.sp,
                    color = GameColors.TextSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0A1D1B),
                checkedTrackColor = GameColors.MergeCyan,
                uncheckedThumbColor = GameColors.TextSecondary,
                uncheckedTrackColor = GameColors.EmptyCell,
            ),
        )
    }
}
