package com.jagamata.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors =
    lightColorScheme(
        primary = Primary,
        onPrimary = Surface,
        secondary = Mint,
        onSecondary = Ink,
        tertiary = Sunny,
        onTertiary = Ink,
        error = Coral,
        onError = Surface,
        background = Background,
        onBackground = Ink,
        surface = Surface,
        onSurface = Ink,
        surfaceVariant = SurfaceAlt,
        onSurfaceVariant = InkSoft,
        outline = Divider,
        // Kartu hangat (token Accent/Cream) → tertiaryContainer
        tertiaryContainer = Cream,
        onTertiaryContainer = Ink,
        primaryContainer = SurfaceAlt,
        onPrimaryContainer = Ink,
    )

/**
 * Palet gelap dari token desain (`.mimocode/design_refs/foundations/tokens.md`):
 * Background `#0F1B2D`, Surface `#1A2A42`, brand Primary tetap `#4A86E8`.
 * Teks utama `#F2F7FF` → kontras WCAG AAA di atas background/surface gelap.
 * Lihat Color.kt untuk turunan (surfaceVariant/outline/cream/primaryDeep).
 */
private val DarkColors =
    darkColorScheme(
        primary = Primary,
        onPrimary = Color.White,
        secondary = Mint,
        onSecondary = DarkBackground,
        tertiary = Sunny,
        onTertiary = Ink,
        error = Coral,
        onError = DarkBackground,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceAlt,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
        tertiaryContainer = DarkCream,
        onTertiaryContainer = DarkOnSurface,
        primaryContainer = DarkSurfaceAlt,
        onPrimaryContainer = DarkOnSurface,
    )

/**
 * Token semantik UI (bukan aksen brand) yang mengikuti skema aktif.
 * Nama sengaja sama dengan token Color.kt lama supaya pemanggilan di layar
 * cukup `MaterialTheme.colorScheme` — tanpa ubah perilaku.
 */
data class JagaSemanticColors(
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val cream: Color,
    val primaryDeep: Color,
)

private val LocalJagaSemantic =
    staticCompositionLocalOf {
        JagaSemanticColors(
            background = Background,
            onBackground = Ink,
            surface = Surface,
            onSurface = Ink,
            surfaceVariant = SurfaceAlt,
            onSurfaceVariant = InkSoft,
            outline = Divider,
            cream = Cream,
            primaryDeep = PrimaryDark,
        )
    }

/** Ambil token semantik sesuai mode aktif (harus dipanggil dari @Composable). */
@Composable
@ReadOnlyComposable
fun jagaColors(): JagaSemanticColors = LocalJagaSemantic.current

// Radius variabel "Radius" desain: 14/16/20/22/24/32 (tidak ada < 12); kartu standar 24
val JagaMataShapes =
    Shapes(
        extraSmall = RoundedCornerShape(14.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

@Composable
fun JagaMataTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val semantic =
        if (darkTheme) {
            JagaSemanticColors(
                background = DarkBackground,
                onBackground = DarkOnSurface,
                surface = DarkSurface,
                onSurface = DarkOnSurface,
                surfaceVariant = DarkSurfaceAlt,
                onSurfaceVariant = DarkOnSurfaceVariant,
                outline = DarkOutline,
                cream = DarkCream,
                primaryDeep = DarkPrimaryDeep,
            )
        } else {
            JagaSemanticColors(
                background = Background,
                onBackground = Ink,
                surface = Surface,
                onSurface = Ink,
                surfaceVariant = SurfaceAlt,
                onSurfaceVariant = InkSoft,
                outline = Divider,
                cream = Cream,
                primaryDeep = PrimaryDark,
            )
        }
    CompositionLocalProvider(LocalJagaSemantic provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JagaMataTypography,
            shapes = JagaMataShapes,
            content = content,
        )
    }
}
