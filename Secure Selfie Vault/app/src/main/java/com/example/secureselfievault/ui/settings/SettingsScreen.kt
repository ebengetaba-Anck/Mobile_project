package com.example.secureselfievault.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.secureselfievault.security.BiometricStatus
import com.example.secureselfievault.ui.components.GlassCard
import com.example.secureselfievault.ui.theme.*

@Composable
fun SettingsScreen(
    onUserInteraction: () -> Unit,
    vm: SettingsViewModel = viewModel(factory = settingsViewModelFactory(LocalContext.current))
) {
    val timeout by vm.lockTimeoutSeconds.collectAsState()
    val timeoutOptions = listOf(15L to "15 seconds", 30L to "30 seconds",
        60L to "1 minute", 120L to "2 minutes", 300L to "5 minutes")

    val context = LocalContext.current

    // Track biometric status, refresh when returning from system settings
    var biometricStatus by remember {
        mutableStateOf(checkBiometricStatus(context))
    }
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { biometricStatus = checkBiometricStatus(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VaultBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(20.dp))

        Text("Settings", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = VaultOnBg)
        Text("Configure your vault", fontSize = 12.sp, color = VaultSubtext)

        Spacer(Modifier.height(24.dp))

        // Authentication section
        SettingsSectionLabel("Authentication")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(4.dp)) {
                // Fingerprint row
                SettingsActionRow(
                    icon = Icons.Default.Fingerprint,
                    iconColor = VaultPrimary,
                    title = "Fingerprint",
                    subtitle = if (biometricStatus == BiometricStatus.AVAILABLE)
                        "Enrolled — tap to manage" else "Not enrolled — tap to add",
                    statusLabel = if (biometricStatus == BiometricStatus.AVAILABLE) "Active" else "Off",
                    statusColor = if (biometricStatus == BiometricStatus.AVAILABLE) VaultSecondary else VaultSubtext,
                    onClick = {
                        onUserInteraction()
                        launchBiometricEnroll(context, settingsLauncher)
                    }
                )
                SettingsDivider()
                // Face recognition row
                SettingsActionRow(
                    icon = Icons.Default.Face,
                    iconColor = Color(0xFF7EC8E3),
                    title = "Face recognition",
                    subtitle = if (biometricStatus == BiometricStatus.AVAILABLE)
                        "May be enrolled — tap to manage" else "Not configured — tap to set up",
                    statusLabel = "Manage",
                    statusColor = Color(0xFF7EC8E3),
                    onClick = {
                        onUserInteraction()
                        launchFaceEnroll(context, settingsLauncher)
                    }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Security section
        SettingsSectionLabel("Security")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(4.dp)) {
                SettingsInfoRow(
                    icon = Icons.Default.Fingerprint,
                    iconColor = VaultPrimary,
                    title = "Biometric lock",
                    subtitle = "Fingerprint & face recognition",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .background(VaultSecondary.copy(0.15f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Active", fontSize = 11.sp, color = VaultSecondary,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
                SettingsDivider()
                SettingsInfoRow(
                    icon = Icons.Default.Shield,
                    iconColor = Color(0xFFFF6B6B),
                    title = "Auto-wipe",
                    subtitle = "Vault wiped after 5 failed attempts",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .background(VaultError.copy(0.15f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("5 tries", fontSize = 11.sp, color = VaultError,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
                SettingsDivider()
                SettingsInfoRow(
                    icon = Icons.Default.ScreenLockPortrait,
                    iconColor = Color(0xFFFFB347),
                    title = "Screenshot protection",
                    subtitle = "FLAG_SECURE enabled",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFFB347).copy(0.15f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("On", fontSize = 11.sp, color = Color(0xFFFFB347),
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Auto-lock section
        SettingsSectionLabel("Auto-lock timeout")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(4.dp)) {
                timeoutOptions.forEachIndexed { index, (seconds, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = timeout == seconds,
                            onClick = { onUserInteraction(); vm.setLockTimeout(seconds) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = VaultPrimary,
                                unselectedColor = VaultSubtext
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, fontSize = 14.sp, color = VaultOnBg, modifier = Modifier.weight(1f))
                        if (timeout == seconds) {
                            Icon(Icons.Default.Check, null,
                                tint = VaultPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (index < timeoutOptions.size - 1) SettingsDivider()
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Encryption section
        SettingsSectionLabel("Encryption")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(4.dp)) {
                SettingsInfoRow(
                    icon = Icons.Default.Lock,
                    iconColor = VaultPrimary,
                    title = "Algorithm",
                    subtitle = "AES-256-GCM via Android Keystore"
                )
                SettingsDivider()
                SettingsInfoRow(
                    icon = Icons.Default.Key,
                    iconColor = VaultSecondary,
                    title = "Key storage",
                    subtitle = "Hardware-backed Android Keystore"
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        // App version
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            Brush.linearGradient(listOf(VaultPrimary, VaultSecondary)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, null, tint = Color.White,
                        modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text("Secure Selfie Vault", fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, color = VaultOnBg.copy(0.6f))
                Text("v1.0.0", fontSize = 11.sp, color = VaultSubtext)
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsSectionLabel(label: String) {
    Text(
        label.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.W600,
        letterSpacing = 1.2.sp,
        color = VaultSubtext,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = Color.White.copy(alpha = 0.06f),
        thickness = 0.5.dp
    )
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(iconColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = VaultOnBg)
            Text(subtitle, fontSize = 11.sp, color = VaultSubtext)
        }
        trailing?.invoke()
    }
}

fun settingsViewModelFactory(context: Context) = object : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return SettingsViewModel(context.applicationContext) as T
    }
}

// ── Helpers ──────────────────────────────────────────────────────────────────

private fun checkBiometricStatus(context: Context): BiometricStatus {
    val manager = BiometricManager.from(context)
    return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
        BiometricManager.BIOMETRIC_SUCCESS              -> BiometricStatus.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
        else                                            -> BiometricStatus.NOT_SUPPORTED
    }
}

/**
 * Tries each intent in order, launching the first one that doesn't throw.
 * Works across Xiaomi/MIUI, Samsung, Pixel, and stock Android.
 */
private fun tryLaunch(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
    intents: List<Intent>
) {
    for (intent in intents) {
        try {
            // Use context.startActivity to probe, then launcher for result callback
            context.packageManager.queryIntentActivities(intent, 0).let { activities ->
                if (activities.isNotEmpty()) {
                    launcher.launch(intent)
                    return
                }
            }
        } catch (_: Exception) {}
    }
    // Absolute fallback — always works
    try { launcher.launch(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
}

private fun launchBiometricEnroll(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>
) {
    val manufacturer = Build.MANUFACTURER.lowercase()
    val intents = buildList {
        // Xiaomi / Redmi / MIUI
        if ("xiaomi" in manufacturer || "redmi" in manufacturer) {
            add(Intent("miui.intent.action.FINGERPRINT_ENROLL"))
            add(Intent().apply {
                setClassName("com.android.settings", "com.android.settings.biometrics.fingerprint.FingerprintEnrollIntroduction")
            })
        }
        // Android 11+ standard
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG)
            })
        }
        // Pre-Android 11
        @Suppress("DEPRECATION")
        add(Intent(Settings.ACTION_FINGERPRINT_ENROLL))
        // Fallbacks
        add(Intent(Settings.ACTION_SECURITY_SETTINGS))
        add(Intent(Settings.ACTION_SETTINGS))
    }
    tryLaunch(context, launcher, intents)
}

private fun launchFaceEnroll(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>
) {
    val manufacturer = Build.MANUFACTURER.lowercase()
    val intents = buildList {
        // Xiaomi / Redmi / MIUI — face unlock
        if ("xiaomi" in manufacturer || "redmi" in manufacturer) {
            add(Intent("miui.intent.action.FACE_ENROLL"))
            add(Intent().apply {
                setClassName("com.android.settings", "com.miui.face.FaceEnrollIntroduction")
            })
            add(Intent().apply {
                setClassName("com.android.settings", "com.android.settings.biometrics.face.FaceEnrollIntroduction")
            })
        }
        // Samsung
        if ("samsung" in manufacturer) {
            add(Intent().apply {
                setClassName("com.android.settings", "com.samsung.android.settings.face.FaceSettingsActivity")
            })
        }
        // Android 11+ — shows all biometric options including face
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK)
            })
        }
        // Generic face enroll action
        add(Intent("android.settings.FACE_ENROLL"))
        // Fallbacks
        add(Intent(Settings.ACTION_SECURITY_SETTINGS))
        add(Intent(Settings.ACTION_SETTINGS))
    }
    tryLaunch(context, launcher, intents)
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    statusLabel: String,
    statusColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(iconColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = VaultOnBg)
            Text(subtitle, fontSize = 11.sp, color = VaultSubtext)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .background(statusColor.copy(0.15f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(statusLabel, fontSize = 11.sp, color = statusColor, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Default.ChevronRight, null, tint = VaultSubtext, modifier = Modifier.size(16.dp))
        }
    }
}
