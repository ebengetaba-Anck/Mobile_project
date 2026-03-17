package com.example.secureselfievault.ui.lock

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.secureselfievault.security.BiometricStatus
import com.example.secureselfievault.ui.components.GlassCard
import com.example.secureselfievault.ui.theme.*

@Composable
fun SetupBiometricScreen(
    biometricStatus: BiometricStatus,
    onContinue: () -> Unit          // called when user wants to proceed (with or without biometric)
) {
    val context = LocalContext.current

    // Re-check biometric status after returning from system settings
    var currentStatus by remember { mutableStateOf(biometricStatus) }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Re-check after user returns from settings
        val manager = BiometricManager.from(context)
        currentStatus = when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            else -> BiometricStatus.NOT_SUPPORTED
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "setup")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "pulse"
    )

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
            Text("SECURE", fontSize = 12.sp, fontWeight = FontWeight.W600,
                letterSpacing = 5.sp, color = VaultPrimary.copy(0.8f))
            Text("Selfie Vault", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)

            Spacer(Modifier.height(48.dp))

            // Icon
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(if (currentStatus == BiometricStatus.AVAILABLE) 1f else pulse)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(VaultPrimary.copy(0.2f), Color.Transparent)
                        ), CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (currentStatus == BiometricStatus.AVAILABLE) Icons.Default.CheckCircle
                    else Icons.Default.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = if (currentStatus == BiometricStatus.AVAILABLE) VaultSecondary else VaultPrimary
                )
            }

            Spacer(Modifier.height(32.dp))

            when (currentStatus) {
                BiometricStatus.AVAILABLE -> {
                    Text("Biometrics ready", fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = VaultOnBg)
                    Spacer(Modifier.height(8.dp))
                    Text("Your fingerprint or face is enrolled.\nYou can now unlock the vault biometrically.",
                        fontSize = 14.sp, color = VaultSubtext, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(32.dp))
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = VaultPrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                    }
                }

                BiometricStatus.NOT_ENROLLED -> {
                    Text("No biometrics enrolled", fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = VaultOnBg)
                    Spacer(Modifier.height(8.dp))
                    Text("Your device supports fingerprint/face unlock but none are registered yet.\nAdd one now to use biometric authentication.",
                        fontSize = 14.sp, color = VaultSubtext, textAlign = TextAlign.Center)

                    Spacer(Modifier.height(24.dp))

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("How it works", fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold, color = VaultOnBg)
                            Text("1. Tap \"Add fingerprint\" below", fontSize = 12.sp, color = VaultSubtext)
                            Text("2. Follow your device's enrollment steps", fontSize = 12.sp, color = VaultSubtext)
                            Text("3. Return here — the app detects it automatically", fontSize = 12.sp, color = VaultSubtext)
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                                    putExtra(
                                        Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                                        BiometricManager.Authenticators.BIOMETRIC_STRONG
                                    )
                                }
                            } else {
                                @Suppress("DEPRECATION")
                                Intent(Settings.ACTION_FINGERPRINT_ENROLL)
                            }
                            settingsLauncher.launch(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VaultPrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add fingerprint / face", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(12.dp))

                    TextButton(onClick = onContinue) {
                        Text("Skip — use PIN only", fontSize = 13.sp, color = VaultSubtext)
                    }
                }

                BiometricStatus.NOT_SUPPORTED -> {
                    Text("Biometrics not supported", fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = VaultOnBg)
                    Spacer(Modifier.height(8.dp))
                    Text("This device doesn't have a fingerprint sensor or face recognition.\nYou'll use your vault PIN to unlock.",
                        fontSize = 14.sp, color = VaultSubtext, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(32.dp))
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = VaultPrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Continue with PIN", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                BiometricStatus.UNAVAILABLE -> {
                    Text("Biometrics unavailable", fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = VaultOnBg)
                    Spacer(Modifier.height(8.dp))
                    Text("Biometric authentication is temporarily unavailable.\nYou can use your vault PIN.",
                        fontSize = 14.sp, color = VaultSubtext, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(32.dp))
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = VaultPrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Continue with PIN", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
