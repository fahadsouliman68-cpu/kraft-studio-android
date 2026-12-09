package com.kraftstudio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object KraftColors {
    val Bg = Color(0xFF0B0D11)
    val Bg2 = Color(0xFF0F1218)
    val Panel = Color(0xFF141922)
    val Panel2 = Color(0xFF1B2130)
    val Line = Color(0xFF262E3D)
    val Text = Color(0xFFEEF2F8)
    val Muted = Color(0xFF939DB0)
    val Brand = Color(0xFFFF7A45)
    val BrandSoft = Color(0x29FF7A45)
    val Accent = Color(0xFF38D6C2)
    val Violet = Color(0xFFA87BFF)
    val Danger = Color(0xFFFF5D6C)
}

@Composable
fun KraftTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = KraftColors.Brand,
        onPrimary = Color(0xFF1A1005),
        secondary = KraftColors.Accent,
        background = KraftColors.Bg,
        onBackground = KraftColors.Text,
        surface = KraftColors.Panel,
        onSurface = KraftColors.Text,
        surfaceVariant = KraftColors.Panel2,
        onSurfaceVariant = KraftColors.Muted,
        outline = KraftColors.Line,
        error = KraftColors.Danger,
    )

    MaterialTheme(colorScheme = scheme, content = content)
}
