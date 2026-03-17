package com.example.secureselfievault.ui.files

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureselfievault.data.VaultFile
import com.example.secureselfievault.data.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FilesUiState(
    val files: List<VaultFile> = emptyList(),
    val isLoading: Boolean = false,
    val selectedFiles: Set<String> = emptySet(),
    val isSelectionMode: Boolean = false,
    val importError: String? = null,
    val importSuccess: Boolean = false
)

class FilesViewModel(private val context: Context) : ViewModel() {

    private val repo = VaultRepository(context)
    private val _uiState = MutableStateFlow(FilesUiState())
    val uiState: StateFlow<FilesUiState> = _uiState

    init { loadFiles() }

    fun loadFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val files = repo.getAllFiles()
            _uiState.value = _uiState.value.copy(files = files, isLoading = false)
        }
    }

    fun importFile(bytes: ByteArray, originalName: String, mimeType: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repo.importFile(bytes, originalName, mimeType)
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(importSuccess = true, importError = null)
                }
                loadFiles()
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(importError = e.message)
                }
            }
        }
    }

    fun toggleSelection(file: VaultFile) {
        val current = _uiState.value.selectedFiles.toMutableSet()
        if (current.contains(file.file.name)) current.remove(file.file.name)
        else current.add(file.file.name)
        _uiState.value = _uiState.value.copy(
            selectedFiles = current,
            isSelectionMode = current.isNotEmpty()
        )
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedFiles = emptySet(), isSelectionMode = false)
    }

    fun deleteSelected() {
        val toDelete = _uiState.value.files.filter {
            _uiState.value.selectedFiles.contains(it.file.name)
        }
        viewModelScope.launch(Dispatchers.IO) {
            toDelete.forEach { repo.deleteFile(it) }
            withContext(Dispatchers.Main) { clearSelection() }
            loadFiles()
        }
    }

    fun delete(file: VaultFile) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteFile(file)
            loadFiles()
        }
    }

    fun resetImportState() {
        _uiState.value = _uiState.value.copy(importSuccess = false, importError = null)
    }
}
