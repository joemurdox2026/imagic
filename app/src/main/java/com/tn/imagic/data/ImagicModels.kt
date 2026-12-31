package com.tn.imagic.data

import android.graphics.Bitmap

enum class StudioStep(val index: Int, val label: String) {
    SCAN(1, "1. Scan"),
    IMAGE(2, "2. Image"),
    MOTION(3, "3. Motion")
}

enum class AppDestination {
    HOME,
    CAMERA_SCAN,
    STUDIO,
    SETTINGS
}

enum class AiEngineMode(val displayName: String, val shortLabel: String) {
    GEMINI_API("Gemini AI Realistis (Fallback Lokal)", "Gemini AI"),
    LOCAL_SIMULATION("Mode Lokal / Simulasi (Offline)", "Lokal")
}

enum class MotionStyle(
    val displayName: String,
    val subtitle: String
) {
    CINEMATIC_ZOOM("Cinematic Zoom", "Zoom halus ala film dokumenter"),
    PAN_PARALLAX("Pan & Parallax", "Geser kamera dengan kedalaman 2.5D"),
    FLOATING_PARTICLES("Floating Particles", "Kilau partikel emas melayang")
}

enum class ApiKeyStatus {
    NOT_CONFIGURED,
    SAVED_UNTESTED,
    VERIFIED,
    ERROR
}

data class GeminiTestResult(
    val success: Boolean,
    val message: String,
    val modelCount: Int = 0
)

data class GeminiRealisticResult(
    val generatedBitmap: Bitmap?,
    val caption: String?,
    val usedImageGenModel: Boolean
)

data class ImagicUiState(
    val destination: AppDestination = AppDestination.HOME,
    val currentStep: StudioStep = StudioStep.SCAN,
    val selectedMotionStyle: MotionStyle = MotionStyle.CINEMATIC_ZOOM,
    val sourceBitmap: Bitmap? = null,
    val sourceLabel: String = "Belum ada gambar",
    val enhancedBitmap: Bitmap? = null,
    val isProcessing: Boolean = false,
    val processingMessage: String = "",
    val lastEngineUsed: AiEngineMode = AiEngineMode.LOCAL_SIMULATION,
    val lastUsedImageGen: Boolean = false,
    val lastUsedFallback: Boolean = false,
    val aiArtDirection: String? = null,
    val preferredEngine: AiEngineMode = AiEngineMode.GEMINI_API,
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val apiKeyStatus: ApiKeyStatus = ApiKeyStatus.NOT_CONFIGURED,
    val isTestingConnection: Boolean = false,
    val connectionMessage: String? = null,
    val isExportingImage: Boolean = false,
    val isExportingVideo: Boolean = false,
    val showAboutSheet: Boolean = false,
    val snackbarMessage: String? = null
)
