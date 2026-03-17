package com.example.secureselfievault.ui.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

@Composable
fun CameraScreen(
    onPhotoSaved: () -> Unit,
    onBack: () -> Unit,
    onUserInteraction: () -> Unit,
    vm: CameraViewModel = viewModel(factory = cameraViewModelFactory(LocalContext.current))
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by vm.uiState.collectAsState()

    val imageCaptureRef = remember { mutableStateOf<ImageCapture?>(null) }
    val cameraProviderRef = remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var isFrontCamera by remember { mutableStateOf(true) }
    var timerSeconds by remember { mutableIntStateOf(0) } // 0 = off, 3, 5
    var countdown by remember { mutableIntStateOf(0) }
    var isCountingDown by remember { mutableStateOf(false) }
    var showFlash by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }

    // Rebuild camera when lens changes
    val rebuildCamera: (PreviewView) -> Unit = { previewView ->
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            cameraProviderRef.value = cameraProvider
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            imageCaptureRef.value = imageCapture
            val lensFacing = if (isFrontCamera) CameraSelector.LENS_FACING_FRONT
                             else CameraSelector.LENS_FACING_BACK
            val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
            } catch (e: Exception) { e.printStackTrace() }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(state.savedSuccess) {
        if (state.savedSuccess) {
            showFlash = true
            delay(200)
            showFlash = false
            vm.resetState()
            onPhotoSaved()
        }
    }

    // Countdown coroutine
    LaunchedEffect(isCountingDown) {
        if (isCountingDown) {
            while (countdown > 0) {
                delay(1000)
                countdown--
            }
            isCountingDown = false
            capturePhoto(context, imageCaptureRef.value, cameraExecutor) { bytes ->
                vm.saveCapture(bytes)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Camera preview
        val previewViewRef = remember { mutableStateOf<PreviewView?>(null) }
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).also { pv ->
                    previewViewRef.value = pv
                    rebuildCamera(pv)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Rebuild on lens switch
        LaunchedEffect(isFrontCamera) {
            previewViewRef.value?.let { rebuildCamera(it) }
        }

        // Flash overlay on capture
        AnimatedVisibility(
            visible = showFlash,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize().background(Color.White))
        }

        // Countdown overlay
        if (isCountingDown && countdown > 0) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = countdown.toString(),
                    fontSize = 96.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Back button
        IconButton(
            onClick = { onUserInteraction(); onBack() },
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        // Top right controls
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Timer button
            Box {
                IconButton(onClick = { onUserInteraction(); showTimerMenu = true }) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = "Timer",
                        tint = if (timerSeconds > 0) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                DropdownMenu(expanded = showTimerMenu, onDismissRequest = { showTimerMenu = false }) {
                    listOf(0 to "Off", 3 to "3s", 5 to "5s").forEach { (s, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { timerSeconds = s; showTimerMenu = false }
                        )
                    }
                }
            }
            // Switch camera
            IconButton(onClick = { onUserInteraction(); isFrontCamera = !isFrontCamera }) {
                Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
            }
        }

        // Bottom controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 48.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.isSaving || isCountingDown) {
                CircularProgressIndicator(color = Color.White)
            } else {
                // Capture button
                Button(
                    onClick = {
                        onUserInteraction()
                        if (timerSeconds > 0) {
                            countdown = timerSeconds
                            isCountingDown = true
                        } else {
                            capturePhoto(context, imageCaptureRef.value, cameraExecutor) { bytes ->
                                vm.saveCapture(bytes)
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(72.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    contentPadding = PaddingValues(0.dp),
                    elevation = ButtonDefaults.buttonElevation(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            }
        }

        state.error?.let { err ->
            Snackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                Text(err, color = Color.White)
            }
        }
    }
}

private fun capturePhoto(
    context: Context,
    imageCapture: ImageCapture?,
    executor: java.util.concurrent.Executor,
    onCaptured: (ByteArray) -> Unit
) {
    imageCapture ?: return
    imageCapture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
            val bytes = imageProxyToByteArray(image)
            image.close()
            onCaptured(bytes)
        }
        override fun onError(exception: ImageCaptureException) {
            exception.printStackTrace()
        }
    })
}

private fun imageProxyToByteArray(image: ImageProxy): ByteArray {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val rotationDegrees = image.imageInfo.rotationDegrees
    if (rotationDegrees != 0) {
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        val out = ByteArrayOutputStream()
        rotated.compress(Bitmap.CompressFormat.JPEG, 90, out)
        return out.toByteArray()
    }
    return bytes
}

fun cameraViewModelFactory(context: Context) = object : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return CameraViewModel(context.applicationContext) as T
    }
}
