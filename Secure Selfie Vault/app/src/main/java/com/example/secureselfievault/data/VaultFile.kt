package com.example.secureselfievault.data

import java.io.File

enum class VaultFileType { IMAGE, PDF, DOCUMENT, VIDEO, AUDIO, OTHER }

data class VaultFile(
    val file: File,
    val originalName: String,   // stored as first line of encrypted payload header
    val type: VaultFileType,
    val sizeBytes: Long = file.length(),
    val createdAt: Long = file.lastModified()
) {
    val displayName: String get() = originalName.ifBlank { file.name }
    val sizeLabel: String get() = when {
        sizeBytes < 1024 -> "$sizeBytes B"
        sizeBytes < 1024 * 1024 -> "${sizeBytes / 1024} KB"
        else -> "${"%.1f".format(sizeBytes / (1024.0 * 1024.0))} MB"
    }
}

fun mimeToVaultType(mimeType: String?): VaultFileType = when {
    mimeType == null -> VaultFileType.OTHER
    mimeType.startsWith("image/") -> VaultFileType.IMAGE
    mimeType == "application/pdf" -> VaultFileType.PDF
    mimeType.startsWith("video/") -> VaultFileType.VIDEO
    mimeType.startsWith("audio/") -> VaultFileType.AUDIO
    mimeType.contains("word") || mimeType.contains("text") || mimeType.contains("document") -> VaultFileType.DOCUMENT
    else -> VaultFileType.OTHER
}
