package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DreamMood
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CalmSapphire
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.CelestialIndigo
import com.example.ui.theme.ConfusedViolet
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.StarlightCream
import com.example.ui.theme.WarmAmberGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarSeed(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phase: Float,
    val speed: Float
)

@Composable
fun CelestialStarfieldBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val stars = remember {
        val rng = Random(42)
        List(38) {
            StarSeed(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = 0.8f + rng.nextFloat() * 1.9f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.6f + rng.nextFloat() * 1.2f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "starfield")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightAbyss, DeepNavy, CelestialIndigo, MidnightAbyss)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle warm celestial aura near top right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AntiqueGold.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.14f),
                radius = size.width * 0.6f
            )

            // Soft indigo glow near bottom left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CalmSapphire.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.82f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.82f),
                radius = size.width * 0.65f
            )

            stars.forEach { star ->
                val pulse = 0.25f + 0.7f * ((sin(drift * star.speed + star.phase) + 1f) / 2f)
                val x = star.xFraction * size.width
                val y = star.yFraction * size.height + cos(drift + star.phase) * 3.dp.toPx()
                drawCircle(
                    color = if (star.radiusDp > 2.0f) AntiqueGold.copy(alpha = pulse * 0.85f)
                    else StarlightCream.copy(alpha = pulse * 0.65f),
                    radius = star.radiusDp.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
        content()
    }
}

@Composable
fun GlassDreamCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorderGold,
    backgroundColor: Color = GlassSurface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun StreakBadgePill(
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val label = if (streakDays == 1) {
        stringResource(R.string.streak_days_format, streakDays)
    } else {
        stringResource(R.string.streak_days_plural_format, streakDays)
    }
    Surface(
        modifier = modifier.testTag("streak_badge"),
        shape = RoundedCornerShape(50),
        color = AntiqueGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = BrightGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = BrightGold,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GlowingMicOrb(
    isListening: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mic_pulse")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val ripple by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple"
    )

    val cdText = stringResource(R.string.cd_mic_button)
    val outerBoost = if (isListening) 0.18f + rmsLevel * 0.25f else 0.06f * breath
    val orbScale = 1f + if (isListening) rmsLevel * 0.09f else breath * 0.03f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .semantics { contentDescription = cdText },
            contentAlignment = Alignment.Center
        ) {
            // Animated celestial soundwave rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = size.minDimension * 0.34f
                val maxExpand = size.minDimension * (0.16f + outerBoost)

                // Expanding ring 1
                val r1 = baseRadius + ripple * maxExpand
                drawCircle(
                    color = AntiqueGold.copy(alpha = (1f - ripple) * if (isListening) 0.65f else 0.32f),
                    radius = r1,
                    style = Stroke(width = if (isListening) 2.5.dp.toPx() else 1.5.dp.toPx())
                )

                // Expanding ring 2 offset by half phase
                val r2Phase = (ripple + 0.5f) % 1f
                val r2 = baseRadius + r2Phase * maxExpand
                drawCircle(
                    color = BrightGold.copy(alpha = (1f - r2Phase) * if (isListening) 0.45f else 0.2f),
                    radius = r2,
                    style = Stroke(width = 1.2.dp.toPx())
                )

                // Soft glowing aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AntiqueGold.copy(alpha = if (isListening) 0.42f else 0.24f),
                            Color.Transparent
                        ),
                        radius = baseRadius * 1.6f
                    ),
                    radius = baseRadius * 1.6f
                )
            }

            // Main interactive golden orb (well above 48dp touch target)
            Box(
                modifier = Modifier
                    .scale(orbScale)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = if (isListening) {
                                listOf(CautionCoral, AntiqueGold)
                            } else {
                                listOf(BrightGold, AntiqueGold, WarmAmberGold)
                            }
                        )
                    )
                    .clickable(
                        role = Role.Button,
                        onClick = onClick
                    )
                    .testTag("mic_record_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = MidnightAbyss,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Text(
            text = if (isListening) {
                stringResource(R.string.mic_listening)
            } else {
                stringResource(R.string.mic_cta_hi)
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (isListening) CautionCoral else BrightGold,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (isListening) "Tap orb to finish" else stringResource(R.string.mic_cta_en),
            style = MaterialTheme.typography.labelMedium,
            color = MistLavender,
            fontSize = 12.sp
        )
    }
}

@Composable
fun MoodSelectorChip(
    mood: DreamMood,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (mood) {
        DreamMood.SCARED -> CautionCoral
        DreamMood.HAPPY -> AntiqueGold
        DreamMood.CONFUSED -> ConfusedViolet
        DreamMood.CALM -> CalmSapphire
    }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("mood_chip_${mood.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else GlassSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.14f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = mood.emoji, fontSize = 17.sp)
            Column {
                Text(
                    text = mood.labelHi,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) StarlightCream else MistLavender,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = mood.labelEn,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) accent else MistLavender.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}
