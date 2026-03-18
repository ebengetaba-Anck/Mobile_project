package com.example.secureselfievault.domain.usecase

import com.example.secureselfievault.data.VaultPhoto
import com.example.secureselfievault.data.VaultRepository

class GetPhotosUseCase(private val repo: VaultRepository) {
    operator fun invoke(): List<VaultPhoto> = repo.getAllPhotos()
}
