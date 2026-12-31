package com.axonix.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.Text
import com.axonix.app.ui.home.AxonixHomeScreen
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberShapes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.ui.screens.AccountScreen
import com.axonix.app.ui.screens.AddGameScreen
import com.axonix.app.ui.screens.DownloadsScreen
import com.axonix.app.ui.screens.FeatureScreen
import com.axonix.app.ui.screens.GameInfoScreen
import com.axonix.app.ui.screens.MyGamesScreen
import com.axonix.app.ui.screens.NotificationsScreen
import com.axonix.app.ui.screens.PermissionOnboardingScreen
import com.axonix.app.ui.screens.SettingsScreen
import com.axonix.app.ui.screens.ShizukuSetupScreen
import com.axonix.app.ui.screens.ToolsScreen

enum class AxonixScreen {
    HOME,
    ADD_GAME,
    MY_GAMES,
    NOTIFICATIONS,
    SETTINGS,
    ACCOUNT,
    SHIZUKU,
    TOOLS,
    DOWNLOADS,
    FEATURE,
    GAME_INFO,
}

@Composable
fun AxonixApp(
    requestedFeatureKey: String? = null,
    requestedFeatureId: Long = 0L,
    onFeatureRequestHandled: () -> Unit = {},
) {
    val viewModel: AxonixViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onAppResumed()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var screenName by rememberSaveable { mutableStateOf(AxonixScreen.HOME.name) }
    var previousName by rememberSaveable { mutableStateOf(AxonixScreen.HOME.name) }
    var featureKey by rememberSaveable { mutableStateOf<String?>(null) }
    val screen = AxonixScreen.valueOf(screenName)

    fun go(target: AxonixScreen) {
        if (target.name == screenName) return
        previousName = screenName
        screenName = target.name
    }

    fun goBack() {
        screenName = previousName
        previousName = AxonixScreen.HOME.name
    }

    val openFeature: (ToolFeature) -> Unit = { feature ->
        featureKey = feature.key
        if (screenName != AxonixScreen.FEATURE.name) {
            previousName = screenName
            screenName = AxonixScreen.FEATURE.name
        }
    }

    // A tool picked from the in-game overlay opens its existing AXONIX tool destination.
    LaunchedEffect(requestedFeatureId, requestedFeatureKey) {
        val feature = ToolFeature.fromKey(requestedFeatureKey)
        if (feature != null) {
            openFeature(feature)
            onFeatureRequestHandled()
        }
    }

    BackHandler(enabled = screen != AxonixScreen.HOME) {
        goBack()
    }

    if (!state.onboardingCompleted) {
        PermissionOnboardingScreen(
            viewModel = viewModel,
            onContinue = { },
        )
        return
    }

    val showShizukuIntro = state.shizukuIntroPending && !state.shizukuIntroDecisionMade
    if (showShizukuIntro) {
        AlertDialog(
            onDismissRequest = { },
            shape = CyberShapes.Dialog,
            containerColor = AxonixColors.CardSecondary,
            titleContentColor = AxonixColors.TextPrimary,
            textContentColor = AxonixColors.TextSecondary,
            title = { Text(text = "AXONIX", style = AxonixTextStyles.HeroItalic) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    Text(text = "Want to set up Shizuku?", color = AxonixColors.TextPrimary, style = AxonixTextStyles.SectionHeading)
                    Text(text = "Set up Shizuku to enable additional supported features in AXONIX.", color = AxonixColors.TextMuted, style = AxonixTextStyles.Body, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resolveShizukuIntro(true)
                    go(AxonixScreen.SHIZUKU)
                }) {
                    Text(text = "Yes", color = AxonixColors.Orange, style = AxonixTextStyles.Button)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resolveShizukuIntro(false) }) {
                    Text(text = "No", color = AxonixColors.TextSecondary, style = AxonixTextStyles.Navigation)
                }
            },
        )
    }

    when (screen) {
        AxonixScreen.HOME -> AxonixHomeScreen(
            state = state,
            onNavigate = { target -> go(target) },
            onOpenFeature = openFeature,
            onOpenAddGame = { go(AxonixScreen.ADD_GAME) },
            onSelectGame = viewModel::selectGame,
            onClearRecent = viewModel::clearRecent,
            onStartGame = {
                if (state.selectedPackage == null) {
                    go(AxonixScreen.ADD_GAME)
                } else {
                    viewModel.startSelectedGame()
                }
            },
            onSearchChange = viewModel::setSearchQuery,
            onOpenShizuku = { go(AxonixScreen.SHIZUKU) },
        )

        AxonixScreen.ADD_GAME -> AddGameScreen(
            viewModel = viewModel,
            onBack = { goBack() },
            onDone = { goBack() },
        )

        AxonixScreen.MY_GAMES -> MyGamesScreen(
            viewModel = viewModel,
            onBack = { goBack() },
            onAddGame = { go(AxonixScreen.ADD_GAME) },
        )

        AxonixScreen.NOTIFICATIONS -> NotificationsScreen(onBack = { goBack() })

        AxonixScreen.SETTINGS -> SettingsScreen(
            viewModel = viewModel,
            onBack = { goBack() },
        )

        AxonixScreen.ACCOUNT -> AccountScreen(
            viewModel = viewModel,
            onBack = { goBack() },
            onOpenSettings = { go(AxonixScreen.SETTINGS) },
            onOpenGameInfo = { go(AxonixScreen.GAME_INFO) },
        )

        AxonixScreen.SHIZUKU -> ShizukuSetupScreen(
            viewModel = viewModel,
            onBack = { goBack() },
        )

        AxonixScreen.TOOLS -> ToolsScreen(
            onBack = { goBack() },
            onOpenFeature = openFeature,
        )

        AxonixScreen.DOWNLOADS -> DownloadsScreen(onBack = { goBack() })

        AxonixScreen.FEATURE -> {
            val feature = ToolFeature.fromKey(featureKey) ?: ToolFeature.MACRO
            FeatureScreen(feature = feature, onBack = { goBack() })
        }

        AxonixScreen.GAME_INFO -> GameInfoScreen(
            viewModel = viewModel,
            onBack = { goBack() },
        )
    }
}
