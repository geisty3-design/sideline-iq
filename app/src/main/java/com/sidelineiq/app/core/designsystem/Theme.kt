package com.sidelineiq.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sidelineiq.app.core.model.GameTitle

// Dynasty Dashboard Modern Dark-Slate Sports Palette
val OledTrueBlack = Color(0xFF080C14)
val SidelineSurface = Color(0xFF0B111E)
val SidelineCard = Color(0xFF121B2E)
val SidelineCardElevated = Color(0xFF18243C)
val SidelineCardBorder = Color(0xFF243453)

val CfbEmerald = Color(0xFF10B981)
val CfbEmeraldContainer = Color(0xFF064E3B)
val MaddenElectricBlue = Color(0xFF38BDF8)
val MaddenBlueContainer = Color(0xFF0C4A6E)

val TacticalAmber = Color(0xFFFBBF24)
val AlertCrimson = Color(0xFFF43F5E)
val HudMutedText = Color(0xFF94A3B8)

@Immutable
data class SidelineErgonomicsConfig(
    val leftHandedGrip: Boolean = false,
    val rapidSnap64Dp: Boolean = false,
    val theaterDimmed: Boolean = false
)

val LocalSidelineErgonomics = staticCompositionLocalOf { SidelineErgonomicsConfig() }

// Clean, modern Sans-Serif Sports Broadcast Typography (no terminal monospace clutter)
val SidelineTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun SidelineIqTheme(
    activeGame: GameTitle,
    ergonomics: SidelineErgonomicsConfig = SidelineErgonomicsConfig(),
    content: @Composable () -> Unit
) {
    val primaryText = if (ergonomics.theaterDimmed) Color(0xFFE2E8F0) else Color(0xFFF8FAFC)

    val colorScheme = when (activeGame) {
        GameTitle.CFB_27 -> darkColorScheme(
            primary = CfbEmerald,
            onPrimary = Color(0xFF031B12),
            primaryContainer = CfbEmeraldContainer,
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = TacticalAmber,
            onSecondary = Color.Black,
            background = OledTrueBlack,
            onBackground = primaryText,
            surface = SidelineSurface,
            onSurface = primaryText,
            surfaceVariant = SidelineCard,
            onSurfaceVariant = HudMutedText,
            outline = SidelineCardBorder,
            error = AlertCrimson
        )
        GameTitle.MADDEN_27 -> darkColorScheme(
            primary = MaddenElectricBlue,
            onPrimary = Color(0xFF041827),
            primaryContainer = MaddenBlueContainer,
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = TacticalAmber,
            onSecondary = Color.Black,
            background = OledTrueBlack,
            onBackground = primaryText,
            surface = SidelineSurface,
            onSurface = primaryText,
            surfaceVariant = SidelineCard,
            onSurfaceVariant = HudMutedText,
            outline = SidelineCardBorder,
            error = AlertCrimson
        )
    }

    CompositionLocalProvider(LocalSidelineErgonomics provides ergonomics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SidelineTypography,
            content = content
        )
    }
}
