package com.example.secureselfievault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Premium dark palette — deep navy + violet accent
val VaultPrimary    = Color(0xFF8B7CF8)   // soft violet
val VaultSecondary  = Color(0xFF06D6A0)   // teal accent
val VaultBackground = Color(0xFF080810)   // near-black
val VaultSurface    = Color(0xFF0F0F1A)
val VaultSurface2   = Color(0xFF161628)
val VaultSurface3   = Color(0xFF1E1E35)
val VaultOnBg       = Color(0xFFEAEAF4)
val VaultSubtext    = Color(0xFF7070A0)
val VaultError      = Color(0xFFFF6B6B)
val VaultGlass      = Color(0x1AFFFFFF)   // glassmorphism overlay

private val DarkColors = darkColorScheme(
    primary            = VaultPrimary,
    onPrimary          = Color.White,
    primaryContainer   = Color(0xFF3D2F8F),
    secondary          = VaultSecondary,
    background         = VaultBackground,
    surface            = VaultSurface,
    surfaceVariant     = VaultSurface2,
    onBackground       = VaultOnBg,
    onSurface          = VaultOnBg,
    onSurfaceVariant   = VaultSubtext,
    error              = VaultError,
    outline            = Color(0xFF2A2A45)
)

@Composable
fun SecureSelfieVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
