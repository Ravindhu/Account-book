package com.example.ledgerapp.ui

import androidx.compose.material3.MaterialTheme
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
    Color(0xFF2563EB),
    Color(0xFFD97706),
    Color(0xFF9333EA),
    Color(0xFFDC2626),
    Color(0xFF0891B2),
    Color(0xFFDB2777),
    Color(0xFF4B5563),
    Color(0xFFCA8A04),
    Color(0xFF7C3AED),
    Color(0xFF0369A1),
    Color(0xFFBE123C),
    Color(0xFF334155),
)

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

@Composable
fun LedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LedgerColors, content = content)
}
