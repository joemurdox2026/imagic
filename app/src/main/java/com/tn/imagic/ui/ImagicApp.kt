package com.tn.imagic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tn.imagic.data.AppDestination
import com.tn.imagic.data.StudioStep
import com.tn.imagic.ui.components.AboutBottomSheet
import com.tn.imagic.ui.components.StepPillIndicator
import com.tn.imagic.ui.components.TopHeader
import com.tn.imagic.ui.screens.HomeScreen
import com.tn.imagic.ui.screens.ImageResultScreen
import com.tn.imagic.ui.screens.MotionStudioScreen
import com.tn.imagic.ui.screens.ScanScreen
import com.tn.imagic.ui.screens.SettingsScreen
import com.tn.imagic.ui.theme.ImagicColors
import com.tn.imagic.viewmodel.ImagicViewModel

@Composable
fun ImagicApp(viewModel: ImagicViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    if (uiState.destination == AppDestination.CAMERA_SCAN) {
        Box(modifier = Modifier.fillMaxSize()) {
            ScanScreen(
                hasApiKey = uiState.hasApiKey,
                isProcessing = uiState.isGeneratingImage,
                processingMessage = uiState.processingMessage,
                onCapturedAndGenerate = viewModel::scanAndCreateHyperRealisticImage,
                onPickGalleryUri = viewModel::loadImageFromGalleryUriAndGenerate,
                onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) },
                onBackToHome = viewModel::openHome,
                onError = viewModel::showMessage
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 110.dp)
            )
        }
        return
    }

    if (uiState.destination == AppDestination.HOME) {
        Box(modifier = Modifier.fillMaxSize()) {
            HomeScreen(
                hasApiKey = uiState.hasApiKey,
                hasActiveImage = uiState.sourceBitmap != null,
                onOpenCameraScan = viewModel::openCameraScan,
                onPickGalleryUri = viewModel::loadImageFromGalleryUriAndGenerate,
                onOpenImageStudio = viewModel::openImageStudio,
                onOpenMotionStudio = viewModel::openMotionStudio,
                onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) },
                onOpenAbout = { viewModel.toggleAboutSheet(true) }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }
        if (uiState.showAboutSheet) {
            AboutBottomSheet(onDismiss = { viewModel.toggleAboutSheet(false) })
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ImagicColors.CorporateDarkGreen.copy(alpha = 0.45f),
                        ImagicColors.DeepNavy,
                        ImagicColors.NavyBlue
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = ImagicColors.NavyBlue,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    NavigationBarItem(
                        selected = false,
                        onClick = viewModel::openHome,
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        colors = NavigationBarItemDefaults.colors(
                            unselectedIconColor = ImagicColors.TextMuted,
                            unselectedTextColor = ImagicColors.TextMuted
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.destination == AppDestination.STUDIO,
                        onClick = viewModel::openImageStudio,
                        icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Studio") },
                        label = { Text("Studio") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ImagicColors.EmeraldLight,
                            selectedTextColor = ImagicColors.EmeraldLight,
                            indicatorColor = ImagicColors.CorporateDarkGreen,
                            unselectedIconColor = ImagicColors.TextMuted,
                            unselectedTextColor = ImagicColors.TextMuted
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.destination == AppDestination.SETTINGS,
                        onClick = { viewModel.selectDestination(AppDestination.SETTINGS) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan") },
                        label = { Text("Pengaturan") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ImagicColors.GoldLight,
                            selectedTextColor = ImagicColors.GoldLight,
                            indicatorColor = ImagicColors.GoldContainer,
                            unselectedIconColor = ImagicColors.TextMuted,
                            unselectedTextColor = ImagicColors.TextMuted
                        )
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                TopHeader(
                    hasApiKey = uiState.hasApiKey,
                    isSettingsSelected = uiState.destination == AppDestination.SETTINGS,
                    onSettingsClick = { viewModel.selectDestination(AppDestination.SETTINGS) },
                    onAboutClick = { viewModel.toggleAboutSheet(true) }
                )

                if (uiState.destination == AppDestination.STUDIO) {
                    StepPillIndicator(
                        currentStep = uiState.currentStep,
                        onStepSelected = { viewModel.selectStep(it) }
                    )

                    when (uiState.currentStep) {
                        StudioStep.SCAN -> Unit
                        StudioStep.IMAGE -> ImageResultScreen(
                            uiState = uiState,
                            onCustomSubjectPromptChanged = viewModel::updateCustomSubjectPrompt,
                            onMotionPresetSelected = viewModel::selectMotionPreset,
                            onRetryImage = viewModel::retryHyperRealisticImage,
                            onDownloadImage = viewModel::downloadImagePng,
                            onProceedToMotion = { viewModel.selectStep(StudioStep.MOTION) },
                            onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) },
                            modifier = Modifier.weight(1f)
                        )

                        StudioStep.MOTION -> MotionStudioScreen(
                            uiState = uiState,
                            onMotionPresetSelected = viewModel::selectMotionPreset,
                            onCustomPromptChanged = viewModel::updateCustomMotionPrompt,
                            onGenerateMotion = viewModel::generateAiMotionVideo,
                            onDownloadVideo = viewModel::downloadMotionMp4,
                            onDownloadImage = viewModel::downloadImagePng,
                            onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) },
                            onBackToScan = viewModel::restartScan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    SettingsScreen(
                        uiState = uiState,
                        onSelectAiTierMode = viewModel::selectAiTierMode,
                        onSaveApiKey = viewModel::saveApiKey,
                        onSaveHfToken = viewModel::saveHfToken,
                        onClearHfToken = viewModel::clearHfToken,
                        onSaveCfWorkerConfig = viewModel::saveCfWorkerConfig,
                        onClearCfWorkerConfig = viewModel::clearCfWorkerConfig,
                        onSavePollinationsKey = viewModel::savePollinationsKey,
                        onClearPollinationsKey = viewModel::clearPollinationsKey,
                        onSaveModelOverrides = viewModel::saveModelOverrides,
                        onTestConnection = viewModel::testGeminiConnection,
                        onClearApiKey = viewModel::clearApiKey,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (uiState.showAboutSheet) {
        AboutBottomSheet(onDismiss = { viewModel.toggleAboutSheet(false) })
    }
}
