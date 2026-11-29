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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.model.DiaryEntryEntity
import com.example.data.model.DiarySessionType
import com.example.ui.components.DiaryDeleteConfirmDialog
import com.example.ui.components.DiaryEntryDetailDialog
import com.example.ui.components.VoiceMicIconWithRings
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.viewmodel.BadordUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class AutoSaveStatus {
    IDLE,
    SAVING,
    SAVED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    state: BadordUiState,
    onSaveDiaryEntry: (
        dateIso: String,
        sessionType: DiarySessionType,
        workedWell: String,
        tomorrowTakeaway: String,
        body: String
    ) -> Unit,
    onDeleteDiaryEntry: (String) -> Unit,
    onClearDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val todayIso = remember { todayIsoDate() }
    var selectedDateIso by remember { mutableStateOf(todayIso) }

    val existingForSelectedDate = remember(state.diaryEntries, selectedDateIso) {
        state.diaryEntries.firstOrNull { it.dateIso == selectedDateIso }
    }

    var sessionType by remember { mutableStateOf(DiarySessionType.PRACTICE) }
    var workedWell by remember { mutableStateOf("") }
    var tomorrowTakeaway by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var hasDirtyDraft by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf(AutoSaveStatus.IDLE) }
    var lastSavedTimeLabel by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterType by remember { mutableStateOf<DiarySessionType?>(null) }
    var viewingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }

    // Synchronize draft whenever date changes or when an entry is deleted/cleared externally
    LaunchedEffect(selectedDateIso, existingForSelectedDate?.id, existingForSelectedDate?.isDemo) {
        if (!hasDirtyDraft) {
            if (existingForSelectedDate != null) {
                sessionType = existingForSelectedDate.type
                workedWell = existingForSelectedDate.workedWell
                tomorrowTakeaway = existingForSelectedDate.tomorrowTakeaway
                body = existingForSelectedDate.body
                saveStatus = AutoSaveStatus.SAVED
                lastSavedTimeLabel = formatTimeHHmm(existingForSelectedDate.updatedAt)
            } else {
                sessionType = DiarySessionType.PRACTICE
                workedWell = ""
                tomorrowTakeaway = ""
                body = ""
                saveStatus = AutoSaveStatus.IDLE
                lastSavedTimeLabel = null
            }
        }
    }

    // Flush any pending unsaved text before navigating to another date
    fun selectDateSafely(targetIso: String) {
        if (targetIso == selectedDateIso) return
        if (hasDirtyDraft && (workedWell.isNotBlank() || tomorrowTakeaway.isNotBlank() || body.isNotBlank())) {
            onSaveDiaryEntry(selectedDateIso, sessionType, workedWell, tomorrowTakeaway, body)
        }
        hasDirtyDraft = false
        selectedDateIso = targetIso
        val targetExisting = state.diaryEntries.firstOrNull { it.dateIso == targetIso }
        if (targetExisting != null) {
            sessionType = targetExisting.type
            workedWell = targetExisting.workedWell
            tomorrowTakeaway = targetExisting.tomorrowTakeaway
            body = targetExisting.body
            saveStatus = AutoSaveStatus.SAVED
            lastSavedTimeLabel = formatTimeHHmm(targetExisting.updatedAt)
        } else {
            sessionType = DiarySessionType.PRACTICE
            workedWell = ""
            tomorrowTakeaway = ""
            body = ""
            saveStatus = AutoSaveStatus.IDLE
            lastSavedTimeLabel = null
        }
    }

    // Debounced Auto-Save
    LaunchedEffect(selectedDateIso, sessionType, workedWell, tomorrowTakeaway, body, hasDirtyDraft) {
        if (!hasDirtyDraft) return@LaunchedEffect
        val hasContent = workedWell.isNotBlank() || tomorrowTakeaway.isNotBlank() || body.isNotBlank()
        if (!hasContent) {
            saveStatus = AutoSaveStatus.IDLE
            return@LaunchedEffect
        }
        saveStatus = AutoSaveStatus.SAVING
        delay(600L)
        onSaveDiaryEntry(selectedDateIso, sessionType, workedWell, tomorrowTakeaway, body)
        hasDirtyDraft = false
        saveStatus = AutoSaveStatus.SAVED
        lastSavedTimeLabel = formatTimeHHmm(System.currentTimeMillis())
    }

    val filteredArchive = remember(state.diaryEntries, searchQuery, selectedFilterType) {
        val q = searchQuery.trim()
        state.diaryEntries.filter { entry ->
            val matchesType = selectedFilterType == null || entry.type == selectedFilterType
            val matchesQuery = q.isEmpty() ||
                entry.body.contains(q, ignoreCase = true) ||
                entry.workedWell.contains(q, ignoreCase = true) ||
                entry.tomorrowTakeaway.contains(q, ignoreCase = true) ||
                entry.dateIso.contains(q, ignoreCase = true) ||
                entry.type.label.contains(q, ignoreCase = true)
            matchesType && matchesQuery
        }
    }

    val linkedMistakesCount = state.mistakeCountsByDateIso[selectedDateIso] ?: 0
    val hasDiaryDemo = state.diaryEntries.any { it.isDemo }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("diary_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (hasDiaryDemo) {
                item(key = "diary_demo_banner") {
                    DiaryDemoBanner(onClearDemoData = {
                        hasDirtyDraft = false
                        onClearDemoData()
                    })
                }
            }

            item(key = "diary_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "DAILY TRAINING JOURNAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Court Diary",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "${state.diaryEntries.size} ${if (state.diaryEntries.size == 1) "ENTRY" else "ENTRIES"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                }
            }

            if (isWide) {
                item(key = "wide_diary_layout") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.25f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DiaryEditorCard(
                                selectedDateIso = selectedDateIso,
                                todayIso = todayIso,
                                linkedMistakesCount = linkedMistakesCount,
                                hasSavedEntry = existingForSelectedDate != null,
                                sessionType = sessionType,
                                workedWell = workedWell,
                                tomorrowTakeaway = tomorrowTakeaway,
                                body = body,
                                saveStatus = saveStatus,
                                lastSavedTimeLabel = lastSavedTimeLabel,
                                onPreviousDay = { selectDateSafely(shiftIsoDate(selectedDateIso, -1)) },
                                onNextDay = { selectDateSafely(shiftIsoDate(selectedDateIso, 1)) },
                                onJumpToToday = { selectDateSafely(todayIso) },
                                onOpenDatePicker = { showDatePicker = true },
                                onSessionTypeSelected = {
                                    sessionType = it
                                    if (workedWell.isNotBlank() || tomorrowTakeaway.isNotBlank() || body.isNotBlank() || existingForSelectedDate != null) {
                                        hasDirtyDraft = true
                                    }
                                },
                                onWorkedWellChanged = {
                                    workedWell = it
                                    hasDirtyDraft = true
                                },
                                onTomorrowTakeawayChanged = {
                                    tomorrowTakeaway = it
                                    hasDirtyDraft = true
                                },
                                onBodyChanged = {
                                    body = it
                                    hasDirtyDraft = true
                                },
                                onAppendVoiceDictation = { transcript ->
                                    val cleaned = transcript.trim()
                                    if (cleaned.isNotEmpty()) {
                                        body = if (body.isBlank()) cleaned else "${body.trimEnd()} $cleaned"
                                        hasDirtyDraft = true
                                    }
                                },
                                onRequestDeleteCurrent = {
                                    existingForSelectedDate?.let { pendingDeleteEntry = it }
                                }
                            )
                        }

                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DiaryArchiveHeaderAndFilters(
                                totalCount = state.diaryEntries.size,
                                filteredCount = filteredArchive.size,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilterType,
                                onSearchQueryChanged = { searchQuery = it },
                                onFilterSelected = { selectedFilterType = it }
                            )

                            if (filteredArchive.isEmpty()) {
                                DiaryArchiveEmptyCard(
                                    hasEntries = state.diaryEntries.isNotEmpty()
                                )
                            } else {
                                filteredArchive.forEach { entry ->
                                    DiaryArchiveEntryCard(
                                        entry = entry,
                                        todayIso = todayIso,
                                        isActiveInEditor = entry.dateIso == selectedDateIso,
                                        linkedMistakesCount = state.mistakeCountsByDateIso[entry.dateIso] ?: 0,
                                        onClick = { viewingEntry = entry }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "mobile_diary_editor") {
                    DiaryEditorCard(
                        selectedDateIso = selectedDateIso,
                        todayIso = todayIso,
                        linkedMistakesCount = linkedMistakesCount,
                        hasSavedEntry = existingForSelectedDate != null,
                        sessionType = sessionType,
                        workedWell = workedWell,
                        tomorrowTakeaway = tomorrowTakeaway,
                        body = body,
                        saveStatus = saveStatus,
                        lastSavedTimeLabel = lastSavedTimeLabel,
                        onPreviousDay = { selectDateSafely(shiftIsoDate(selectedDateIso, -1)) },
                        onNextDay = { selectDateSafely(shiftIsoDate(selectedDateIso, 1)) },
                        onJumpToToday = { selectDateSafely(todayIso) },
                        onOpenDatePicker = { showDatePicker = true },
                        onSessionTypeSelected = {
                            sessionType = it
                            if (workedWell.isNotBlank() || tomorrowTakeaway.isNotBlank() || body.isNotBlank() || existingForSelectedDate != null) {
                                hasDirtyDraft = true
                            }
                        },
                        onWorkedWellChanged = {
                            workedWell = it
                            hasDirtyDraft = true
                        },
                        onTomorrowTakeawayChanged = {
                            tomorrowTakeaway = it
                            hasDirtyDraft = true
                        },
                        onBodyChanged = {
                            body = it
                            hasDirtyDraft = true
                        },
                        onAppendVoiceDictation = { transcript ->
                            val cleaned = transcript.trim()
                            if (cleaned.isNotEmpty()) {
                                body = if (body.isBlank()) cleaned else "${body.trimEnd()} $cleaned"
                                hasDirtyDraft = true
                            }
                        },
                        onRequestDeleteCurrent = {
                            existingForSelectedDate?.let { pendingDeleteEntry = it }
                        }
                    )
                }

                item(key = "mobile_archive_filters") {
                    DiaryArchiveHeaderAndFilters(
                        totalCount = state.diaryEntries.size,
                        filteredCount = filteredArchive.size,
                        searchQuery = searchQuery,
                        selectedFilter = selectedFilterType,
                        onSearchQueryChanged = { searchQuery = it },
                        onFilterSelected = { selectedFilterType = it }
                    )
                }

                if (filteredArchive.isEmpty()) {
                    item(key = "mobile_archive_empty") {
                        DiaryArchiveEmptyCard(hasEntries = state.diaryEntries.isNotEmpty())
                    }
                } else {
                    items(items = filteredArchive, key = { it.id }) { entry ->
                        DiaryArchiveEntryCard(
                            entry = entry,
                            todayIso = todayIso,
                            isActiveInEditor = entry.dateIso == selectedDateIso,
                            linkedMistakesCount = state.mistakeCountsByDateIso[entry.dateIso] ?: 0,
                            onClick = { viewingEntry = entry }
                        )
                    }
                }
            }

            item(key = "diary_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDateIso) { isoDateToUtcMillis(selectedDateIso) }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectDateSafely(utcMillisToIsoDate(millis))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("diary_datepicker_confirm")
                ) {
                    Text(
                        text = "Select",
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.textSecondary
                    )
                }
            },
            shape = RoundedCornerShape(10.dp),
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    selectedDayContainerColor = extras.accent,
                    selectedDayContentColor = Color.White,
                    todayDateBorderColor = extras.accent,
                    todayContentColor = extras.accent
                )
            )
        }
    }

    viewingEntry?.let { entry ->
        DiaryEntryDetailDialog(
            entry = entry,
            formattedDate = formatEditorialDate(entry.dateIso, todayIso),
            linkedMistakesCount = state.mistakeCountsByDateIso[entry.dateIso] ?: 0,
            onEdit = {
                val targetDate = entry.dateIso
                viewingEntry = null
                selectDateSafely(targetDate)
                scope.launch {
                    listState.animateScrollToItem(0)
                }
            },
            onRequestDelete = {
                viewingEntry = null
                pendingDeleteEntry = entry
            },
            onDismiss = { viewingEntry = null }
        )
    }

    pendingDeleteEntry?.let { entry ->
        DiaryDeleteConfirmDialog(
            formattedDate = formatEditorialDate(entry.dateIso, todayIso),
            onConfirmDelete = {
                val deletingCurrent = entry.dateIso == selectedDateIso
                pendingDeleteEntry = null
                hasDirtyDraft = false
                onDeleteDiaryEntry(entry.id)
                if (deletingCurrent) {
                    sessionType = DiarySessionType.PRACTICE
                    workedWell = ""
                    tomorrowTakeaway = ""
                    body = ""
                    saveStatus = AutoSaveStatus.IDLE
                    lastSavedTimeLabel = null
                }
            },
            onDismiss = { pendingDeleteEntry = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryEditorCard(
    selectedDateIso: String,
    todayIso: String,
    linkedMistakesCount: Int,
    hasSavedEntry: Boolean,
    sessionType: DiarySessionType,
    workedWell: String,
    tomorrowTakeaway: String,
    body: String,
    saveStatus: AutoSaveStatus,
    lastSavedTimeLabel: String?,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onSessionTypeSelected: (DiarySessionType) -> Unit,
    onWorkedWellChanged: (String) -> Unit,
    onTomorrowTakeawayChanged: (String) -> Unit,
    onBodyChanged: (String) -> Unit,
    onAppendVoiceDictation: (String) -> Unit,
    onRequestDeleteCurrent: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    val context = LocalContext.current
    var voiceFallbackMessage by remember { mutableStateOf<String?>(null) }
    var isVoiceListening by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isVoiceListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull().orEmpty().trim()
            if (transcript.isNotEmpty()) {
                voiceFallbackMessage = null
                onAppendVoiceDictation(transcript)
            }
        }
    }

    val liveWordCount = remember(body) {
        body.trim().split(Regex("""\s+""")).count { it.isNotBlank() }
    }
    val isToday = selectedDateIso == todayIso

    SectionBorderCard {
        // Date Selector Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                        .clickable(onClick = onPreviousDay)
                        .testTag("diary_prev_day_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous day",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenDatePicker)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("diary_date_picker_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = stringResource(R.string.action_pick_date),
                        tint = extras.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatEditorialDate(selectedDateIso, todayIso),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                        .clickable(onClick = onNextDay)
                        .testTag("diary_next_day_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next day",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!isToday) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(extras.accentSoft)
                        .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                        .clickable(onClick = onJumpToToday)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("diary_jump_today_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Linked Daily Context Read-Only Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (linkedMistakesCount > 0) extras.accentSoft else MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (linkedMistakesCount > 0) extras.accent else extras.border,
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("diary_linked_mistakes_badge"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (linkedMistakesCount > 0) extras.accent else extras.textMuted)
                )
                Text(
                    text = "LINKED LOG CONTEXT",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (linkedMistakesCount > 0) extras.accent else extras.textMuted
                )
            }
            Text(
                text = "$linkedMistakesCount ${if (linkedMistakesCount == 1) "mistake" else "mistakes"} logged",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(14.dp))

        // Session Type Pills
        Text(
            text = "SESSION TYPE",
            style = MaterialTheme.typography.labelMedium,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DiarySessionType.entries.forEach { type ->
                val selected = type == sessionType
                Box(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
                        .border(
                            1.dp,
                            if (selected) extras.accent else extras.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onSessionTypeSelected(type) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("diary_session_type_${type.name.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(14.dp))

        // Quick Reflection Prompts (Optional Compact Fields)
        Text(
            text = "QUICK REFLECTION PROMPTS (OPTIONAL)",
            style = MaterialTheme.typography.labelMedium,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "What worked well today?",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        MinimalTextField(
            value = workedWell,
            onValueChange = onWorkedWellChanged,
            placeholder = "e.g., Tight net tumbles, patient defense in Set 2...",
            singleLine = false,
            modifier = Modifier.testTag("diary_worked_well_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "One takeaway for tomorrow",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        MinimalTextField(
            value = tomorrowTakeaway,
            onValueChange = onTomorrowTakeawayChanged,
            placeholder = "e.g., Split-step earlier before deep backhand clears...",
            singleLine = false,
            modifier = Modifier.testTag("diary_tomorrow_takeaway_input")
        )

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(14.dp))

        // Main Freeform Journal Header + Voice Dictation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FREEFORM JOURNAL",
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
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictate your badminton diary reflection")
                        }
                        val canHandle = intent.resolveActivity(context.packageManager) != null
                        if (canHandle) {
                            runCatching {
                                voiceFallbackMessage = null
                                isVoiceListening = true
                                speechLauncher.launch(intent)
                            }.onFailure {
                                isVoiceListening = false
                                voiceFallbackMessage = "Voice dictation isn't available on this device — type your reflection directly below."
                            }
                        } else {
                            voiceFallbackMessage = "Voice dictation isn't supported on this device — type your reflection directly below."
                        }
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("diary_voice_dictate_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    VoiceMicIconWithRings(
                        isListening = isVoiceListening,
                        tint = extras.accent,
                        contentDescription = stringResource(R.string.action_voice_dictate),
                        iconSize = 16.dp
                    )
                    Text(
                        text = stringResource(R.string.action_voice_dictate),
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
                    .testTag("diary_voice_fallback_banner")
            ) {
                Text(
                    text = voiceFallbackMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = body,
            onValueChange = onBodyChanged,
            placeholder = {
                Text(
                    text = "Write freely about court feel, footwork rhythm, shot decisions, fatigue, or mental composure...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = extras.textMuted
                )
            },
            singleLine = false,
            minLines = 7,
            maxLines = 18,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = extras.accent,
                unfocusedBorderColor = extras.border,
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                cursorColor = extras.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("diary_body_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Live Word Count + Auto-Save Indicator + Optional Delete Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$liveWordCount ${if (liveWordCount == 1) "WORD" else "WORDS"}",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted,
                modifier = Modifier.testTag("diary_word_count_label")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.testTag("diary_autosave_indicator")
                ) {
                    if (saveStatus == AutoSaveStatus.SAVED) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = extras.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = when (saveStatus) {
                            AutoSaveStatus.IDLE -> "AUTO-SAVE ON"
                            AutoSaveStatus.SAVING -> "SAVING..."
                            AutoSaveStatus.SAVED -> if (lastSavedTimeLabel != null) "SAVED · $lastSavedTimeLabel" else "SAVED"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (saveStatus == AutoSaveStatus.SAVED) extras.accent else extras.textMuted
                    )
                }

                if (hasSavedEntry) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                            .clickable(onClick = onRequestDeleteCurrent)
                            .testTag("diary_editor_delete_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete_entry),
                            tint = extras.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryArchiveHeaderAndFilters(
    totalCount: Int,
    filteredCount: Int,
    searchQuery: String,
    selectedFilter: DiarySessionType?,
    onSearchQueryChanged: (String) -> Unit,
    onFilterSelected: (DiarySessionType?) -> Unit
) {
    val extras = BadordThemeExtras.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PAST ENTRIES ARCHIVE",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Text(
                text = if (filteredCount == totalCount) "$totalCount SAVED" else "$filteredCount OF $totalCount",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
        }

        MinimalTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = "Search journal entries, prompts, or dates...",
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
            modifier = Modifier.testTag("diary_archive_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ArchiveFilterChip(
                label = "All",
                selected = selectedFilter == null,
                onClick = { onFilterSelected(null) },
                testTag = "diary_filter_all"
            )
            DiarySessionType.entries.forEach { type ->
                ArchiveFilterChip(
                    label = type.label,
                    selected = selectedFilter == type,
                    onClick = { onFilterSelected(if (selectedFilter == type) null else type) },
                    testTag = "diary_filter_${type.name.lowercase(Locale.US)}"
                )
            }
        }
    }
}

@Composable
private fun ArchiveFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val extras = BadordThemeExtras.colors
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.onBackground else extras.border,
                RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DiaryArchiveEntryCard(
    entry: DiaryEntryEntity,
    todayIso: String,
    isActiveInEditor: Boolean,
    linkedMistakesCount: Int,
    onClick: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (isActiveInEditor) extras.accent else extras.border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("diary_archive_card_${entry.dateIso}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatEditorialDate(entry.dateIso, todayIso),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entry.isDemo) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, extras.border, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.textMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isActiveInEditor) extras.accent else extras.accentSoft)
                        .border(1.dp, extras.accent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = entry.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActiveInEditor) Color.White else extras.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = entry.previewText,
            style = MaterialTheme.typography.bodyMedium,
            color = extras.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.wordCount} ${if (entry.wordCount == 1) "word" else "words"}",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
            if (linkedMistakesCount > 0) {
                Text(
                    text = "$linkedMistakesCount ${if (linkedMistakesCount == 1) "mistake" else "mistakes"} logged",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
            }
        }
    }
}

@Composable
private fun DiaryArchiveEmptyCard(hasEntries: Boolean) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = null,
            tint = extras.textMuted,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (hasEntries) "No matching entries" else "Your training diary is empty",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (hasEntries) {
                "Try a different search keyword or clear the session type filter."
            } else {
                "Write your first court reflection above. Entries auto-save offline as you type."
            },
            style = MaterialTheme.typography.bodySmall,
            color = extras.textSecondary
        )
    }
}

@Composable
private fun DiaryDemoBanner(onClearDemoData: () -> Unit) {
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
                text = "SAMPLE DIARY ENTRY ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
            Text(
                text = "1 demo reflection pre-loaded alongside demo logs",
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
                .testTag("diary_clear_demo_button"),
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

private fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun formatTimeHHmm(timestampMillis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(timestampMillis))

private fun shiftIsoDate(isoDate: String, deltaDays: Int): String {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = runCatching { parser.parse(isoDate) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply {
        time = parsed
        add(Calendar.DAY_OF_YEAR, deltaDays)
    }
    return parser.format(cal.time)
}

private fun isoDateToUtcMillis(isoDate: String): Long {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return runCatching { parser.parse(isoDate)?.time }.getOrNull() ?: System.currentTimeMillis()
}

private fun utcMillisToIsoDate(utcMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(utcMillis))
}

private fun formatEditorialDate(isoDate: String, todayIso: String): String {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = runCatching { parser.parse(isoDate) }.getOrNull() ?: return isoDate
    val display = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(parsed)
    val yesterdayIso = shiftIsoDate(todayIso, -1)
    return when (isoDate) {
        todayIso -> "Today · $display"
        yesterdayIso -> "Yesterday · $display"
        else -> display
    }
}
