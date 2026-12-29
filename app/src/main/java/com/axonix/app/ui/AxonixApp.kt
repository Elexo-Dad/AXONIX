package com.axonix.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import com.axonix.app.ui.home.AxonixHomeScreen
import com.axonix.app.ui.screens.AccountScreen
import com.axonix.app.ui.screens.AddGameScreen
import com.axonix.app.ui.screens.DownloadsScreen
import com.axonix.app.ui.screens.FeatureScreen
import com.axonix.app.ui.screens.GameInfoScreen
import com.axonix.app.ui.screens.MyGamesScreen
import com.axonix.app.ui.screens.NotificationsScreen
import com.axonix.app.ui.screens.PermissionOnboardingScreen
import com.axonix.app.ui.screens.SettingsScreen
import com.axonix.app.ui.screens.ToolsScreen

enum class AxonixScreen {
    HOME,
    ADD_GAME,
    MY_GAMES,
    NOTIFICATIONS,
    SETTINGS,
    ACCOUNT,
    TOOLS,
    DOWNLOADS,
    FEATURE,
    GAME_INFO,
}

@Composable
fun AxonixApp() {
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
