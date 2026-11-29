package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.PlayerProfile
import com.example.ui.screens.MinimalTextField
import com.example.ui.theme.BadordThemeExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings modal for:
 * 1. Edit Player Profile (opens 3-step profile wizard)
 * 2. Brand Logo Upload (zero-permission Android Photo Picker) & Reset
 * 3. Offline JSON Export (SAF file save + clipboard copy) & Import
 * 4. Demo Data Clear / Restore
 */
@Composable
fun SettingsDialog(
    playerProfile: PlayerProfile,
    customLogoPath: String?,
    hasDemoData: Boolean,
    onEditPlayerProfile: () -> Unit,
    onSaveCustomLogo: (Uri) -> Unit,
    onResetCustomLogo: () -> Unit,
    onGenerateExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onClearDemoData: () -> Unit,
    onRestoreDemoData: () -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = BadordThemeExtras.colors

    var showPasteBox by remember { mutableStateOf(false) }
    var pastedJson by remember { mutableStateOf("") }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSaveCustomLogo(uri)
        }
    }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onGenerateExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    onFeedback("Exported BADORD backup JSON.")
                }.onFailure {
                    onFeedback("Could not write JSON file.")
                }
            }
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw.isNullOrBlank()) {
                    onFeedback("Selected file was empty.")
                } else {
                    onImportJson(raw)
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .modalPopEntrance(durationMs = 150)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, extras.border, RoundedCornerShape(10.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("settings_modal")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "OFFLINE CONFIGURATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                    Text(
                        text = stringResource(R.string.action_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("settings_close_button"),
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

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 1.dp, color = extras.border)
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Player Profile Section
            Text(
                text = "PLAYER PROFILE",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = playerProfile.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${playerProfile.dominantHand.label}-Handed · ${playerProfile.primaryFormat.label} · ${playerProfile.skillLevel.label} · Goal ${playerProfile.weeklyGoalDays}d/wk",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SettingsActionButton(
                icon = Icons.Filled.Person,
                label = stringResource(R.string.action_edit_profile),
                accent = true,
                onClick = onEditPlayerProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_edit_profile_button")
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 1.dp, color = extras.border)
            Spacer(modifier = Modifier.height(16.dp))

            // 2. Custom Logo Upload Section
            Text(
                text = "BRAND LOGO",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                        .testTag("settings_logo_preview"),
                    contentAlignment = Alignment.Center
                ) {
                    BadordLogo(
                        size = 46.dp,
                        customLogoPath = customLogoPath
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (customLogoPath != null) "Custom Logo Active" else "Default BADORD Emblem",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Auto-compressed to 256px PNG locally. Live across header, sidebar, splash & report card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    icon = Icons.Filled.Image,
                    label = stringResource(R.string.action_upload_logo),
                    accent = false,
                    onClick = {
                        logoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_upload_logo_button")
                )
                if (customLogoPath != null) {
                    SettingsActionButton(
                        icon = Icons.Filled.Restore,
                        label = stringResource(R.string.action_reset_logo),
                        accent = false,
                        onClick = onResetCustomLogo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reset_logo_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 1.dp, color = extras.border)
            Spacer(modifier = Modifier.height(16.dp))

            // 3. JSON Export / Import Section
            Text(
                text = "DATA BACKUP (JSON)",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "100% offline. Export or import your profile, mistake logs, diary entries, custom workouts, workout logs, mastery counts, and streak dates.",
                style = MaterialTheme.typography.bodySmall,
                color = extras.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    icon = Icons.Filled.Download,
                    label = stringResource(R.string.action_export_json),
                    accent = false,
                    onClick = { exportDocumentLauncher.launch("badord-backup.json") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_export_json_button")
                )
                SettingsActionButton(
                    icon = Icons.Filled.ContentCopy,
                    label = stringResource(R.string.action_copy_json),
                    accent = false,
                    onClick = {
                        scope.launch {
                            val json = onGenerateExportJson()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("BADORD JSON", json))
                            onFeedback("Copied BADORD JSON to clipboard.")
                        }
                    },
                    modifier = Modifier.testTag("settings_copy_json_button")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    icon = Icons.Filled.UploadFile,
                    label = stringResource(R.string.action_import_json),
                    accent = false,
                    onClick = {
                        importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_import_json_button")
                )
                SettingsActionButton(
                    icon = Icons.Filled.UploadFile,
                    label = if (showPasteBox) "Hide Paste" else "Paste JSON",
                    accent = false,
                    onClick = { showPasteBox = !showPasteBox },
                    modifier = Modifier.testTag("settings_toggle_paste_json")
                )
            }

            AnimatedVisibility(visible = showPasteBox) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    MinimalTextField(
                        value = pastedJson,
                        onValueChange = { pastedJson = it },
                        placeholder = "Paste exported BADORD JSON payload here...",
                        singleLine = false,
                        modifier = Modifier.testTag("settings_paste_json_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsActionButton(
                        icon = Icons.Filled.UploadFile,
                        label = stringResource(R.string.action_paste_json),
                        accent = true,
                        onClick = {
                            if (pastedJson.isNotBlank()) {
                                onImportJson(pastedJson)
                                pastedJson = ""
                                showPasteBox = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_confirm_paste_json")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 1.dp, color = extras.border)
            Spacer(modifier = Modifier.height(16.dp))

            // 4. Demo Data Section
            Text(
                text = "DEMO DATA",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasDemoData) {
                    SettingsActionButton(
                        icon = Icons.Filled.DeleteSweep,
                        label = stringResource(R.string.action_clear_demo),
                        accent = false,
                        onClick = onClearDemoData,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clear_demo_button")
                    )
                } else {
                    SettingsActionButton(
                        icon = Icons.Filled.Restore,
                        label = "Load Sample Data",
                        accent = false,
                        onClick = onRestoreDemoData,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_restore_demo_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsActionButton(
    icon: ImageVector,
    label: String,
    accent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (accent) extras.accent else MaterialTheme.colorScheme.background)
            .border(1.dp, if (accent) extras.accent else extras.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accent) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (accent) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
