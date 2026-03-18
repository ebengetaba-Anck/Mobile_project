package com.example.secureselfievault.domain.usecase

import com.example.secureselfievault.data.VaultPhoto
import com.example.secureselfievault.data.VaultRepository

class DeletePhotoUseCase(private val repo: VaultRepository) {
    operator fun invoke(photo: VaultPhoto): Boolean = repo.deletePhoto(photo)
}
