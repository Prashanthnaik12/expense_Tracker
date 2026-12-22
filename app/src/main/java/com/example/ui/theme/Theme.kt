package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PrismaticAuroraColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = VelvetDeep,
    primaryContainer = Color(0xFF1A2B54),
    onPrimaryContainer = Color(0xFFCCFFF7),
    secondary = AuroraViolet,
    onSecondary = Color(0xFF120624),
    secondaryContainer = Color(0xFF27174F),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = AuroraGold,
    onTertiary = VelvetDeep,
    background = VelvetIndigo,
    onBackground = MintTextPrimary,
    surface = ObsidianSurface,
    onSurface = MintTextPrimary,
    surfaceVariant = VelvetSurfaceElevated,
    onSurfaceVariant = MintTextSecondary,
    error = AuroraCoral,
    onError = Color(0xFF2A0510),
    outline = BevelBorderMint,
    outlineVariant = BevelBorderSubtle
)

val ObsidianShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PrismaticAuroraColorScheme,
        typography = Typography,
        shapes = ObsidianShapes,
        content = content
    )
}
