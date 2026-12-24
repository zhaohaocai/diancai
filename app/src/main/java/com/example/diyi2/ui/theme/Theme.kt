package com.example.diyi2.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Tomato,
    onPrimary = Color.White,
    primaryContainer = TomatoContainer,
    onPrimaryContainer = Color(0xFF3B0F08),
    secondary = Leaf,
    onSecondary = Color.White,
    secondaryContainer = LeafContainer,
    onSecondaryContainer = Color(0xFF0F2410),
    background = Cream,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF4EEE9),
    onSurfaceVariant = InkSoft,
    outlineVariant = Hairline
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8735F),
    onPrimary = Color(0xFF3B0F08),
    primaryContainer = TomatoContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD3),
    secondary = Color(0xFF9CC194),
    onSecondary = Color(0xFF0F2410),
    secondaryContainer = Color(0xFF24361F),
    onSecondaryContainer = Color(0xFFD6E9CE),
    background = InkNight,
    onBackground = Color(0xFFF3EDE7),
    surface = SurfaceNight,
    onSurface = Color(0xFFF3EDE7),
    surfaceVariant = Color(0xFF262220),
    onSurfaceVariant = Color(0xFFB7ADA5),
    outlineVariant = HairlineNight
)

@Composable
fun 第一个Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // 动效色会把食欲色冲掉，关掉
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
