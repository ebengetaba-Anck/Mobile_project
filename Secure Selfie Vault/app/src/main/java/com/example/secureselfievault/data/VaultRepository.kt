package com.example.secureselfievault.data

import android.content.Context
import com.example.secureselfievault.core.Constants
import com.example.secureselfievault.security.EncryptionManager
import java.io.File

class VaultRepository(context: Context) {

    private val encryptionManager = EncryptionManager(context)
    private val vaultDir: File = File(context.filesDir, Constants.VAULT_DIR).also { it.mkdirs() }
    private val filesDir: File = File(context.filesDir, Constants.VAULT_FILES_DIR).also { it.mkdirs() }

    // ── Photos ────────────────────────────────────────────────────────────────

    fun getAllPhotos(): List<VaultPhoto> =
        vaultDir.listFiles { f -> f.extension == "enc" }
            ?.sortedByDescending { it.lastModified() }
            ?.map { VaultPhoto(it) }
            ?: emptyList()

    fun savePhoto(imageBytes: ByteArray): VaultPhoto {
        val fileName = "photo_${System.currentTimeMillis()}${Constants.ENCRYPTED_FILE_EXTENSION}"
        val destFile = File(vaultDir, fileName)
        encryptionManager.encryptToFile(imageBytes, destFile)
        return VaultPhoto(destFile)
    }

    fun loadPhotoBytes(photo: VaultPhoto): ByteArray =
        encryptionManager.decryptFromFile(photo.file)

    fun deletePhoto(photo: VaultPhoto): Boolean =
        encryptionManager.deleteFile(photo.file)

    // ── Generic Files ─────────────────────────────────────────────────────────

    fun getAllFiles(): List<VaultFile> =
        filesDir.listFiles { f -> f.extension == "enc" }
            ?.sortedByDescending { it.lastModified() }
            ?.map { readVaultFile(it) }
            ?: emptyList()

    /**
     * Encrypts any file. Payload format:
     *   [4 bytes: header length][header: "originalName|mimeType"][raw file bytes]
     */
    fun importFile(bytes: ByteArray, originalName: String, mimeType: String?): VaultFile {
        val type = mimeToVaultType(mimeType)
        val header = "$originalName|${mimeType ?: "application/octet-stream"}"
        val headerBytes = header.toByteArray(Charsets.UTF_8)
        val headerLen = headerBytes.size
        val payload = ByteArray(4 + headerLen + bytes.size)
        payload[0] = (headerLen shr 24).toByte()
        payload[1] = (headerLen shr 16).toByte()
        payload[2] = (headerLen shr 8).toByte()
        payload[3] = headerLen.toByte()
        System.arraycopy(headerBytes, 0, payload, 4, headerLen)
        System.arraycopy(bytes, 0, payload, 4 + headerLen, bytes.size)

        val safeFileName = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(filesDir, "${safeFileName}_${System.currentTimeMillis()}${Constants.ENCRYPTED_FILE_EXTENSION}")
        encryptionManager.encryptToFile(payload, destFile)
        return readVaultFile(destFile)
    }

    fun loadFileBytes(vaultFile: VaultFile): ByteArray {
        val payload = encryptionManager.decryptFromFile(vaultFile.file)
        val headerLen = ((payload[0].toInt() and 0xFF) shl 24) or
                        ((payload[1].toInt() and 0xFF) shl 16) or
                        ((payload[2].toInt() and 0xFF) shl 8) or
                        (payload[3].toInt() and 0xFF)
        return payload.copyOfRange(4 + headerLen, payload.size)
    }

    fun deleteFile(vaultFile: VaultFile): Boolean =
        encryptionManager.deleteFile(vaultFile.file)

    private fun readVaultFile(file: File): VaultFile {
        return try {
            val payload = encryptionManager.decryptFromFile(file)
            val headerLen = ((payload[0].toInt() and 0xFF) shl 24) or
                            ((payload[1].toInt() and 0xFF) shl 16) or
                            ((payload[2].toInt() and 0xFF) shl 8) or
                            (payload[3].toInt() and 0xFF)
            val header = String(payload, 4, headerLen, Charsets.UTF_8)
            val parts = header.split("|", limit = 2)
            val originalName = parts.getOrElse(0) { file.name }
            val mime = parts.getOrElse(1) { null }
            VaultFile(file, originalName, mimeToVaultType(mime))
        } catch (e: Exception) {
            VaultFile(file, file.name, VaultFileType.OTHER)
        }
    }

    // ── Wipe ──────────────────────────────────────────────────────────────────

    fun wipeAll() {
        vaultDir.listFiles()?.forEach { it.delete() }
        filesDir.listFiles()?.forEach { it.delete() }
    }
}
