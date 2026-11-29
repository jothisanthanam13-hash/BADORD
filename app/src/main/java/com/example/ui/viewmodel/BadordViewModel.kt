package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.BadmintonCatalog
import com.example.data.model.BuiltInBadmintonError
import com.example.data.model.CourtZone
import com.example.data.model.DailyRepItem
import com.example.data.model.DayStreakStatus
import com.example.data.model.DiaryEntryEntity
import com.example.data.model.DiarySessionType
import com.example.data.model.ErrorCategory
import com.example.data.model.LandingMode
import com.example.data.model.MatchPhase
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.PlayerProfile
import com.example.data.model.PreloadedDrill
import com.example.data.model.ShuttleLandingZone
import com.example.data.model.WorkoutLogEntity
import com.example.data.model.WorkoutRoutine
import com.example.data.repository.BadordRepository
import com.example.util.PracticeRepsAggregator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BadordTab(val route: String, val label: String) {
    LOG("log_tab", "Log"),
    FOCUS("focus_tab", "Focus"),
    TRAIN("train_tab", "Train"),
    STATS("stats_tab", "Stats"),
    VIDEO("video_tab", "Video"),
    DIARY("diary_tab", "Diary")
}

data class LogFormState(
    val energyLevel: Int = 3,
    val opponentPlaystyle: String = "",
    val selectedZone: CourtZone = CourtZone.REAR_L,
    val selectedLandingZone: ShuttleLandingZone = ShuttleLandingZone.REAR_LEFT,
    val landingMode: LandingMode = LandingMode.MY_SIDE,
    val pinX: Float = ShuttleLandingZone.REAR_LEFT.defaultPinX,
    val pinY: Float = ShuttleLandingZone.REAR_LEFT.defaultPinY,
    val tapX: Float = ShuttleLandingZone.REAR_LEFT.defaultCourtX,
    val tapY: Float = ShuttleLandingZone.REAR_LEFT.defaultCourtY,
    val playerStandingZone: CourtZone? = null,
    val playerStandingX: Float? = null,
    val playerStandingY: Float? = null,
    val hasErrorPin: Boolean = false,
    val hasExplicitCourtTap: Boolean = false,
    val isCustomErrorMode: Boolean = false,
    val selectedBuiltInId: String = BadmintonCatalog.builtInErrors.first().id,
    val searchQuery: String = "",
    val selectedCategory: ErrorCategory = ErrorCategory.ALL,
    val customTitle: String = "",
    val customCue: String = "",
    val customDrill: String = "",
    val customReps: String = "",
    val notes: String = "",
    val matchPhase: MatchPhase = MatchPhase.MID_GAME,
    val pinAsMainFocus: Boolean = false
)

enum class TrainSubTab(val label: String) {
    FOOTWORK("Footwork"),
    PLYO("Plyo & Workouts"),
    TIMER("Timer"),
    REPS("Practice Reps")
}

data class TrainNavigationState(
    val selectedSubTab: TrainSubTab = TrainSubTab.FOOTWORK,
    val preloadedDrill: PreloadedDrill? = null,
    val focusTimerRequestId: Int = 0
)

data class BadordUiState(
    val isDarkTheme: Boolean = true,
    val customLogoPath: String? = null,
    val hasCompletedSetup: Boolean = true,
    val prefsLoaded: Boolean = false,
    val playerProfile: PlayerProfile = PlayerProfile(),
    val selectedTab: BadordTab = BadordTab.LOG,
    val allEntries: List<MistakeEntryEntity> = emptyList(),
    val diaryEntries: List<DiaryEntryEntity> = emptyList(),
    val customWorkouts: List<WorkoutRoutine> = emptyList(),
    val workoutLogs: List<WorkoutLogEntity> = emptyList(),
    val streakCount: Int = 0,
    val last7Days: List<DayStreakStatus> = emptyList(),
    val dailyRepItems: List<DailyRepItem> = emptyList(),
    val form: LogFormState = LogFormState(),
    val trainNav: TrainNavigationState = TrainNavigationState(),
    val showSplash: Boolean = true,
    val showSettingsModal: Boolean = false,
    val showFocus3Fullscreen: Boolean = false,
    val showProfileEditor: Boolean = false
) {
    val shouldShowFirstTimeOnboarding: Boolean
        get() = prefsLoaded && !showSplash && !hasCompletedSetup

    val activeEntries: List<MistakeEntryEntity>
        get() = allEntries
            .filter { !it.isMastered }
            .sortedWith(compareByDescending<MistakeEntryEntity> { it.isPinned }.thenByDescending { it.createdAt })

    val masteredEntries: List<MistakeEntryEntity>
        get() = allEntries
            .filter { it.isMastered }
            .sortedByDescending { it.masteredAt ?: it.createdAt }

    val focus3Entries: List<MistakeEntryEntity>
        get() = activeEntries.take(3)

    val hasDemoData: Boolean
        get() = allEntries.any { it.isDemo } || diaryEntries.any { it.isDemo }

    val selectedBuiltInError: BuiltInBadmintonError
        get() = BadmintonCatalog.builtInErrors.firstOrNull { it.id == form.selectedBuiltInId }
            ?: BadmintonCatalog.builtInErrors.first()

    val zoneErrorCounts: Map<CourtZone, Int>
        get() {
            val counts = CourtZone.entries.associateWith { 0 }.toMutableMap()
            allEntries.forEach { entry ->
                val z = entry.zone
                counts[z] = (counts[z] ?: 0) + 1
            }
            return counts
        }

    val sessionsThisWeekCount: Int
        get() = last7Days.count { it.isCompleted }

    val mistakeCountsByDateIso: Map<String, Int>
        get() {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return allEntries.groupingBy { fmt.format(Date(it.createdAt)) }.eachCount()
        }
}

class BadordViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BadordRepository(application.applicationContext)

    private val selectedTabFlow = MutableStateFlow(BadordTab.LOG)
    private val formFlow = MutableStateFlow(LogFormState())
    private val trainNavFlow = MutableStateFlow(TrainNavigationState())
    private val showSplashFlow = MutableStateFlow(true)
    private val showSettingsFlow = MutableStateFlow(false)
    private val showFocus3Flow = MutableStateFlow(false)
    private val showProfileEditorFlow = MutableStateFlow(false)
    private val customLogoOverrideFlow = MutableStateFlow<LogoStateOverride>(LogoStateOverride.FollowPrefs)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val overlaysFlow = combine(
        showSplashFlow,
        showSettingsFlow,
        showFocus3Flow,
        showProfileEditorFlow,
        trainNavFlow
    ) { splash, settings, focus3, profileEditor, trainNav ->
        OverlayBundle(splash, settings, focus3, profileEditor, trainNav)
    }

    private val prefsWithLogoFlow = combine(
        repository.prefsFlow,
        customLogoOverrideFlow
    ) { prefs, override ->
        val resolvedLogo = when (override) {
            LogoStateOverride.FollowPrefs -> prefs.customLogoPath
            is LogoStateOverride.Override -> override.path
        }
        prefs.copy(customLogoPath = resolvedLogo)
    }

    private val dataFlow = combine(
        repository.entriesFlow,
        repository.diaryEntriesFlow,
        repository.customWorkoutsFlow,
        repository.workoutLogsFlow
    ) { mistakes, diary, customWorkouts, workoutLogs ->
        DataBundle(mistakes, diary, customWorkouts, workoutLogs)
    }

    val uiState: StateFlow<BadordUiState> = combine(
        dataFlow,
        prefsWithLogoFlow,
        selectedTabFlow,
        formFlow,
        overlaysFlow
    ) { data, prefs, tab, form, overlays ->
        BadordUiState(
            isDarkTheme = prefs.isDarkTheme,
            customLogoPath = prefs.customLogoPath,
            hasCompletedSetup = prefs.hasCompletedSetup,
            prefsLoaded = true,
            playerProfile = prefs.playerProfile,
            selectedTab = tab,
            allEntries = data.entries,
            diaryEntries = data.diaryEntries,
            customWorkouts = data.customWorkouts,
            workoutLogs = data.workoutLogs,
            streakCount = repository.calculateStreakCount(prefs.activeDates),
            last7Days = repository.buildLast7Days(prefs.activeDates),
            dailyRepItems = PracticeRepsAggregator.aggregateTodayReps(
                allEntries = data.entries,
                checkedKeys = prefs.todayCheckedRepKeys
            ),
            form = form,
            trainNav = overlays.trainNav,
            showSplash = overlays.showSplash,
            showSettingsModal = overlays.showSettings,
            showFocus3Fullscreen = overlays.showFocus3,
            showProfileEditor = overlays.showProfileEditor
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BadordUiState(
            last7Days = repository.buildLast7Days(emptySet())
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureDemoSeeded()
        }
    }

    fun dismissSplash() {
        showSplashFlow.value = false
    }

    fun selectTab(tab: BadordTab) {
        selectedTabFlow.value = tab
    }

    fun openSettings() {
        showSettingsFlow.value = true
    }

    fun closeSettings() {
        showSettingsFlow.value = false
    }

    fun openFocus3Fullscreen() {
        showFocus3Flow.value = true
    }

    fun closeFocus3Fullscreen() {
        showFocus3Flow.value = false
    }

    fun openProfileEditor() {
        showSettingsFlow.value = false
        showProfileEditorFlow.value = true
    }

    fun closeProfileEditor() {
        showProfileEditorFlow.value = false
    }

    fun savePlayerProfile(profile: PlayerProfile, preferredDarkTheme: Boolean, isFirstTimeSetup: Boolean) {
        viewModelScope.launch {
            repository.savePlayerProfile(profile = profile, markSetupComplete = true)
            repository.setDarkTheme(preferredDarkTheme)
            showProfileEditorFlow.value = false
            _toastMessage.tryEmit(
                if (isFirstTimeSetup) "Welcome, ${profile.displayName}. Setup saved." else "Player profile updated."
            )
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(isDark)
        }
    }

    fun toggleTheme() {
        val nextDark = !uiState.value.isDarkTheme
        viewModelScope.launch {
            repository.setDarkTheme(nextDark)
        }
    }

    // --- Diary Actions ---

    fun saveDiaryEntry(
        dateIso: String,
        sessionType: DiarySessionType,
        workedWell: String,
        tomorrowTakeaway: String,
        body: String
    ) {
        viewModelScope.launch {
            repository.saveDiaryEntry(
                dateIso = dateIso,
                sessionType = sessionType,
                workedWell = workedWell,
                tomorrowTakeaway = tomorrowTakeaway,
                body = body
            )
        }
    }

    fun deleteDiaryEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteDiaryEntry(entryId)
            _toastMessage.tryEmit("Diary entry deleted.")
        }
    }

    // --- Log Form Actions ---

    fun setEnergyLevel(level: Int) {
        formFlow.update { it.copy(energyLevel = level.coerceIn(1, 5)) }
    }

    fun setOpponentPlaystyle(style: String) {
        formFlow.update { it.copy(opponentPlaystyle = style) }
    }

    fun toggleOpponentPreset(style: String) {
        formFlow.update { current ->
            val next = if (current.opponentPlaystyle.equals(style, ignoreCase = true)) "" else style
            current.copy(opponentPlaystyle = next)
        }
    }

    fun setLandingMode(mode: LandingMode) {
        formFlow.update { it.copy(landingMode = mode) }
    }

    fun onStandingSpotTapped(zone: CourtZone, nx: Float, ny: Float) {
        formFlow.update {
            it.copy(
                playerStandingZone = zone,
                playerStandingX = nx.coerceIn(0.04f, 0.96f),
                playerStandingY = ny.coerceIn(0.04f, 0.96f),
                hasErrorPin = false
            )
        }
    }

    fun onLandingSpotTapped(
        landingZone: ShuttleLandingZone,
        pinX: Float,
        pinY: Float,
        courtNormX: Float,
        courtNormY: Float
    ) {
        formFlow.update {
            it.copy(
                selectedLandingZone = landingZone,
                selectedZone = landingZone.fallbackCourtZone,
                pinX = pinX,
                pinY = pinY,
                tapX = courtNormX.coerceIn(0.04f, 0.96f),
                tapY = courtNormY.coerceIn(0.04f, 0.96f),
                hasErrorPin = true,
                hasExplicitCourtTap = true
            )
        }
    }

    fun resetCourtPins() {
        formFlow.update {
            it.copy(
                playerStandingZone = null,
                playerStandingX = null,
                playerStandingY = null,
                hasErrorPin = false
            )
        }
    }

    fun selectLandingZonePreset(landingZone: ShuttleLandingZone) {
        val current = formFlow.value
        if (current.playerStandingZone == null && !landingZone.isBoundary) {
            onStandingSpotTapped(
                zone = landingZone.fallbackCourtZone,
                nx = landingZone.defaultCourtX,
                ny = landingZone.defaultCourtY
            )
        } else {
            onLandingSpotTapped(
                landingZone = landingZone,
                pinX = landingZone.defaultPinX,
                pinY = landingZone.defaultPinY,
                courtNormX = landingZone.defaultCourtX,
                courtNormY = landingZone.defaultCourtY
            )
        }
    }

    fun applySuggestedMistake(error: BuiltInBadmintonError) {
        formFlow.update {
            it.copy(
                selectedBuiltInId = error.id,
                isCustomErrorMode = false,
                selectedCategory = error.category,
                searchQuery = ""
            )
        }
        _toastMessage.tryEmit("Applied: ${error.title}")
    }

    fun onCourtTapped(zone: CourtZone, nx: Float, ny: Float) {
        val landing = ShuttleLandingZone.fromCourtZone(zone)
        onLandingSpotTapped(landing, nx, ny, nx, ny)
    }

    fun selectCourtZonePreset(zone: CourtZone) {
        selectLandingZonePreset(ShuttleLandingZone.fromCourtZone(zone))
    }

    fun setCustomErrorMode(isCustom: Boolean) {
        formFlow.update { it.copy(isCustomErrorMode = isCustom) }
    }

    fun selectBuiltInError(errorId: String) {
        formFlow.update { it.copy(selectedBuiltInId = errorId, isCustomErrorMode = false) }
    }

    fun setSearchQuery(query: String) {
        formFlow.update { it.copy(searchQuery = query) }
    }

    fun setCategoryFilter(category: ErrorCategory) {
        formFlow.update { it.copy(selectedCategory = category) }
    }

    fun setCustomTitle(value: String) {
        formFlow.update { it.copy(customTitle = value) }
    }

    fun setCustomCue(value: String) {
        formFlow.update { it.copy(customCue = value) }
    }

    fun setCustomDrill(value: String) {
        formFlow.update { it.copy(customDrill = value) }
    }

    fun setCustomReps(value: String) {
        formFlow.update { it.copy(customReps = value) }
    }

    fun setNotes(value: String) {
        formFlow.update { it.copy(notes = value) }
    }

    fun appendVoiceTranscript(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) return
        formFlow.update { current ->
            val combinedNotes = if (current.notes.isBlank()) cleaned else "${current.notes.trim()} $cleaned"
            if (current.isCustomErrorMode && current.customTitle.isBlank()) {
                current.copy(customTitle = cleaned, notes = combinedNotes)
            } else {
                current.copy(notes = combinedNotes)
            }
        }
        _toastMessage.tryEmit("Voice note added.")
    }

    fun setMatchPhase(phase: MatchPhase) {
        formFlow.update { it.copy(matchPhase = phase) }
    }

    fun togglePinInForm() {
        formFlow.update { it.copy(pinAsMainFocus = !it.pinAsMainFocus) }
    }

    fun submitMistakeLog() {
        val form = formFlow.value
        val title: String
        val cue: String
        val drill: String
        val reps: String
        val errorId: String?

        if (form.isCustomErrorMode) {
            title = form.customTitle.trim()
            if (title.isEmpty()) {
                _toastMessage.tryEmit("Enter a mistake description before logging.")
                return
            }
            cue = form.customCue.trim().ifEmpty {
                title.split(" ").filter { it.isNotBlank() }.take(3).joinToString(" ")
            }
            drill = form.customDrill.trim().ifEmpty {
                "5-min focused shadow reps targeting this exact court zone and recovery line."
            }
            reps = form.customReps.trim().ifEmpty { "3 × 15 focused reps" }
            errorId = null
        } else {
            val builtIn = BadmintonCatalog.builtInErrors.firstOrNull { it.id == form.selectedBuiltInId }
                ?: BadmintonCatalog.builtInErrors.first()
            title = builtIn.title
            cue = builtIn.cue
            drill = builtIn.drill
            reps = builtIn.reps
            errorId = builtIn.id
        }

        viewModelScope.launch {
            repository.logMistake(
                errorId = errorId,
                title = title,
                cue = cue,
                drill = drill,
                reps = reps,
                zone = form.selectedZone,
                shuttleLandingZone = form.selectedLandingZone,
                landingMode = form.landingMode,
                tapX = form.tapX,
                tapY = form.tapY,
                playerStandingZone = form.playerStandingZone,
                playerStandingX = form.playerStandingX,
                playerStandingY = form.playerStandingY,
                energyLevel = form.energyLevel,
                opponentPlaystyle = form.opponentPlaystyle,
                matchPhase = form.matchPhase,
                pinAsMainFocus = form.pinAsMainFocus,
                notes = form.notes
            )
            formFlow.update {
                it.copy(
                    customTitle = "",
                    customCue = "",
                    customDrill = "",
                    customReps = "",
                    notes = "",
                    pinAsMainFocus = false,
                    playerStandingZone = null,
                    playerStandingX = null,
                    playerStandingY = null,
                    hasErrorPin = false
                )
            }
            val routeMsg = if (form.playerStandingZone != null) {
                "${form.playerStandingZone.label} → ${form.selectedLandingZone.label}"
            } else {
                "${form.selectedLandingZone.label} · ${form.landingMode.shortLabel}"
            }
            _toastMessage.tryEmit("Logged: $routeMsg")
        }
    }

    // --- Focus & Train Actions ---

    fun selectTrainSubTab(subTab: TrainSubTab) {
        trainNavFlow.update { it.copy(selectedSubTab = subTab) }
    }

    fun trainFromFocusEntry(entry: MistakeEntryEntity) {
        trainNavFlow.update { current ->
            current.copy(
                selectedSubTab = TrainSubTab.TIMER,
                preloadedDrill = PreloadedDrill(
                    entryId = entry.id,
                    title = entry.title,
                    cue = entry.cue,
                    drill = entry.drill,
                    reps = entry.reps,
                    zoneLabel = entry.zone.label
                ),
                focusTimerRequestId = current.focusTimerRequestId + 1
            )
        }
        selectedTabFlow.value = BadordTab.TRAIN
        _toastMessage.tryEmit("Drill loaded in Interval Timer.")
    }

    fun clearPreloadedDrill() {
        trainNavFlow.update { it.copy(preloadedDrill = null) }
    }

    // --- Plyo & Conditioning Workout Actions ---

    fun saveCustomWorkout(routine: WorkoutRoutine) {
        viewModelScope.launch {
            repository.saveCustomWorkout(routine)
            _toastMessage.tryEmit("Saved custom routine \"${routine.name}\".")
        }
    }

    fun deleteCustomWorkout(workoutId: String) {
        viewModelScope.launch {
            repository.deleteCustomWorkout(workoutId)
            _toastMessage.tryEmit("Custom routine deleted.")
        }
    }

    fun logCompletedWorkout(
        routine: WorkoutRoutine,
        durationSeconds: Int,
        effortRating: Int,
        completedSets: Int,
        totalSets: Int
    ) {
        viewModelScope.launch {
            repository.logCompletedWorkout(
                routine = routine,
                durationSeconds = durationSeconds,
                effortRating = effortRating,
                completedSets = completedSets,
                totalSets = totalSets
            )
            _toastMessage.tryEmit("Workout logged · Daily streak updated.")
        }
    }

    fun deleteWorkoutLog(logId: String) {
        viewModelScope.launch {
            repository.deleteWorkoutLog(logId)
            _toastMessage.tryEmit("Workout log removed.")
        }
    }

    fun toggleDailyRepChecked(repKey: String) {
        viewModelScope.launch {
            repository.toggleTodayRepChecked(repKey)
        }
    }

    fun resetTodayChecklist() {
        viewModelScope.launch {
            repository.clearTodayRepsChecklist()
            _toastMessage.tryEmit("Today's checklist reset.")
        }
    }

    fun togglePinEntry(entryId: String) {
        viewModelScope.launch {
            repository.togglePin(entryId)
        }
    }

    fun incrementCleanSession(entryId: String) {
        viewModelScope.launch {
            val newlyMastered = repository.incrementCleanSession(entryId)
            if (newlyMastered) {
                _toastMessage.tryEmit("5/5 Clean Sessions! Moved to Mastered.")
            } else {
                _toastMessage.tryEmit("+1 Clean Session logged.")
            }
        }
    }

    fun restoreFromMastered(entryId: String) {
        viewModelScope.launch {
            repository.restoreFromMastered(entryId)
            _toastMessage.tryEmit("Moved back to Active Focus.")
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
            _toastMessage.tryEmit("Entry removed.")
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearDemoData()
            _toastMessage.tryEmit("Demo data cleared.")
        }
    }

    fun restoreDemoData() {
        viewModelScope.launch {
            repository.restoreDemoData()
            _toastMessage.tryEmit("Sample entries restored.")
        }
    }

    // --- Settings: Custom Logo & JSON Export/Import ---

    fun saveCustomLogo(uri: Uri) {
        viewModelScope.launch {
            repository.saveCustomLogoFromUri(uri)
                .onSuccess { savedPath ->
                    customLogoOverrideFlow.value = LogoStateOverride.Override(savedPath)
                    _toastMessage.tryEmit("Custom logo updated across BADORD.")
                }
                .onFailure { _toastMessage.tryEmit("Could not load selected logo image.") }
        }
    }

    fun resetCustomLogo() {
        customLogoOverrideFlow.value = LogoStateOverride.Override(null)
        viewModelScope.launch {
            repository.resetCustomLogo()
            _toastMessage.tryEmit("Restored default BADORD logo.")
        }
    }

    suspend fun generateExportJson(): String = repository.exportToJson()

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            repository.importFromJson(rawJson)
                .onSuccess { count ->
                    _toastMessage.tryEmit("Imported $count records successfully.")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "Invalid JSON format.")
                }
        }
    }

    private sealed interface LogoStateOverride {
        data object FollowPrefs : LogoStateOverride
        data class Override(val path: String?) : LogoStateOverride
    }

    private data class DataBundle(
        val entries: List<MistakeEntryEntity>,
        val diaryEntries: List<DiaryEntryEntity>,
        val customWorkouts: List<WorkoutRoutine>,
        val workoutLogs: List<WorkoutLogEntity>
    )

    private data class OverlayBundle(
        val showSplash: Boolean,
        val showSettings: Boolean,
        val showFocus3: Boolean,
        val showProfileEditor: Boolean,
        val trainNav: TrainNavigationState
    )
}
