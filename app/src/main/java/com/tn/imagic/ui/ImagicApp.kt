package com.tn.imagic.ui

import androidx.compose.animation.Crossfade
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ImagicColors.CorporateDarkGreen.copy(alpha = 0.4f),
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
                        selected = uiState.destination == AppDestination.STUDIO,
                        onClick = { viewModel.selectDestination(AppDestination.STUDIO) },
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
                    activeEngine = uiState.preferredEngine,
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

                    Crossfade(
                        targetState = uiState.currentStep,
                        label = "studio_step_crossfade",
                        modifier = Modifier.weight(1f)
                    ) { step ->
                        when (step) {
                            StudioStep.SCAN -> ScanScreen(
                                uiState = uiState,
                                onPresetSelected = viewModel::selectPreset,
                                onImageCapturedOrPicked = viewModel::setCapturedOrPickedBitmap,
                                onPickGalleryUri = viewModel::loadImageFromGalleryUri,
                                onScanAndEnhance = viewModel::scanAndCreateImage,
                                onError = viewModel::showMessage
                            )

                            StudioStep.IMAGE -> ImageResultScreen(
                                uiState = uiState,
                                onMotionStyleSelected = viewModel::selectMotionStyle,
                                onDownloadImage = viewModel::downloadImagePng,
                                onProceedToMotion = { viewModel.selectStep(StudioStep.MOTION) },
                                onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) }
                            )

                            StudioStep.MOTION -> MotionStudioScreen(
                                uiState = uiState,
                                onMotionStyleSelected = viewModel::selectMotionStyle,
                                onDownloadVideo = viewModel::downloadMotionMp4,
                                onDownloadImage = viewModel::downloadImagePng,
                                onBackToScan = viewModel::restartScan
                            )
                        }
                    }
                } else {
                    SettingsScreen(
                        uiState = uiState,
                        onSelectEngine = viewModel::selectPreferredEngine,
                        onSaveApiKey = viewModel::saveApiKey,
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
