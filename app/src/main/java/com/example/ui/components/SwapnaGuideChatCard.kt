package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.GuideChatMessage
import com.example.ui.GuideChatUiState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.CelestialIndigo
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightCream

/**
 * Interactive multi-turn follow-up chat card powered by Firebase AI Logic (Gemini).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwapnaGuideChatCard(
    chatState: GuideChatUiState,
    onInputChange: (String) -> Unit,
    onSendMessage: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val chipRemedy = stringResource(R.string.guide_chip_remedy)
    val chipCareer = stringResource(R.string.guide_chip_career)

    GlassDreamCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = AntiqueGold.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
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
                Column {
                    Text(
                        text = stringResource(R.string.guide_chat_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.guide_chat_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistLavender
                    )
                }
            }

            if (chatState.messages.isEmpty() && !chatState.isSending) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickFollowUpChip(
                        label = chipRemedy,
                        onClick = { onSendMessage(chipRemedy) }
                    )
                    QuickFollowUpChip(
                        label = chipCareer,
                        onClick = { onSendMessage(chipCareer) }
                    )
                }
            }

            if (chatState.messages.isNotEmpty() || chatState.streamingReply.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chatState.messages.forEach { msg ->
                        ChatBubble(message = msg)
                    }
                    if (chatState.isSending && chatState.streamingReply.isNotEmpty()) {
                        ChatBubble(
                            message = GuideChatMessage(
                                id = "streaming",
                                isUser = false,
                                text = chatState.streamingReply
                            )
                        )
                    }
                }
            }

            AnimatedVisibility(visible = chatState.isSending && chatState.streamingReply.isEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = BrightGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.decode_button_loading),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistLavender
                    )
                }
            }

            AnimatedVisibility(visible = chatState.errorMessage != null) {
                Text(
                    text = chatState.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = CautionCoral,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = chatState.input,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guide_chat_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.guide_chat_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = GlassBorderGold.copy(alpha = 0.55f),
                        focusedTextColor = StarlightCream,
                        unfocusedTextColor = StarlightCream,
                        cursorColor = BrightGold,
                        focusedContainerColor = MidnightAbyss.copy(alpha = 0.55f),
                        unfocusedContainerColor = MidnightAbyss.copy(alpha = 0.35f)
                    )
                )
                IconButton(
                    onClick = { onSendMessage(null) },
                    enabled = !chatState.isSending && chatState.input.isNotBlank(),
                    modifier = Modifier.testTag("guide_chat_send_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = AntiqueGold,
                        contentColor = MidnightAbyss,
                        disabledContainerColor = AntiqueGold.copy(alpha = 0.35f),
                        disabledContentColor = MidnightAbyss.copy(alpha = 0.6f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.guide_chat_send),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFollowUpChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = CelestialIndigo.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = BrightGold
            )
        }
    }
}

@Composable
private fun ChatBubble(message: GuideChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (message.isUser) {
                AntiqueGold.copy(alpha = 0.22f)
            } else {
                MidnightAbyss.copy(alpha = 0.65f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (message.isUser) {
                    AntiqueGold.copy(alpha = 0.5f)
                } else {
                    Color.White.copy(alpha = 0.12f)
                }
            )
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = StarlightCream,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}
