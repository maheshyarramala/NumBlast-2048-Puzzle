package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.ActiveTool
import com.example.game.GameViewModel
import com.example.game.MoveDirection
import com.example.ui.components.ActiveToolBanner
import com.example.ui.components.BoardSizeSelector
import com.example.ui.components.BottomPowerUpDock
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GameBoard
import com.example.ui.components.GameQuickControlsRow
import com.example.ui.components.StatsAndAudioDialog
import com.example.ui.components.TopGameHud
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TwentyFortyEightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            TwentyFortyEightTheme {
                TwentyFortyEightApp()
            }
        }
    }
}

@Composable
private fun TwentyFortyEightApp(viewModel: GameViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val notEnoughCoinsMsg = stringResource(R.string.dialog_not_enough_coins)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.persistCurrentGame()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(uiState.coinToastId) {
        if (uiState.coinToastId > 0L) {
            snackbarHostState.showSnackbar(notEnoughCoinsMsg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    val dir = when (event.key) {
                        Key.DirectionUp, Key.W -> MoveDirection.UP
                        Key.DirectionDown, Key.S -> MoveDirection.DOWN
                        Key.DirectionLeft, Key.A -> MoveDirection.LEFT
                        Key.DirectionRight, Key.D -> MoveDirection.RIGHT
                        else -> null
                    }
                    if (dir != null) {
                        viewModel.move(dir)
                        return@onKeyEvent true
                    }
                }
                false
            },
    ) {
        CosmicBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top HUD bar + Board size switcher
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TopGameHud(
                    coins = uiState.coins,
                    score = uiState.boardState.score,
                    bestScore = uiState.bestScore,
                    scoreBumpToken = uiState.scoreBumpToken,
                    onBestClick = viewModel::openStatsDialog,
                )
                BoardSizeSelector(
                    selectedSize = uiState.boardSize,
                    onSelectSize = viewModel::selectBoardSize,
                    modifier = Modifier.fillMaxWidth(0.92f),
                )
                GameQuickControlsRow(
                    moves = uiState.currentMoves,
                    soundEnabled = uiState.soundEnabled,
                    hapticsEnabled = uiState.hapticsEnabled,
                    onToggleSound = viewModel::toggleSound,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onOpenStats = viewModel::openStatsDialog,
                    modifier = Modifier.fillMaxWidth(0.96f),
                )
            }

            // Center Board & Active Tool Hint
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                ActiveToolBanner(
                    activeTool = uiState.activeTool,
                    swapSelection = uiState.swapSelection,
                    onCancel = viewModel::cancelTool,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                GameBoard(
                    uiState = uiState,
                    onMove = viewModel::move,
                    onTileTap = viewModel::onTileTapped,
                    onPlayAgain = viewModel::startNewGame,
                    onContinueAfterWin = viewModel::continueAfterWin,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.hint_controls_goal, uiState.boardSize.winTarget),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = GameColors.TextSecondary.copy(alpha = 0.8f),
                )
            }

            // Bottom Power-Up Dock
            BottomPowerUpDock(
                coins = uiState.coins,
                activeTool = uiState.activeTool,
                canUndo = uiState.canUndo,
                undoCount = uiState.undoCount,
                isAnimatingTool = uiState.isAnimatingTool,
                onHammerClick = { viewModel.toggleTool(ActiveTool.HAMMER) },
                onSwapClick = { viewModel.toggleTool(ActiveTool.SWAP) },
                onUndoClick = viewModel::undo,
                onRestartClick = viewModel::requestRestart,
                modifier = Modifier.widthIn(max = 520.dp),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 112.dp, start = 20.dp, end = 20.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = GameColors.HudPillBg,
                contentColor = GameColors.CoinGold,
            )
        }

        if (uiState.showRestartDialog) {
            AlertDialog(
                onDismissRequest = viewModel::dismissRestartDialog,
                containerColor = GameColors.BoardFrame,
                title = {
                    Text(
                        text = stringResource(R.string.dialog_restart_title),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.dialog_restart_body),
                        fontFamily = PlusJakartaSansFontFamily,
                        color = GameColors.TextSecondary,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::startNewGame,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GameColors.CoinGold,
                            contentColor = Color(0xFF332000),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_restart_confirm),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissRestartDialog) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = GameColors.TextSecondary,
                            fontFamily = PlusJakartaSansFontFamily,
                        )
                    }
                },
            )
        }

        if (uiState.showStatsDialog) {
            StatsAndAudioDialog(
                initialSize = uiState.boardSize,
                allStats = uiState.allStats,
                soundEnabled = uiState.soundEnabled,
                hapticsEnabled = uiState.hapticsEnabled,
                onToggleSound = viewModel::toggleSound,
                onToggleHaptics = viewModel::toggleHaptics,
                onDismiss = viewModel::dismissStatsDialog,
            )
        }
    }
}
