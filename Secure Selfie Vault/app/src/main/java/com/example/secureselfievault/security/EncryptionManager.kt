package com.example.secureselfievault.security

import android.content.Context
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import com.example.secureselfievault.core.Constants
import java.io.File

class EncryptionManager(private val context: Context) {

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context, Constants.KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    /** Encrypts [bytes] and writes to [destFile]. */
    fun encryptToFile(bytes: ByteArray, destFile: File) {
        if (destFile.exists()) destFile.delete()
        val encryptedFile = buildEncryptedFile(destFile)
        encryptedFile.openFileOutput().use { it.write(bytes) }
    }

    /** Decrypts [encFile] and returns raw bytes. */
    fun decryptFromFile(encFile: File): ByteArray {
        val encryptedFile = buildEncryptedFile(encFile)
        return encryptedFile.openFileInput().use { it.readBytes() }
    }

    /** Deletes an encrypted file securely. */
    fun deleteFile(file: File): Boolean = file.delete()

    private fun buildEncryptedFile(file: File): EncryptedFile =
        EncryptedFile.Builder(
            context,
            file,
            masterKey,
            EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
        ).build()
}
