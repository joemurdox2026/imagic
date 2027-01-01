package com.tn.imagic.data

import android.graphics.Bitmap
import java.io.File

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

enum class AiTierMode(val displayName: String, val shortLabel: String) {
    FREE("AI Gratis (Multi-Provider Failover)", "Free"),
    PAID("AI Berbayar (Gemini API)", "Paid")
}

enum class MotionPreset(
    val displayName: String,
    val subtitle: String,
    val promptInstruction: String
) {
    NATURAL_ALIVE(
        "Gerak Alami",
        "Subjek hidup: bernapas, berkedip, gerak natural",
        "Animate the main subject with natural, lifelike movement such as gentle breathing, blinking, subtle head or limb motion, and realistic physics in the environment. Keep the camera steady and preserve the subject's exact appearance."
    ),
    ACTION_DYNAMIC(
        "Aksi Dinamis",
        "Gerakan aktif & ekspresif pada subjek",
        "Bring the subject to life with expressive, smooth dynamic motion (walking, turning, waving, or reacting naturally) with realistic shadows, reflections, and natural ambient movement."
    ),
    CINEMATIC_SCENE(
        "Sinematik Hidup",
        "Subjek bergerak halus + pencahayaan & atmosfer",
        "Create a realistic cinematic video where the subject moves naturally and subtly while light, hair/fur, foliage, steam, or atmosphere gently flow with lifelike depth of field."
    )
}

enum class ApiKeyStatus {
    NOT_CONFIGURED,
    SAVED_UNTESTED,
    VERIFIED,
    ERROR
}

data class DiscoveredModels(
    val totalCount: Int = 0,
    val imageModels: List<String> = emptyList(),
    val videoModels: List<String> = emptyList()
)

data class GeminiTestResult(
    val success: Boolean,
    val message: String,
    val discovered: DiscoveredModels = DiscoveredModels()
)

data class GeminiImageResult(
    val bitmap: Bitmap,
    val modelUsed: String,
    val caption: String?
)

data class GeminiVideoResult(
    val videoFile: File,
    val modelUsed: String
)

data class ImagicUiState(
    val destination: AppDestination = AppDestination.HOME,
    val currentStep: StudioStep = StudioStep.SCAN,
    val aiTierMode: AiTierMode = AiTierMode.FREE,
    val selectedMotionPreset: MotionPreset = MotionPreset.NATURAL_ALIVE,
    val customSubjectPrompt: String = "",
    val customMotionPrompt: String = "",
    val sourceBitmap: Bitmap? = null,
    val sourceLabel: String = "Belum ada gambar",
    val generatedBitmap: Bitmap? = null,
    val generatedImageModel: String? = null,
    val imageError: String? = null,
    val generatedVideoFile: File? = null,
    val generatedVideoModel: String? = null,
    val isGeneratingImage: Boolean = false,
    val isGeneratingVideo: Boolean = false,
    val processingMessage: String = "",
    val videoError: String? = null,
    val aiCaption: String? = null,
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val hasHfToken: Boolean = false,
    val hasCfWorker: Boolean = false,
    val hasPollinationsKey: Boolean = false,
    val cfWorkerUrl: String = "",
    val apiKeyStatus: ApiKeyStatus = ApiKeyStatus.NOT_CONFIGURED,
    val imageModelOverride: String = "",
    val videoModelOverride: String = "",
    val discoveredImageModels: List<String> = emptyList(),
    val discoveredVideoModels: List<String> = emptyList(),
    val isTestingConnection: Boolean = false,
    val connectionMessage: String? = null,
    val isExportingImage: Boolean = false,
    val isExportingVideo: Boolean = false,
    val showAboutSheet: Boolean = false,
    val snackbarMessage: String? = null
)
