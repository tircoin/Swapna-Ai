package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DreamEntity
import com.example.data.DreamMood
import com.example.ui.SwapnaViewModel
import com.example.ui.components.GlassDreamCard
import com.example.ui.components.StreakBadgePill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JournalScreen(
    viewModel: SwapnaViewModel,
    onDeleteWithUndo: (DreamEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val dreams by viewModel.filteredDreams.collectAsStateWithLifecycle()
    val allCount by viewModel.allDreams.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()
    val searchQuery by viewModel.journalSearch.collectAsStateWithLifecycle()
    val selectedMood by viewModel.journalMoodFilter.collectAsStateWithLifecycle()

    val emptyPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_journal_empty_1798483720412)
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Dream Journal",
                        style = MaterialTheme.typography.displaySmall,
                        color = BrightGold,
                        fontSize = 26.sp
                    )
                    Text(
                        text = "स्वप्न डायरी · ${allCount.size} saved offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = MistLavender
                    )
                }
                StreakBadgePill(streakDays = streakDays)
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (allCount.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateJournalSearch(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.journal_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = AntiqueGold
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = GlassBorderGold.copy(alpha = 0.55f),
                        focusedTextColor = StarlightCream,
                        unfocusedTextColor = StarlightCream,
                        cursorColor = BrightGold,
                        focusedContainerColor = MidnightAbyss.copy(alpha = 0.5f),
                        unfocusedContainerColor = MidnightAbyss.copy(alpha = 0.35f)
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Mood filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DreamMood.entries.forEach { mood ->
                        val active = selectedMood == mood
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.selectJournalMoodFilter(mood) }
                                .testTag("journal_filter_${mood.id}"),
                            shape = RoundedCornerShape(50),
                            color = if (active) AntiqueGold.copy(alpha = 0.22f) else GlassSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) AntiqueGold else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${mood.emoji} ${mood.labelHi}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) BrightGold else MistLavender
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (dreams.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_journal_empty_1798483720412,
                            contentDescription = stringResource(R.string.cd_journal_empty),
                            placeholder = emptyPreview,
                            error = emptyPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(190.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(28.dp))
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (allCount.isEmpty()) {
                                stringResource(R.string.journal_empty_title)
                            } else {
                                "No matching dreams found"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (allCount.isEmpty()) {
                                stringResource(R.string.journal_empty_body)
                            } else {
                                "Try clearing your search or mood filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistLavender,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(dreams, key = { it.id }) { entry ->
                        JournalDreamCard(
                            entry = entry,
                            onOpen = { viewModel.openJournalEntry(entry) },
                            onDelete = { onDeleteWithUndo(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalDreamCard(
    entry: DreamEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(entry.createdAt) {
        SimpleDateFormat("dd MMM · hh:mm a", Locale.getDefault()).format(Date(entry.createdAt))
    }

    GlassDreamCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen)
            .testTag("journal_item_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = entry.mood.emoji, fontSize = 20.sp)
                    Column {
                        Text(
                            text = "${entry.mood.labelHi} · ${entry.mood.labelEn}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightGold
                        )
                        Text(
                            text = "$dateStr  •  ${entry.sentimentLabelHi}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MistLavender
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_dream_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_dream),
                        tint = MistLavender.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entry.dreamText,
                style = MaterialTheme.typography.bodyLarge,
                color = StarlightCream,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.traditionalHi,
                style = MaterialTheme.typography.bodyMedium,
                color = MistLavender,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
