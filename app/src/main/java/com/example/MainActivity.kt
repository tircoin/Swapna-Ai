package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.service.configureAppCheck
import com.example.ui.SwapnaTab
import com.example.ui.SwapnaViewModel
import com.example.ui.components.CelestialStarfieldBackground
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SymbolsScreen
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistLavender
import com.example.ui.theme.SwapnaAITheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            SwapnaAITheme {
                SwapnaAppRoot()
            }
        }
    }
}

@Composable
private fun SwapnaAppRoot(
    viewModel: SwapnaViewModel = viewModel()
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeResult by viewModel.activeResult.collectAsStateWithLifecycle()
    val bonusUnlocked by viewModel.bonusUnlocked.collectAsStateWithLifecycle()
    val guideChatState by viewModel.guideChatState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val useRail = windowWidthPx >= 1800

    val navItems = listOf(
        Triple(SwapnaTab.DECODE, R.string.nav_decode, Icons.Rounded.AutoAwesome to Icons.Outlined.AutoAwesome),
        Triple(SwapnaTab.JOURNAL, R.string.nav_journal, Icons.Rounded.Book to Icons.Outlined.Book),
        Triple(SwapnaTab.SYMBOLS, R.string.nav_symbols, Icons.Rounded.MenuBook to Icons.Outlined.MenuBook)
    )

    CelestialStarfieldBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (activeResult == null && !useRail) {
                    NavigationBar(
                        containerColor = MidnightAbyss.copy(alpha = 0.94f),
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { (tab, labelRes, icons) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes)
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MidnightAbyss,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = AntiqueGold,
                                    unselectedIconColor = MistLavender,
                                    unselectedTextColor = MistLavender
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (activeResult == null && useRail) {
                    NavigationRail(
                        containerColor = MidnightAbyss.copy(alpha = 0.9f)
                    ) {
                        navItems.forEach { (tab, labelRes, icons) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes)
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MidnightAbyss,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = AntiqueGold,
                                    unselectedIconColor = MistLavender,
                                    unselectedTextColor = MistLavender
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val result = activeResult
                    AnimatedContent(
                        targetState = result to activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screen_switch"
                    ) { (currentResult, tab) ->
                        if (currentResult != null) {
                            ResultScreen(
                                result = currentResult,
                                bonusUnlocked = bonusUnlocked,
                                chatState = guideChatState,
                                onChatInputChange = { viewModel.updateGuideChatInput(it) },
                                onSendChatMessage = { viewModel.sendGuideChatMessage(it) },
                                onUnlockBonus = { viewModel.unlockBonusReflection() },
                                onBack = { viewModel.closeResult() }
                            )
                        } else {
                            when (tab) {
                                SwapnaTab.DECODE -> HomeScreen(viewModel = viewModel)
                                SwapnaTab.JOURNAL -> JournalScreen(
                                    viewModel = viewModel,
                                    onDeleteWithUndo = { entry ->
                                        viewModel.deleteDream(entry)
                                        scope.launch {
                                            val outcome = snackbarHostState.showSnackbar(
                                                message = "Dream removed from journal",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (outcome == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreDream(entry)
                                            }
                                        }
                                    }
                                )
                                SwapnaTab.SYMBOLS -> SymbolsScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
