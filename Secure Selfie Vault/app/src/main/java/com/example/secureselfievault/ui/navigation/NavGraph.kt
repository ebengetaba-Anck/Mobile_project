package com.example.secureselfievault.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val SETUP_PIN      = "setup_pin"
    const val SETUP_BIOMETRIC = "setup_biometric"
    const val LOCK           = "lock"
    const val MAIN           = "main"
    const val GALLERY        = "gallery"
    const val FILES          = "files"
    const val SETTINGS       = "settings"
    const val CAMERA         = "camera"
}

sealed class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    object Gallery  : BottomNavItem(Routes.GALLERY,  "Photos",   Icons.Default.PhotoLibrary)
    object Files    : BottomNavItem(Routes.FILES,    "Files",    Icons.Default.Folder)
    object Settings : BottomNavItem(Routes.SETTINGS, "Settings", Icons.Default.Settings)
}
