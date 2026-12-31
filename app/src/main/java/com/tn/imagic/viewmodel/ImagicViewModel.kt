package com.tn.imagic.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tn.imagic.data.AiEngineMode
import com.tn.imagic.data.ApiKeyStatus
import com.tn.imagic.data.AppDestination
import com.tn.imagic.data.GeminiApiClient
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.data.LocalImageEnhancer
import com.tn.imagic.data.MediaExportManager
import com.tn.imagic.data.MotionStyle
import com.tn.imagic.data.MotionVideoExporter
import com.tn.imagic.data.SecureKeyStore
import com.tn.imagic.data.StudioStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImagicViewModel(application: Application) : AndroidViewModel(application) {

    private val secureKeyStore = SecureKeyStore(application.applicationContext)
    private val geminiApiClient = GeminiApiClient()

    private val _uiState = MutableStateFlow(ImagicUiState())
    val uiState: StateFlow<ImagicUiState> = _uiState.asStateFlow()

    init {
        val hasKey = secureKeyStore.hasGeminiApiKey()
        _uiState.update {
            it.copy(
                destination = AppDestination.HOME,
                sourceBitmap = null,
                sourceLabel = "Belum ada gambar",
                enhancedBitmap = null,
                preferredEngine = secureKeyStore.getPreferredEngine(),
                hasApiKey = hasKey,
                maskedApiKey = secureKeyStore.getMaskedGeminiApiKey(),
                apiKeyStatus = if (hasKey) ApiKeyStatus.SAVED_UNTESTED else ApiKeyStatus.NOT_CONFIGURED
            )
        }
        MediaExportManager.cleanupTempFiles(application.applicationContext)
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun openHome() {
        _uiState.update { it.copy(destination = AppDestination.HOME) }
    }

    fun openCameraScan() {
        _uiState.update {
            it.copy(
                destination = AppDestination.CAMERA_SCAN,
                currentStep = StudioStep.SCAN
            )
        }
    }

    fun openImageStudio() {
        val state = _uiState.value
        if (state.sourceBitmap == null) {
            showMessage("Belum ada foto. Buka Scan Realistic atau Upload Galeri dulu.")
            return
        }
        _uiState.update {
            it.copy(
                destination = AppDestination.STUDIO,
                currentStep = StudioStep.IMAGE
            )
        }
    }

    fun openMotionStudio() {
        val state = _uiState.value
        if (state.sourceBitmap == null) {
            showMessage("Belum ada foto. Buka Scan Realistic atau Upload Galeri dulu.")
            return
        }
        val ensured = state.enhancedBitmap ?: LocalImageEnhancer.enhance(state.sourceBitmap)
        _uiState.update {
            it.copy(
                destination = AppDestination.STUDIO,
                currentStep = StudioStep.MOTION,
                enhancedBitmap = ensured
            )
        }
    }

    fun toggleAboutSheet(show: Boolean) {
        _uiState.update { it.copy(showAboutSheet = show) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun selectStep(step: StudioStep) {
        if (step == StudioStep.SCAN) {
            openCameraScan()
            return
        }
        val state = _uiState.value
        if (state.sourceBitmap == null) {
            showMessage("Ambil foto lewat Kamera atau Upload dari Galeri terlebih dahulu.")
            openCameraScan()
            return
        }
        if (state.enhancedBitmap == null) {
            val enhanced = LocalImageEnhancer.enhance(state.sourceBitmap)
            _uiState.update {
                it.copy(
                    destination = AppDestination.STUDIO,
                    currentStep = step,
                    enhancedBitmap = enhanced,
                    lastEngineUsed = AiEngineMode.LOCAL_SIMULATION
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    destination = AppDestination.STUDIO,
                    currentStep = step
                )
            }
        }
    }

    fun loadImageFromGalleryUriAndGenerate(uri: Uri) {
        viewModelScope.launch {
            val bitmap = MediaExportManager.loadSafeBitmapFromUri(getApplication(), uri)
            if (bitmap != null) {
                scanAndCreateRealisticImage(bitmap, "Galeri (Photo Picker)")
            } else {
                showMessage("Gagal memuat gambar dari Galeri. Pastikan format valid.")
            }
        }
    }

    fun selectMotionStyle(style: MotionStyle) {
        _uiState.update { it.copy(selectedMotionStyle = style) }
    }

    fun scanAndCreateRealisticImage(source: Bitmap, label: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    sourceBitmap = source,
                    sourceLabel = label,
                    enhancedBitmap = null,
                    aiArtDirection = null,
                    lastUsedImageGen = false,
                    lastUsedFallback = false,
                    isProcessing = true,
                    processingMessage = "Menghasilkan image realistis..."
                )
            }

            val storedKey = secureKeyStore.getGeminiApiKey()
            val preferred = _uiState.value.preferredEngine
            var usedEngine = AiEngineMode.LOCAL_SIMULATION
            var usedImageGen = false
            var usedFallback = false
            var artDirection: String? = null
            var resultBitmap: Bitmap? = null

            if (preferred == AiEngineMode.GEMINI_API) {
                if (!storedKey.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(processingMessage = "Gemini AI sedang membuat image realistis...")
                    }
                    val aiResult = geminiApiClient.generateRealisticImage(storedKey, source)
                    aiResult.onSuccess { res ->
                        usedEngine = AiEngineMode.GEMINI_API
                        usedImageGen = res.usedImageGenModel
                        resultBitmap = res.generatedBitmap
                        artDirection = res.caption
                    }.onFailure {
                        usedEngine = AiEngineMode.LOCAL_SIMULATION
                        usedFallback = true
                    }
                } else {
                    usedEngine = AiEngineMode.LOCAL_SIMULATION
                    usedFallback = true
                }
            }

            val finalBitmap = resultBitmap ?: withContext(Dispatchers.Default) {
                LocalImageEnhancer.enhance(source)
            }

            val feedback = when {
                usedImageGen ->
                    "Image realistis selesai dibuat oleh Gemini AI!"
                usedEngine == AiEngineMode.GEMINI_API ->
                    "Gemini AI aktif — penyempurnaan realistis diterapkan."
                usedFallback && storedKey.isNullOrBlank() ->
                    "API key belum diatur — fallback ke mode realistis lokal."
                usedFallback ->
                    "Gemini AI tidak terjangkau — fallback ke mode realistis lokal."
                else ->
                    "Image realistis dibuat di Mode Lokal (Offline)."
            }

            _uiState.update {
                it.copy(
                    isProcessing = false,
                    processingMessage = "",
                    enhancedBitmap = finalBitmap,
                    lastEngineUsed = usedEngine,
                    lastUsedImageGen = usedImageGen,
                    lastUsedFallback = usedFallback,
                    aiArtDirection = artDirection,
                    currentStep = StudioStep.IMAGE,
                    destination = AppDestination.STUDIO,
                    snackbarMessage = feedback
                )
            }
        }
    }

    fun selectPreferredEngine(mode: AiEngineMode) {
        secureKeyStore.savePreferredEngine(mode)
        _uiState.update { it.copy(preferredEngine = mode) }
    }

    fun saveApiKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isEmpty()) {
            showMessage("API key tidak boleh kosong.")
            return
        }
        val saved = secureKeyStore.saveGeminiApiKey(clean)
        if (saved) {
            _uiState.update {
                it.copy(
                    hasApiKey = true,
                    maskedApiKey = secureKeyStore.getMaskedGeminiApiKey(),
                    apiKeyStatus = ApiKeyStatus.SAVED_UNTESTED,
                    connectionMessage = "API key tersimpan aman dengan Android Keystore.",
                    snackbarMessage = "API key berhasil dienkripsi & disimpan."
                )
            }
        } else {
            showMessage("Enkripsi perangkat tidak tersedia saat ini.")
        }
    }

    fun testGeminiConnection(unsavedInput: String) {
        val keyToTest = unsavedInput.trim().ifEmpty {
            secureKeyStore.getGeminiApiKey().orEmpty()
        }
        if (keyToTest.isEmpty()) {
            _uiState.update {
                it.copy(
                    apiKeyStatus = ApiKeyStatus.NOT_CONFIGURED,
                    connectionMessage = "Masukkan Gemini API Key terlebih dahulu."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTestingConnection = true,
                    connectionMessage = "Memeriksa koneksi HTTPS ke Gemini API..."
                )
            }
            val result = geminiApiClient.testConnection(keyToTest)
            _uiState.update {
                it.copy(
                    isTestingConnection = false,
                    apiKeyStatus = if (result.success) ApiKeyStatus.VERIFIED else ApiKeyStatus.ERROR,
                    connectionMessage = result.message,
                    snackbarMessage = result.message
                )
            }
        }
    }

    fun clearApiKey() {
        secureKeyStore.clearGeminiApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = false,
                maskedApiKey = "",
                apiKeyStatus = ApiKeyStatus.NOT_CONFIGURED,
                connectionMessage = "API key telah dihapus dari penyimpanan terenkripsi.",
                snackbarMessage = "API key dihapus."
            )
        }
    }

    fun downloadImagePng() {
        val bitmap = _uiState.value.enhancedBitmap ?: _uiState.value.sourceBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingImage = true) }
            val result = MediaExportManager.saveImagePng(getApplication(), bitmap)
            _uiState.update {
                it.copy(
                    isExportingImage = false,
                    snackbarMessage = result.getOrElse { err ->
                        err.message ?: "Gagal menyimpan PNG."
                    }
                )
            }
        }
    }

    fun downloadMotionMp4() {
        val state = _uiState.value
        val bitmap = state.enhancedBitmap ?: state.sourceBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingVideo = true) }
            val result = MotionVideoExporter.exportMotionMp4(
                context = getApplication(),
                bitmap = bitmap,
                style = state.selectedMotionStyle
            )
            _uiState.update {
                it.copy(
                    isExportingVideo = false,
                    snackbarMessage = result.getOrElse { err ->
                        err.message ?: "Gagal mengekspor video MP4."
                    }
                )
            }
        }
    }

    fun restartScan() {
        openCameraScan()
    }

    override fun onCleared() {
        super.onCleared()
        MediaExportManager.cleanupTempFiles(getApplication())
    }
}
