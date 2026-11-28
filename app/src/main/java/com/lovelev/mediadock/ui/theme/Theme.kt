package com.lovelev.mediadock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 强调色主题。
 *
 * 设计原则（参考 Plex 2025 / Netflix billboard / Watcha 暗色规范）：
 *  **内容负责颜色，界面负责退让**。背景近黑、卡片靠亮度分层而不是描边，
 *  唯一饱和色只用在可交互状态（进度、选中、主按钮）。
 */
enum class AccentTheme { LIME, NEUTRAL }

internal val LocalAccentTheme = staticCompositionLocalOf { AccentTheme.LIME }

/** 强调色切换入口；由 MainActivity 提供，设置页调用。 */
internal val LocalAccentSetter = staticCompositionLocalOf<((AccentTheme) -> Unit)?> { null }

private data class AccentPalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val tertiaryDark: Color,
    val tertiaryLight: Color,
)

private val LimeAccent = AccentPalette(
    primary = Color(0xFFC4E04F),
    onPrimary = Color(0xFF14160A),
    primaryContainerDark = Color(0xFF2C3405),
    onPrimaryContainerDark = Color(0xFFE9F7A8),
    primaryContainerLight = Color(0xFFEDF7C8),
    onPrimaryContainerLight = Color(0xFF2B3300),
    tertiaryDark = Color(0xFFC4E04F),
    tertiaryLight = Color(0xFF4E6400),
)

private val NeutralAccent = AccentPalette(
    primary = Color(0xFF7D95FF),
    onPrimary = Color(0xFF0A1130),
    primaryContainerDark = Color(0xFF1E2A5C),
    onPrimaryContainerDark = Color(0xFFDCE3FF),
    primaryContainerLight = Color(0xFFE2E8FF),
    onPrimaryContainerLight = Color(0xFF101A44),
    tertiaryDark = Color(0xFFAAB9FF),
    tertiaryLight = Color(0xFF3350C8),
)

private fun paletteOf(accent: AccentTheme): AccentPalette = when (accent) {
    AccentTheme.LIME -> LimeAccent
    AccentTheme.NEUTRAL -> NeutralAccent
}

/** 影院深色：近黑底，面色只差一档亮度；海报自己就是颜色。 */
private fun darkColors(accent: AccentTheme): ColorScheme {
    val p = paletteOf(accent)
    return darkColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainerDark,
        onPrimaryContainer = p.onPrimaryContainerDark,
        secondary = Color(0xFFB9BAC1),
        onSecondary = Color(0xFF14151A),
        secondaryContainer = Color(0xFF24252A),
        onSecondaryContainer = Color(0xFFE6E6E8),
        tertiary = p.tertiaryDark,
        onTertiary = p.onPrimary,
        background = Color(0xFF0A0A0B),
        onBackground = Color(0xFFF2F2F0),
        surface = Color(0xFF101012),
        onSurface = Color(0xFFF2F2F0),
        surfaceVariant = Color(0xFF1A1B1E),
        onSurfaceVariant = Color(0xFF9B9CA3),
        surfaceTint = Color.Transparent,
        outline = Color(0xFF2E2F34),
        outlineVariant = Color(0xFF232428),
        surfaceContainerLowest = Color(0xFF08080A),
        surfaceContainerLow = Color(0xFF121214),
        surfaceContainer = Color(0xFF161618),
        surfaceContainerHigh = Color(0xFF1C1D20),
        surfaceContainerHighest = Color(0xFF232428),
        error = Color(0xFFFF8A80),
        onError = Color(0xFF2A0B08),
        errorContainer = Color(0xFF3B1210),
        onErrorContainer = Color(0xFFFFDAD5),
    )
}

/** 纸张浅色：暖白底、墨色字，强调色只出现在交互元素上。 */
private fun lightColors(accent: AccentTheme): ColorScheme {
    val p = paletteOf(accent)
    return lightColorScheme(
        primary = p.primary,
        onPrimary = Color(0xFF17190B),
        primaryContainer = p.primaryContainerLight,
        onPrimaryContainer = p.onPrimaryContainerLight,
        secondary = Color(0xFF5B5C63),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECEBE6),
        onSecondaryContainer = Color(0xFF1A1B1F),
        tertiary = p.tertiaryLight,
        onTertiary = Color.White,
        background = Color(0xFFF7F6F2),
        onBackground = Color(0xFF141418),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF141418),
        surfaceVariant = Color(0xFFEDECE6),
        onSurfaceVariant = Color(0xFF616269),
        surfaceTint = Color.Transparent,
        outline = Color(0xFFD8D7D0),
        outlineVariant = Color(0xFFE5E4DE),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAF9F6),
        surfaceContainer = Color(0xFFF2F1EC),
        surfaceContainerHigh = Color(0xFFECEBE5),
        surfaceContainerHighest = Color(0xFFE6E5DF),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
    )
}

private val MediaDockShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

/**
 * 字号阶梯（参照流媒体应用的常见比例）：
 *  display 34 / headline 30 / title 22 / body 15 / label 12。
 * 中文全档字距归零；卡片标题 14 用 bodyMedium。
 */
private val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        displayMedium = base.displayMedium.copy(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        displaySmall = base.displaySmall.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineLarge = base.headlineLarge.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineMedium = base.headlineMedium.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineSmall = base.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleLarge = base.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp),
    )
}

@Composable
fun MediaDockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentTheme = AccentTheme.LIME,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAccentTheme provides accent) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkColors(accent) else lightColors(accent),
            shapes = MediaDockShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
