package com.tn.imagic.data

import android.graphics.Bitmap

enum class StudioStep(val index: Int, val label: String) {
    SCAN(1, "1. Scan"),
    IMAGE(2, "2. Image"),
    MOTION(3, "3. Motion")
}

enum class AppDestination {
    STUDIO,
    SETTINGS
}

enum class AiEngineMode(val displayName: String, val shortLabel: String) {
    GEMINI_API("Gemini API (Otomatis Fallback Lokal)", "Gemini API"),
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

enum class SketchPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long
) {
    COFFEE("coffee", "Sketsa Kopi", "Cangkir latte hangat", 0xFFD97706),
    CAR("car", "Gambar Mobil", "Coupe sporty aerodinamis", 0xFF10B981),
    CAT("cat", "Coretan Kucing", "Kucing menggemaskan", 0xFF38BDF8)
}

enum class ApiKeyStatus {
    NOT_CONFIGURED,
    SAVED_UNTESTED,
    VERIFIED,
    ERROR
}

data class EnhancementResult(
    val originalBitmap: Bitmap,
    val enhancedBitmap: Bitmap,
    val usedEngine: AiEngineMode,
    val statusMessage: String,
    val usedFallback: Boolean,
    val aiArtDirection: String? = null
)

data class GeminiTestResult(
    val success: Boolean,
    val message: String,
    val modelCount: Int = 0
)

data class ImagicUiState(
    val destination: AppDestination = AppDestination.STUDIO,
    val currentStep: StudioStep = StudioStep.SCAN,
    val selectedPreset: SketchPreset = SketchPreset.COFFEE,
    val selectedMotionStyle: MotionStyle = MotionStyle.CINEMATIC_ZOOM,
    val sourceBitmap: Bitmap? = null,
    val sourceLabel: String = "Preset: Sketsa Kopi",
    val enhancedBitmap: Bitmap? = null,
    val isProcessing: Boolean = false,
    val processingMessage: String = "",
    val lastEngineUsed: AiEngineMode = AiEngineMode.LOCAL_SIMULATION,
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
