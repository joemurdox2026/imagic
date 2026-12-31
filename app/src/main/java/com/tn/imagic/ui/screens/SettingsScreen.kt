package com.tn.imagic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tn.imagic.data.ApiKeyStatus
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.ui.components.ImagicLogo
import com.tn.imagic.ui.theme.ImagicColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: ImagicUiState,
    onSaveApiKey: (String) -> Unit,
    onSaveModelOverrides: (String, String) -> Unit,
    onTestConnection: (String) -> Unit,
    onClearApiKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var imageModelInput by remember(uiState.imageModelOverride) { mutableStateOf(uiState.imageModelOverride) }
    var videoModelInput by remember(uiState.videoModelOverride) { mutableStateOf(uiState.videoModelOverride) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Engine (Gemini API) Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ImagicColors.SurfaceCard)
                .border(1.2.dp, ImagicColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ImagicColors.GoldLight,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "AI Engine (Gemini API Berbayar)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImagicColors.TextPrimary
                    )
                    Text(
                        text = "Otomatis mendeteksi model Hyper-Realistic Image & Motion Video terbaru di akun Anda.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ImagicColors.TextSecondary
                    )
                }
            }

            // Stored Key Status Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ImagicColors.DeepNavy.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (uiState.hasApiKey) ImagicColors.EmeraldLight else ImagicColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.hasApiKey) "Terenkripsi: ${uiState.maskedApiKey}"
                        else "Belum ada API key tersimpan",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.hasApiKey) ImagicColors.EmeraldLight else ImagicColors.TextMuted
                    )
                }
                Text(
                    text = when (uiState.apiKeyStatus) {
                        ApiKeyStatus.VERIFIED -> "AKTIF"
                        ApiKeyStatus.SAVED_UNTESTED -> "TERSIMPAN"
                        ApiKeyStatus.ERROR -> "ERROR"
                        ApiKeyStatus.NOT_CONFIGURED -> "KOSONG"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = when (uiState.apiKeyStatus) {
                        ApiKeyStatus.VERIFIED -> ImagicColors.EmeraldLight
                        ApiKeyStatus.SAVED_UNTESTED -> ImagicColors.GoldLight
                        ApiKeyStatus.ERROR -> ImagicColors.Danger
                        ApiKeyStatus.NOT_CONFIGURED -> ImagicColors.TextMuted
                    }
                )
            }

            // Gold-bordered BYOK input field
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Gemini API Key (BYOK)") },
                placeholder = { Text("Masukkan API key Anda...") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = ImagicColors.GoldLight)
                },
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKey) "Sembunyikan key" else "Tampilkan key",
                            tint = ImagicColors.GoldLight
                        )
                    }
                },
                visualTransformation = if (showKey) VisualTransformation.None
                else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ImagicColors.GoldLight,
                    unfocusedBorderColor = ImagicColors.Gold,
                    focusedLabelColor = ImagicColors.GoldLight,
                    unfocusedLabelColor = ImagicColors.GoldLight.copy(alpha = 0.8f),
                    cursorColor = ImagicColors.GoldLight,
                    focusedTextColor = ImagicColors.TextPrimary,
                    unfocusedTextColor = ImagicColors.TextPrimary,
                    focusedContainerColor = ImagicColors.DeepNavy,
                    unfocusedContainerColor = ImagicColors.DeepNavy
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSaveApiKey(keyInput)
                    keyInput = ""
                    showKey = false
                },
                enabled = keyInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImagicColors.Gold,
                    contentColor = Color(0xFF1F1400)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan API Key Terenkripsi", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onTestConnection(keyInput) },
                    enabled = !uiState.isTestingConnection && (keyInput.isNotBlank() || uiState.hasApiKey),
                    border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ImagicColors.EmeraldLight,
                        containerColor = ImagicColors.CorporateDarkGreen.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    if (uiState.isTestingConnection) {
                        CircularProgressIndicator(
                            color = ImagicColors.EmeraldLight,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Tes & Deteksi Model",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = {
                        keyInput = ""
                        onClearApiKey()
                    },
                    enabled = uiState.hasApiKey,
                    border = BorderStroke(1.dp, ImagicColors.Danger.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ImagicColors.Danger,
                        containerColor = ImagicColors.DangerContainer.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus API Key", modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hapus",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (!uiState.connectionMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ImagicColors.DeepNavy)
                        .padding(10.dp)
                ) {
                    Text(
                        text = uiState.connectionMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.apiKeyStatus == ApiKeyStatus.VERIFIED) ImagicColors.EmeraldLight
                        else ImagicColors.GoldLight
                    )
                }
            }

            HorizontalDivider(color = ImagicColors.OutlineSubtle)

            // Optional Model Override section
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = ImagicColors.EmeraldLight, modifier = Modifier.size(18.dp))
                Text(
                    text = "Model Override (Opsional — kosongkan untuk Auto-Detect)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ImagicColors.TextPrimary
                )
            }

            OutlinedTextField(
                value = imageModelInput,
                onValueChange = { imageModelInput = it },
                label = { Text("Model Image (Hyper-Realistic)") },
                placeholder = {
                    Text(uiState.discoveredImageModels.firstOrNull() ?: "auto-detect (mis. gemini-3.1-flash-image)")
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ImagicColors.EmeraldLight,
                    unfocusedBorderColor = ImagicColors.OutlineSubtle,
                    focusedTextColor = ImagicColors.TextPrimary,
                    unfocusedTextColor = ImagicColors.TextPrimary,
                    focusedContainerColor = ImagicColors.DeepNavy,
                    unfocusedContainerColor = ImagicColors.DeepNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = videoModelInput,
                onValueChange = { videoModelInput = it },
                label = { Text("Model Video (Motion AI)") },
                placeholder = {
                    Text(uiState.discoveredVideoModels.firstOrNull() ?: "auto-detect (mis. veo-3.1-generate-preview)")
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ImagicColors.EmeraldLight,
                    unfocusedBorderColor = ImagicColors.OutlineSubtle,
                    focusedTextColor = ImagicColors.TextPrimary,
                    unfocusedTextColor = ImagicColors.TextPrimary,
                    focusedContainerColor = ImagicColors.DeepNavy,
                    unfocusedContainerColor = ImagicColors.DeepNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { onSaveModelOverrides(imageModelInput, videoModelInput) },
                border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.EmeraldLight),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan Model Override", fontWeight = FontWeight.Bold)
            }

            if (uiState.discoveredImageModels.isNotEmpty() || uiState.discoveredVideoModels.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ImagicColors.DeepNavy.copy(alpha = 0.7f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Model Terdeteksi di API Key Anda (ketuk untuk memilih):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ImagicColors.GoldLight
                    )

                    if (uiState.discoveredImageModels.isNotEmpty()) {
                        Text(
                            text = "Image Models (${uiState.discoveredImageModels.size}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = ImagicColors.EmeraldLight
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ModelChip(
                                label = "Auto",
                                selected = imageModelInput.isBlank(),
                                onClick = {
                                    imageModelInput = ""
                                    onSaveModelOverrides("", videoModelInput)
                                }
                            )
                            uiState.discoveredImageModels.forEach { modelId ->
                                ModelChip(
                                    label = modelId,
                                    selected = imageModelInput == modelId,
                                    onClick = {
                                        imageModelInput = modelId
                                        onSaveModelOverrides(modelId, videoModelInput)
                                    }
                                )
                            }
                        }
                    }

                    if (uiState.discoveredVideoModels.isNotEmpty()) {
                        Text(
                            text = "Video Models (${uiState.discoveredVideoModels.size}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = ImagicColors.GoldLight
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ModelChip(
                                label = "Auto",
                                selected = videoModelInput.isBlank(),
                                onClick = {
                                    videoModelInput = ""
                                    onSaveModelOverrides(imageModelInput, "")
                                }
                            )
                            uiState.discoveredVideoModels.forEach { modelId ->
                                ModelChip(
                                    label = modelId,
                                    selected = videoModelInput == modelId,
                                    onClick = {
                                        videoModelInput = modelId
                                        onSaveModelOverrides(imageModelInput, modelId)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = ImagicColors.EmeraldLight,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Disimpan dengan Android Keystore + EncryptedSharedPreferences (AES256_SIV/GCM), dikecualikan dari Auto Backup, dan dikirim lewat HTTPS header x-goog-api-key ke generativelanguage.googleapis.com.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ImagicColors.TextMuted
                )
            }
        }

        // About Section Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ImagicColors.SurfaceCard)
                .border(1.dp, ImagicColors.OutlineSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ImagicColors.CorporateDarkGreen),
                    contentAlignment = Alignment.Center
                ) {
                    ImagicLogo(modifier = Modifier.size(32.dp))
                }
                Column {
                    Text(
                        text = "Tentang Imagic",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ImagicColors.TextPrimary
                    )
                    Text(
                        text = "Image & Motion Studio",
                        style = MaterialTheme.typography.labelSmall,
                        color = ImagicColors.GoldLight
                    )
                }
            }

            HorizontalDivider(color = ImagicColors.OutlineSubtle)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Nama App", style = MaterialTheme.typography.bodyMedium, color = ImagicColors.TextMuted)
                Text("Imagic", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ImagicColors.TextPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Version", style = MaterialTheme.typography.bodyMedium, color = ImagicColors.TextMuted)
                Text("v1.2.1", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ImagicColors.TextPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Copyright", style = MaterialTheme.typography.bodyMedium, color = ImagicColors.TextMuted)
                Text("Copyright © t.n 2026", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ImagicColors.EmeraldLight)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ModelChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) ImagicColors.CorporateDarkGreen else ImagicColors.SurfaceCard
            )
            .border(
                width = 1.dp,
                color = if (selected) ImagicColors.EmeraldLight else ImagicColors.OutlineSubtle,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) ImagicColors.EmeraldLight else ImagicColors.TextSecondary
        )
    }
}
