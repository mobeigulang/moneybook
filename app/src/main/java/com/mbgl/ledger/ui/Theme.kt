package com.mbgl.ledger.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 个性化主题色。 */
data class AccentPalette(val name: String, val primary: Int, val dark: Int, val soft: Int)

val ACCENTS: List<AccentPalette> = listOf(
    AccentPalette("薄荷绿", 0xFF12B886.toInt(), 0xFF0CA678.toInt(), 0xFFE6FCF5.toInt()),
    AccentPalette("珊瑚橘", 0xFFF26D4D.toInt(), 0xFFE8590C.toInt(), 0xFFFFF0EB.toInt()),
    AccentPalette("静谧蓝", 0xFF3B82F6.toInt(), 0xFF2563EB.toInt(), 0xFFEFF6FF.toInt()),
    AccentPalette("樱粉", 0xFFEC4899.toInt(), 0xFFDB2777.toInt(), 0xFFFDF2F8.toInt()),
    AccentPalette("墨紫", 0xFF8B5CF6.toInt(), 0xFF7C3AED.toInt(), 0xFFF5F3FF.toInt()),
    AccentPalette("石墨灰", 0xFF475569.toInt(), 0xFF334155.toInt(), 0xFFF1F5F9.toInt())
)

/** Material 之外的语义色，保证各页面取色一致。 */
data class ExtraColors(
    val card: Color,
    val cardAlt: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val line: Color,
    val expense: Color,
    val income: Color,
    val track: Color,
    val warning: Color
)

private val LocalExtra = staticCompositionLocalOf {
    ExtraColors(
        card = Color.White,
        cardAlt = Color(0xFFF2F4F7),
        textSecondary = Color(0xFF6B7280),
        textTertiary = Color(0xFF9CA3AF),
        line = Color(0xFFEDEFF2),
        expense = Color(0xFFF26D4D),
        income = Color(0xFF12B886),
        track = Color(0xFFEDEFF2),
        warning = Color(0xFFF5A623)
    )
}

val AppColors: ExtraColors
    @Composable get() = LocalExtra.current

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MoneyBookTheme(themeIndex: Int, darkMode: Int, content: @Composable () -> Unit) {
    val dark = when (darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val accent = ACCENTS.getOrElse(themeIndex) { ACCENTS[0] }

    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(accent.primary),
            onPrimary = Color(0xFF06120E),
            primaryContainer = Color(accent.dark),
            onPrimaryContainer = Color.White,
            secondary = Color(accent.primary),
            background = Color(0xFF0E1013),
            onBackground = Color(0xFFF3F4F6),
            surface = Color(0xFF16191E),
            onSurface = Color(0xFFF3F4F6),
            surfaceVariant = Color(0xFF1E2229),
            onSurfaceVariant = Color(0xFFB9BEC7),
            outline = Color(0xFF3A4049),
            error = Color(0xFFFF7A68)
        )
    } else {
        lightColorScheme(
            primary = Color(accent.primary),
            onPrimary = Color.White,
            primaryContainer = Color(accent.soft),
            onPrimaryContainer = Color(accent.dark),
            secondary = Color(accent.dark),
            background = Color(0xFFF6F7F9),
            onBackground = Color(0xFF111827),
            surface = Color.White,
            onSurface = Color(0xFF111827),
            surfaceVariant = Color(0xFFF2F4F7),
            onSurfaceVariant = Color(0xFF4B5563),
            outline = Color(0xFFE5E7EB),
            error = Color(0xFFD64533)
        )
    }

    val extra = if (dark) {
        ExtraColors(
            card = Color(0xFF171A1F),
            cardAlt = Color(0xFF20242B),
            textSecondary = Color(0xFF9BA1AB),
            textTertiary = Color(0xFF6E747E),
            line = Color(0xFF24282F),
            expense = Color(0xFFFF7A68),
            income = Color(0xFF3DD9A4),
            track = Color(0xFF24282F),
            warning = Color(0xFFF7B955)
        )
    } else {
        ExtraColors(
            card = Color.White,
            cardAlt = Color(0xFFF2F4F7),
            textSecondary = Color(0xFF6B7280),
            textTertiary = Color(0xFF9CA3AF),
            line = Color(0xFFEDEFF2),
            expense = Color(0xFFF26D4D),
            income = Color(0xFF12B886),
            track = Color(0xFFEDEFF2),
            warning = Color(0xFFF5A623)
        )
    }

    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
