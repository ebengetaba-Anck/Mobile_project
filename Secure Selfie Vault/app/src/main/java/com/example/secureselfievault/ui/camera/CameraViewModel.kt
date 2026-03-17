package com.example.secureselfievault.ui.camera

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureselfievault.data.VaultRepository
import com.example.secureselfievault.domain.usecase.SavePhotoUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class CameraUiState(
    val isSaving: Boolean = false,
    val savedSuccess: Boolean = false,
    val error: String? = null
)

class CameraViewModel(context: Context) : ViewModel() {

    private val savePhoto = SavePhotoUseCase(VaultRepository(context))

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState

    fun saveCapture(imageBytes: ByteArray) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = CameraUiState(isSaving = true)
            try {
                savePhoto(imageBytes)
                _uiState.value = CameraUiState(savedSuccess = true)
            } catch (e: Exception) {
                _uiState.value = CameraUiState(error = e.message)
            }
        }
    }

    fun resetState() {
        _uiState.value = CameraUiState()
    }
}
