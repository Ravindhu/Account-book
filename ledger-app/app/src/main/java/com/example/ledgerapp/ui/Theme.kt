package com.example.ledgerapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF0F766E)
val IncomeGreen = Color(0xFF15803D)
val ExpenseRed = Color(0xFFB91C1C)
val SavedGreen = Color(0xFF16A34A)
val WarnAmber = Color(0xFFB45309)
val MutedInk = Color(0xFF6B7485)
val CardBorder = Color(0xFFE3E7EE)
val PageBackground = Color(0xFFF4F6F8)

val SliceColors = listOf(
    Color(0xFF0F766E),
    Color(0xFF1E3A8A),
    Color(0xFF92400E),
    Color(0xFF475569),
    Color(0xFF0E7490),
    Color(0xFF6B21A8),
    Color(0xFF4D7C0F),
    Color(0xFF64748B),
)

/** Neutral grey for the part of income not yet spent. Visible on light and dark backgrounds. */
val UnspentGrey = Color(0xFF9AA3B2)

private val LedgerColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EFEC),
    onPrimaryContainer = Color(0xFF0B4F4A),
    background = PageBackground,
    onBackground = Color(0xFF1D2330),
    surface = Color.White,
    onSurface = Color(0xFF1D2330),
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = MutedInk,
    outline = CardBorder,
)

private val LedgerDarkColors = darkColorScheme(
    primary = Color(0xFF5EC9BE),
    onPrimary = Color(0xFF062B28),
    primaryContainer = Color(0xFF0B4F4A),
    onPrimaryContainer = Color(0xFFD5EFEC),
    background = Color(0xFF0F1419),
    onBackground = Color(0xFFE6EAF0),
    surface = Color(0xFF1A2029),
    onSurface = Color(0xFFE6EAF0),
    surfaceVariant = Color(0xFF232B36),
    onSurfaceVariant = Color(0xFFA3ADBD),
    outline = Color(0xFF334050),
)

/** Light, dark, or follow the phone. Chosen in Settings. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun LedgerTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) LedgerDarkColors else LedgerColors, content = content)
}
