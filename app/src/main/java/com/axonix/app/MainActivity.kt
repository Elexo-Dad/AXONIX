package com.axonix.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.axonix.app.ui.AxonixApp
import com.axonix.app.ui.splash.AxonixSplashView
import com.axonix.app.ui.theme.AxonixTheme

class MainActivity : ComponentActivity() {

    /** Tool requested from the in-game overlay. Cleared after the app opens that tool screen. */
    private var featureRequest by mutableStateOf<FeatureRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full-screen immersive mode: hide the status bar and the navigation bar.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        applyImmersiveMode()

        handleFeatureIntent(intent)

        // Play the cinematic launch only on a genuine fresh launch. Recreations and
        // resumes keep the dashboard without replaying the sequence.
        val playSplash = savedInstanceState == null && !splashPlayedInProcess
        if (playSplash) splashPlayedInProcess = true

        setContent {
            AxonixTheme {
                var splashVisible by remember { mutableStateOf(playSplash) }
                Box(modifier = Modifier.fillMaxSize()) {
                    // The real dashboard is created and ready underneath the splash.
                    AxonixApp(
                        requestedFeatureKey = featureRequest?.key,
                        requestedFeatureId = featureRequest?.id ?: 0L,
                        onFeatureRequestHandled = { featureRequest = null },
                    )
                    if (splashVisible) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                try {
                                    AxonixSplashView(context).apply {
                                        onFinished = { splashVisible = false }
                                    }
                                } catch (_: Throwable) {
                                    // If the splash cannot be created, show the dashboard directly.
                                    View(context).apply {
                                        post { splashVisible = false }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleFeatureIntent(intent)
    }

    private fun handleFeatureIntent(intent: Intent?) {
        val key = intent?.getStringExtra(EXTRA_OPEN_FEATURE)?.takeIf { it.isNotBlank() } ?: return
        featureRequest = FeatureRequest(key, System.nanoTime())
        // Consume the extra so a configuration change does not reopen the tool.
        intent.removeExtra(EXTRA_OPEN_FEATURE)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Re-apply after the window gains focus so the bars start hidden on the first app frame.
        if (hasFocus) applyImmersiveMode()
    }

    private fun applyImmersiveMode() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private data class FeatureRequest(val key: String, val id: Long)

    companion object {
        const val EXTRA_OPEN_FEATURE = "com.axonix.app.extra.OPEN_FEATURE"

        @Volatile
        private var splashPlayedInProcess = false
    }
}
