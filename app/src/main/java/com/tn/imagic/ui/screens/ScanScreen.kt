package com.tn.imagic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalCafe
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
import com.tn.imagic.data.SketchPreset
import com.tn.imagic.ui.theme.ImagicColors
import java.io.File

@Composable
fun ScanScreen(
    uiState: ImagicUiState,
    onPresetSelected: (SketchPreset) -> Unit,
    onImageCapturedOrPicked: (Bitmap, String) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onScanAndEnhance: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCamera by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            showCamera = true
        } else {
            onError("Izin kamera ditolak. Anda tetap bisa Upload dari Galeri atau pilih Preset.")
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
        // Preview / CameraX area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ImagicColors.NavyBlue)
                .border(
                    width = 1.2.dp,
                    color = if (showCamera) ImagicColors.Gold.copy(alpha = 0.7f)
                    else ImagicColors.Emerald.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (showCamera && hasCameraPermission) {
                CameraXPreviewBox(
                    onClose = { showCamera = false },
                    onCaptureSuccess = { bitmap ->
                        showCamera = false
                        onImageCapturedOrPicked(bitmap, "Tangkapan Kamera")
                    },
                    onCaptureError = { msg ->
                        showCamera = false
                        onError(msg)
                    }
                )
            } else {
                val bitmap = uiState.sourceBitmap
                if (bitmap != null) {
                    Image(
                        bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                        contentDescription = uiState.sourceLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Viewfinder corners overlay
                ViewfinderBadge(
                    label = uiState.sourceLabel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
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
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    ImagicColors.Emerald.copy(alpha = 0.7f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.SurfaceCard,
                    contentColor = ImagicColors.EmeraldLight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showCamera) "Tutup Kamera" else "Scan Kamera",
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
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    ImagicColors.Gold.copy(alpha = 0.7f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.SurfaceCard,
                    contentColor = ImagicColors.GoldLight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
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

        // Preset Simulasi Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Preset Sketsa Simulasi (Uji Cepat)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ImagicColors.TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SketchPreset.entries.forEach { preset ->
                    val isSelected =
                        uiState.selectedPreset == preset && uiState.sourceLabel.startsWith("Preset:")
                    PresetCard(
                        preset = preset,
                        isSelected = isSelected,
                        onClick = {
                            showCamera = false
                            onPresetSelected(preset)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Primary CTA right below preset choices
        Button(
            onClick = onScanAndEnhance,
            enabled = !uiState.isProcessing && uiState.sourceBitmap != null,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color(0xFF042217),
                disabledContainerColor = ImagicColors.OutlineSubtle
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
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
                            imageVector = Icons.Rounded.AutoAwesome,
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

        // Security note hint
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
private fun PresetCard(
    preset: SketchPreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (preset) {
        SketchPreset.COFFEE -> Icons.Rounded.LocalCafe
        SketchPreset.CAR -> Icons.Rounded.DirectionsCar
        SketchPreset.CAT -> Icons.Rounded.Pets
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) ImagicColors.CorporateDarkGreen else ImagicColors.SurfaceCard
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) ImagicColors.Gold else ImagicColors.OutlineSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ImagicColors.GoldLight,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(15.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(preset.accentHex).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = preset.title,
                    tint = Color(preset.accentHex),
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = preset.title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ImagicColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ImagicColors.TextMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    onClose: () -> Unit,
    onCaptureSuccess: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            }.onFailure {
                onCaptureError("Kamera tidak tersedia di perangkat ini.")
            }
        }, executor)

        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(ImagicColors.DeepNavy.copy(alpha = 0.78f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Tutup Kamera",
                tint = ImagicColors.TextPrimary
            )
        }

        // Capture Shutter Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(58.dp)
                .clip(CircleShape)
                .background(ImagicColors.Gold)
                .border(3.dp, ImagicColors.TextPrimary, CircleShape)
                .clickable {
                    val tempFile = File(context.cacheDir, "imagic_tmp_capture_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                    imageCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                val raw = BitmapFactory.decodeFile(tempFile.absolutePath)
                                tempFile.delete()
                                if (raw != null) {
                                    val rotated = if (raw.width > raw.height) {
                                        val m = Matrix().apply { postRotate(90f) }
                                        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                                    } else {
                                        raw
                                    }
                                    onCaptureSuccess(rotated)
                                } else {
                                    onCaptureError("Gagal membaca hasil jepretan kamera.")
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                tempFile.delete()
                                onCaptureError("Gagal mengambil foto dari kamera.")
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = "Ambil Foto",
                tint = Color(0xFF1F1400),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
