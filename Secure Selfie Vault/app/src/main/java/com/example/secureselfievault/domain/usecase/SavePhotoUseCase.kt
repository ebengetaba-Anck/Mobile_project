package com.example.secureselfievault.domain.usecase

import com.example.secureselfievault.data.VaultPhoto
import com.example.secureselfievault.data.VaultRepository

class SavePhotoUseCase(private val repo: VaultRepository) {
    operator fun invoke(imageBytes: ByteArray): VaultPhoto = repo.savePhoto(imageBytes)
}
