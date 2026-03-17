package com.example.secureselfievault.ui.gallery

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.secureselfievault.data.VaultPhoto
import com.example.secureselfievault.ui.theme.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    onNavigateToCamera: () -> Unit,
    onUserInteraction: () -> Unit,
    vm: GalleryViewModel = viewModel(factory = galleryViewModelFactory(LocalContext.current))
) {
    val state by vm.uiState.collectAsState()
    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VaultBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(colors = listOf(VaultSurface, Color.Transparent))
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                if (state.isSelectionMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUserInteraction(); vm.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = VaultOnBg)
                        }
                        Text("${state.selectedPhotos.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultOnBg, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onUserInteraction(); showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = VaultError)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Photos", fontWeight = FontWeight.Bold,
                                fontSize = 22.sp, color = VaultOnBg)
                            Text("${state.photos.size} secure photo${if (state.photos.size != 1) "s" else ""}",
                                fontSize = 12.sp, color = VaultSubtext)
                        }
                        Box {
                            IconButton(onClick = { onUserInteraction(); showSortMenu = true }) {
                                Icon(Icons.Default.Sort, contentDescription = "Sort", tint = VaultSubtext)
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier.background(VaultSurface2)
                            ) {
                                listOf(
                                    SortOrder.DATE_DESC to "Newest first",
                                    SortOrder.DATE_ASC  to "Oldest first",
                                    SortOrder.NAME_ASC  to "Name"
                                ).forEach { (order, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, color = VaultOnBg) },
                                        onClick = { vm.setSortOrder(order); showSortMenu = false },
                                        leadingIcon = {
                                            if (state.sortOrder == order)
                                                Icon(Icons.Default.Check, null, tint = VaultPrimary)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VaultPrimary)
                }
            } else if (state.photos.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(VaultSurface2, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = VaultSubtext.copy(alpha = 0.5f))
                        }
                        Text("No photos yet", fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold, color = VaultOnBg.copy(alpha = 0.7f))
                        Text("Tap + to take a secure selfie",
                            fontSize = 13.sp, color = VaultSubtext)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.photos, key = { it.name }) { photo ->
                        PhotoThumbnail(
                            photo = photo,
                            thumbnail = state.thumbnails[photo.name],
                            isSelected = state.selectedPhotos.contains(photo.name),
                            isSelectionMode = state.isSelectionMode,
                            onClick = {
                                onUserInteraction()
                                if (state.isSelectionMode) vm.toggleSelection(photo)
                                else vm.openPreview(photo)
                            },
                            onLongClick = { onUserInteraction(); vm.toggleSelection(photo) }
                        )
                    }
                }
            }
        }

        // FAB
        AnimatedVisibility(
            visible = !state.isSelectionMode,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            enter = scaleIn(), exit = scaleOut()
        ) {
            FloatingActionButton(
                onClick = { onUserInteraction(); onNavigateToCamera() },
                containerColor = VaultPrimary,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Take photo", tint = Color.White)
            }
        }

        // Full-screen preview
        state.previewPhoto?.let { (photo, bitmap) ->
            FullScreenPreview(
                bitmap = bitmap,
                currentIndex = state.previewIndex,
                totalCount = state.photos.size,
                onClose = { onUserInteraction(); vm.closePreview() },
                onDelete = { onUserInteraction(); vm.delete(photo); vm.closePreview() },
                onSwipeLeft = { onUserInteraction(); vm.navigatePreview(1) },
                onSwipeRight = { onUserInteraction(); vm.navigatePreview(-1) }
            )
        }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = VaultSurface2,
                title = { Text("Delete ${state.selectedPhotos.size} photos?", color = VaultOnBg) },
                text = { Text("This cannot be undone.", color = VaultSubtext) },
                confirmButton = {
                    TextButton(onClick = { vm.deleteSelected(); showDeleteConfirm = false }) {
                        Text("Delete", color = VaultError)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel", color = VaultSubtext)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoThumbnail(
    photo: VaultPhoto,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(VaultSurface2)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(
                if (isSelected) Modifier.border(2.dp, VaultPrimary, RoundedCornerShape(10.dp))
                else Modifier
            )
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(VaultSurface2, VaultSurface3)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null,
                    tint = VaultSubtext.copy(alpha = 0.3f), modifier = Modifier.size(24.dp))
            }
        }

        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isSelected) VaultPrimary.copy(alpha = 0.35f)
                        else Color.Black.copy(alpha = 0.25f)
                    )
            )
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null,
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp),
                    tint = VaultPrimary)
            }
        }
    }
}

@Composable
private fun FullScreenPreview(
    bitmap: ImageBitmap,
    currentIndex: Int,
    totalCount: Int,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffset < -80f) onSwipeLeft()
                        else if (dragOffset > 80f) onSwipeRight()
                        dragOffset = 0f
                    },
                    onHorizontalDrag = { _, delta -> dragOffset += delta }
                )
            }
    ) {
        AnimatedContent(targetState = bitmap,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "preview") { bmp ->
            Image(bitmap = bmp, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }

        // Gradient overlays top/bottom
        Box(modifier = Modifier.fillMaxWidth().height(100.dp).align(Alignment.TopCenter)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(0.6f), Color.Transparent))))
        Box(modifier = Modifier.fillMaxWidth().height(80.dp).align(Alignment.BottomCenter)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.5f)))))

        // Counter pill
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .background(Color.Black.copy(0.5f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text("${currentIndex + 1} / $totalCount",
                color = Color.White.copy(0.9f), fontSize = 12.sp)
        }

        // Controls
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = VaultError)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        if (currentIndex > 0)
            Icon(Icons.Default.ChevronLeft, null,
                modifier = Modifier.align(Alignment.CenterStart).padding(8.dp),
                tint = Color.White.copy(0.5f))
        if (currentIndex < totalCount - 1)
            Icon(Icons.Default.ChevronRight, null,
                modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp),
                tint = Color.White.copy(0.5f))
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = VaultSurface2,
            title = { Text("Delete this photo?", color = VaultOnBg) },
            text = { Text("This cannot be undone.", color = VaultSubtext) },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteConfirm = false }) {
                    Text("Delete", color = VaultError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = VaultSubtext)
                }
            }
        )
    }
}

fun galleryViewModelFactory(context: Context) = object : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return GalleryViewModel(context.applicationContext) as T
    }
}
