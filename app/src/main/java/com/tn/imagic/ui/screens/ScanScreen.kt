package com.tn.imagic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.ui.theme.ImagicColors
import java.io.File

@Composable
fun ScanScreen(
    uiState: ImagicUiState,
    onImageCapturedOrPicked: (Bitmap, String) -> Unit,
    onClearImage: () -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onScanAndEnhance: (Bitmap?, String?) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showCamera by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var pendingAutoScan by remember { mutableStateOf(false) }
    var captureAction by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    // Automatically activate camera on first open when permission is already granted and no photo is loaded
    LaunchedEffect(hasCameraPermission, uiState.sourceBitmap) {
        if (hasCameraPermission && uiState.sourceBitmap == null) {
            showCamera = true
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            showCamera = true
        } else {
            pendingAutoScan = false
            onError("Izin kamera ditolak. Silakan izinkan kamera di pengaturan HP atau Upload dari Galeri.")
        }
    }

    // Android Photo Picker — no READ_EXTERNAL_STORAGE / READ_MEDIA_IMAGES permission needed!
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showCamera = false
            onPickGalleryUri(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live CameraX Preview OR Captured/Uploaded Image OR Empty Viewfinder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ImagicColors.NavyBlue)
                .border(
                    width = 1.4.dp,
                    color = if (showCamera) ImagicColors.Gold.copy(alpha = 0.8f)
                    else ImagicColors.Emerald.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (showCamera && hasCameraPermission) {
                CameraXPreviewBox(
                    useFrontCamera = useFrontCamera,
                    onSwitchCamera = { useFrontCamera = !useFrontCamera },
                    onClose = {
                        showCamera = false
                        pendingAutoScan = false
                    },
                    onCaptureReady = { action -> captureAction = action },
                    onCaptureSuccess = { bitmap, autoEnhance ->
                        showCamera = false
                        if (autoEnhance || pendingAutoScan) {
                            pendingAutoScan = false
                            onScanAndEnhance(bitmap, "Tangkapan Kamera")
                        } else {
                            onImageCapturedOrPicked(bitmap, "Tangkapan Kamera")
                        }
                    },
                    onCaptureError = { msg ->
                        pendingAutoScan = false
                        showCamera = false
                        onError(msg)
                    }
                )
            } else if (uiState.sourceBitmap != null) {
                Image(
                    bitmap = remember(uiState.sourceBitmap) { uiState.sourceBitmap.asImageBitmap() },
                    contentDescription = uiState.sourceLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                ViewfinderBadge(
                    label = uiState.sourceLabel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )

                IconButton(
                    onClick = {
                        onClearImage()
                        if (hasCameraPermission) {
                            showCamera = true
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ImagicColors.DeepNavy.copy(alpha = 0.8f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus gambar",
                        tint = ImagicColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                // Clean empty viewfinder — no default images!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(ImagicColors.CorporateDarkGreen.copy(alpha = 0.7f))
                            .border(1.5.dp, ImagicColors.Emerald.copy(alpha = 0.6f), CircleShape)
                            .clickable {
                                if (hasCameraPermission) {
                                    showCamera = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Aktifkan Kamera",
                            tint = ImagicColors.EmeraldLight,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = if (hasCameraPermission) "Ketuk untuk menyalakan kamera"
                        else "Izinkan kamera untuk mulai memindai",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ImagicColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Atau upload gambar langsung dari galeri perangkat Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImagicColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Camera & Gallery Picker Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (hasCameraPermission) {
                        showCamera = !showCamera
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ImagicColors.Emerald.copy(alpha = 0.75f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.SurfaceCard,
                    contentColor = ImagicColors.EmeraldLight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showCamera) "Tutup Kamera" else "Buka Kamera",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ImagicColors.Gold.copy(alpha = 0.75f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.SurfaceCard,
                    contentColor = ImagicColors.GoldLight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Upload dari Galeri",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Primary CTA: Always actionable!
        // - If live camera is open: captures a photo and immediately creates the enhanced image.
        // - If an image is already loaded: enhances it and moves to Step 2.
        // - If neither: requests permission / opens camera so user can scan right away.
        Button(
            onClick = {
                when {
                    showCamera && hasCameraPermission -> {
                        val trigger = captureAction
                        if (trigger != null) {
                            pendingAutoScan = true
                            trigger(true)
                        } else {
                            onError("Kamera sedang bersiap, coba ketuk sekali lagi.")
                        }
                    }
                    uiState.sourceBitmap != null -> {
                        onScanAndEnhance(null, null)
                    }
                    hasCameraPermission -> {
                        showCamera = true
                    }
                    else -> {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            },
            enabled = !uiState.isProcessing,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color(0xFF042217),
                disabledContainerColor = ImagicColors.OutlineSubtle
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (!uiState.isProcessing) {
                            Brush.horizontalGradient(
                                listOf(
                                    ImagicColors.Emerald,
                                    ImagicColors.EmeraldLight,
                                    ImagicColors.GoldLight
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    ImagicColors.CorporateDarkGreen,
                                    ImagicColors.NavyBlue
                                )
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isProcessing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ImagicColors.GoldLight,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = uiState.processingMessage.ifBlank { "Memproses..." },
                            color = ImagicColors.TextPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (showCamera) Icons.Rounded.CameraAlt else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF042217),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Scan & Buat Image",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFF042217)
                        )
                    }
                }
            }
        }

        Text(
            text = "Upload menggunakan Android Photo Picker sistem tanpa izin penyimpanan penuh.",
            style = MaterialTheme.typography.labelSmall,
            color = ImagicColors.TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun ViewfinderBadge(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ImagicColors.DeepNavy.copy(alpha = 0.82f))
            .border(1.dp, ImagicColors.Emerald.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ImagicColors.EmeraldLight
        )
    }
}

@Composable
private fun CameraXPreviewBox(
    useFrontCamera: Boolean,
    onSwitchCamera: () -> Unit,
    onClose: () -> Unit,
    onCaptureReady: ((Boolean) -> Unit) -> Unit,
    onCaptureSuccess: (Bitmap, Boolean) -> Unit,
    onCaptureError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // TextureView (COMPATIBLE mode) avoids black/invisible SurfaceView glitches inside Compose rounded clips!
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    var isCapturing by remember { mutableStateOf(false) }

    fun takePhoto(autoEnhance: Boolean) {
        if (isCapturing) return
        isCapturing = true
        val tempFile = File(context.cacheDir, "imagic_tmp_capture_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    val bitmap = decodeAndRotateBitmap(tempFile, useFrontCamera)
                    tempFile.delete()
                    if (bitmap != null) {
                        onCaptureSuccess(bitmap, autoEnhance)
                    } else {
                        onCaptureError("Gagal membaca hasil jepretan kamera.")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    tempFile.delete()
                    onCaptureError("Gagal mengambil foto dari kamera.")
                }
            }
        )
    }

    LaunchedEffect(imageCapture, useFrontCamera) {
        onCaptureReady { autoEnhance -> takePhoto(autoEnhance) }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var cameraProvider: ProcessCameraProvider? = null

        previewView.post {
            cameraProviderFuture.addListener({
                runCatching {
                    val provider = cameraProviderFuture.get()
                    cameraProvider = provider

                    val selector = when {
                        useFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> throw IllegalStateException("Tidak ada kamera tersedia")
                    }

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageCapture
                    )
                }.onFailure {
                    onCaptureError("Kamera tidak dapat dimulai. Pastikan izin kamera aktif dan tidak sedang dipakai aplikasi lain.")
                }
            }, executor)
        }

        onDispose {
            runCatching {
                cameraProvider?.unbindAll()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Top controls: Switch camera & close
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onSwitchCamera,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ImagicColors.DeepNavy.copy(alpha = 0.78f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = "Ganti Kamera",
                    tint = ImagicColors.GoldLight,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ImagicColors.DeepNavy.copy(alpha = 0.78f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup Kamera",
                    tint = ImagicColors.TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Capture Shutter Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(60.dp)
                .clip(CircleShape)
                .background(ImagicColors.Gold)
                .border(3.dp, ImagicColors.TextPrimary, CircleShape)
                .clickable(enabled = !isCapturing) { takePhoto(autoEnhance = false) },
            contentAlignment = Alignment.Center
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    color = Color(0xFF1F1400),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "Ambil Foto",
                    tint = Color(0xFF1F1400),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

private fun decodeAndRotateBitmap(file: File, mirrorHorizontal: Boolean): Bitmap? {
    val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val rotationDegrees = runCatching {
        val exif = ExifInterface(file.absolutePath)
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)

    if (rotationDegrees == 0f && !mirrorHorizontal) return raw

    val matrix = Matrix().apply {
        if (rotationDegrees != 0f) postRotate(rotationDegrees)
        if (mirrorHorizontal) postScale(-1f, 1f)
    }
    return runCatching {
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) raw.recycle()
        transformed
    }.getOrDefault(raw)
}
