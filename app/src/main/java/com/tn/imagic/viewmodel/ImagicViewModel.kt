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
        val state = _uiState.value
        if (step != StudioStep.SCAN && state.sourceBitmap == null) {
            showMessage("Ambil foto lewat Kamera atau Upload dari Galeri terlebih dahulu.")
            return
        }
        if (step != StudioStep.SCAN && state.enhancedBitmap == null && state.sourceBitmap != null) {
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

    fun setCapturedOrPickedBitmap(bitmap: Bitmap, label: String) {
        _uiState.update {
            it.copy(
                sourceBitmap = bitmap,
                sourceLabel = label,
                enhancedBitmap = null,
                aiArtDirection = null,
                lastUsedFallback = false
            )
        }
    }

    fun clearSourceBitmap() {
        _uiState.update {
            it.copy(
                sourceBitmap = null,
                sourceLabel = "Belum ada gambar",
                enhancedBitmap = null,
                aiArtDirection = null,
                lastUsedFallback = false
            )
        }
    }

    fun loadImageFromGalleryUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = MediaExportManager.loadSafeBitmapFromUri(getApplication(), uri)
            if (bitmap != null) {
                setCapturedOrPickedBitmap(bitmap, "Galeri (Photo Picker)")
            } else {
                showMessage("Gagal memuat gambar dari Galeri. Pastikan format valid.")
            }
        }
    }

    fun selectMotionStyle(style: MotionStyle) {
        _uiState.update { it.copy(selectedMotionStyle = style) }
    }

    fun scanAndCreateImage(overrideSource: Bitmap? = null, overrideLabel: String? = null) {
        val state = _uiState.value
        val source = overrideSource ?: state.sourceBitmap ?: run {
            showMessage("Ambil foto atau Upload dari Galeri terlebih dahulu.")
            return
        }

        if (overrideSource != null) {
            _uiState.update {
                it.copy(
                    sourceBitmap = overrideSource,
                    sourceLabel = overrideLabel ?: "Tangkapan Kamera",
                    enhancedBitmap = null,
                    aiArtDirection = null,
                    lastUsedFallback = false
                )
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    processingMessage = "Menyempurnakan gambar..."
                )
            }

            val storedKey = secureKeyStore.getGeminiApiKey()
            var usedEngine = AiEngineMode.LOCAL_SIMULATION
            var usedFallback = false
            var artDirection: String? = null

            if (state.preferredEngine == AiEngineMode.GEMINI_API) {
                if (!storedKey.isNullOrBlank()) {
                    _uiState.update { it.copy(processingMessage = "Menghubungi Gemini API...") }
                    val geminiResult = geminiApiClient.generateArtDirection(storedKey, source)
                    geminiResult.onSuccess { direction ->
                        usedEngine = AiEngineMode.GEMINI_API
                        artDirection = direction
                    }.onFailure {
                        usedEngine = AiEngineMode.LOCAL_SIMULATION
                        usedFallback = true
                    }
                } else {
                    usedEngine = AiEngineMode.LOCAL_SIMULATION
                    usedFallback = true
                }
            }

            val enhanced = withContext(Dispatchers.Default) {
                LocalImageEnhancer.enhance(source)
            }

            val feedback = when {
                usedEngine == AiEngineMode.GEMINI_API ->
                    "Image selesai disempurnakan dengan Gemini API."
                usedFallback && storedKey.isNullOrBlank() ->
                    "API key belum diatur — otomatis menggunakan Mode Lokal."
                usedFallback ->
                    "Gemini API tidak terjangkau — fallback ke Mode Lokal."
                else ->
                    "Image selesai dibuat di Mode Lokal / Simulasi."
            }

            _uiState.update {
                it.copy(
                    isProcessing = false,
                    processingMessage = "",
                    enhancedBitmap = enhanced,
                    lastEngineUsed = usedEngine,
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
        _uiState.update {
            it.copy(
                destination = AppDestination.STUDIO,
                currentStep = StudioStep.SCAN
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        MediaExportManager.cleanupTempFiles(getApplication())
    }
}
