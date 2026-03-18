package com.example.secureselfievault.data

import java.io.File

data class VaultPhoto(
    val file: File,
    val name: String = file.name,
    val createdAt: Long = file.lastModified()
)
