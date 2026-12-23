package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val FredokaFontFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
)

object GameColors {
    // Cosmic midnight background & board surfaces
    val BgTop = Color(0xFF150E32)
    val BgMid = Color(0xFF1D1540)
    val BgBottom = Color(0xFF0E0922)
    val NebulaGlow = Color(0xFF3E2A85)

    val BoardFrame = Color(0xFF1A1432)
    val BoardBorder = Color(0xFF352B62)
    val EmptyCell = Color(0xFF282144)
    val EmptyCellBorder = Color(0xFF322A54)

    // HUD pills & text
    val HudPillBg = Color(0xCC241D4A)
    val HudPillBorder = Color(0xFF473B7B)
    val TextPrimary = Color(0xFFF9F6F2)
    val TextSecondary = Color(0xFFC9C0EC)

    // Accent & banners
    val CoinGold = Color(0xFFFFD036)
    val CoinAmber = Color(0xFFF59E0B)
    val MergeCyan = Color(0xFF25F2CE)
    val MergeCyanDark = Color(0xFF0CA88E)
    val CrownGold = Color(0xFFFFD54F)
    val CrownRim = Color(0xFFF59E0B)
    val WinOverlay = Color(0xBB8A00D4)
    val LostOverlay = Color(0xCC120C28)

    // Bottom dock pill (inspired by warm peach/coral frame in reference)
    val DockBg = Color(0xFFF6E7D1)
    val DockBorderOuter = Color(0xFFE05741)
    val DockBorderInner = Color(0xFFF6A07A)
    val DockSlotBg = Color(0xFFEDD7B8)
    val DockSlotActive = Color(0xFFFFF4DE)
}

data class TilePalette(
    val topColor: Color,
    val bottomColor: Color,
    val bevelColor: Color,
    val glowColor: Color,
    val textColor: Color = Color.White,
)

fun tilePaletteFor(value: Int): TilePalette = when (value) {
    2 -> TilePalette(
        topColor = Color(0xFFFF7D5E),
        bottomColor = Color(0xFFE8543A),
        bevelColor = Color(0xFFB83924),
        glowColor = Color(0xFFFF7050),
    )
    4 -> TilePalette(
        topColor = Color(0xFF24DBA8),
        bottomColor = Color(0xFF0BB588),
        bevelColor = Color(0xFF078262),
        glowColor = Color(0xFF1CD6A2),
    )
    8 -> TilePalette(
        topColor = Color(0xFF2BB9F5),
        bottomColor = Color(0xFF1192D8),
        bevelColor = Color(0xFF0A669A),
        glowColor = Color(0xFF22B2F2),
    )
    16 -> TilePalette(
        topColor = Color(0xFFEB2FA2),
        bottomColor = Color(0xFFC5147E),
        bevelColor = Color(0xFF8C0D59),
        glowColor = Color(0xFFE8269C),
    )
    32 -> TilePalette(
        topColor = Color(0xFF12B558),
        bottomColor = Color(0xFF008B3C),
        bevelColor = Color(0xFF00612A),
        glowColor = Color(0xFF0EA951),
    )
    64 -> TilePalette(
        topColor = Color(0xFF1E78FF),
        bottomColor = Color(0xFF0051D4),
        bevelColor = Color(0xFF003794),
        glowColor = Color(0xFF166FF5),
    )
    128 -> TilePalette(
        topColor = Color(0xFFFFBE1A),
        bottomColor = Color(0xFFFF9500),
        bevelColor = Color(0xFFBF6B00),
        glowColor = Color(0xFFFFB514),
    )
    256 -> TilePalette(
        topColor = Color(0xFFF33131),
        bottomColor = Color(0xFFC91414),
        bevelColor = Color(0xFF8F0B0B),
        glowColor = Color(0xFFEF2A2A),
    )
    512 -> TilePalette(
        topColor = Color(0xFF868C9B),
        bottomColor = Color(0xFF5D6270),
        bevelColor = Color(0xFF3E424D),
        glowColor = Color(0xFF9BA1B0),
    )
    1024 -> TilePalette(
        topColor = Color(0xFFD2A354),
        bottomColor = Color(0xFFA0742B),
        bevelColor = Color(0xFF6E4E1B),
        glowColor = Color(0xFFE2B45E),
    )
    2048 -> TilePalette(
        topColor = Color(0xFFB424FF),
        bottomColor = Color(0xFF7B00C4),
        bevelColor = Color(0xFF4F0080),
        glowColor = Color(0xFFC752FF),
    )
    else -> TilePalette(
        topColor = Color(0xFFFFD93D),
        bottomColor = Color(0xFFF58216),
        bevelColor = Color(0xFFB35300),
        glowColor = Color(0xFFFFD233),
    )
}

private val GameColorScheme = darkColorScheme(
    primary = GameColors.MergeCyan,
    onPrimary = Color(0xFF0A1D1B),
    secondary = GameColors.CoinGold,
    onSecondary = Color(0xFF2B1C00),
    background = GameColors.BgMid,
    onBackground = GameColors.TextPrimary,
    surface = GameColors.BoardFrame,
    onSurface = GameColors.TextPrimary,
    surfaceVariant = GameColors.HudPillBg,
    onSurfaceVariant = GameColors.TextSecondary,
)

private val GameTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun TwentyFortyEightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GameColorScheme,
        typography = GameTypography,
        content = content,
    )
}
