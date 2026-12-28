package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DreamSymbol
import com.example.ui.SwapnaViewModel
import com.example.ui.components.GlassDreamCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AuspiciousEmerald
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightCream

@Composable
fun SymbolsScreen(
    viewModel: SwapnaViewModel,
    modifier: Modifier = Modifier
) {
    val symbols by viewModel.filteredSymbols.collectAsStateWithLifecycle()
    val search by viewModel.symbolSearch.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.symbolCategory.collectAsStateWithLifecycle()
    val totalCount = remember { viewModel.dreamEngine.symbols.size }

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
            Text(
                text = "Dream Symbols",
                style = MaterialTheme.typography.displaySmall,
                color = BrightGold,
                fontSize = 26.sp
            )
            Text(
                text = "प्रतीक कोष · $totalCount offline Hindi & English meanings",
                style = MaterialTheme.typography.labelMedium,
                color = MistLavender
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { viewModel.updateSymbolSearch(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("symbols_search_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.symbols_search_hint),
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.allCategories.forEach { category ->
                    val active = selectedCategory == category
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.selectSymbolCategory(category) }
                            .testTag("symbol_cat_${category.lowercase()}"),
                        shape = RoundedCornerShape(50),
                        color = if (active) AntiqueGold.copy(alpha = 0.22f) else GlassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (active) AntiqueGold else Color.White.copy(alpha = 0.14f)
                        )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) BrightGold else MistLavender
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(symbols, key = { it.id }) { symbol ->
                    ExpandableSymbolCard(symbol = symbol)
                }
            }
        }
    }
}

@Composable
private fun ExpandableSymbolCard(symbol: DreamSymbol) {
    var expanded by remember { mutableStateOf(false) }
    val tagColor = when (symbol.sentiment) {
        "positive" -> AuspiciousEmerald
        "caution" -> CautionCoral
        else -> AntiqueGold
    }

    GlassDreamCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { expanded = !expanded }
            .testTag("symbol_card_${symbol.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = symbol.emoji, fontSize = 26.sp)
                    Column {
                        Text(
                            text = "${symbol.nameHi} · ${symbol.nameEn}",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightCream,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = symbol.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = tagColor
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = BrightGold
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        text = symbol.traditionalHi,
                        style = MaterialTheme.typography.bodyLarge,
                        color = StarlightCream
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = symbol.traditionalEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistLavender
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "✦ मनोवैज्ञानिक रहस्य: ${symbol.psychologicalHi}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrightGold.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "✦ सुझाव: ${symbol.guidanceHi}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuspiciousEmerald
                    )
                }
            }
        }
    }
}
