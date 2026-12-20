package com.tide.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.app.core.designsystem.PixelPaletteId
import com.tide.app.core.designsystem.TideTheme
import com.tide.app.core.model.TideSettings
import com.tide.app.data.repository.SettingsRepository
import com.tide.app.ui.navigation.TideAppShell
import com.tide.app.ui.splash.AnimatedSplashOverlay
import com.tide.app.ui.splash.OnboardingScreen
import com.tide.app.ui.splash.WelcomeScreen
import com.tide.app.widget.EXTRA_OPEN_CAPTURE
import com.tide.app.widget.EXTRA_OPEN_DATE_ISO
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private enum class LaunchStage {
    SPLASH,
    WELCOME,
    ONBOARDING,
    MAIN,
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var authRepository: com.tide.app.auth.AuthRepository

    private val pendingDate = mutableStateOf<LocalDate?>(null)
    private val pendingCapture = mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readWidgetExtras(intent)
    }

    private fun readWidgetExtras(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(EXTRA_OPEN_DATE_ISO)?.let { iso ->
            pendingDate.value = runCatching { LocalDate.parse(iso) }.getOrNull()
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_CAPTURE, false)) {
            pendingCapture.value = true
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        authRepository.restoreSessionAsync()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        readWidgetExtras(intent)

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val effectiveSettings = settings ?: TideSettings()
            val windowSizeClass = calculateWindowSizeClass(this)
            val scope = rememberCoroutineScope()

            val isWarmStart = savedInstanceState != null
            var stage by remember {
                mutableStateOf(
                    if (isWarmStart) LaunchStage.MAIN else LaunchStage.SPLASH
                )
            }

            LaunchedEffect(settings, stage) {
                if (settings != null && stage == LaunchStage.WELCOME && settings!!.onboardingCompleted) {
                    stage = LaunchStage.MAIN
                }
            }

            TideTheme(
                themeMode = effectiveSettings.themeMode,
                paletteId = PixelPaletteId.fromId(effectiveSettings.paletteId),
                readableFont = effectiveSettings.readableFont,
                showPip = effectiveSettings.showPip,
                chipSoundEnabled = effectiveSettings.chipSoundEnabled,
                hapticsEnabled = effectiveSettings.hapticsEnabled,
            ) {
                when (stage) {
                    LaunchStage.SPLASH -> AnimatedSplashOverlay(
                        onFinished = {
                            stage = if (settings?.onboardingCompleted == true) {
                                LaunchStage.MAIN
                            } else {
                                LaunchStage.WELCOME
                            }
                        }
                    )

                    LaunchStage.WELCOME -> WelcomeScreen(
                        onGetStarted = { stage = LaunchStage.ONBOARDING },
                        onSkip = {
                            scope.launch {
                                settingsRepository.setOnboardingCompleted(true)
                                stage = LaunchStage.MAIN
                            }
                        },
                    )

                    LaunchStage.ONBOARDING -> OnboardingScreen(
                        onComplete = {
                            scope.launch {
                                settingsRepository.setOnboardingCompleted(true)
                                stage = LaunchStage.MAIN
                            }
                        }
                    )

                    LaunchStage.MAIN -> TideAppShell(
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        initialOpenDate = pendingDate.value,
                        initialOpenCapture = pendingCapture.value,
                        onConsumeLaunchIntent = {
                            pendingDate.value = null
                            pendingCapture.value = false
                        },
                    )
                }
            }
        }
    }
}
