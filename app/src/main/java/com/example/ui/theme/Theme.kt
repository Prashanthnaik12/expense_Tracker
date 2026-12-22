package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CrystalObsidianColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = Color(0xFF060911),
    primaryContainer = Color(0x4D8B5CF6),
    onPrimaryContainer = Color.White,
    secondary = AuroraViolet,
    onSecondary = Color(0xFF060911),
    secondaryContainer = Color(0x3D67E8F9),
    onSecondaryContainer = Color(0xFFF0F9FF),
    tertiary = AuroraGold,
    onTertiary = Color(0xFF0A0803),
    background = VelvetIndigo,
    onBackground = Color.White,
    surface = ObsidianSurface,
    onSurface = Color.White,
    surfaceVariant = VelvetSurfaceElevated,
    onSurfaceVariant = MintTextSecondary,
    error = Rose500,
    onError = Color(0xFF280515),
    outline = BevelBorderMint,
    outlineVariant = BevelBorderSubtle
)

val ObsidianShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CrystalObsidianColorScheme,
        typography = Typography,
        shapes = ObsidianShapes,
        content = content
    )
}
