package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DreamMood
import com.example.ui.AiDecodeState
import com.example.ui.DecodeMode
import com.example.ui.SwapnaViewModel
import com.example.ui.components.GlassDreamCard
import com.example.ui.components.GlowingMicOrb
import com.example.ui.components.MoodSelectorChip
import com.example.ui.components.StreakBadgePill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightCream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: SwapnaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.homeState.collectAsStateWithLifecycle()
    val aiDecodeState by viewModel.aiDecodeState.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()
    val isListening by viewModel.speechManager.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.speechManager.rmsLevel.collectAsStateWithLifecycle()
    val speechError by viewModel.speechManager.errorMessage.collectAsStateWithLifecycle()
    var permissionNotice by remember { mutableStateOf<String?>(null) }
    val isDecodingAi = aiDecodeState is AiDecodeState.Loading

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            viewModel.speechManager.startListening(uiState.speechLanguage.localeTag)
        } else {
            permissionNotice = context.getString(R.string.mic_permission_needed)
        }
    }

    val onMicTap: () -> Unit = {
        if (isListening) {
            viewModel.speechManager.stopListening()
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                permissionNotice = null
                viewModel.speechManager.startListening(uiState.speechLanguage.localeTag)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_celestial_hero_1798483721926)
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header row: Brand + Streak pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AntiqueGold.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.brand_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MistLavender
                        )
                    }
                }
                StreakBadgePill(streakDays = streakDays)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Celestial Hero Card hosting the animated Microphone Orb
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MidnightAbyss)
            ) {
                AsyncImage(
                    model = R.drawable.img_celestial_hero_1798483721926,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightAbyss.copy(alpha = 0.35f),
                                    DeepNavy.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                // Speech language toggle pill (top-left)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { viewModel.toggleSpeechLanguage() }
                        .testTag("speech_language_toggle"),
                    shape = RoundedCornerShape(50),
                    color = MidnightAbyss.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = uiState.speechLanguage.displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = StarlightCream,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Glowing Central Microphone Orb
                GlowingMicOrb(
                    isListening = isListening,
                    rmsLevel = rmsLevel,
                    onClick = onMicTap,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 18.dp, bottom = 8.dp)
                )
            }

            // Voice error / permission hint
            AnimatedVisibility(visible = permissionNotice != null || speechError != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = CautionCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CautionCoral.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = permissionNotice ?: speechError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StarlightCream,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dream Text Input Card
            GlassDreamCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.dream_input_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = BrightGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.dreamInput,
                        onValueChange = { viewModel.updateDreamInput(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dream_text_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.dream_input_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = GlassBorderGold.copy(alpha = 0.6f),
                            focusedTextColor = StarlightCream,
                            unfocusedTextColor = StarlightCream,
                            cursorColor = BrightGold,
                            focusedContainerColor = MidnightAbyss.copy(alpha = 0.5f),
                            unfocusedContainerColor = MidnightAbyss.copy(alpha = 0.35f)
                        ),
                        trailingIcon = {
                            if (uiState.dreamInput.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.clearDreamInput() },
                                    modifier = Modifier.testTag("clear_dream_input")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = stringResource(R.string.cd_clear_input),
                                        tint = MistLavender
                                    )
                                }
                            }
                        }
                    )

                    AnimatedVisibility(visible = uiState.validationError != null) {
                        Text(
                            text = uiState.validationError.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = CautionCoral,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    // Quick Bilingual Try Prompts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickDreamSuggestion(
                            label = "🐍 साँप & बारिश",
                            onClick = {
                                viewModel.setQuickExample(
                                    "मैंने सपने में साँप और तेज बारिश देखी",
                                    DreamMood.SCARED
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickDreamSuggestion(
                            label = "🛕 Flying Temple",
                            onClick = {
                                viewModel.setQuickExample(
                                    "I was flying peacefully over a glowing golden temple",
                                    DreamMood.CALM
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Mood Selector Pills
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.mood_prompt),
                    style = MaterialTheme.typography.labelLarge,
                    color = StarlightCream,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DreamMood.entries.forEach { mood ->
                        MoodSelectorChip(
                            mood = mood,
                            selected = uiState.selectedMood == mood,
                            onClick = { viewModel.selectMood(mood) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Decode Engine Selector: Gemini AI (default) vs Offline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DecodeModePill(
                    label = stringResource(R.string.mode_gemini_ai),
                    icon = Icons.Rounded.AutoAwesome,
                    selected = uiState.decodeMode == DecodeMode.GEMINI_AI,
                    enabled = !isDecodingAi,
                    onClick = { viewModel.selectDecodeMode(DecodeMode.GEMINI_AI) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_gemini_ai_pill")
                )
                DecodeModePill(
                    label = stringResource(R.string.mode_offline),
                    icon = Icons.Rounded.OfflinePin,
                    selected = uiState.decodeMode == DecodeMode.OFFLINE,
                    enabled = !isDecodingAi,
                    onClick = { viewModel.selectDecodeMode(DecodeMode.OFFLINE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_offline_pill")
                )
            }

            // Transparent Gemini AI Error Banner with Retry & Offline fallback
            AnimatedVisibility(visible = aiDecodeState is AiDecodeState.Error) {
                val errorMessage = (aiDecodeState as? AiDecodeState.Error)?.message.orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("ai_error_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = CautionCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CautionCoral.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CautionCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StarlightCream
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.decodeCurrentDream() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_retry_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_retry_button),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrightGold
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.decodeOfflineFallback() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_use_offline_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_use_offline_button),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MistLavender
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Radiant Decode Button
            Button(
                onClick = { viewModel.decodeCurrentDream() },
                enabled = !isDecodingAi,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("decode_dream_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueGold,
                    contentColor = MidnightAbyss,
                    disabledContainerColor = AntiqueGold.copy(alpha = 0.55f),
                    disabledContentColor = MidnightAbyss
                )
            ) {
                if (isDecodingAi) {
                    CircularProgressIndicator(
                        color = MidnightAbyss,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (uiState.decodeMode == DecodeMode.GEMINI_AI) {
                            Icons.Rounded.AutoAwesome
                        } else {
                            Icons.Rounded.OfflinePin
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (isDecodingAi) {
                        stringResource(R.string.decode_button_loading)
                    } else {
                        stringResource(R.string.decode_button)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun QuickDreamSuggestion(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MistLavender,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun DecodeModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AntiqueGold.copy(alpha = 0.2f) else GlassSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) AntiqueGold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BrightGold else MistLavender,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) BrightGold else MistLavender,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}
