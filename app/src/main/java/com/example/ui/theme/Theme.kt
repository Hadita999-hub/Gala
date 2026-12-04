package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class CardCornerStyle(val id: String, val label: String, val cornerDp: Int) {
    SOFT("soft", "Redondeado", 22),
    CLASSIC("classic", "Clásico", 14),
    MINIMAL("minimal", "Minimalista", 6);

    companion object {
        fun fromId(id: String): CardCornerStyle = entries.firstOrNull { it.id == id } ?: SOFT
    }
}

@Composable
fun PedidoProTheme(
    palette: AppThemePalette = AppThemePalette.EMERALD,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    cornerStyle: CardCornerStyle = CardCornerStyle.SOFT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = palette.onPrimaryDark,
            primaryContainer = palette.primaryContainerDark,
            onPrimaryContainer = palette.onPrimaryContainerDark,
            secondary = palette.secondaryDark,
            onSecondary = Color(0xFF1F1B16),
            secondaryContainer = palette.secondaryContainerDark,
            onSecondaryContainer = palette.onSecondaryContainerDark,
            tertiary = palette.tertiaryDark,
            background = Color(0xFF101413),
            onBackground = Color(0xFFE7ECEA),
            surface = Color(0xFF161B1A),
            onSurface = Color(0xFFE7ECEA),
            surfaceVariant = Color(0xFF232B29),
            onSurfaceVariant = Color(0xFFB5C2BE),
            outline = Color(0xFF3E4A46),
            outlineVariant = Color(0xFF2B3532)
        )
    } else {
        lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = palette.onPrimaryLight,
            primaryContainer = palette.primaryContainerLight,
            onPrimaryContainer = palette.onPrimaryContainerLight,
            secondary = palette.secondaryLight,
            onSecondary = palette.onSecondaryLight,
            secondaryContainer = palette.secondaryContainerLight,
            onSecondaryContainer = palette.onSecondaryContainerLight,
            tertiary = palette.tertiaryLight,
            background = Color(0xFFFAF8F5),
            onBackground = Color(0xFF191C1B),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF191C1B),
            surfaceVariant = Color(0xFFF1EDE6),
            onSurfaceVariant = Color(0xFF535B58),
            outline = Color(0xFFCBD2CF),
            outlineVariant = Color(0xFFE6E1D8)
        )
    }

    val radius = cornerStyle.cornerDp.dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((cornerStyle.cornerDp / 3).coerceAtLeast(4).dp),
        small = RoundedCornerShape((cornerStyle.cornerDp / 2).coerceAtLeast(6).dp),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape((cornerStyle.cornerDp + 4).dp),
        extraLarge = RoundedCornerShape((cornerStyle.cornerDp + 8).dp)
    )

    val statusColors = if (isDark) DarkStatusColors else LightStatusColors

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content
        )
    }
}
