package com.tn.imagic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tn.imagic.ui.theme.ImagicColors
import java.io.File

/**
 * Full-screen CameraX scan screen mirroring whouare's CameraScanScreen UX:
 * - Edge-to-edge live camera preview (TextureView COMPATIBLE mode for guaranteed rendering)
 * - Animated corner reticle & scan line overlay
 * - Floating top bar (Back, Settings with API key dot, Torch/Flash, Switch Camera)
 * - Floating bottom controls (Gallery Photo Picker, Gold Shutter Scan button, Realistic mode pill)
 */
@Composable
fun ScanScreen(
    hasApiKey: Boolean,
    isProcessing: Boolean,
    processingMessage: String,
    onCapturedAndGenerate: (Bitmap, String) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onOpenSettings: () -> Unit,
    onBackToHome: () -> Unit,
    onError: (String) -> Unit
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(onBack = onBackToHome)

    if (hasCameraPermission) {
        ActiveImagicCamera(
            hasApiKey = hasApiKey,
            isProcessing = isProcessing,
            processingMessage = processingMessage,
            onCapturedAndGenerate = onCapturedAndGenerate,
            onPickGalleryUri = onPickGalleryUri,
            onOpenSettings = onOpenSettings,
            onBackToHome = onBackToHome,
            onError = onError
        )
    } else {
        PermissionRequestView(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onBackToHome = onBackToHome
        )
    }
}

@Composable
private fun ActiveImagicCamera(
    hasApiKey: Boolean,
    isProcessing: Boolean,
    processingMessage: String,
    onCapturedAndGenerate: (Bitmap, String) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onOpenSettings: () -> Unit,
    onBackToHome: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var useFrontCamera by remember { mutableStateOf(false) }
    var isTorchOn by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickGalleryUri(uri)
        }
    }

    fun triggerCapture() {
        if (isCapturing || isProcessing) return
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
                        onCapturedAndGenerate(bitmap, "Scan Kamera")
                    } else {
                        onError("Gagal membaca hasil jepretan kamera.")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    tempFile.delete()
                    onError("Gagal mengambil foto dari kamera.")
                }
            }
        )
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null

        previewView.post {
            cameraProviderFuture.addListener({
                runCatching {
                    val provider = cameraProviderFuture.get()
                    providerRef = provider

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
                    val bound = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageCapture
                    )
                    activeCamera = bound
                    if (useFrontCamera) {
                        isTorchOn = false
                    } else {
                        bound.cameraControl.enableTorch(isTorchOn)
                    }
                }.onFailure {
                    onError("Kamera tidak dapat dimulai. Pastikan izin aktif dan tidak dipakai aplikasi lain.")
                }
            }, executor)
        }

        onDispose {
            runCatching {
                activeCamera?.cameraControl?.enableTorch(false)
                providerRef?.unbindAll()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ImagicColors.DeepNavy)
    ) {
        // Full-screen live camera preview (no rounded clip, no Crossfade)
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Viewfinder reticle overlay (inspired by whouare FaceOverlay)
        ViewfinderOverlay(
            isAnimating = isProcessing || isCapturing,
            color = if (isProcessing || isCapturing) ImagicColors.GoldLight else ImagicColors.EmeraldLight
        )

        // Floating Top Bar (whouare style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBackToHome,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ImagicColors.NavyBlue.copy(alpha = 0.80f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Home",
                        tint = ImagicColors.TextPrimary
                    )
                }

                Text(
                    text = "Scan Realistic",
                    color = ImagicColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ImagicColors.NavyBlue.copy(alpha = 0.80f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Pengaturan AI",
                        tint = if (hasApiKey) ImagicColors.EmeraldLight else ImagicColors.GoldLight
                    )
                }

                if (!useFrontCamera) {
                    IconButton(
                        onClick = {
                            val next = !isTorchOn
                            isTorchOn = next
                            activeCamera?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isTorchOn) ImagicColors.Gold.copy(alpha = 0.92f)
                                else ImagicColors.NavyBlue.copy(alpha = 0.80f)
                            )
                    ) {
                        Icon(
                            imageVector = if (isTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Lampu Flash",
                            tint = if (isTorchOn) Color(0xFF1F1400) else ImagicColors.TextPrimary
                        )
                    }
                }

                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ImagicColors.NavyBlue.copy(alpha = 0.80f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = "Ganti Kamera",
                        tint = ImagicColors.TextPrimary
                    )
                }
            }
        }

        // Bottom Floating Bar (whouare style)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isProcessing || isCapturing) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ImagicColors.DeepNavy.copy(alpha = 0.86f))
                        .border(1.dp, ImagicColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = ImagicColors.GoldLight,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = processingMessage.ifBlank { "Membuat image realistis..." },
                        color = ImagicColors.GoldLight,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = "Arahkan objek atau sketsa ke dalam frame, lalu ketuk Scan",
                    color = ImagicColors.TextPrimary.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ImagicColors.DeepNavy.copy(alpha = 0.65f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Photo Picker
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(ImagicColors.NavyBlue.copy(alpha = 0.82f))
                        .border(1.dp, ImagicColors.Emerald.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Upload dari Galeri",
                        tint = ImagicColors.EmeraldLight,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Main Shutter / Scan & Buat Image Realistis Button
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(ImagicColors.Gold)
                        .border(4.dp, Color.White, CircleShape)
                        .clickable(enabled = !isCapturing && !isProcessing) { triggerCapture() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCapturing || isProcessing) {
                        CircularProgressIndicator(
                            color = Color(0xFF1F1400),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Scan & Buat Image Realistis",
                            tint = Color(0xFF1F1400),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Realistic AI Badge Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ImagicColors.CorporateDarkGreen.copy(alpha = 0.88f))
                        .border(1.dp, ImagicColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .clickable(onClick = onOpenSettings)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ImagicColors.GoldLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (hasApiKey) "AI On" else "Realistis",
                        color = ImagicColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewfinderOverlay(
    isAnimating: Boolean,
    color: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val sweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweep"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val frameW = size.width * 0.78f
        val frameH = size.height * 0.46f
        val left = (size.width - frameW) / 2f
        val top = (size.height - frameH) / 2f - size.height * 0.03f
        val right = left + frameW
        val bottom = top + frameH
        val cornerLen = 42.dp.toPx()
        val stroke = 4.dp.toPx()

        // Top-left
        drawLine(color, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
        drawLine(color, Offset(left, top), Offset(left, top + cornerLen), stroke, StrokeCap.Round)
        // Top-right
        drawLine(color, Offset(right - cornerLen, top), Offset(right, top), stroke, StrokeCap.Round)
        drawLine(color, Offset(right, top), Offset(right, top + cornerLen), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(color, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke, StrokeCap.Round)
        drawLine(color, Offset(left, bottom - cornerLen), Offset(left, bottom), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(color, Offset(right - cornerLen, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
        drawLine(color, Offset(right, bottom - cornerLen), Offset(right, bottom), stroke, StrokeCap.Round)

        if (isAnimating) {
            val scanY = top + (bottom - top) * sweep
            drawLine(
                color = ImagicColors.GoldLight.copy(alpha = 0.85f),
                start = Offset(left + 12f, scanY),
                end = Offset(right - 12f, scanY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PermissionRequestView(
    onRequestPermission: () -> Unit,
    onBackToHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImagicColors.DeepNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = ImagicColors.EmeraldLight,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Izin Kamera Diperlukan",
            color = ImagicColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Imagic membutuhkan akses kamera untuk memindai objek atau sketsa dan mengubahnya menjadi gambar realistis & short movie.",
            color = ImagicColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(
                containerColor = ImagicColors.Emerald,
                contentColor = Color(0xFF032318)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Izinkan Kamera", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onBackToHome) {
            Text("Kembali ke Home", color = ImagicColors.GoldLight)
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
