package com.example.secureselfievault.ui.lock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.secureselfievault.ui.theme.*

@Composable
fun SetupPinScreen(onPinCreated: (String) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var firstPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val haptic = LocalHapticFeedback.current

    // Vibrate on error
    LaunchedEffect(errorMsg) {
        if (errorMsg != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val title = if (step == 0) "Create your vault PIN" else "Confirm your PIN"
    val subtitle = if (step == 0) "Choose a 6-digit PIN to protect your vault"
                   else "Enter the same PIN again"

    fun onDigit(d: String) {
        if (currentPin.length >= 6) return
        currentPin += d
        errorMsg = null
        if (currentPin.length == 6) {
            if (step == 0) {
                firstPin = currentPin
                currentPin = ""
                step = 1
            } else {
                if (currentPin == firstPin) {
                    onPinCreated(currentPin)
                } else {
                    errorMsg = "PINs don't match. Try again."
                    currentPin = ""
                    firstPin = ""
                    step = 0
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0D0D20), Color(0xFF080810)),
                    radius = 1200f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(32.dp))

            Text("SECURE", fontSize = 12.sp, fontWeight = FontWeight.W600,
                letterSpacing = 5.sp, color = VaultPrimary.copy(0.8f))
            Text("Selfie Vault", fontSize = 32.sp, fontWeight = FontWeight.Bold,
                color = Color.White)

            Spacer(Modifier.height(40.dp))

            Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = VaultOnBg)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, fontSize = 13.sp, color = VaultSubtext, textAlign = TextAlign.Center)

            Spacer(Modifier.height(36.dp))

            // PIN dots
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(6) { i ->
                    val filled = i < currentPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) VaultPrimary else Color.Transparent)
                            .border(1.5.dp, if (filled) VaultPrimary else VaultSubtext, CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(visible = errorMsg != null, enter = fadeIn(), exit = fadeOut()) {
                Text(errorMsg ?: "", color = VaultError, fontSize = 13.sp,
                    textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(32.dp))

            // Numpad
            PinNumpad(
                onDigit = { onDigit(it) },
                onDelete = { if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1) }
            )
        }
    }
}
