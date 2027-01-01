package com.tn.imagic.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tn.imagic.data.AiTierMode
import com.tn.imagic.data.ApiKeyStatus
import com.tn.imagic.data.AppDestination
import com.tn.imagic.data.FreeAiClient
import com.tn.imagic.data.GeminiApiClient
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.data.MediaExportManager
import com.tn.imagic.data.MotionPreset
import com.tn.imagic.data.SecureKeyStore
import com.tn.imagic.data.StudioStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ImagicViewModel(application: Application) : AndroidViewModel(application) {

    private val secureKeyStore = SecureKeyStore(application.applicationContext)
    private val geminiApiClient = GeminiApiClient()
    private val freeAiClient = FreeAiClient()

    private val _uiState = MutableStateFlow(ImagicUiState())
    val uiState: StateFlow<ImagicUiState> = _uiState.asStateFlow()

    init {
        val hasKey = secureKeyStore.hasGeminiApiKey()
        _uiState.update {
            it.copy(
                destination = AppDestination.HOME,
                aiTierMode = secureKeyStore.getAiTierMode(),
                sourceBitmap = null,
                sourceLabel = "Belum ada gambar",
                generatedBitmap = null,
                hasApiKey = hasKey,
                maskedApiKey = secureKeyStore.getMaskedGeminiApiKey(),
                hasHfToken = secureKeyStore.hasHfToken(),
                hasCfWorker = secureKeyStore.hasCfWorker(),
                hasPollinationsKey = secureKeyStore.hasPollinationsKey(),
                cfWorkerUrl = secureKeyStore.getCfWorkerUrl(),
                apiKeyStatus = if (hasKey) ApiKeyStatus.SAVED_UNTESTED else ApiKeyStatus.NOT_CONFIGURED,
                imageModelOverride = secureKeyStore.getImageModelOverride(),
                videoModelOverride = secureKeyStore.getVideoModelOverride()
            )
        }
        MediaExportManager.cleanupTempFiles(application.applicationContext)
    }

    fun selectAiTierMode(mode: AiTierMode) {
        secureKeyStore.saveAiTierMode(mode)
        _uiState.update {
            it.copy(
                aiTierMode = mode,
                snackbarMessage = if (mode == AiTierMode.FREE) {
                    "Mode aktif: AI Gratis (Multi-Provider Failover)"
                } else {
                    "Mode aktif: AI Berbayar (Gemini API)"
                }
            )
        }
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
                currentStep = StudioStep.SCAN,
                customSubjectPrompt = ""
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
        _uiState.update {
            it.copy(
                destination = AppDestination.STUDIO,
                currentStep = StudioStep.MOTION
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
        _uiState.update {
            it.copy(
                destination = AppDestination.STUDIO,
                currentStep = step
            )
        }
    }

    fun loadImageFromGalleryUriAndGenerate(uri: Uri) {
        viewModelScope.launch {
            val bitmap = MediaExportManager.loadSafeBitmapFromUri(getApplication(), uri)
            if (bitmap != null) {
                scanAndCreateHyperRealisticImage(bitmap, "Galeri (Photo Picker)")
            } else {
                showMessage("Gagal memuat gambar dari Galeri. Pastikan format valid.")
            }
        }
    }

    fun selectMotionPreset(preset: MotionPreset) {
        _uiState.update { it.copy(selectedMotionPreset = preset) }
    }

    fun updateCustomSubjectPrompt(prompt: String) {
        _uiState.update { it.copy(customSubjectPrompt = prompt) }
    }

    fun updateCustomMotionPrompt(prompt: String) {
        _uiState.update { it.copy(customMotionPrompt = prompt) }
    }

    fun retryHyperRealisticImage() {
        val state = _uiState.value
        val source = state.sourceBitmap ?: return
        scanAndCreateHyperRealisticImage(source, state.sourceLabel)
    }

    fun scanAndCreateHyperRealisticImage(source: Bitmap, label: String) {
        _uiState.value.generatedVideoFile?.let { file ->
            if (file.exists()) file.delete()
        }

        val currentTier = _uiState.value.aiTierMode
        val manualSubject = _uiState.value.customSubjectPrompt.trim()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    sourceBitmap = source,
                    sourceLabel = label,
                    generatedBitmap = null,
                    generatedImageModel = null,
                    imageError = null,
                    generatedVideoFile = null,
                    generatedVideoModel = null,
                    videoError = null,
                    aiCaption = null,
                    isGeneratingImage = true,
                    processingMessage = if (currentTier == AiTierMode.FREE) {
                        "Menjalankan rantai AI Gratis..."
                    } else {
                        "Menghubungi Gemini AI berbayar..."
                    }
                )
            }

            if (currentTier == AiTierMode.FREE) {
                val description = if (manualSubject.isNotEmpty()) {
                    manualSubject
                } else {
                    val geminiKey = secureKeyStore.getGeminiApiKey()
                    if (!geminiKey.isNullOrBlank()) {
                        _uiState.update { it.copy(processingMessage = "Menganalisis objek hasil scan...") }
                        geminiApiClient.describeImageForPrompt(geminiKey, source)
                    } else null
                }

                // Store auto-detected description so user can inspect/edit it if desired
                if (!description.isNullOrBlank() && manualSubject.isEmpty()) {
                    _uiState.update { it.copy(customSubjectPrompt = description) }
                }

                val freeConfig = FreeAiClient.FreeConfig(
                    cfWorkerUrl = secureKeyStore.getCfWorkerUrl(),
                    cfApiKey = secureKeyStore.getCfApiKey(),
                    hfToken = secureKeyStore.getHfToken(),
                    pollinationsKey = secureKeyStore.getPollinationsKey()
                )

                val result = freeAiClient.generateHyperRealisticImageFree(
                    sourceBitmap = source,
                    subjectDescription = description,
                    config = freeConfig,
                    onProgress = { msg -> _uiState.update { it.copy(processingMessage = msg) } }
                )

                result.onSuccess { imgRes ->
                    _uiState.update {
                        it.copy(
                            isGeneratingImage = false,
                            processingMessage = "",
                            generatedBitmap = imgRes.bitmap,
                            generatedImageModel = imgRes.modelUsed,
                            imageError = null,
                            aiCaption = description ?: imgRes.caption,
                            currentStep = StudioStep.IMAGE,
                            destination = AppDestination.STUDIO,
                            snackbarMessage = "Selesai via ${imgRes.modelUsed}!"
                        )
                    }
                }.onFailure { err ->
                    val errorText = err.message ?: "Semua provider AI Gratis gagal."
                    _uiState.update {
                        it.copy(
                            isGeneratingImage = false,
                            processingMessage = "",
                            imageError = errorText,
                            currentStep = StudioStep.IMAGE,
                            destination = AppDestination.STUDIO,
                            snackbarMessage = "Gagal di semua provider AI Gratis."
                        )
                    }
                }
                return@launch
            }

            // PAID MODE (Gemini API Tier 1+)
            val storedKey = secureKeyStore.getGeminiApiKey()
            if (storedKey.isNullOrBlank()) {
                val msg = "Gemini API Key belum diatur. Buka Pengaturan atau beralih ke mode AI Gratis."
                _uiState.update {
                    it.copy(
                        isGeneratingImage = false,
                        processingMessage = "",
                        imageError = msg,
                        currentStep = StudioStep.IMAGE,
                        destination = AppDestination.STUDIO,
                        snackbarMessage = msg
                    )
                }
                return@launch
            }

            val result = geminiApiClient.generateHyperRealisticImage(
                apiKey = storedKey,
                bitmap = source,
                modelOverride = _uiState.value.imageModelOverride,
                discoveredImageModels = _uiState.value.discoveredImageModels,
                onProgress = { msg -> _uiState.update { it.copy(processingMessage = msg) } }
            )

            result.onSuccess { imgRes ->
                _uiState.update {
                    it.copy(
                        isGeneratingImage = false,
                        processingMessage = "",
                        generatedBitmap = imgRes.bitmap,
                        generatedImageModel = imgRes.modelUsed,
                        imageError = null,
                        aiCaption = imgRes.caption,
                        currentStep = StudioStep.IMAGE,
                        destination = AppDestination.STUDIO,
                        snackbarMessage = "Gambar hyper-realistik dibuat oleh ${imgRes.modelUsed}!"
                    )
                }
            }.onFailure { err ->
                val errorText = err.message ?: "Gagal membuat gambar hyper-realistik."
                _uiState.update {
                    it.copy(
                        isGeneratingImage = false,
                        processingMessage = "",
                        imageError = errorText,
                        currentStep = StudioStep.IMAGE,
                        destination = AppDestination.STUDIO,
                        snackbarMessage = "Gagal membuat gambar hyper-realistik."
                    )
                }
            }
        }
    }

    fun generateAiMotionVideo() {
        val state = _uiState.value
        val startFrame = state.generatedBitmap ?: state.sourceBitmap ?: run {
            showMessage("Belum ada gambar untuk dianimasikan.")
            return
        }

        val prompt = buildString {
            append(state.selectedMotionPreset.promptInstruction)
            if (state.customMotionPrompt.isNotBlank()) {
                append(" ")
                append(state.customMotionPrompt.trim())
            }
        }

        state.generatedVideoFile?.let { if (it.exists()) it.delete() }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingVideo = true,
                    videoError = null,
                    generatedVideoFile = null,
                    generatedVideoModel = null,
                    processingMessage = "Memulai render Motion AI..."
                )
            }

            if (state.aiTierMode == AiTierMode.FREE) {
                val freeConfig = FreeAiClient.FreeConfig(
                    cfWorkerUrl = secureKeyStore.getCfWorkerUrl(),
                    cfApiKey = secureKeyStore.getCfApiKey(),
                    hfToken = secureKeyStore.getHfToken(),
                    pollinationsKey = secureKeyStore.getPollinationsKey()
                )

                val result = freeAiClient.generateMotionVideoFree(
                    context = getApplication(),
                    sourceBitmap = startFrame,
                    motionPrompt = prompt,
                    config = freeConfig,
                    onProgress = { msg -> _uiState.update { it.copy(processingMessage = msg) } }
                )

                result.onSuccess { vidRes ->
                    _uiState.update {
                        it.copy(
                            isGeneratingVideo = false,
                            processingMessage = "",
                            generatedVideoFile = vidRes.videoFile,
                            generatedVideoModel = vidRes.modelUsed,
                            videoError = null,
                            snackbarMessage = "Video selesai via ${vidRes.modelUsed}!"
                        )
                    }
                }.onFailure { err ->
                    val errorText = err.message ?: "Gagal membuat video AI Gratis."
                    _uiState.update {
                        it.copy(
                            isGeneratingVideo = false,
                            processingMessage = "",
                            videoError = errorText,
                            snackbarMessage = "Free Video AI gagal."
                        )
                    }
                }
                return@launch
            }

            // PAID MODE (Gemini/Veo)
            val storedKey = secureKeyStore.getGeminiApiKey()
            if (storedKey.isNullOrBlank()) {
                val msg = "Gemini API Key belum diatur. Buka Pengaturan untuk menggunakan Motion AI berbayar."
                _uiState.update {
                    it.copy(
                        isGeneratingVideo = false,
                        processingMessage = "",
                        videoError = msg,
                        snackbarMessage = msg
                    )
                }
                return@launch
            }

            val result = geminiApiClient.generateAiMotionVideo(
                context = getApplication(),
                apiKey = storedKey,
                sourceBitmap = startFrame,
                motionPrompt = prompt,
                modelOverride = state.videoModelOverride,
                discoveredVideoModels = state.discoveredVideoModels,
                onProgress = { msg -> _uiState.update { it.copy(processingMessage = msg) } }
            )

            result.onSuccess { vidRes ->
                _uiState.update {
                    it.copy(
                        isGeneratingVideo = false,
                        processingMessage = "",
                        generatedVideoFile = vidRes.videoFile,
                        generatedVideoModel = vidRes.modelUsed,
                        videoError = null,
                        snackbarMessage = "Video bergerak selesai dibuat oleh ${vidRes.modelUsed}!"
                    )
                }
            }.onFailure { err ->
                val errorText = err.message ?: "Gagal membuat video bergerak AI."
                _uiState.update {
                    it.copy(
                        isGeneratingVideo = false,
                        processingMessage = "",
                        videoError = errorText,
                        snackbarMessage = "Gagal membuat Motion AI."
                    )
                }
            }
        }
    }

    // --- Key Management ---
    fun saveHfToken(token: String) {
        if (secureKeyStore.saveHfToken(token)) {
            _uiState.update {
                it.copy(
                    hasHfToken = true,
                    snackbarMessage = "Token Hugging Face terenkripsi & disimpan."
                )
            }
        } else {
            showMessage("Token Hugging Face tidak boleh kosong.")
        }
    }

    fun clearHfToken() {
        secureKeyStore.clearHfToken()
        _uiState.update {
            it.copy(hasHfToken = false, snackbarMessage = "Token Hugging Face dihapus.")
        }
    }

    fun saveCfWorkerConfig(url: String, apiKey: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://")) {
            showMessage("URL Cloudflare Worker harus diawali https://")
            return
        }
        secureKeyStore.saveCfWorkerConfig(cleanUrl, apiKey)
        _uiState.update {
            it.copy(
                hasCfWorker = secureKeyStore.hasCfWorker(),
                cfWorkerUrl = secureKeyStore.getCfWorkerUrl(),
                snackbarMessage = "Konfigurasi Cloudflare Workers AI disimpan."
            )
        }
    }

    fun clearCfWorkerConfig() {
        secureKeyStore.clearCfWorkerConfig()
        _uiState.update {
            it.copy(
                hasCfWorker = false,
                cfWorkerUrl = "",
                snackbarMessage = "Konfigurasi Cloudflare dihapus."
            )
        }
    }

    fun savePollinationsKey(key: String) {
        if (secureKeyStore.savePollinationsKey(key)) {
            _uiState.update {
                it.copy(
                    hasPollinationsKey = true,
                    snackbarMessage = "Key Pollinations.ai terenkripsi & disimpan."
                )
            }
        } else {
            showMessage("Key Pollinations.ai tidak boleh kosong.")
        }
    }

    fun clearPollinationsKey() {
        secureKeyStore.clearPollinationsKey()
        _uiState.update {
            it.copy(hasPollinationsKey = false, snackbarMessage = "Key Pollinations.ai dihapus.")
        }
    }

    fun saveModelOverrides(imageModel: String, videoModel: String) {
        val img = imageModel.trim()
        val vid = videoModel.trim()
        secureKeyStore.saveImageModelOverride(img)
        secureKeyStore.saveVideoModelOverride(vid)
        _uiState.update {
            it.copy(
                imageModelOverride = img,
                videoModelOverride = vid,
                snackbarMessage = "Pengaturan model AI disimpan."
            )
        }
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
                    connectionMessage = "API key tersimpan aman. Tekan 'Tes & Deteksi Model' untuk cek model.",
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
                    connectionMessage = "Memeriksa koneksi HTTPS & mendeteksi model Image/Video..."
                )
            }
            val result = geminiApiClient.testConnectionAndDiscoverModels(keyToTest)
            _uiState.update {
                it.copy(
                    isTestingConnection = false,
                    apiKeyStatus = if (result.success) ApiKeyStatus.VERIFIED else ApiKeyStatus.ERROR,
                    discoveredImageModels = result.discovered.imageModels,
                    discoveredVideoModels = result.discovered.videoModels,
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
                discoveredImageModels = emptyList(),
                discoveredVideoModels = emptyList(),
                connectionMessage = "API key telah dihapus dari penyimpanan terenkripsi.",
                snackbarMessage = "API key dihapus."
            )
        }
    }

    fun downloadImagePng() {
        val bitmap = _uiState.value.generatedBitmap ?: run {
            showMessage("Belum ada gambar hyper-realistik untuk diunduh.")
            return
        }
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
        val videoFile = _uiState.value.generatedVideoFile
        if (videoFile == null || !videoFile.exists()) {
            showMessage("Generate Motion AI terlebih dahulu sebelum mengunduh MP4.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingVideo = true) }
            val result = MediaExportManager.saveVideoFile(getApplication(), videoFile)
            _uiState.update {
                it.copy(
                    isExportingVideo = false,
                    generatedVideoFile = if (videoFile.exists()) videoFile else null,
                    snackbarMessage = result.getOrElse { err ->
                        err.message ?: "Gagal menyimpan video MP4."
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
