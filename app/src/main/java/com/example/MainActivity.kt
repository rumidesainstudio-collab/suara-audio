package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SettingsInputComponent
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProviderScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.state.StudioDestination
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioVioletBright
import com.example.ui.theme.StudioVioletContainer
import com.example.ui.theme.SuaraStudioTheme
import com.example.ui.viewmodel.SuaraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            SuaraStudioTheme {
                SuaraStudioApp()
            }
        }
    }
}

@Composable
private fun SuaraStudioApp(
    viewModel: SuaraViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(StudioDestination.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeSnackbar()
    }

    LaunchedEffect(playbackState.error) {
        val error = playbackState.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
    }

    if (currentDestination != StudioDestination.STUDIO) {
        BackHandler {
            currentDestination = StudioDestination.STUDIO
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        tonalElevation = 0.dp
                    ) {
                        StudioDestination.entries.forEach { destination ->
                            val selected = currentDestination == destination
                            val (labelRes, selectedIcon, unselectedIcon) = destinationMeta(destination)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = stringResource(labelRes)
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = StudioVioletBright,
                                    selectedTextColor = StudioVioletBright,
                                    indicatorColor = StudioVioletContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${destination.route}")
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        StudioDestination.entries.forEach { destination ->
                            val selected = currentDestination == destination
                            val (labelRes, selectedIcon, unselectedIcon) = destinationMeta(destination)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = stringResource(labelRes)
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioVioletBright,
                                    selectedTextColor = StudioVioletBright,
                                    indicatorColor = StudioVioletContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${destination.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentDestination) {
                        StudioDestination.STUDIO -> StudioScreen(
                            uiState = uiState,
                            playbackState = playbackState,
                            onScriptChange = viewModel::onScriptChange,
                            onInsertSample = viewModel::insertSampleText,
                            onClearScript = viewModel::clearScript,
                            onLanguageSelected = viewModel::onLanguageSelected,
                            onVoiceSelected = viewModel::onVoiceSelected,
                            onEmotionSelected = viewModel::onEmotionSelected,
                            onSpeedChange = viewModel::onSpeedChange,
                            onPitchChange = viewModel::onPitchChange,
                            onResetTuning = viewModel::resetVoiceTuning,
                            onGenerateClick = viewModel::generateAudio,
                            onTogglePlay = viewModel::togglePlay,
                            onSeek = viewModel::seekTo,
                            onSaveAndSupport = viewModel::saveAndSupport
                        )

                        StudioDestination.HISTORY -> HistoryScreen(
                            items = historyItems,
                            playbackState = playbackState,
                            isExporting = uiState.isExporting,
                            onTogglePlay = viewModel::togglePlay,
                            onSaveAndSupport = viewModel::saveAndSupport,
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearAllHistory,
                            onNavigateToStudio = { currentDestination = StudioDestination.STUDIO }
                        )

                        StudioDestination.PROVIDER -> ProviderScreen(
                            uiState = uiState,
                            onProviderTypeSelected = viewModel::onProviderTypeSelected,
                            onProxyUpstreamSelected = viewModel::onProxyUpstreamSelected,
                            onProxyUrlChange = viewModel::onProxyUrlDraftChange,
                            onSaveProxyConfig = viewModel::saveProxyConfig,
                            onOpenSociaBuzz = viewModel::openSociaBuzzOnly
                        )
                    }
                }
            }
        }
    }
}

private fun destinationMeta(destination: StudioDestination) = when (destination) {
    StudioDestination.STUDIO -> Triple(
        R.string.nav_studio,
        Icons.Rounded.Mic,
        Icons.Outlined.Mic
    )
    StudioDestination.HISTORY -> Triple(
        R.string.nav_history,
        Icons.Rounded.History,
        Icons.Outlined.History
    )
    StudioDestination.PROVIDER -> Triple(
        R.string.nav_provider,
        Icons.Rounded.SettingsInputComponent,
        Icons.Outlined.SettingsInputComponent
    )
}
