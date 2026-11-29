package com.example.ui

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.MistakeEntryEntity
import com.example.ui.components.BadordEasing
import com.example.ui.components.BadordLogo
import com.example.ui.components.CircularRevealThemeHost
import com.example.ui.components.Focus3FullscreenModal
import com.example.ui.components.LocalCustomLogoPath
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.OnboardingSetupWizard
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SplashOverlay
import com.example.ui.components.StreakWidget
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.navIconPop
import com.example.ui.components.rememberReducedMotion
import com.example.ui.components.tabScreenEntrance
import com.example.ui.components.tactilePressScale
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.LogScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TrainScreen
import com.example.ui.screens.VideoScreen
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.viewmodel.BadordTab
import com.example.ui.viewmodel.BadordUiState
import com.example.ui.viewmodel.BadordViewModel
import com.example.util.ToneBeepEngine
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun BadordApp(
    viewModel: BadordViewModel,
    onSystemBarThemeChanged: (isDark: Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var revealOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var isSpeakingFocus3 by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }

    val beepEngine = remember { ToneBeepEngine() }

    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
                engine?.setSpeechRate(0.95f)
                ttsReady = true
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == "badord_focus3_utterance") {
                    isSpeakingFocus3 = true
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == "badord_focus3_utterance") {
                    isSpeakingFocus3 = false
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == "badord_focus3_utterance") {
                    isSpeakingFocus3 = false
                }
            }
        })
        engine
    }

    fun stopAllSpeech() {
        runCatching { tts.stop() }
        isSpeakingFocus3 = false
    }

    fun speakShadowZone(spokenZone: String) {
        if (!ttsReady) return
        runCatching {
            tts.setSpeechRate(1.05f)
            tts.speak(spokenZone, TextToSpeech.QUEUE_FLUSH, null, "badord_shadow_zone")
        }
    }

    fun speakWorkoutCue(cueText: String) {
        if (!ttsReady || cueText.isBlank()) return
        runCatching {
            tts.setSpeechRate(0.98f)
            tts.speak(cueText, TextToSpeech.QUEUE_FLUSH, null, "badord_workout_cue")
        }
    }

    fun toggleSpeakFocus3(focus3: List<MistakeEntryEntity>) {
        if (isSpeakingFocus3) {
            stopAllSpeech()
            return
        }
        if (focus3.isEmpty()) return
        if (!ttsReady) {
            scope.launch {
                snackbarHostState.showSnackbar("Audio voice engine is initializing…")
            }
            return
        }
        val speechScript = buildString {
            append("Badord Focus Three. ")
            focus3.forEachIndexed { idx, item ->
                val prefix = if (idx == 0 && item.isPinned) "Main focus, number one: " else "Number ${idx + 1}: "
                append(prefix)
                append(item.cue)
                append(". ")
            }
        }
        isSpeakingFocus3 = true
        runCatching {
            tts.setSpeechRate(0.92f)
            tts.speak(speechScript, TextToSpeech.QUEUE_FLUSH, null, "badord_focus3_utterance")
        }
    }

    DisposableEffect(tts, beepEngine) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
            beepEngine.release()
        }
    }

    // Stop all active speechSynthesis audio cleanly whenever switching tabs
    LaunchedEffect(state.selectedTab) {
        stopAllSpeech()
    }

    LaunchedEffect(state.isDarkTheme, state.showSplash) {
        onSystemBarThemeChanged(if (state.showSplash) true else state.isDarkTheme)
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val wizardActive = state.shouldShowFirstTimeOnboarding || state.showProfileEditor

    // Back press from secondary tabs returns to Log tab
    BackHandler(
        enabled = !state.showSplash &&
            !wizardActive &&
            !state.showSettingsModal &&
            !state.showFocus3Fullscreen &&
            state.selectedTab != BadordTab.LOG
    ) {
        stopAllSpeech()
        viewModel.selectTab(BadordTab.LOG)
    }

    val reducedMotion = rememberReducedMotion()

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalCustomLogoPath provides state.customLogoPath
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        CircularRevealThemeHost(
            targetDarkTheme = state.isDarkTheme,
            revealOrigin = revealOrigin
        ) { currentLayerDark ->
            if (wizardActive) {
                // First-Time Onboarding Setup (right after splash) OR Edit Player Profile from Settings
                OnboardingSetupWizard(
                    initialProfile = state.playerProfile,
                    isDarkTheme = state.isDarkTheme,
                    customLogoPath = state.customLogoPath,
                    isEditMode = state.showProfileEditor && !state.shouldShowFirstTimeOnboarding,
                    onPreviewThemeChange = { dark ->
                        revealOrigin = Offset.Unspecified
                        viewModel.setDarkTheme(dark)
                    },
                    onUploadCustomLogo = viewModel::saveCustomLogo,
                    onResetCustomLogo = viewModel::resetCustomLogo,
                    onComplete = { profile, preferredDark ->
                        viewModel.savePlayerProfile(
                            profile = profile,
                            preferredDarkTheme = preferredDark,
                            isFirstTimeSetup = state.shouldShowFirstTimeOnboarding
                        )
                    },
                    onDismissEdit = if (state.showProfileEditor && !state.shouldShowFirstTimeOnboarding) {
                        viewModel::closeProfileEditor
                    } else null
                )
            } else {
                BadordMainShell(
                    state = state,
                    isDarkLayer = currentLayerDark,
                    snackbarHostState = snackbarHostState,
                    isSpeakingFocus3 = isSpeakingFocus3,
                    beepEngine = beepEngine,
                    onSelectTab = { nextTab ->
                        if (nextTab != state.selectedTab) {
                            stopAllSpeech()
                        }
                        viewModel.selectTab(nextTab)
                    },
                    onThemeToggle = { origin ->
                        revealOrigin = origin
                        viewModel.toggleTheme()
                    },
                    onOpenSettings = viewModel::openSettings,
                    onLaunchFocus3Fullscreen = viewModel::openFocus3Fullscreen,
                    onToggleSpeakFocus3 = { toggleSpeakFocus3(state.focus3Entries) },
                    onSpeakShadowZone = ::speakShadowZone,
                    onSpeakWorkoutCue = ::speakWorkoutCue,
                    onStopAllSpeech = ::stopAllSpeech,
                    viewModel = viewModel
                )

                if (state.showFocus3Fullscreen) {
                    Focus3FullscreenModal(
                        focus3 = state.focus3Entries,
                        isSpeaking = isSpeakingFocus3,
                        onToggleReadAloud = { toggleSpeakFocus3(state.focus3Entries) },
                        onDismiss = {
                            stopAllSpeech()
                            viewModel.closeFocus3Fullscreen()
                        }
                    )
                }

                if (state.showSettingsModal) {
                    SettingsDialog(
                        playerProfile = state.playerProfile,
                        customLogoPath = state.customLogoPath,
                        hasDemoData = state.hasDemoData,
                        onEditPlayerProfile = viewModel::openProfileEditor,
                        onSaveCustomLogo = viewModel::saveCustomLogo,
                        onResetCustomLogo = viewModel::resetCustomLogo,
                        onGenerateExportJson = viewModel::generateExportJson,
                        onImportJson = viewModel::importJson,
                        onClearDemoData = viewModel::clearDemoData,
                        onRestoreDemoData = viewModel::restoreDemoData,
                        onFeedback = { msg ->
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onDismiss = viewModel::closeSettings
                    )
                }
            }
        }

        // 5-second Splash Screen always runs first; on finish, first-time onboarding appears if !hasCompletedSetup
        AnimatedVisibility(
            visible = state.showSplash,
            exit = fadeOut()
        ) {
            SplashOverlay(
                customLogoPath = state.customLogoPath,
                onFinished = viewModel::dismissSplash
            )
        }
        }
    }
}

@Composable
private fun BadordMainShell(
    state: BadordUiState,
    isDarkLayer: Boolean,
    snackbarHostState: SnackbarHostState,
    isSpeakingFocus3: Boolean,
    beepEngine: ToneBeepEngine,
    onSelectTab: (BadordTab) -> Unit,
    onThemeToggle: (Offset) -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchFocus3Fullscreen: () -> Unit,
    onToggleSpeakFocus3: () -> Unit,
    onSpeakShadowZone: (String) -> Unit,
    onSpeakWorkoutCue: (String) -> Unit,
    onStopAllSpeech: () -> Unit,
    viewModel: BadordViewModel
) {
    val extras = BadordThemeExtras.colors

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useLeftSidebar = maxWidth >= 600.dp

        if (useLeftSidebar) {
            Row(modifier = Modifier.fillMaxSize()) {
                LeftSidebarRail(
                    selectedTab = state.selectedTab,
                    customLogoPath = state.customLogoPath,
                    activeCount = state.activeEntries.size,
                    dailyRepsCount = state.dailyRepItems.count { !it.isChecked },
                    diaryCount = state.diaryEntries.size,
                    isSettingsOpen = state.showSettingsModal,
                    onSelectTab = onSelectTab,
                    onOpenSettings = onOpenSettings
                )
                VerticalDivider(thickness = 1.dp, color = extras.border)
                Column(modifier = Modifier.weight(1f)) {
                    TopUtilityHeader(
                        showBrandInHeader = false,
                        customLogoPath = state.customLogoPath,
                        isDarkLayer = isDarkLayer,
                        isSettingsOpen = state.showSettingsModal,
                        streakCount = state.streakCount,
                        last7Days = state.last7Days,
                        onThemeToggle = onThemeToggle,
                        onOpenSettings = onOpenSettings,
                        showSettingsButton = false
                    )
                    HorizontalDivider(thickness = 1.dp, color = extras.border)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1040.dp)
                                .tabScreenEntrance(state.selectedTab)
                        ) {
                            TabContentArea(
                                state = state,
                                isSpeakingFocus3 = isSpeakingFocus3,
                                beepEngine = beepEngine,
                                onLaunchFocus3Fullscreen = onLaunchFocus3Fullscreen,
                                onToggleSpeakFocus3 = onToggleSpeakFocus3,
                                onSpeakShadowZone = onSpeakShadowZone,
                                onSpeakWorkoutCue = onSpeakWorkoutCue,
                                onStopAllSpeech = onStopAllSpeech,
                                onSelectTab = onSelectTab,
                                viewModel = viewModel
                            )
                        }
                        MinimalSnackbarHost(
                            snackbarHostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                TopUtilityHeader(
                    showBrandInHeader = true,
                    customLogoPath = state.customLogoPath,
                    isDarkLayer = isDarkLayer,
                    isSettingsOpen = state.showSettingsModal,
                    streakCount = state.streakCount,
                    last7Days = state.last7Days,
                    onThemeToggle = onThemeToggle,
                    onOpenSettings = onOpenSettings,
                    showSettingsButton = true
                )
                HorizontalDivider(thickness = 1.dp, color = extras.border)

                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .tabScreenEntrance(state.selectedTab)
                    ) {
                        TabContentArea(
                            state = state,
                            isSpeakingFocus3 = isSpeakingFocus3,
                            beepEngine = beepEngine,
                            onLaunchFocus3Fullscreen = onLaunchFocus3Fullscreen,
                            onToggleSpeakFocus3 = onToggleSpeakFocus3,
                            onSpeakShadowZone = onSpeakShadowZone,
                            onSpeakWorkoutCue = onSpeakWorkoutCue,
                            onStopAllSpeech = onStopAllSpeech,
                            onSelectTab = onSelectTab,
                            viewModel = viewModel
                        )
                    }
                    MinimalSnackbarHost(
                        snackbarHostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = extras.border)
                MobileBottomNavBar(
                    selectedTab = state.selectedTab,
                    onSelectTab = onSelectTab
                )
            }
        }
    }
}

@Composable
private fun TopUtilityHeader(
    showBrandInHeader: Boolean,
    customLogoPath: String?,
    isDarkLayer: Boolean,
    isSettingsOpen: Boolean,
    streakCount: Int,
    last7Days: List<com.example.data.model.DayStreakStatus>,
    onThemeToggle: (Offset) -> Unit,
    onOpenSettings: () -> Unit,
    showSettingsButton: Boolean
) {
    val extras = BadordThemeExtras.colors
    val reducedMotion = LocalReducedMotion.current
    val settingsDesc = stringResource(R.string.action_settings)
    val gearRotation by animateFloatAsState(
        targetValue = if (isSettingsOpen) 90f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = BadordEasing.Slide),
        label = "settings_gear_rotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBrandInHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadordLogo(
                    size = 30.dp,
                    customLogoPath = customLogoPath
                )
                Text(
                    text = stringResource(R.string.brand_wordmark),
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            Text(
                text = "OFFLINE COURT WORKSPACE",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StreakWidget(
                streakCount = streakCount,
                last7Days = last7Days
            )

            ThemeToggleButton(
                isDark = isDarkLayer,
                onToggle = onThemeToggle
            )

            if (showSettingsButton) {
                val gearInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .tactilePressScale(gearInteraction)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = gearInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenSettings
                        )
                        .semantics { contentDescription = settingsDesc }
                        .testTag("header_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer { rotationZ = gearRotation }
                    )
                }
            }
        }
    }
}

@Composable
private fun LeftSidebarRail(
    selectedTab: BadordTab,
    customLogoPath: String?,
    activeCount: Int,
    dailyRepsCount: Int,
    diaryCount: Int,
    isSettingsOpen: Boolean,
    onSelectTab: (BadordTab) -> Unit,
    onOpenSettings: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current

    val gearRotation by animateFloatAsState(
        targetValue = if (isSettingsOpen) 90f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = BadordEasing.Slide),
        label = "sidebar_settings_gear_rotation"
    )

    val tabs = remember { BadordTab.entries }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val itemHeightDp = 48.dp
    val itemSpacingDp = 6.dp
    val pitchPx = with(density) { (itemHeightDp + itemSpacingDp).toPx() }
    val indicatorTranslationY by animateFloatAsState(
        targetValue = selectedIndex * pitchPx,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200, easing = BadordEasing.Slide),
        label = "sidebar_indicator_y"
    )

    Column(
        modifier = Modifier
            .width(216.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                BadordLogo(size = 34.dp, customLogoPath = customLogoPath)
                Text(
                    text = stringResource(R.string.brand_wordmark),
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                // Sliding Electric Blue active indicator pill (GPU translationY only)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeightDp)
                        .graphicsLayer { translationY = indicatorTranslationY }
                        .clip(RoundedCornerShape(8.dp))
                        .background(extras.accentSoft)
                        .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(extras.accent)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(itemSpacingDp)) {
                    SidebarNavItem(
                        label = stringResource(R.string.tab_log),
                        selected = selectedTab == BadordTab.LOG,
                        badge = null,
                        icon = if (selectedTab == BadordTab.LOG) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                        onClick = { onSelectTab(BadordTab.LOG) },
                        testTag = "sidebar_tab_log"
                    )
                    SidebarNavItem(
                        label = stringResource(R.string.tab_focus),
                        selected = selectedTab == BadordTab.FOCUS,
                        badge = activeCount.takeIf { it > 0 }?.toString(),
                        icon = if (selectedTab == BadordTab.FOCUS) Icons.Filled.CenterFocusStrong else Icons.Outlined.CenterFocusStrong,
                        onClick = { onSelectTab(BadordTab.FOCUS) },
                        testTag = "sidebar_tab_focus"
                    )
                    SidebarNavItem(
                        label = stringResource(R.string.tab_train),
                        selected = selectedTab == BadordTab.TRAIN,
                        badge = dailyRepsCount.takeIf { it > 0 }?.toString(),
                        icon = if (selectedTab == BadordTab.TRAIN) Icons.Filled.DirectionsRun else Icons.Outlined.DirectionsRun,
                        onClick = { onSelectTab(BadordTab.TRAIN) },
                        testTag = "sidebar_tab_train"
                    )
                    SidebarNavItem(
                        label = stringResource(R.string.tab_stats),
                        selected = selectedTab == BadordTab.STATS,
                        badge = null,
                        icon = if (selectedTab == BadordTab.STATS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                        onClick = { onSelectTab(BadordTab.STATS) },
                        testTag = "sidebar_tab_stats"
                    )
                    SidebarNavItem(
                        label = stringResource(R.string.tab_video),
                        selected = selectedTab == BadordTab.VIDEO,
                        badge = null,
                        icon = if (selectedTab == BadordTab.VIDEO) Icons.Filled.SlowMotionVideo else Icons.Outlined.SlowMotionVideo,
                        onClick = { onSelectTab(BadordTab.VIDEO) },
                        testTag = "sidebar_tab_video"
                    )
                    SidebarNavItem(
                        label = stringResource(R.string.tab_diary),
                        selected = selectedTab == BadordTab.DIARY,
                        badge = diaryCount.takeIf { it > 0 }?.toString(),
                        icon = if (selectedTab == BadordTab.DIARY) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                        onClick = { onSelectTab(BadordTab.DIARY) },
                        testTag = "sidebar_tab_diary"
                    )
                }
            }
        }

        SidebarNavItem(
            label = stringResource(R.string.action_settings),
            selected = false,
            badge = null,
            icon = Icons.Outlined.Settings,
            iconRotationDegrees = gearRotation,
            onClick = onOpenSettings,
            testTag = "sidebar_settings_button"
        )
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    selected: Boolean,
    badge: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    iconRotationDegrees: Float = 0f
) {
    val extras = BadordThemeExtras.colors
    var tapPopTrigger by remember { mutableIntStateOf(0) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                tapPopTrigger++
                onClick()
            }
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) extras.accent else extras.textSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .navIconPop(tapPopTrigger)
                    .graphicsLayer { rotationZ = iconRotationDegrees }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else extras.textSecondary
            )
        }
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) extras.accent else extras.subtleSurface)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MobileBottomNavBar(
    selectedTab: BadordTab,
    onSelectTab: (BadordTab) -> Unit
) {
    val extras = BadordThemeExtras.colors
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val tabs = remember { BadordTab.entries }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val gapDp = 3.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val totalGaps = gapDp * (tabs.size - 1)
        val slotWidth = ((maxWidth - totalGaps) / tabs.size).coerceAtLeast(1.dp)
        val pitchPx = with(density) { (slotWidth + gapDp).toPx() }
        val indicatorTranslationX by animateFloatAsState(
            targetValue = selectedIndex * pitchPx,
            animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200, easing = BadordEasing.Slide),
            label = "bottom_nav_indicator_x"
        )

        // Sliding Electric Blue active indicator pill (GPU translationX only)
        Box(
            modifier = Modifier
                .width(slotWidth)
                .height(52.dp)
                .graphicsLayer { translationX = indicatorTranslationX }
                .clip(RoundedCornerShape(8.dp))
                .background(extras.accentSoft)
                .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 1.dp)
                    .width(22.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(extras.accent)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gapDp)
        ) {
            MobileBottomTabItem(
                label = stringResource(R.string.tab_log),
                selected = selectedTab == BadordTab.LOG,
                icon = if (selectedTab == BadordTab.LOG) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                onClick = { onSelectTab(BadordTab.LOG) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_tab_log")
            )
            MobileBottomTabItem(
                label = stringResource(R.string.tab_focus),
                selected = selectedTab == BadordTab.FOCUS,
                icon = if (selectedTab == BadordTab.FOCUS) Icons.Filled.CenterFocusStrong else Icons.Outlined.CenterFocusStrong,
                onClick = { onSelectTab(BadordTab.FOCUS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_tab_focus")
            )
            MobileBottomTabItem(
                label = stringResource(R.string.tab_train),
                selected = selectedTab == BadordTab.TRAIN,
                icon = if (selectedTab == BadordTab.TRAIN) Icons.Filled.DirectionsRun else Icons.Outlined.DirectionsRun,
                onClick = { onSelectTab(BadordTab.TRAIN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_tab_train")
            )
            MobileBottomTabItem(
                label = stringResource(R.string.tab_stats),
                selected = selectedTab == BadordTab.STATS,
                icon = if (selectedTab == BadordTab.STATS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                onClick = { onSelectTab(BadordTab.STATS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_tab_stats")
            )
            MobileBottomTabItem(
                label = stringResource(R.string.tab_video),
                selected = selectedTab == BadordTab.VIDEO,
                icon = if (selectedTab == BadordTab.VIDEO) Icons.Filled.SlowMotionVideo else Icons.Outlined.SlowMotionVideo,
                onClick = { onSelectTab(BadordTab.VIDEO) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_tab_video")
            )
            MobileBottomTabItem(
                label = stringResource(R.string.tab_diary),
                selected = selectedTab == BadordTab.DIARY,
                icon = if (selectedTab == BadordTab.DIARY) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                onClick = { onSelectTab(BadordTab.DIARY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_tab_diary")
            )
        }
    }
}

@Composable
private fun MobileBottomTabItem(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    var tapPopTrigger by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                tapPopTrigger++
                onClick()
            }
            .padding(horizontal = 2.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) extras.accent else extras.textSecondary,
            modifier = Modifier
                .size(18.dp)
                .navIconPop(tapPopTrigger)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
            color = if (selected) extras.accent else extras.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TabContentArea(
    state: BadordUiState,
    isSpeakingFocus3: Boolean,
    beepEngine: ToneBeepEngine,
    onLaunchFocus3Fullscreen: () -> Unit,
    onToggleSpeakFocus3: () -> Unit,
    onSpeakShadowZone: (String) -> Unit,
    onSpeakWorkoutCue: (String) -> Unit,
    onStopAllSpeech: () -> Unit,
    onSelectTab: (BadordTab) -> Unit,
    viewModel: BadordViewModel
) {
    when (state.selectedTab) {
        BadordTab.LOG -> LogScreen(
            state = state,
            onEnergySelected = viewModel::setEnergyLevel,
            onOpponentChanged = viewModel::setOpponentPlaystyle,
            onOpponentPresetToggled = viewModel::toggleOpponentPreset,
            onLandingModeChanged = viewModel::setLandingMode,
            onStandingSpotTapped = viewModel::onStandingSpotTapped,
            onLandingSpotTapped = viewModel::onLandingSpotTapped,
            onResetCourtPins = viewModel::resetCourtPins,
            onLandingZonePreset = viewModel::selectLandingZonePreset,
            onApplySuggestedMistake = viewModel::applySuggestedMistake,
            onCustomModeChanged = viewModel::setCustomErrorMode,
            onBuiltInErrorSelected = viewModel::selectBuiltInError,
            onSearchQueryChanged = viewModel::setSearchQuery,
            onCategorySelected = viewModel::setCategoryFilter,
            onCustomTitleChanged = viewModel::setCustomTitle,
            onCustomCueChanged = viewModel::setCustomCue,
            onCustomDrillChanged = viewModel::setCustomDrill,
            onCustomRepsChanged = viewModel::setCustomReps,
            onNotesChanged = viewModel::setNotes,
            onVoiceTranscript = viewModel::appendVoiceTranscript,
            onMatchPhaseSelected = viewModel::setMatchPhase,
            onTogglePinInForm = viewModel::togglePinInForm,
            onSubmitLog = viewModel::submitMistakeLog,
            onClearDemoData = viewModel::clearDemoData,
            onToggleEntryPin = viewModel::togglePinEntry,
            onDeleteEntry = viewModel::deleteEntry
        )

        BadordTab.FOCUS -> FocusScreen(
            state = state,
            onLaunchFocus3Fullscreen = onLaunchFocus3Fullscreen,
            onQuickReadAloud = onToggleSpeakFocus3,
            isSpeaking = isSpeakingFocus3,
            onIncrementCleanSession = viewModel::incrementCleanSession,
            onTrainThis = { entry ->
                onStopAllSpeech()
                viewModel.trainFromFocusEntry(entry)
            },
            onTogglePin = viewModel::togglePinEntry,
            onRestoreFromMastered = viewModel::restoreFromMastered,
            onDeleteEntry = viewModel::deleteEntry,
            onSwitchToLogTab = { onSelectTab(BadordTab.LOG) }
        )

        BadordTab.TRAIN -> TrainScreen(
            state = state,
            beepEngine = beepEngine,
            onSelectSubTab = viewModel::selectTrainSubTab,
            onSpeakZone = onSpeakShadowZone,
            onSpeakWorkoutCue = onSpeakWorkoutCue,
            onStopSpeech = onStopAllSpeech,
            onClearPreloadedDrill = viewModel::clearPreloadedDrill,
            onToggleDailyRep = viewModel::toggleDailyRepChecked,
            onResetDailyChecklist = viewModel::resetTodayChecklist,
            onSaveCustomWorkout = viewModel::saveCustomWorkout,
            onDeleteCustomWorkout = viewModel::deleteCustomWorkout,
            onLogCompletedWorkout = viewModel::logCompletedWorkout,
            onDeleteWorkoutLog = viewModel::deleteWorkoutLog,
            onSwitchToLogTab = { onSelectTab(BadordTab.LOG) }
        )

        BadordTab.STATS -> StatsScreen(
            state = state
        )

        BadordTab.VIDEO -> VideoScreen()

        BadordTab.DIARY -> DiaryScreen(
            state = state,
            onSaveDiaryEntry = viewModel::saveDiaryEntry,
            onDeleteDiaryEntry = viewModel::deleteDiaryEntry,
            onClearDemoData = viewModel::clearDemoData
        )
    }
}

@Composable
private fun MinimalSnackbarHost(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = modifier
    ) { data ->
        Snackbar(
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.onBackground,
            contentColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.border(1.dp, extras.border, RoundedCornerShape(8.dp))
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
