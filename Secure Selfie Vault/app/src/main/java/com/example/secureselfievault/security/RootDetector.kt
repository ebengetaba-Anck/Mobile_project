package com.example.secureselfievault.security

import java.io.File

/**
 * Basic root detection — checks common indicators without external library.
 * Not foolproof, but covers the majority of rooted devices.
 */
object RootDetector {

    private val suPaths = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su", "/system/bin/su", "/system/xbin/su",
        "/data/local/xbin/su", "/data/local/bin/su",
        "/system/sd/xbin/su", "/system/bin/failsafe/su",
        "/data/local/su", "/su/bin/su"
    )

    private val rootApps = listOf(
        "com.noshufou.android.su",
        "com.thirdparty.superuser",
        "eu.chainfire.supersu",
        "com.koushikdutta.superuser",
        "com.zachspong.temprootremovejb",
        "com.ramdroid.appquarantine",
        "com.topjohnwu.magisk"
    )

    fun isRooted(): Boolean = checkSuBinaries() || checkBuildTags() || checkRWPaths()

    private fun checkSuBinaries(): Boolean = suPaths.any { File(it).exists() }

    private fun checkBuildTags(): Boolean {
        val tags = android.os.Build.TAGS
        return tags != null && tags.contains("test-keys")
    }

    private fun checkRWPaths(): Boolean {
        val paths = listOf("/system", "/system/bin", "/system/sbin", "/system/xbin",
            "/vendor/bin", "/sbin", "/etc")
        return paths.any { path ->
            try {
                val process = Runtime.getRuntime().exec(arrayOf("/bin/sh", "-c", "mount | grep $path"))
                val output = process.inputStream.bufferedReader().readText()
                output.contains("$path type") && output.contains("rw,")
            } catch (e: Exception) { false }
        }
    }
}
