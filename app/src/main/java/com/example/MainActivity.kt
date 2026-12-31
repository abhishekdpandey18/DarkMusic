package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.OnboardingState
import com.example.domain.model.RotationLockMode
import com.example.domain.model.ThemeModeOption
import com.example.ui.screens.MainPlayerShell
import com.example.ui.screens.RamProfileOnboardingScreen
import com.example.ui.theme.DarkPlayerTheme
import com.example.ui.theme.LocalReportSystemBarLight
import com.example.ui.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {

    private val musicViewModel: MusicViewModel by viewModels()

    private var volumeLongPressEnabled: Boolean = false
    private var volumeLongPressHandled: Boolean = false
    private var boundViewModel: MusicViewModel? = null

    private fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, requiredAudioPermission()) ==
            PackageManager.PERMISSION_GRANTED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Hold native splash screen cleanly until DataStore emits real onboarding + preference state
        splashScreen.setKeepOnScreenCondition {
            musicViewModel.onboardingState.value is OnboardingState.Loading
        }

        enableEdgeToEdge()

        setContent {
            val onboardingState by musicViewModel.onboardingState.collectAsStateWithLifecycle()
            val prefs by musicViewModel.preferences.collectAsStateWithLifecycle()
            val playback by musicViewModel.playbackState.collectAsStateWithLifecycle()

            var permissionGranted by remember { mutableStateOf(hasAudioPermission()) }
            val launchTarget = remember(intent) {
                when (intent?.action) {
                    "com.aistudio.darkplayer.vxkmtp.SHORTCUT_PLAY" -> "play"
                    "com.aistudio.darkplayer.vxkmtp.SHORTCUT_SEARCH" -> "search"
                    "com.aistudio.darkplayer.vxkmtp.SHORTCUT_WRAPPED" -> "wrapped"
                    else -> intent?.getStringExtra(com.example.audio.AutomationReceiver.EXTRA_LAUNCH_TARGET)
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val audioOk = results[requiredAudioPermission()] == true || hasAudioPermission()
                permissionGranted = audioOk
                if (audioOk) {
                    musicViewModel.scanLibrary()
                }
            }

            // Defer initial delta sync until onboarding is complete and first frame renders cleanly
            LaunchedEffect(onboardingState, permissionGranted) {
                if (onboardingState is OnboardingState.Completed && permissionGranted) {
                    withFrameNanos { }
                    musicViewModel.scanLibrary(forceFullRescan = false)
                }
            }

            // Apply user-configured orientation lock safely
            LaunchedEffect(prefs.studio.rotationLockMode) {
                requestedOrientation = when (prefs.studio.rotationLockMode) {
                    RotationLockMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    RotationLockMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    RotationLockMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }
            }

            var systemBarLightOverride by remember { mutableStateOf<Boolean?>(null) }

            // Keep system status/nav bar icon luminance matched to active theme & backdrop luminance
            val view = LocalView.current
            val systemDark = isSystemInDarkTheme()
            val isLightChrome = systemBarLightOverride ?: when {
                onboardingState is OnboardingState.Loading -> !systemDark
                prefs.themeMode == ThemeModeOption.LIGHT -> true
                prefs.themeMode == ThemeModeOption.SYSTEM -> !systemDark
                else -> false
            }
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightChrome
                controller.isAppearanceLightNavigationBars = isLightChrome
                boundViewModel = musicViewModel
                volumeLongPressEnabled = prefs.skin.volumeKeyLongPressSkip
            }

            if (onboardingState !is OnboardingState.Loading) {
                CompositionLocalProvider(
                    LocalReportSystemBarLight provides { override -> systemBarLightOverride = override }
                ) {
                    DarkPlayerTheme(
                        themeMode = prefs.themeMode,
                        accentOption = prefs.accentOption,
                        skinConfig = prefs.skin,
                        dynamicAlbumAccent = playback.paletteColors?.vibrant,
                        colorBlindPalette = prefs.studio.colorBlindPalette
                    ) {
                    AnimatedContent(
                        targetState = onboardingState,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(180))
                        },
                        label = "root_onboarding_gate"
                    ) { gate ->
                        when (gate) {
                            OnboardingState.ShowOnboarding -> {
                                RamProfileOnboardingScreen(
                                    hardwareInfo = musicViewModel.hardwareRamInfo,
                                    onContinue = { tier ->
                                        musicViewModel.setRamProfile(tier, markSetupComplete = true)
                                    }
                                )
                            }
                            OnboardingState.Completed -> {
                                MainPlayerShell(
                                    viewModel = musicViewModel,
                                    hasAudioPermission = permissionGranted,
                                    initialLaunchTarget = launchTarget,
                                    onRequestPermission = {
                                        val toRequest = buildList {
                                            add(requiredAudioPermission())
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }.toTypedArray()
                                        permissionLauncher.launch(toRequest)
                                    },
                                    onOpenSystemSettings = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", packageName, null)
                                        }
                                        startActivity(intent)
                                    }
                                )
                            }
                            OnboardingState.Loading -> Unit
                        }
                    }
                }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeLongPressEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            if (event?.repeatCount == 0) {
                volumeLongPressHandled = false
                event.startTracking()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeLongPressEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            volumeLongPressHandled = true
            val vm = boundViewModel
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                vm?.skipNext()
            } else {
                vm?.skipPrevious()
            }
            return true
        }
        return super.onKeyLongPress(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeLongPressEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            if (!volumeLongPressHandled && event?.isCanceled != true) {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val direction = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    AudioManager.ADJUST_RAISE
                } else {
                    AudioManager.ADJUST_LOWER
                }
                audioManager?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    direction,
                    AudioManager.FLAG_SHOW_UI
                )
            }
            volumeLongPressHandled = false
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onDestroy() {
        boundViewModel = null
        super.onDestroy()
    }
}
