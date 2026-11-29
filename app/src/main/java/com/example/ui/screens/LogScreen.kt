package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.BadmintonCatalog
import com.example.data.model.BuiltInBadmintonError
import com.example.data.model.CourtZone
import com.example.data.model.ErrorCategory
import com.example.data.model.LandingMode
import com.example.data.model.MatchPhase
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.ShuttleLandingZone
import com.example.ui.components.AnimatedPinStarIcon
import com.example.ui.components.BadmintonCourtMap
import com.example.ui.components.VoiceMicIconWithRings
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.viewmodel.BadordUiState
import java.util.Locale

@Composable
fun LogScreen(
    state: BadordUiState,
    onEnergySelected: (Int) -> Unit,
    onOpponentChanged: (String) -> Unit,
    onOpponentPresetToggled: (String) -> Unit,
    onLandingModeChanged: (LandingMode) -> Unit,
    onStandingSpotTapped: (CourtZone, Float, Float) -> Unit,
    onLandingSpotTapped: (ShuttleLandingZone, Float, Float, Float, Float) -> Unit,
    onResetCourtPins: () -> Unit,
    onLandingZonePreset: (ShuttleLandingZone) -> Unit,
    onApplySuggestedMistake: (BuiltInBadmintonError) -> Unit,
    onCustomModeChanged: (Boolean) -> Unit,
    onBuiltInErrorSelected: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (ErrorCategory) -> Unit,
    onCustomTitleChanged: (String) -> Unit,
    onCustomCueChanged: (String) -> Unit,
    onCustomDrillChanged: (String) -> Unit,
    onCustomRepsChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onVoiceTranscript: (String) -> Unit,
    onMatchPhaseSelected: (MatchPhase) -> Unit,
    onTogglePinInForm: () -> Unit,
    onSubmitLog: () -> Unit,
    onClearDemoData: () -> Unit,
    onToggleEntryPin: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val form = state.form

    val filteredCatalog = remember(form.searchQuery, form.selectedCategory) {
        BadmintonCatalog.builtInErrors.filter { item ->
            val matchesCat = form.selectedCategory == ErrorCategory.ALL || item.category == form.selectedCategory
            val q = form.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.cue.contains(q, ignoreCase = true) ||
                item.drill.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("log_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.hasDemoData) {
                item(key = "demo_banner") {
                    DemoDataBanner(onClearDemoData = onClearDemoData)
                }
            }

            item(key = "log_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "LOG SESSION MISTAKE",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Capture & Pinpoint",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "${state.activeEntries.size} ACTIVE",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                }
            }

            if (isWide) {
                item(key = "wide_composer") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SessionContextCard(
                                energyLevel = form.energyLevel,
                                opponentPlaystyle = form.opponentPlaystyle,
                                onEnergySelected = onEnergySelected,
                                onOpponentChanged = onOpponentChanged,
                                onOpponentPresetToggled = onOpponentPresetToggled
                            )
                            SectionBorderCard {
                                BadmintonCourtMap(
                                    selectedLandingZone = form.selectedLandingZone,
                                    landingMode = form.landingMode,
                                    pinX = form.pinX,
                                    pinY = form.pinY,
                                    playerStandingZone = form.playerStandingZone,
                                    playerStandingX = form.playerStandingX,
                                    playerStandingY = form.playerStandingY,
                                    hasErrorPin = form.hasErrorPin,
                                    selectedErrorId = form.selectedBuiltInId,
                                    isCustomErrorMode = form.isCustomErrorMode,
                                    activeEntries = state.activeEntries,
                                    onLandingModeChanged = onLandingModeChanged,
                                    onStandingSpotTapped = onStandingSpotTapped,
                                    onLandingSpotTapped = onLandingSpotTapped,
                                    onResetPins = onResetCourtPins,
                                    onLandingZonePreset = onLandingZonePreset,
                                    onApplySuggestedMistake = onApplySuggestedMistake
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ErrorSelectorCard(
                                isCustomMode = form.isCustomErrorMode,
                                selectedBuiltIn = state.selectedBuiltInError,
                                filteredCatalog = filteredCatalog,
                                searchQuery = form.searchQuery,
                                selectedCategory = form.selectedCategory,
                                customTitle = form.customTitle,
                                customCue = form.customCue,
                                customDrill = form.customDrill,
                                customReps = form.customReps,
                                onCustomModeChanged = onCustomModeChanged,
                                onBuiltInErrorSelected = onBuiltInErrorSelected,
                                onSearchQueryChanged = onSearchQueryChanged,
                                onCategorySelected = onCategorySelected,
                                onCustomTitleChanged = onCustomTitleChanged,
                                onCustomCueChanged = onCustomCueChanged,
                                onCustomDrillChanged = onCustomDrillChanged,
                                onCustomRepsChanged = onCustomRepsChanged
                            )
                            VoiceNotesCard(
                                notes = form.notes,
                                onNotesChanged = onNotesChanged,
                                onVoiceTranscript = onVoiceTranscript
                            )
                            MatchPhaseAndSubmitCard(
                                selectedPhase = form.matchPhase,
                                isPinned = form.pinAsMainFocus,
                                selectedLandingZone = form.selectedLandingZone,
                                onPhaseSelected = onMatchPhaseSelected,
                                onTogglePin = onTogglePinInForm,
                                onSubmit = onSubmitLog
                            )
                        }
                    }
                }
            } else {
                item(key = "session_context") {
                    SessionContextCard(
                        energyLevel = form.energyLevel,
                        opponentPlaystyle = form.opponentPlaystyle,
                        onEnergySelected = onEnergySelected,
                        onOpponentChanged = onOpponentChanged,
                        onOpponentPresetToggled = onOpponentPresetToggled
                    )
                }

                item(key = "court_map") {
                    SectionBorderCard {
                        BadmintonCourtMap(
                            selectedLandingZone = form.selectedLandingZone,
                            landingMode = form.landingMode,
                            pinX = form.pinX,
                            pinY = form.pinY,
                            playerStandingZone = form.playerStandingZone,
                            playerStandingX = form.playerStandingX,
                            playerStandingY = form.playerStandingY,
                            hasErrorPin = form.hasErrorPin,
                            selectedErrorId = form.selectedBuiltInId,
                            isCustomErrorMode = form.isCustomErrorMode,
                            activeEntries = state.activeEntries,
                            onLandingModeChanged = onLandingModeChanged,
                            onStandingSpotTapped = onStandingSpotTapped,
                            onLandingSpotTapped = onLandingSpotTapped,
                            onResetPins = onResetCourtPins,
                            onLandingZonePreset = onLandingZonePreset,
                            onApplySuggestedMistake = onApplySuggestedMistake
                        )
                    }
                }

                item(key = "error_selector") {
                    ErrorSelectorCard(
                        isCustomMode = form.isCustomErrorMode,
                        selectedBuiltIn = state.selectedBuiltInError,
                        filteredCatalog = filteredCatalog,
                        searchQuery = form.searchQuery,
                        selectedCategory = form.selectedCategory,
                        customTitle = form.customTitle,
                        customCue = form.customCue,
                        customDrill = form.customDrill,
                        customReps = form.customReps,
                        onCustomModeChanged = onCustomModeChanged,
                        onBuiltInErrorSelected = onBuiltInErrorSelected,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onCategorySelected = onCategorySelected,
                        onCustomTitleChanged = onCustomTitleChanged,
                        onCustomCueChanged = onCustomCueChanged,
                        onCustomDrillChanged = onCustomDrillChanged,
                        onCustomRepsChanged = onCustomRepsChanged
                    )
                }

                item(key = "voice_notes") {
                    VoiceNotesCard(
                        notes = form.notes,
                        onNotesChanged = onNotesChanged,
                        onVoiceTranscript = onVoiceTranscript
                    )
                }

                item(key = "phase_submit") {
                    MatchPhaseAndSubmitCard(
                        selectedPhase = form.matchPhase,
                        isPinned = form.pinAsMainFocus,
                        selectedLandingZone = form.selectedLandingZone,
                        onPhaseSelected = onMatchPhaseSelected,
                        onTogglePin = onTogglePinInForm,
                        onSubmit = onSubmitLog
                    )
                }
            }

            item(key = "recent_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT LOGS (${state.activeEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                    Text(
                        text = "STAR TO PIN #1 FOCUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textMuted
                    )
                }
            }

            if (state.activeEntries.isEmpty()) {
                item(key = "empty_recent") {
                    SectionBorderCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No active mistakes logged",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap a court zone and pick an error above to start tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.activeEntries.take(6), key = { it.id }) { entry ->
                    CompactLogRow(
                        entry = entry,
                        onTogglePin = { onToggleEntryPin(entry.id) },
                        onDelete = { onDeleteEntry(entry.id) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun VoiceNotesCard(
    notes: String,
    onNotesChanged: (String) -> Unit,
    onVoiceTranscript: (String) -> Unit
) {
    val context = LocalContext.current
    val extras = BadordThemeExtras.colors
    var voiceFallbackMessage by remember { mutableStateOf<String?>(null) }
    var isVoiceListening by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isVoiceListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull()?.trim()
            if (!transcript.isNullOrEmpty()) {
                voiceFallbackMessage = null
                onVoiceTranscript(transcript)
            }
        }
    }

    SectionBorderCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MATCH NOTES & VOICE INPUT",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )

            val micInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .tactilePressScale(micInteraction)
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(extras.accentSoft)
                    .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = micInteraction,
                        indication = null
                    ) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictate your badminton match note")
                        }
                        val canHandle = intent.resolveActivity(context.packageManager) != null
                        if (canHandle) {
                            runCatching {
                                voiceFallbackMessage = null
                                isVoiceListening = true
                                speechLauncher.launch(intent)
                            }.onFailure {
                                isVoiceListening = false
                                voiceFallbackMessage = "Voice recognition isn't available on this device — type your note directly below."
                            }
                        } else {
                            voiceFallbackMessage = "Voice recognition isn't supported on this device — type your note directly below."
                        }
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("voice_input_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    VoiceMicIconWithRings(
                        isListening = isVoiceListening,
                        tint = extras.accent,
                        contentDescription = stringResource(R.string.action_voice_input),
                        iconSize = 16.dp
                    )
                    Text(
                        text = stringResource(R.string.action_voice_input),
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.accent
                    )
                }
            }
        }

        AnimatedVisibility(visible = voiceFallbackMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("voice_fallback_banner")
            ) {
                Text(
                    text = voiceFallbackMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        MinimalTextField(
            value = notes,
            onValueChange = onNotesChanged,
            placeholder = "Dictate or type quick court-side notes (e.g., rushed lift at 18-17)",
            singleLine = false,
            modifier = Modifier.testTag("log_notes_input")
        )
    }
}

@Composable
private fun DemoDataBanner(onClearDemoData: () -> Unit) {
    val extras = BadordThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(extras.accentSoft)
            .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "SAMPLE DATA ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
            Text(
                text = "3 demo entries loaded for preview",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                .clickable(onClick = onClearDemoData)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("clear_demo_data_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.action_clear_demo),
                style = MaterialTheme.typography.labelMedium,
                color = extras.accent
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionContextCard(
    energyLevel: Int,
    opponentPlaystyle: String,
    onEnergySelected: (Int) -> Unit,
    onOpponentChanged: (String) -> Unit,
    onOpponentPresetToggled: (String) -> Unit
) {
    val extras = BadordThemeExtras.colors
    val energyLabels = listOf("Drained", "Low", "Steady", "Sharp", "Peak")

    SectionBorderCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = extras.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ENERGY LEVEL",
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.textMuted
                )
            }
            Text(
                text = "$energyLevel / 5 · ${energyLabels[energyLevel - 1]}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { level ->
                val selected = level == energyLevel
                val filled = level <= energyLevel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                selected -> extras.accent
                                filled -> extras.accentSoft
                                else -> MaterialTheme.colorScheme.background
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (filled) extras.accent else extras.border,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onEnergySelected(level) }
                        .testTag("energy_level_$level"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$level",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "OPPONENT PLAYSTYLE (OPTIONAL)",
            style = MaterialTheme.typography.labelMedium,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BadmintonCatalog.opponentPlaystyles.forEach { preset ->
                val isSelected = opponentPlaystyle.equals(preset, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) extras.accent else MaterialTheme.colorScheme.background)
                        .border(
                            1.dp,
                            if (isSelected) extras.accent else extras.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onOpponentPresetToggled(preset) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("opponent_preset_${preset.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        MinimalTextField(
            value = opponentPlaystyle,
            onValueChange = onOpponentChanged,
            placeholder = "Or type custom opponent style (e.g., Left-Handed Deceiver)",
            modifier = Modifier.testTag("opponent_playstyle_input")
        )
    }
}

@Composable
private fun ErrorSelectorCard(
    isCustomMode: Boolean,
    selectedBuiltIn: BuiltInBadmintonError,
    filteredCatalog: List<BuiltInBadmintonError>,
    searchQuery: String,
    selectedCategory: ErrorCategory,
    customTitle: String,
    customCue: String,
    customDrill: String,
    customReps: String,
    onCustomModeChanged: (Boolean) -> Unit,
    onBuiltInErrorSelected: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (ErrorCategory) -> Unit,
    onCustomTitleChanged: (String) -> Unit,
    onCustomCueChanged: (String) -> Unit,
    onCustomDrillChanged: (String) -> Unit,
    onCustomRepsChanged: (String) -> Unit
) {
    val extras = BadordThemeExtras.colors
    var showFullLibrary by remember { mutableStateOf(false) }

    SectionBorderCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MISTAKE & DRILL",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, extras.border, RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .background(if (!isCustomMode) extras.accent else Color.Transparent)
                        .clickable { onCustomModeChanged(false) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("mode_builtin_button")
                ) {
                    Text(
                        text = "${BadmintonCatalog.builtInErrors.size} Built-In",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!isCustomMode) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .background(if (isCustomMode) extras.accent else Color.Transparent)
                        .clickable { onCustomModeChanged(true) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("mode_custom_button")
                ) {
                    Text(
                        text = "Custom",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCustomMode) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!isCustomMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(extras.accentSoft)
                    .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedBuiltIn.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(extras.accent)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = selectedBuiltIn.cue,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = selectedBuiltIn.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = extras.accent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = selectedBuiltIn.drill,
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "REPS: ${selectedBuiltIn.reps}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            MinimalTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = "Search ${BadmintonCatalog.builtInErrors.size} badminton errors or cues...",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = extras.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = extras.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null,
                modifier = Modifier.testTag("error_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ErrorCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.onBackground else extras.border,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { onCategorySelected(cat) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("category_chip_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val displayedErrors = if (showFullLibrary || searchQuery.isNotBlank() || selectedCategory != ErrorCategory.ALL) {
                filteredCatalog
            } else {
                filteredCatalog.take(6)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                displayedErrors.forEach { err ->
                    val isSelected = err.id == selectedBuiltIn.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) extras.accentSoft else MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (isSelected) extras.accent else extras.border,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { onBuiltInErrorSelected(err.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("builtin_error_${err.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = err.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${err.cue}  ·  ${err.reps}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) extras.accent else extras.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = extras.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (searchQuery.isBlank() && selectedCategory == ErrorCategory.ALL && filteredCatalog.size > 6) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                        .clickable { showFullLibrary = !showFullLibrary }
                        .testTag("toggle_all_40_errors_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showFullLibrary) "Show Fewer Errors" else "Browse All ${filteredCatalog.size} Built-In Errors",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MinimalTextField(
                    value = customTitle,
                    onValueChange = onCustomTitleChanged,
                    placeholder = "Custom mistake (e.g., Mistiming backhand clear under pressure)",
                    modifier = Modifier.testTag("custom_title_input")
                )
                MinimalTextField(
                    value = customCue,
                    onValueChange = onCustomCueChanged,
                    placeholder = "3-word reminder cue (e.g., Elbow High Snap)",
                    modifier = Modifier.testTag("custom_cue_input")
                )
                MinimalTextField(
                    value = customDrill,
                    onValueChange = onCustomDrillChanged,
                    placeholder = "5-minute home drill (optional)",
                    singleLine = false,
                    modifier = Modifier.testTag("custom_drill_input")
                )
                MinimalTextField(
                    value = customReps,
                    onValueChange = onCustomRepsChanged,
                    placeholder = "Practice reps (e.g., 3 × 20 shadow reps)",
                    modifier = Modifier.testTag("custom_reps_input")
                )
            }
        }
    }
}

@Composable
private fun MatchPhaseAndSubmitCard(
    selectedPhase: MatchPhase,
    isPinned: Boolean,
    selectedLandingZone: ShuttleLandingZone,
    onPhaseSelected: (MatchPhase) -> Unit,
    onTogglePin: () -> Unit,
    onSubmit: () -> Unit
) {
    val extras = BadordThemeExtras.colors

    SectionBorderCard {
        Text(
            text = "MATCH PHASE",
            style = MaterialTheme.typography.labelMedium,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MatchPhase.entries.forEach { phase ->
                val selected = phase == selectedPhase
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
                        .border(
                            1.dp,
                            if (selected) extras.accent else extras.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onPhaseSelected(phase) }
                        .testTag("match_phase_${phase.code.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = phase.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isPinned) extras.accentSoft else MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (isPinned) extras.accent else extras.border,
                    RoundedCornerShape(6.dp)
                )
                .clickable(onClick = onTogglePin)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("form_pin_focus_button"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedPinStarIcon(
                    isPinned = isPinned,
                    contentDescription = null,
                    tint = if (isPinned) extras.accent else extras.textMuted,
                    iconSize = 20.dp
                )
                Column {
                    Text(
                        text = if (isPinned) stringResource(R.string.action_unpin_focus) else stringResource(R.string.action_pin_focus),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Only 1 mistake can be pinned to slot #1 in Focus 3",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val submitInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = onSubmit,
            interactionSource = submitInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .tactilePressScale(submitInteraction)
                .height(52.dp)
                .testTag("submit_log_button"),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = extras.accent,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${stringResource(R.string.action_log_mistake)} · ${selectedLandingZone.label}",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CompactLogRow(
    entry: MistakeEntryEntity,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (entry.isPinned) extras.accent else extras.border,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("recent_log_card_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePin,
            modifier = Modifier.testTag("pin_entry_${entry.id}")
        ) {
            AnimatedPinStarIcon(
                isPinned = entry.isPinned,
                contentDescription = if (entry.isPinned) stringResource(R.string.action_unpin_focus) else stringResource(R.string.action_pin_focus),
                tint = if (entry.isPinned) extras.accent else extras.textMuted,
                iconSize = 20.dp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.cue.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
                val spotText = entry.standingZone?.let { sz ->
                    "${sz.label} → ${entry.landingZone.shortLabel}"
                } ?: entry.landingZone.label
                Text(
                    text = "· $spotText · ${entry.mode.shortLabel} · E${entry.energyLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedVisibility(visible = entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedVisibility(visible = entry.opponentPlaystyle.isNotBlank()) {
                Text(
                    text = "vs ${entry.opponentPlaystyle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_entry_${entry.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_entry),
                tint = extras.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SectionBorderCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (highlighted) extras.accent else extras.border,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun MinimalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val extras = BadordThemeExtras.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = extras.textMuted
            )
        },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 3,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface
        ),
        shape = RoundedCornerShape(6.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = extras.accent,
            unfocusedBorderColor = extras.border,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background,
            cursorColor = extras.accent
        ),
        modifier = modifier.fillMaxWidth()
    )
}
