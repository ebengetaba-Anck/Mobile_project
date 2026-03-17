package com.example.secureselfievault.ui.lock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.secureselfievault.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LockScreen(
    onAuthenticate: () -> Unit,       // triggers biometric
    onPinFallback: () -> Unit,        // show PIN pad
    showPinFallback: Boolean,         // true = show inline PIN pad
    onPinDigit: (String) -> Unit,
    onPinDelete: () -> Unit,
    pinLength: Int,
    errorMessage: String? = null,
    isBiometricAvailable: Boolean = true
) {
    // Auto-trigger biometric on first composition
    LaunchedEffect(Unit) {
        if (isBiometricAvailable && !showPinFallback) onAuthenticate()
    }

    val haptic = LocalHapticFeedback.current

    // Vibrate when errorMessage appears
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lock")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(1600, easing = EaseOutCubic), RepeatMode.Restart),
        label = "pulse"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1600, easing = EaseOutCubic), RepeatMode.Restart),
        label = "pulseAlpha"
    )
    val orbAngle by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "orb"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "breathe"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0D0D20), Color(0xFF080810)),
                    radius = 1400f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Ambient particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.38f
            val r = size.width * 0.30f
            for (i in 0..7) {
                val angle = Math.toRadians((orbAngle + i * 45.0))
                val px = cx + r * cos(angle).toFloat()
                val py = cy + r * sin(angle).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) VaultPrimary.copy(alpha = 0.5f)
                            else VaultSecondary.copy(alpha = 0.3f),
                    radius = if (i % 3 == 0) 4f else 2.5f,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(32.dp))

            Text("SECURE", fontSize = 12.sp, fontWeight = FontWeight.W600,
                letterSpacing = 5.sp, color = VaultPrimary.copy(0.8f))
            Text("Selfie Vault", fontSize = 34.sp, fontWeight = FontWeight.Bold,
                color = Color.White, letterSpacing = (-0.5).sp)

            Spacer(Modifier.height(40.dp))

            AnimatedVisibility(
                visible = !showPinFallback,
                enter = fadeIn(), exit = fadeOut()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Fingerprint with pulse
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .scale(pulseScale)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(VaultPrimary.copy(pulseAlpha), Color.Transparent)
                                    ), CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(VaultPrimary.copy(0.12f), VaultPrimary.copy(0.04f))
                                    ), CircleShape
                                )
                        )
                        IconButton(
                            onClick = onAuthenticate,
                            modifier = Modifier
                                .size(72.dp)
                                .scale(breathe)
                                .background(
                                    Brush.linearGradient(
                                        listOf(VaultPrimary.copy(0.25f), VaultSecondary.copy(0.12f))
                                    ), CircleShape
                                )
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = "Authenticate",
                                modifier = Modifier.size(44.dp), tint = VaultPrimary)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Touch sensor to unlock", fontSize = 13.sp,
                        color = Color.White.copy(0.35f), letterSpacing = 0.5.sp)

                    if (isBiometricAvailable) {
                        Spacer(Modifier.height(20.dp))
                        TextButton(onClick = onPinFallback) {
                            Text("Use PIN instead", fontSize = 13.sp, color = VaultSubtext)
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onPinFallback) {
                            Text("Enter PIN", fontSize = 14.sp, color = VaultPrimary)
                        }
                    }
                }
            }

            // PIN fallback
            AnimatedVisibility(
                visible = showPinFallback,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Enter your vault PIN", fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold, color = VaultOnBg)
                    Spacer(Modifier.height(6.dp))
                    Text("This is your app PIN, not your device PIN",
                        fontSize = 12.sp, color = VaultSubtext, textAlign = TextAlign.Center)

                    Spacer(Modifier.height(28.dp))

                    // PIN dots
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        repeat(6) { i ->
                            val filled = i < pinLength
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) VaultPrimary else Color.Transparent)
                                    .border(1.5.dp,
                                        if (filled) VaultPrimary else VaultSubtext, CircleShape)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    errorMessage?.let {
                        Box(
                            modifier = Modifier
                                .background(VaultError.copy(0.12f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(it, color = VaultError, fontSize = 12.sp,
                                textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Spacer(Modifier.height(16.dp))

                    PinNumpad(onDigit = onPinDigit, onDelete = onPinDelete)

                    if (isBiometricAvailable) {
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = { onAuthenticate() }) {
                            Text("Use biometrics instead", fontSize = 13.sp, color = VaultSubtext)
                        }
                    }
                }
            }

            // Error for biometric mode
            if (!showPinFallback) {
                errorMessage?.let {
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .background(VaultError.copy(0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(it, color = VaultError, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
