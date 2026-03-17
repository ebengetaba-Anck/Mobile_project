package com.example.secureselfievault.ui.gallery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureselfievault.core.ThumbnailCache
import com.example.secureselfievault.data.VaultPhoto
import com.example.secureselfievault.data.VaultRepository
import com.example.secureselfievault.domain.usecase.DeletePhotoUseCase
import com.example.secureselfievault.domain.usecase.GetPhotosUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SortOrder { DATE_DESC, DATE_ASC, NAME_ASC }

data class GalleryUiState(
    val photos: List<VaultPhoto> = emptyList(),
    val isLoading: Boolean = false,
    val previewPhoto: Pair<VaultPhoto, ImageBitmap>? = null,
    val previewIndex: Int = 0,
    val selectedPhotos: Set<String> = emptySet(),
    val isSelectionMode: Boolean = false,
    val sortOrder: SortOrder = SortOrder.DATE_DESC,
    val thumbnails: Map<String, Bitmap> = emptyMap()
)

class GalleryViewModel(private val context: Context) : ViewModel() {

    private val repo = VaultRepository(context)
    private val getPhotos = GetPhotosUseCase(repo)
    private val deletePhoto = DeletePhotoUseCase(repo)

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState

    init { loadPhotos() }

    fun loadPhotos() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val photos = sorted(getPhotos(), _uiState.value.sortOrder)
            _uiState.value = _uiState.value.copy(photos = photos, isLoading = false)
            loadThumbnails(photos)
        }
    }

    private fun loadThumbnails(photos: List<VaultPhoto>) {
        photos.forEach { photo ->
            viewModelScope.launch(Dispatchers.IO) {
                val cached = ThumbnailCache.get(photo.name)
                if (cached != null) {
                    addThumbnail(photo.name, cached)
                    return@launch
                }
                try {
                    val bytes = repo.loadPhotoBytes(photo)
                    val full = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@launch
                    val thumb = createThumbnail(full, 200)
                    ThumbnailCache.put(photo.name, thumb)
                    addThumbnail(photo.name, thumb)
                } catch (e: Exception) { /* skip broken file */ }
            }
        }
    }

    private suspend fun addThumbnail(name: String, bitmap: Bitmap) {
        withContext(Dispatchers.Main) {
            _uiState.value = _uiState.value.copy(
                thumbnails = _uiState.value.thumbnails + (name to bitmap)
            )
        }
    }

    private fun createThumbnail(source: Bitmap, size: Int): Bitmap {
        val ratio = minOf(size.toFloat() / source.width, size.toFloat() / source.height)
        return Bitmap.createScaledBitmap(
            source,
            (source.width * ratio).toInt(),
            (source.height * ratio).toInt(),
            true
        )
    }

    fun openPreview(photo: VaultPhoto) {
        val index = _uiState.value.photos.indexOf(photo)
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = repo.loadPhotoBytes(photo)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            if (bitmap != null) {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        previewPhoto = photo to bitmap,
                        previewIndex = index
                    )
                }
            }
        }
    }

    fun navigatePreview(delta: Int) {
        val photos = _uiState.value.photos
        val newIndex = (_uiState.value.previewIndex + delta).coerceIn(0, photos.size - 1)
        if (newIndex != _uiState.value.previewIndex) openPreview(photos[newIndex])
    }

    fun closePreview() {
        _uiState.value = _uiState.value.copy(previewPhoto = null)
    }

    // Selection mode
    fun toggleSelection(photo: VaultPhoto) {
        val current = _uiState.value.selectedPhotos.toMutableSet()
        if (current.contains(photo.name)) current.remove(photo.name) else current.add(photo.name)
        _uiState.value = _uiState.value.copy(
            selectedPhotos = current,
            isSelectionMode = current.isNotEmpty()
        )
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedPhotos = emptySet(), isSelectionMode = false)
    }

    fun deleteSelected() {
        val toDelete = _uiState.value.photos.filter {
            _uiState.value.selectedPhotos.contains(it.name)
        }
        viewModelScope.launch(Dispatchers.IO) {
            toDelete.forEach { photo ->
                deletePhoto(photo)
                ThumbnailCache.remove(photo.name)
            }
            withContext(Dispatchers.Main) { clearSelection() }
            loadPhotos()
        }
    }

    fun delete(photo: VaultPhoto) {
        viewModelScope.launch(Dispatchers.IO) {
            deletePhoto(photo)
            ThumbnailCache.remove(photo.name)
            loadPhotos()
        }
    }

    fun setSortOrder(order: SortOrder) {
        val sorted = sorted(_uiState.value.photos, order)
        _uiState.value = _uiState.value.copy(photos = sorted, sortOrder = order)
    }

    private fun sorted(photos: List<VaultPhoto>, order: SortOrder) = when (order) {
        SortOrder.DATE_DESC -> photos.sortedByDescending { it.createdAt }
        SortOrder.DATE_ASC  -> photos.sortedBy { it.createdAt }
        SortOrder.NAME_ASC  -> photos.sortedBy { it.name }
    }
}
