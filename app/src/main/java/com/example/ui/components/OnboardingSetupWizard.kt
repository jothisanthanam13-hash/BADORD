package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DominantHand
import com.example.data.model.ErrorCategory
import com.example.data.model.PlayerProfile
import com.example.data.model.PrimaryFormat
import com.example.data.model.SkillLevel
import com.example.ui.screens.MinimalTextField
import com.example.ui.theme.BadordThemeExtras

/**
 * Clean 3-step onboarding setup wizard shown once right after the 5-second splash screen,
 * and reused when the user selects "Edit Player Profile" in Settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingSetupWizard(
    initialProfile: PlayerProfile,
    isDarkTheme: Boolean,
    customLogoPath: String?,
    isEditMode: Boolean,
    onPreviewThemeChange: (Boolean) -> Unit,
    onUploadCustomLogo: (Uri) -> Unit,
    onResetCustomLogo: () -> Unit,
    onComplete: (PlayerProfile, Boolean) -> Unit,
    onDismissEdit: (() -> Unit)? = null
) {
    val extras = BadordThemeExtras.colors

    var step by remember { mutableIntStateOf(1) }
    var name by remember(initialProfile) { mutableStateOf(initialProfile.name) }
    var dominantHand by remember(initialProfile) { mutableStateOf(initialProfile.dominantHand) }
    var primaryFormat by remember(initialProfile) { mutableStateOf(initialProfile.primaryFormat) }
    var skillLevel by remember(initialProfile) { mutableStateOf(initialProfile.skillLevel) }
    var focusAreas by remember(initialProfile) {
        mutableStateOf(initialProfile.focusAreas.take(2).ifEmpty { listOf(ErrorCategory.FOOTWORK) })
    }
    var weeklyGoalDays by remember(initialProfile) { mutableIntStateOf(initialProfile.weeklyGoalDays.coerceIn(1, 7)) }
    var preferredDark by remember(isDarkTheme) { mutableStateOf(isDarkTheme) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadCustomLogo(uri)
        }
    }

    BackHandler(enabled = step > 1 || (isEditMode && onDismissEdit != null)) {
        if (step > 1) {
            step -= 1
        } else {
            onDismissEdit?.invoke()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag(if (isEditMode) "profile_editor_wizard" else "onboarding_wizard"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Logo + Step Counter + Close (only in Edit mode)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BadordLogo(size = 32.dp, customLogoPath = customLogoPath)
                        Column {
                            Text(
                                text = stringResource(R.string.brand_wordmark),
                                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (isEditMode) "EDIT PLAYER PROFILE" else "FIRST-TIME SETUP",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.accent
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, extras.border, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "STEP $step / 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isEditMode && onDismissEdit != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                    .clickable(onClick = onDismissEdit)
                                    .testTag("profile_editor_close_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3-segment step indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..3).forEach { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (idx <= step) extras.accent else extras.border)
                        )
                    }
                }
            }

            // Middle Scrollable Step Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when (step) {
                    1 -> {
                        Column {
                            Text(
                                text = "Player Profile",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Set your name, racket hand, and preferred match format for your weekly report card.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.textSecondary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "PLAYER NAME",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.textMuted
                                )
                                MinimalTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    placeholder = "Enter your name (e.g., Alex Chen)",
                                    modifier = Modifier.testTag("onboarding_player_name_input")
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = extras.border)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "DOMINANT HAND",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.textMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DominantHand.entries.forEach { hand ->
                                        SelectableOptionTile(
                                            label = hand.label,
                                            selected = dominantHand == hand,
                                            onClick = { dominantHand = hand },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_hand_${hand.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = extras.border)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "PRIMARY FORMAT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.textMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PrimaryFormat.entries.forEach { format ->
                                        SelectableOptionTile(
                                            label = format.label,
                                            selected = primaryFormat == format,
                                            onClick = { primaryFormat = format },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_format_${format.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Column {
                            Text(
                                text = "Training Focus",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose your current skill tier and pick 1 to 2 core areas to prioritize.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.textSecondary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "SKILL LEVEL",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.textMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SkillLevel.entries.forEach { level ->
                                        SelectableOptionTile(
                                            label = level.label,
                                            selected = skillLevel == level,
                                            onClick = { skillLevel = level },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_skill_${level.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = extras.border)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TOP FOCUS AREAS (1–2)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extras.textMuted
                                    )
                                    Text(
                                        text = "${focusAreas.size} / 2 SELECTED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.accent
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ErrorCategory.selectableFocusAreas.forEach { cat ->
                                        val isSelected = focusAreas.contains(cat)
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) extras.accent else MaterialTheme.colorScheme.background)
                                                .border(
                                                    1.dp,
                                                    if (isSelected) extras.accent else extras.border,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    focusAreas = if (isSelected) {
                                                        if (focusAreas.size > 1) focusAreas - cat else focusAreas
                                                    } else {
                                                        if (focusAreas.size >= 2) {
                                                            listOf(focusAreas.last(), cat)
                                                        } else {
                                                            focusAreas + cat
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                                .testTag("onboarding_focus_${cat.name.lowercase()}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        Column {
                            Text(
                                text = "Goals & Setup",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Set your weekly court consistency target, choose your workspace theme, or add a club logo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.textSecondary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "WEEKLY SESSION GOAL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extras.textMuted
                                    )
                                    Text(
                                        text = "$weeklyGoalDays ${if (weeklyGoalDays == 1) "day" else "days"} / week",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extras.accent
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..7).forEach { dayCount ->
                                        val selected = weeklyGoalDays == dayCount
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
                                                .border(
                                                    1.dp,
                                                    if (selected) extras.accent else extras.border,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable { weeklyGoalDays = dayCount }
                                                .testTag("onboarding_goal_$dayCount"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayCount",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = extras.border)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "PREFERRED THEME",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.textMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeOptionTile(
                                        label = "Dark (#09090B)",
                                        icon = Icons.Filled.DarkMode,
                                        selected = preferredDark,
                                        onClick = {
                                            preferredDark = true
                                            onPreviewThemeChange(true)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_theme_dark")
                                    )
                                    ThemeOptionTile(
                                        label = "Light (#F7F7F5)",
                                        icon = Icons.Filled.LightMode,
                                        selected = !preferredDark,
                                        onClick = {
                                            preferredDark = false
                                            onPreviewThemeChange(false)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_theme_light")
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = extras.border)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "CUSTOM LOGO (OPTIONAL)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.textMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BadordLogo(size = 42.dp, customLogoPath = customLogoPath)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.background)
                                            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                            .clickable {
                                                logoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("onboarding_upload_logo_button"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Image,
                                            contentDescription = null,
                                            tint = extras.accent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.action_upload_logo),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (customLogoPath != null) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.background)
                                                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                                .clickable(onClick = onResetCustomLogo)
                                                .testTag("onboarding_reset_logo_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Restore,
                                                contentDescription = stringResource(R.string.action_reset_logo),
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Stepper Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 1) {
                    Row(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                            .clickable { step -= 1 }
                            .padding(horizontal = 16.dp)
                            .testTag("onboarding_back_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous step",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = {
                        if (step < 3) {
                            step += 1
                        } else {
                            onComplete(
                                PlayerProfile(
                                    name = name.trim(),
                                    dominantHand = dominantHand,
                                    primaryFormat = primaryFormat,
                                    skillLevel = skillLevel,
                                    focusAreas = focusAreas,
                                    weeklyGoalDays = weeklyGoalDays
                                ),
                                preferredDark
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag(if (step < 3) "onboarding_next_button" else "onboarding_finish_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.accent,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
                ) {
                    Text(
                        text = when {
                            step < 3 -> "Continue"
                            isEditMode -> "Save Player Profile"
                            else -> "Enter BADORD"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (step < 3) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableOptionTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
            .border(1.dp, if (selected) extras.accent else extras.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
            .border(1.dp, if (selected) extras.accent else extras.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
