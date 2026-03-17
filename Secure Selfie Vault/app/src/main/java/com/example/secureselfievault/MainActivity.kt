package com.example.secureselfievault

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.secureselfievault.data.SettingsRepository
import com.example.secureselfievault.data.VaultRepository
import com.example.secureselfievault.security.AppLockState
import com.example.secureselfievault.security.AuthResult
import com.example.secureselfievault.security.AutoLockManager
import com.example.secureselfievault.security.BiometricAuthManager
import com.example.secureselfievault.security.PinManager
import com.example.secureselfievault.security.RootDetector
import com.example.secureselfievault.ui.camera.CameraScreen
import com.example.secureselfievault.ui.files.FilesScreen
import com.example.secureselfievault.ui.gallery.GalleryScreen
import com.example.secureselfievault.ui.lock.LockScreen
import com.example.secureselfievault.ui.lock.SetupBiometricScreen
import com.example.secureselfievault.ui.lock.SetupPinScreen
import com.example.secureselfievault.ui.navigation.BottomNavItem
import com.example.secureselfievault.ui.navigation.Routes
import com.example.secureselfievault.ui.settings.SettingsScreen
import com.example.secureselfievault.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : FragmentActivity() {

    private lateinit var biometricManager: BiometricAuthManager
    private lateinit var pinManager: PinManager
    private lateinit var autoLockManager: AutoLockManager

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // ── Vibration — direct Vibrator API, works on all OEMs including MIUI ────
    fun vibrate() {
        runOnUiThread {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(
                        VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    @Suppress("DEPRECATION")
                    val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    v?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    @Suppress("DEPRECATION")
                    v?.vibrate(200)
                }
                android.util.Log.d("VaultVibrate", "Vibration triggered")
            } catch (e: Exception) {
                android.util.Log.e("VaultVibrate", "Vibration failed: ${e.message}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        biometricManager = BiometricAuthManager(this)
        pinManager = PinManager(applicationContext)

        val settingsRepo = SettingsRepository(applicationContext)
        val savedTimeout = runBlocking { settingsRepo.lockTimeoutSeconds.first() }

        // Always start locked
        AppLockState.lock()

        // Test vibration on startup (remove after confirming it works)
        android.os.Handler(mainLooper).postDelayed({ vibrate() }, 500)

        val startDest = when {
            !pinManager.isPinSet()             -> Routes.SETUP_PIN
            !pinManager.isBiometricSetupDone() -> Routes.SETUP_BIOMETRIC
            else                               -> Routes.LOCK
        }

        setContent {
            SecureSelfieVaultTheme {
                val navController = rememberNavController()
                val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

                var authError by remember { mutableStateOf<String?>(null) }
                var failedAttempts by remember { mutableIntStateOf(0) }
                var showRootWarning by remember { mutableStateOf(RootDetector.isRooted()) }
                var showPinFallback by remember { mutableStateOf(false) }
                var pinInput by remember { mutableStateOf("") }

                // Observe AppLockState — triggers navigation from anywhere (including onStop)
                val isLocked by AppLockState.locked.collectAsState()
                LaunchedEffect(isLocked) {
                    if (isLocked) {
                        showPinFallback = false
                        pinInput = ""
                        authError = null
                        val dest = navController.currentDestination?.route
                        if (dest != Routes.LOCK && dest != Routes.SETUP_PIN && dest != Routes.SETUP_BIOMETRIC) {
                            navController.navigate(Routes.LOCK) { popUpTo(0) { inclusive = true } }
                        }
                    }
                }

                autoLockManager = remember {
                    AutoLockManager { AppLockState.lock() }
                }.also { it.setTimeoutSeconds(savedTimeout) }

                val onUserInteraction = { autoLockManager.resetTimer() }
                val isBiometricAvailable = remember { biometricManager.isBiometricAvailable() }

                val bottomNavItems = listOf(BottomNavItem.Gallery, BottomNavItem.Files, BottomNavItem.Settings)
                val showBottomBar = currentRoute in bottomNavItems.map { it.route }

                if (showRootWarning) {
                    AlertDialog(
                        onDismissRequest = {},
                        containerColor = VaultSurface2,
                        title = { Text("Security Warning", color = VaultOnBg) },
                        text = { Text("This device appears to be rooted. Your encrypted data may be at risk.", color = VaultSubtext) },
                        confirmButton = {
                            TextButton(onClick = { showRootWarning = false }) {
                                Text("I understand", color = VaultPrimary)
                            }
                        }
                    )
                }

                Scaffold(
                    containerColor = VaultBackground,
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = slideInVertically { it },
                            exit = slideOutVertically { it }
                        ) {
                            VaultBottomBar(
                                items = bottomNavItems,
                                currentRoute = currentRoute,
                                onItemClick = { item ->
                                    onUserInteraction()
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = startDest,
                        modifier = Modifier.padding(padding),
                        enterTransition = { fadeIn(tween(220)) + slideInHorizontally { it / 4 } },
                        exitTransition = { fadeOut(tween(180)) + slideOutHorizontally { -it / 4 } },
                        popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally { -it / 4 } },
                        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally { it / 4 } }
                    ) {

                        composable(Routes.SETUP_PIN) {
                            SetupPinScreen(
                                onPinCreated = { pin ->
                                    pinManager.setPin(pin)
                                    navController.navigate(Routes.SETUP_BIOMETRIC) {
                                        popUpTo(Routes.SETUP_PIN) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.SETUP_BIOMETRIC) {
                            SetupBiometricScreen(
                                biometricStatus = biometricManager.getBiometricStatus(),
                                onContinue = {
                                    pinManager.markBiometricSetupDone()
                                    navController.navigate(Routes.LOCK) {
                                        popUpTo(Routes.SETUP_BIOMETRIC) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.LOCK) {
                            LockScreen(
                                onAuthenticate = {
                                    authError = null
                                    showPinFallback = false
                                    biometricManager.authenticate(
                                        activity = this@MainActivity,
                                        negativeButtonText = "Use PIN"
                                    ) { result ->
                                        when (result) {
                                            is AuthResult.Success -> {
                                                failedAttempts = 0
                                                authError = null
                                                pinInput = ""
                                                showPinFallback = false
                                                AppLockState.unlock()
                                                autoLockManager.resetTimer()
                                                navController.navigate(Routes.GALLERY) {
                                                    popUpTo(Routes.LOCK) { inclusive = true }
                                                }
                                            }
                                            is AuthResult.Error -> {
                                                authError = result.message
                                                vibrate()
                                            }
                                            AuthResult.Cancelled -> {
                                                showPinFallback = true
                                                authError = null
                                            }
                                        }
                                    }
                                },
                                onPinFallback = {
                                    showPinFallback = true
                                    authError = null
                                    pinInput = ""
                                },
                                showPinFallback = showPinFallback,
                                onPinDigit = { digit ->
                                    if (pinInput.length < 6) {
                                        pinInput += digit
                                        authError = null
                                        if (pinInput.length == 6) {
                                            if (pinManager.verifyPin(pinInput)) {
                                                failedAttempts = 0
                                                authError = null
                                                pinInput = ""
                                                showPinFallback = false
                                                AppLockState.unlock()
                                                autoLockManager.resetTimer()
                                                navController.navigate(Routes.GALLERY) {
                                                    popUpTo(Routes.LOCK) { inclusive = true }
                                                }
                                            } else {
                                                failedAttempts++
                                                authError = "Incorrect PIN"
                                                pinInput = ""
                                                vibrate()
                                                if (failedAttempts >= 5) {
                                                    VaultRepository(applicationContext).wipeAll()
                                                    authError = "Too many attempts. Vault wiped."
                                                    failedAttempts = 0
                                                }
                                            }
                                        }
                                    }
                                },
                                onPinDelete = {
                                    if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                    authError = null
                                },
                                pinLength = pinInput.length,
                                errorMessage = authError,
                                isBiometricAvailable = isBiometricAvailable
                            )
                        }

                        composable(Routes.GALLERY) {
                            GalleryScreen(
                                onNavigateToCamera = {
                                    if (ContextCompat.checkSelfPermission(
                                            this@MainActivity, Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                    ) navController.navigate(Routes.CAMERA)
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                onUserInteraction = onUserInteraction
                            )
                        }

                        composable(Routes.FILES) {
                            FilesScreen(onUserInteraction = onUserInteraction)
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(onUserInteraction = onUserInteraction)
                        }

                        composable(Routes.CAMERA) {
                            CameraScreen(
                                onPhotoSaved = { navController.popBackStack() },
                                onBack = { navController.popBackStack() },
                                onUserInteraction = onUserInteraction
                            )
                        }
                    }
                }
            }
        }
    }

    // Lock immediately when app leaves foreground — home button, task switcher, call, etc.
    override fun onStop() {
        super.onStop()
        if (!AppLockState.isLocked()) {
            autoLockManager.stopTimer()
            AppLockState.lock()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        autoLockManager.stopTimer()
    }
}

@Composable
private fun VaultBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onItemClick: (BottomNavItem) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(colors = listOf(Color.Transparent, VaultSurface)))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(VaultSurface2)
        ) {
            NavigationBar(
                containerColor = Color.Transparent,
                contentColor = VaultOnBg,
                tonalElevation = 0.dp
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onItemClick(item) },
                        icon = { Icon(item.icon, contentDescription = item.label, modifier = Modifier.size(22.dp)) },
                        label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VaultPrimary,
                            selectedTextColor = VaultPrimary,
                            unselectedIconColor = VaultSubtext,
                            unselectedTextColor = VaultSubtext,
                            indicatorColor = VaultPrimary.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    }
}
