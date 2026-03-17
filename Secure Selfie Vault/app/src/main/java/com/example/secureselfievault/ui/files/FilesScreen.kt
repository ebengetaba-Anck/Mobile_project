package com.example.secureselfievault.ui.files

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.secureselfievault.data.VaultFile
import com.example.secureselfievault.data.VaultFileType
import com.example.secureselfievault.ui.components.GlassCard
import com.example.secureselfievault.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilesScreen(
    onUserInteraction: () -> Unit,
    vm: FilesViewModel = viewModel(factory = filesViewModelFactory(LocalContext.current))
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        onUserInteraction()
        val mimeType = context.contentResolver.getType(uri)
        val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            cursor.moveToFirst()
            if (idx >= 0) cursor.getString(idx) else "file_${System.currentTimeMillis()}"
        } ?: "file_${System.currentTimeMillis()}"
        val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: return@rememberLauncherForActivityResult
        vm.importFile(bytes, name, mimeType)
    }

    LaunchedEffect(state.importSuccess) {
        if (state.importSuccess) vm.resetImportState()
    }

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
                        Brush.verticalGradient(
                            colors = listOf(VaultSurface, Color.Transparent)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                if (state.isSelectionMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUserInteraction(); vm.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = VaultOnBg)
                        }
                        Text(
                            "${state.selectedFiles.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultOnBg,
                            modifier = Modifier.weight(1f)
                        )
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
                            Text("Secure Files", fontWeight = FontWeight.Bold,
                                fontSize = 22.sp, color = VaultOnBg)
                            Text("${state.files.size} encrypted file${if (state.files.size != 1) "s" else ""}",
                                fontSize = 12.sp, color = VaultSubtext)
                        }
                    }
                }
            }

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VaultPrimary)
                }
            } else if (state.files.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(VaultSurface2, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = VaultSubtext.copy(alpha = 0.5f))
                        }
                        Text("No files yet", fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                            color = VaultOnBg.copy(alpha = 0.7f))
                        Text("Tap + to import a file securely",
                            fontSize = 13.sp, color = VaultSubtext)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.files, key = { it.file.name }) { file ->
                        val isSelected = state.selectedFiles.contains(file.file.name)
                        FileItem(
                            file = file,
                            isSelected = isSelected,
                            isSelectionMode = state.isSelectionMode,
                            onClick = { onUserInteraction()
                                if (state.isSelectionMode) vm.toggleSelection(file) },
                            onLongClick = { onUserInteraction(); vm.toggleSelection(file) },
                            onDelete = { onUserInteraction(); vm.delete(file) }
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
                onClick = {
                    onUserInteraction()
                    filePicker.launch(arrayOf("*/*"))
                },
                containerColor = VaultPrimary,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Import file", tint = Color.White)
            }
        }

        // Error snackbar
        state.importError?.let { err ->
            Snackbar(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                containerColor = VaultError.copy(alpha = 0.9f)
            ) { Text(err, color = Color.White) }
        }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = VaultSurface2,
                title = { Text("Delete ${state.selectedFiles.size} files?", color = VaultOnBg) },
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
private fun FileItem(
    file: VaultFile,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(file.createdAt) {
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(file.createdAt))
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(
                if (isSelected) Modifier.border(1.5.dp, VaultPrimary, RoundedCornerShape(20.dp))
                else Modifier
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // File type icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        fileTypeColor(file.type).copy(alpha = 0.15f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    fileTypeIcon(file.type),
                    contentDescription = null,
                    tint = fileTypeColor(file.type),
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    file.displayName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = VaultOnBg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(file.sizeLabel, fontSize = 11.sp, color = VaultSubtext)
                    Text("·", fontSize = 11.sp, color = VaultSubtext)
                    Text(dateStr, fontSize = 11.sp, color = VaultSubtext)
                }
            }

            if (isSelectionMode) {
                if (isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null,
                        tint = VaultPrimary, modifier = Modifier.size(22.dp))
                } else {
                    Icon(Icons.Default.RadioButtonUnchecked, contentDescription = null,
                        tint = VaultSubtext, modifier = Modifier.size(22.dp))
                }
            } else {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete",
                        tint = VaultSubtext, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun fileTypeIcon(type: VaultFileType): ImageVector = when (type) {
    VaultFileType.IMAGE    -> Icons.Default.Image
    VaultFileType.PDF      -> Icons.Default.PictureAsPdf
    VaultFileType.VIDEO    -> Icons.Default.VideoFile
    VaultFileType.AUDIO    -> Icons.Default.AudioFile
    VaultFileType.DOCUMENT -> Icons.Default.Description
    VaultFileType.OTHER    -> Icons.Default.InsertDriveFile
}

private fun fileTypeColor(type: VaultFileType): Color = when (type) {
    VaultFileType.IMAGE    -> Color(0xFF8B7CF8)
    VaultFileType.PDF      -> Color(0xFFFF6B6B)
    VaultFileType.VIDEO    -> Color(0xFF06D6A0)
    VaultFileType.AUDIO    -> Color(0xFFFFB347)
    VaultFileType.DOCUMENT -> Color(0xFF4FC3F7)
    VaultFileType.OTHER    -> Color(0xFF9E9E9E)
}

fun filesViewModelFactory(context: Context) = object : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return FilesViewModel(context.applicationContext) as T
    }
}
