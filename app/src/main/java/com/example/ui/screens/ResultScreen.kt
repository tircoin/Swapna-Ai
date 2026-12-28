package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DreamAnalysisResult
import com.example.service.ShareCardGenerator
import com.example.ui.GuideChatUiState
import com.example.ui.components.GlassDreamCard
import com.example.ui.components.SwapnaGuideChatCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AuspiciousEmerald
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CalmSapphire
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.CelestialIndigo
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.StarlightCream
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    result: DreamAnalysisResult,
    bonusUnlocked: Boolean,
    chatState: GuideChatUiState,
    onChatInputChange: (String) -> Unit,
    onSendChatMessage: (String?) -> Unit,
    onUnlockBonus: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf<String?>(null) }

    val dateFormatted = remember(result.createdAt) {
        SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(result.createdAt))
    }

    val auraColor = when {
        result.sentimentScore >= 72 -> AuspiciousEmerald
        result.sentimentScore >= 52 -> AntiqueGold
        else -> CautionCoral
    }

    val infiniteTransition = rememberInfiniteTransition(label = "moon_shimmer")
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("result_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = BrightGold
                    )
                }
                Text(
                    text = "SWAPNA READING",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrightGold,
                    fontSize = 18.sp
                )
                IconButton(
                    onClick = {
                        if (!isSharing) {
                            isSharing = true
                            shareError = null
                            scope.launch {
                                val res = ShareCardGenerator.createAndShareCard(context, result)
                                isSharing = false
                                if (res.isFailure) {
                                    shareError = context.getString(R.string.share_error)
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("result_top_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.share_dream_card),
                        tint = BrightGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Glassmorphism Dream Summary Header Card with Animated Moon & Stars
            GlassDreamCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AntiqueGold.copy(alpha = 0.55f),
                backgroundColor = CelestialIndigo.copy(alpha = 0.85f)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Animated starlight & crescent glow inside header card
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                    ) {
                        val moonX = size.width - 48.dp.toPx()
                        val moonY = 44.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(AntiqueGold.copy(alpha = 0.25f), Color.Transparent),
                                center = Offset(moonX, moonY),
                                radius = 72.dp.toPx()
                            ),
                            center = Offset(moonX, moonY),
                            radius = 72.dp.toPx()
                        )
                        // Subtle twinkling stars around header
                        val starOffsets = listOf(0.18f to 0.2f, 0.72f to 0.25f, 0.86f to 0.65f, 0.12f to 0.72f)
                        starOffsets.forEachIndexed { idx, pair ->
                            val alpha = 0.35f + 0.55f * ((sin(shimmer + idx * 1.4f) + 1f) / 2f)
                            drawCircle(
                                color = BrightGold.copy(alpha = alpha),
                                radius = (1.5f + idx % 2).dp.toPx(),
                                center = Offset(
                                    size.width * pair.first,
                                    size.height * pair.second + cos(shimmer + idx) * 2.dp.toPx()
                                )
                            )
                        }
                        // Minimalist crescent moon silhouette
                        drawCircle(
                            color = BrightGold.copy(alpha = 0.9f),
                            radius = 16.dp.toPx(),
                            center = Offset(moonX, moonY)
                        )
                        drawCircle(
                            color = CelestialIndigo,
                            radius = 14.dp.toPx(),
                            center = Offset(moonX - 6.dp.toPx(), moonY - 4.dp.toPx())
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = auraColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, auraColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${result.mood.emoji} ${result.mood.labelHi} · ${result.mood.labelEn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StarlightCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = dateFormatted,
                                style = MaterialTheme.typography.labelMedium,
                                color = MistLavender
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "“${result.dreamText}”",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarlightCream,
                            fontStyle = FontStyle.Italic,
                            fontSize = 18.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        // Aura Sentiment Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${result.sentimentLabelHi} · ${result.sentimentLabelEn}",
                                style = MaterialTheme.typography.labelLarge,
                                color = auraColor
                            )
                            Text(
                                text = "${result.sentimentScore}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { result.sentimentScore / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = auraColor,
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )

                        // Matched symbol chips
                        if (result.matchedSymbols.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                result.matchedSymbols.forEach { symbol ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AntiqueGold.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, GlassBorderGold)
                                    ) {
                                        Text(
                                            text = "${symbol.emoji} ${symbol.nameHi} / ${symbol.nameEn}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrightGold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (result.isAiGenerated) {
                                    Icons.Rounded.AutoAwesome
                                } else {
                                    Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (result.isAiGenerated) BrightGold else AuspiciousEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (result.isAiGenerated) {
                                        R.string.saved_ai_badge
                                    } else {
                                        R.string.saved_offline_badge
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MistLavender
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3 Structured Interpretation Cards
            InterpretationSectionCard(
                icon = Icons.Rounded.Spa,
                accentColor = AntiqueGold,
                titleHi = stringResource(R.string.section_traditional),
                titleEn = stringResource(R.string.section_traditional_en),
                bodyHi = result.traditionalHi,
                bodyEn = result.traditionalEn
            )

            Spacer(modifier = Modifier.height(12.dp))

            InterpretationSectionCard(
                icon = Icons.Rounded.Psychology,
                accentColor = CalmSapphire,
                titleHi = stringResource(R.string.section_psychological),
                titleEn = stringResource(R.string.section_psychological_en),
                bodyHi = result.psychologicalHi,
                bodyEn = result.psychologicalEn
            )

            Spacer(modifier = Modifier.height(12.dp))

            InterpretationSectionCard(
                icon = Icons.Rounded.Lightbulb,
                accentColor = AuspiciousEmerald,
                titleHi = stringResource(R.string.section_guidance),
                titleEn = stringResource(R.string.section_guidance_en),
                bodyHi = result.guidanceHi,
                bodyEn = result.guidanceEn
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Bonus Reflection Card (wired to AdMobService rewarded flow)
            GlassDreamCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (bonusUnlocked) BrightGold.copy(alpha = 0.6f) else GlassBorderGold
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.bonus_insight_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                    }

                    AnimatedVisibility(
                        visible = bonusUnlocked,
                        enter = fadeIn() + expandVertically()
                    ) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(
                                text = result.bonusReflectionHi,
                                style = MaterialTheme.typography.bodyLarge,
                                color = StarlightCream
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = result.bonusReflectionEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistLavender
                            )
                        }
                    }

                    if (!bonusUnlocked) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onUnlockBonus,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("unlock_bonus_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = stringResource(R.string.bonus_insight_unlock),
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightGold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Gemini Follow-up Dream Guide Chat
            SwapnaGuideChatCard(
                chatState = chatState,
                onInputChange = onChatInputChange,
                onSendMessage = onSendChatMessage
            )

            if (shareError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = shareError.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = CautionCoral
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Viral Share Card Button
            Button(
                onClick = {
                    if (!isSharing) {
                        isSharing = true
                        shareError = null
                        scope.launch {
                            val res = ShareCardGenerator.createAndShareCard(context, result)
                            isSharing = false
                            if (res.isFailure) {
                                shareError = context.getString(R.string.share_error)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("share_dream_card_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueGold,
                    contentColor = MidnightAbyss
                )
            ) {
                if (isSharing) {
                    CircularProgressIndicator(
                        color = MidnightAbyss,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.share_dream_card),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InterpretationSectionCard(
    icon: ImageVector,
    accentColor: Color,
    titleHi: String,
    titleEn: String,
    bodyHi: String,
    bodyEn: String
) {
    GlassDreamCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = accentColor.copy(alpha = 0.35f)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = titleHi,
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = titleEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MistLavender
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = bodyHi,
                style = MaterialTheme.typography.bodyLarge,
                color = StarlightCream
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = bodyEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MistLavender
            )
        }
    }
}
