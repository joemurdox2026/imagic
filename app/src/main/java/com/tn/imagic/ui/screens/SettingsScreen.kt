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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.tn.imagic.data.AiTierMode
import com.tn.imagic.data.ApiKeyStatus
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.ui.components.ImagicLogo
import com.tn.imagic.ui.theme.ImagicColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: ImagicUiState,
    onSelectAiTierMode: (AiTierMode) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveHfToken: (String) -> Unit,
    onClearHfToken: () -> Unit,
    onSaveCfWorkerConfig: (String, String) -> Unit,
    onClearCfWorkerConfig: () -> Unit,
    onSavePollinationsKey: (String) -> Unit,
    onClearPollinationsKey: () -> Unit,
    onSaveModelOverrides: (String, String) -> Unit,
    onTestConnection: (String) -> Unit,
    onClearApiKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var hfInput by remember { mutableStateOf("") }
    var cfUrlInput by remember(uiState.cfWorkerUrl) { mutableStateOf(uiState.cfWorkerUrl) }
    var cfKeyInput by remember { mutableStateOf("") }
    var pollKeyInput by remember { mutableStateOf("") }
    var imageModelInput by remember(uiState.imageModelOverride) { mutableStateOf(uiState.imageModelOverride) }
    var videoModelInput by remember(uiState.videoModelOverride) { mutableStateOf(uiState.videoModelOverride) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Mode Selection Card: FREE vs PAID Checkbox
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ImagicColors.SurfaceCard)
                .border(1.4.dp, ImagicColors.EmeraldLight.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Cloud, contentDescription = null, tint = ImagicColors.EmeraldLight, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Mode AI: Gratis atau Berbayar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImagicColors.TextPrimary
                    )
                    Text(
                        text = "Centang AI Gratis untuk failover otomatis ke semua provider gratis.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ImagicColors.TextSecondary
                    )
                }
            }

            // Checkbox: AI Free
            TierOptionRow(
                checked = uiState.aiTierMode == AiTierMode.FREE,
                title = "AI Gratis (Semua Provider Failover)",
                subtitle = "Urutan: Cloudflare → Hugging Face → Pollinations → AI Horde",
                accent = ImagicColors.EmeraldLight,
                onClick = { onSelectAiTierMode(AiTierMode.FREE) }
            )

            // Checkbox: AI Paid
            TierOptionRow(
                checked = uiState.aiTierMode == AiTierMode.PAID,
                title = "AI Berbayar (Gemini API Tier 1+)",
                subtitle = "Kualitas tertinggi Hyper-Realistic Image & Veo/Omni Video",
                accent = ImagicColors.GoldLight,
                onClick = { onSelectAiTierMode(AiTierMode.PAID) }
            )
        }

        // 2. Free Providers Section (visible & highlighted when FREE mode checked)
        if (uiState.aiTierMode == AiTierMode.FREE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ImagicColors.SurfaceCard)
                    .border(1.2.dp, ImagicColors.Emerald.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Provider AI Gratis (Semua Aktif Otomatis)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ImagicColors.EmeraldLight
                )
                Text(
                    text = "Pollinations Free & AI Horde langsung bisa dipakai tanpa API key. Tambahkan key gratis di bawah untuk prioritas lebih cepat & stabil:",
                    style = MaterialTheme.typography.labelSmall,
                    color = ImagicColors.TextSecondary
                )

                // Status checklist
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ImagicColors.DeepNavy.copy(alpha = 0.7f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProviderStatusLine("1. Cloudflare Workers AI", if (uiState.hasCfWorker) "Siap (Prioritas)" else "Opsional", uiState.hasCfWorker)
                    ProviderStatusLine("2. Hugging Face (FLUX/SDXL)", if (uiState.hasHfToken) "Siap" else "Opsional", uiState.hasHfToken)
                    ProviderStatusLine("3. Pollinations.ai (Keyed)", if (uiState.hasPollinationsKey) "Siap" else "Opsional", uiState.hasPollinationsKey)
                    ProviderStatusLine("4. Pollinations.ai (No-Key)", "Aktif Otomatis", true)
                    ProviderStatusLine("5. AI Horde (Anonymous)", "Aktif Otomatis", true)
                }

                // Cloudflare Workers AI
                Text("Cloudflare Workers AI (10.000 Neurons/hari gratis)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ImagicColors.TextPrimary)
                OutlinedTextField(
                    value = cfUrlInput,
                    onValueChange = { cfUrlInput = it },
                    label = { Text("Worker URL (https://...workers.dev)") },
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
                    value = cfKeyInput,
                    onValueChange = { cfKeyInput = it },
                    label = { Text("Worker Secret Key (opsional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveCfWorkerConfig(cfUrlInput, cfKeyInput); cfKeyInput = "" },
                        border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.EmeraldLight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Simpan Cloudflare", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                    if (uiState.hasCfWorker) {
                        OutlinedButton(
                            onClick = { cfUrlInput = ""; cfKeyInput = ""; onClearCfWorkerConfig() },
                            border = BorderStroke(1.dp, ImagicColors.Danger.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.Danger),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Hapus", style = MaterialTheme.typography.labelSmall) }
                    }
                }

                HorizontalDivider(color = ImagicColors.OutlineSubtle)

                // Hugging Face Token
                Text("Hugging Face Free Token (juga untuk Video AI gratis)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ImagicColors.TextPrimary)
                OutlinedTextField(
                    value = hfInput,
                    onValueChange = { hfInput = it },
                    label = { Text(if (uiState.hasHfToken) "Token tersimpan (isi untuk ganti)" else "Token hf_...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveHfToken(hfInput); hfInput = "" },
                        enabled = hfInput.isNotBlank(),
                        border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.EmeraldLight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Simpan HF Token", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                    if (uiState.hasHfToken) {
                        OutlinedButton(
                            onClick = { hfInput = ""; onClearHfToken() },
                            border = BorderStroke(1.dp, ImagicColors.Danger.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.Danger),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Hapus", style = MaterialTheme.typography.labelSmall) }
                    }
                }

                HorizontalDivider(color = ImagicColors.OutlineSubtle)

                // Pollinations Key
                Text("Pollinations.ai Key (opsional — bonus awal enter.pollinations.ai)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ImagicColors.TextPrimary)
                OutlinedTextField(
                    value = pollKeyInput,
                    onValueChange = { pollKeyInput = it },
                    label = { Text(if (uiState.hasPollinationsKey) "Key tersimpan (isi untuk ganti)" else "Pollinations API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSavePollinationsKey(pollKeyInput); pollKeyInput = "" },
                        enabled = pollKeyInput.isNotBlank(),
                        border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.EmeraldLight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Simpan Pollinations Key", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                    if (uiState.hasPollinationsKey) {
                        OutlinedButton(
                            onClick = { pollKeyInput = ""; onClearPollinationsKey() },
                            border = BorderStroke(1.dp, ImagicColors.Danger.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.Danger),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Hapus", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        // 3. Gemini API Section (Paid Mode OR optional free Vision describer in Free Mode!)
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
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ImagicColors.GoldLight, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "AI Engine (Gemini API)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImagicColors.TextPrimary
                    )
                    Text(
                        text = if (uiState.aiTierMode == AiTierMode.FREE) {
                            "Opsional di mode Gratis: dipakai untuk membaca objek hasil scan agar prompt AI Gratis akurat."
                        } else {
                            "Wajib di mode Berbayar (Cloud Billing Tier 1+ di Google AI Studio)."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ImagicColors.TextSecondary
                    )
                }
            }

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

            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Gemini API Key (BYOK)") },
                placeholder = { Text("Masukkan API key Anda...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = ImagicColors.GoldLight) },
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKey) "Sembunyikan key" else "Tampilkan key",
                            tint = ImagicColors.GoldLight
                        )
                    }
                },
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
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
                onClick = { onSaveApiKey(keyInput); keyInput = ""; showKey = false },
                enabled = keyInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ImagicColors.Gold, contentColor = Color(0xFF1F1400)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan API Key Terenkripsi", fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onTestConnection(keyInput) },
                    enabled = !uiState.isTestingConnection && (keyInput.isNotBlank() || uiState.hasApiKey),
                    border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ImagicColors.EmeraldLight,
                        containerColor = ImagicColors.CorporateDarkGreen.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    if (uiState.isTestingConnection) {
                        CircularProgressIndicator(color = ImagicColors.EmeraldLight, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Tes & Deteksi Model", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                    onClick = { keyInput = ""; onClearApiKey() },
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
                    Text("Hapus", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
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
                        color = if (uiState.apiKeyStatus == ApiKeyStatus.VERIFIED) ImagicColors.EmeraldLight else ImagicColors.GoldLight
                    )
                }
            }

            if (uiState.aiTierMode == AiTierMode.PAID) {
                HorizontalDivider(color = ImagicColors.OutlineSubtle)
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
                ) { Text("Simpan Model Override", fontWeight = FontWeight.Bold) }

                if (uiState.discoveredImageModels.isNotEmpty() || uiState.discoveredVideoModels.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ImagicColors.DeepNavy.copy(alpha = 0.7f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.discoveredImageModels.isNotEmpty()) {
                            Text("Image Models (${uiState.discoveredImageModels.size}):", style = MaterialTheme.typography.labelSmall, color = ImagicColors.EmeraldLight)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ModelChip("Auto", imageModelInput.isBlank()) { imageModelInput = ""; onSaveModelOverrides("", videoModelInput) }
                                uiState.discoveredImageModels.forEach { m ->
                                    ModelChip(m, imageModelInput == m) { imageModelInput = m; onSaveModelOverrides(m, videoModelInput) }
                                }
                            }
                        }
                        if (uiState.discoveredVideoModels.isNotEmpty()) {
                            Text("Video Models (${uiState.discoveredVideoModels.size}):", style = MaterialTheme.typography.labelSmall, color = ImagicColors.GoldLight)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ModelChip("Auto", videoModelInput.isBlank()) { videoModelInput = ""; onSaveModelOverrides(imageModelInput, "") }
                                uiState.discoveredVideoModels.forEach { m ->
                                    ModelChip(m, videoModelInput == m) { videoModelInput = m; onSaveModelOverrides(imageModelInput, m) }
                                }
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = ImagicColors.EmeraldLight, modifier = Modifier.size(16.dp))
                Text(
                    text = "Semua API key/token dienkripsi via Android Keystore + EncryptedSharedPreferences (AES256_SIV/GCM), dikecualikan dari Auto Backup, dan hanya dikirim lewat HTTPS.",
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(ImagicColors.CorporateDarkGreen),
                    contentAlignment = Alignment.Center
                ) { ImagicLogo(modifier = Modifier.size(32.dp)) }
                Column {
                    Text("Tentang Imagic", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ImagicColors.TextPrimary)
                    Text("Image & Motion Studio", style = MaterialTheme.typography.labelSmall, color = ImagicColors.GoldLight)
                }
            }
            HorizontalDivider(color = ImagicColors.OutlineSubtle)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Nama App", style = MaterialTheme.typography.bodyMedium, color = ImagicColors.TextMuted)
                Text("Imagic", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ImagicColors.TextPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Version", style = MaterialTheme.typography.bodyMedium, color = ImagicColors.TextMuted)
                Text("v1.3.1", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ImagicColors.TextPrimary)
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
private fun TierOptionRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked) accent.copy(alpha = 0.14f) else ImagicColors.DeepNavy.copy(alpha = 0.6f))
            .border(
                width = if (checked) 1.4.dp else 1.dp,
                color = if (checked) accent else ImagicColors.OutlineSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onClick() },
            colors = CheckboxDefaults.colors(
                checkedColor = accent,
                uncheckedColor = ImagicColors.TextMuted,
                checkmarkColor = ImagicColors.DeepNavy
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (checked) accent else ImagicColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ImagicColors.TextMuted)
        }
    }
}

@Composable
private fun ProviderStatusLine(name: String, status: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (active) ImagicColors.EmeraldLight else ImagicColors.TextMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(13.dp)
            )
            Text(name, style = MaterialTheme.typography.labelSmall, color = ImagicColors.TextPrimary)
        }
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) ImagicColors.EmeraldLight else ImagicColors.TextMuted
        )
    }
}

@Composable
private fun ModelChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ImagicColors.CorporateDarkGreen else ImagicColors.SurfaceCard)
            .border(1.dp, if (selected) ImagicColors.EmeraldLight else ImagicColors.OutlineSubtle, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) ImagicColors.EmeraldLight else ImagicColors.TextSecondary
        )
    }
}
