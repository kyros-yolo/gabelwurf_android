package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.AppThemeMode
import com.example.domain.model.MealType
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.state.GabelwurfUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: GabelwurfUiState,
    onUpdatePreferences: (AppPreferences) -> Unit,
    onOpenEditGoals: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onTestApiKey: (String, (Boolean, String) -> Unit) -> Unit,
    onClearApiKey: () -> Unit,
    onSetChatAutoAdd: (Boolean) -> Unit,
    onClearChatHistory: () -> Unit,
    onResetSeedFoods: () -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onCreateDemoWeek: () -> Unit,
    onDeleteDemoData: () -> Unit,
    onResetAllData: () -> Unit,
    onShowToast: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    var mealDropdownExpanded by remember { mutableStateOf(false) }

    var apiKeyInput by remember { mutableStateOf(state.geminiApiKey.orEmpty()) }
    var showApiKey by remember { mutableStateOf(false) }
    var isTestingKey by remember { mutableStateOf(false) }
    var keyTestMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(state.geminiApiKey) {
        apiKeyInput = state.geminiApiKey.orEmpty()
    }

    var showClearChatConfirm by remember { mutableStateOf(false) }
    var showResetSeedConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onBuildBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(json)
                        }
                    }
                }.onSuccess {
                    onShowToast("Backup gespeichert")
                }.onFailure {
                    onShowToast("Backup konnte nicht geschrieben werden.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                }.getOrNull()
                if (text.isNullOrBlank()) {
                    onShowToast("Ausgewählte Datei ist leer oder nicht lesbar.")
                } else {
                    pendingImportJson = text
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Allgemein & Darstellung
        item(key = "section_general", contentType = "settings_general") {
            Column {
                IosSectionHeader("Allgemein & Darstellung")
                GabelwurfCard {
                    Column {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Erscheinungsbild",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            val activeTheme = AppThemeMode.fromId(state.preferences.themeMode)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = activeTheme == mode,
                                        onClick = {
                                            onUpdatePreferences(state.preferences.copy(themeMode = mode.id))
                                        },
                                        label = { Text(mode.labelDe) },
                                        modifier = Modifier.testTag("theme_mode_${mode.id}")
                                    )
                                }
                            }
                        }

                        IosHairlineDivider()
                        val selectedLabel = if (state.preferences.defaultMealMode == MealType.AUTO_MODE) {
                            "Automatisch (${state.detectedMealForNow.labelDe})"
                        } else {
                            MealType.fromId(state.preferences.defaultMealMode).labelDe
                        }
                        ExposedDropdownMenuBox(
                            expanded = mealDropdownExpanded,
                            onExpandedChange = { mealDropdownExpanded = !mealDropdownExpanded },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            OutlinedTextField(
                                value = selectedLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Standard-Mahlzeit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mealDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = mealDropdownExpanded,
                                onDismissRequest = { mealDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Automatisch (nach Tageszeit)") },
                                    onClick = {
                                        onUpdatePreferences(state.preferences.copy(defaultMealMode = MealType.AUTO_MODE))
                                        mealDropdownExpanded = false
                                    }
                                )
                                MealType.entries.forEach { meal ->
                                    DropdownMenuItem(
                                        text = { Text(meal.labelDe) },
                                        onClick = {
                                            onUpdatePreferences(state.preferences.copy(defaultMealMode = meal.id))
                                            mealDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        IosHairlineDivider()
                        PreferenceSwitchRow(
                            title = "Aktivität im Kalorienring anrechnen",
                            subtitle = "Addiert verbrannte kcal zum Tagesbudget im Tagebuch",
                            checked = state.preferences.includeActivityInRing,
                            onCheckedChange = {
                                onUpdatePreferences(state.preferences.copy(includeActivityInRing = it))
                            }
                        )
                        IosHairlineDivider()
                        PreferenceSwitchRow(
                            title = "Kompakte Ansicht",
                            subtitle = "Weniger Details pro Tagebucheintrag",
                            checked = state.preferences.compactDiary,
                            onCheckedChange = { onUpdatePreferences(state.preferences.copy(compactDiary = it)) }
                        )
                        IosHairlineDivider()
                        PreferenceSwitchRow(
                            title = "Makro-Prozentsätze",
                            subtitle = "Kalorienanteil von P, KH & Fett anzeigen",
                            checked = state.preferences.showMacroPercentages,
                            onCheckedChange = { onUpdatePreferences(state.preferences.copy(showMacroPercentages = it)) }
                        )
                        IosHairlineDivider()
                        PreferenceSwitchRow(
                            title = "Animationen reduzieren",
                            subtitle = "Übergänge und Ringeffekte minimieren",
                            checked = state.preferences.reducedMotion,
                            onCheckedChange = { onUpdatePreferences(state.preferences.copy(reducedMotion = it)) }
                        )
                    }
                }
            }
        }

        // 2. Ernährung & Richtwerte (Single source of truth via EditGoalsDialog)
        item(key = "section_goals", contentType = "settings_goals") {
            Column {
                IosSectionHeader("Ernährung & Richtwerte")
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val goals = state.goals
                        Text(
                            text = "${GermanNumberUtil.formatInt(goals.kcalTarget)} kcal / Tag",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "P ${goals.proteinTarget} g · KH ${goals.carbTarget} g · F ${goals.fatTarget} g · Ballastst. ${goals.fiberTarget} g",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val bodyLine = buildString {
                            goals.heightCm?.let { append("Größe ${GermanNumberUtil.formatOneDecimal(it)} cm · ") }
                            goals.targetWeightKg?.let { append("Richtgewicht ${GermanNumberUtil.formatOneDecimal(it)} kg · ") }
                            append("Alter ${goals.ageYears ?: 30} J. · Faktor ${GermanNumberUtil.formatOneDecimal(goals.activityLevel ?: 1.35)}")
                        }
                        Text(
                            text = bodyLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Tactile3DButton(
                            onClick = onOpenEditGoals,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_edit_goals_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                "Richtwerte & Bedarf bearbeiten",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. KI & Chat
        item(key = "section_ai", contentType = "settings_ai") {
            Column {
                IosSectionHeader("KI & Chat (Optional)")
                GabelwurfCard {
                    Column {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Dein Gemini API-Key wird verschlüsselt lokal gespeichert und nie exportiert.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = {
                                    apiKeyInput = it
                                    keyTestMessage = null
                                },
                                label = { Text("Google Gemini API-Key") },
                                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showApiKey = !showApiKey }) {
                                        Icon(
                                            imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showApiKey) "Key verbergen" else "Key anzeigen"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_api_key_input")
                            )
                            keyTestMessage?.let { (ok, msg) ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Tactile3DButton(
                                    onClick = { onSaveApiKey(apiKeyInput) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_save_api_key_button")
                                ) {
                                    Text("Speichern", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Tactile3DButton(
                                    onClick = {
                                        val candidate = apiKeyInput.trim()
                                        if (candidate.isNotBlank()) {
                                            isTestingKey = true
                                            keyTestMessage = null
                                            onTestApiKey(candidate) { ok, msg ->
                                                isTestingKey = false
                                                keyTestMessage = ok to msg
                                            }
                                        }
                                    },
                                    enabled = apiKeyInput.isNotBlank() && !isTestingKey,
                                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_test_api_key_button")
                                ) {
                                    if (isTestingKey) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Key testen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (!state.geminiApiKey.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        apiKeyInput = ""
                                        keyTestMessage = null
                                        onClearApiKey()
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Gespeicherten Key entfernen", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        IosHairlineDivider()
                        PreferenceSwitchRow(
                            title = "KI-Vorschläge direkt loggen",
                            subtitle = "Erkannte Lebensmittel automatisch ins Tagebuch übernehmen",
                            checked = state.chatAutoAdd,
                            onCheckedChange = onSetChatAutoAdd
                        )
                        IosHairlineDivider()
                        IosActionRow(
                            title = "Chat-Verlauf löschen (${state.chatMessages.size})",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showClearChatConfirm = true }
                        )
                    }
                }
            }
        }

        // 4. Datenbank & Backup
        item(key = "section_data_backup", contentType = "settings_backup") {
            Column {
                IosSectionHeader("Datenbank & Backup")
                GabelwurfCard {
                    Column {
                        IosActionRow(
                            title = "JSON-Backup exportieren",
                            subtitle = "${state.entries.size} Einträge · ${state.products.size} Lebensmittel",
                            icon = Icons.Filled.Download,
                            onClick = {
                                exportLauncher.launch("gabelwurf-backup-${state.todayKey}.json")
                            },
                            modifier = Modifier.testTag("settings_export_backup_button")
                        )
                        IosHairlineDivider()
                        IosActionRow(
                            title = "JSON-Backup importieren",
                            subtitle = "Lokale Daten aus Sicherungsdatei wiederherstellen",
                            icon = Icons.Filled.Upload,
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.testTag("settings_import_backup_button")
                        )
                        IosHairlineDivider()
                        IosActionRow(
                            title = "Standard-Lebensmittel zurücksetzen",
                            subtitle = "${state.products.count { !it.isCustom }} lokale Basis-Lebensmittel",
                            icon = Icons.Filled.RestartAlt,
                            onClick = { showResetSeedConfirm = true }
                        )
                    }
                }
            }
        }

        // 5. Demo-Daten
        item(key = "section_demo", contentType = "settings_demo") {
            Column {
                IosSectionHeader("Demo-Daten")
                GabelwurfCard {
                    Column {
                        IosActionRow(
                            title = "Beispielwoche anlegen (14 Tage)",
                            subtitle = "Füllt Testdaten für Essen, Körperdaten & Sport",
                            icon = Icons.Filled.Science,
                            onClick = onCreateDemoWeek
                        )
                        IosHairlineDivider()
                        IosActionRow(
                            title = "Testdaten löschen",
                            subtitle = "Entfernt nur markierte Beispiel-Einträge",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onDeleteDemoData
                        )
                    }
                }
            }
        }

        // 6. Reset
        item(key = "section_reset", contentType = "settings_reset") {
            Column {
                IosSectionHeader("Zurücksetzen")
                GabelwurfCard {
                    IosActionRow(
                        title = "Alle Nutzerdaten löschen",
                        subtitle = "Unwiderruflicher Reset inkl. Profil & API-Key",
                        icon = Icons.Filled.DeleteForever,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showResetAllConfirm = true },
                        modifier = Modifier.testTag("settings_reset_all_button")
                    )
                }
            }
        }
    }

    if (showClearChatConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatConfirm = false },
            title = { Text("Chat-Verlauf löschen?") },
            text = { Text("Alle gespeicherten KI-Nachrichten werden dauerhaft entfernt.") },
            confirmButton = {
                Tactile3DButton(
                    onClick = { onClearChatHistory(); showClearChatConfirm = false },
                    style = Tactile3DButtonStyle.DESTRUCTIVE_DARK
                ) { Text("Löschen", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatConfirm = false }) { Text("Abbrechen") }
            }
        )
    }

    if (showResetSeedConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSeedConfirm = false },
            title = { Text("Standard-Lebensmittel zurücksetzen?") },
            text = { Text("Die vordefinierten Basis-Lebensmittel werden auf den Auslieferungszustand zurückgesetzt. Eigene Lebensmittel bleiben erhalten.") },
            confirmButton = {
                Tactile3DButton(onClick = { onResetSeedFoods(); showResetSeedConfirm = false }) {
                    Text("Zurücksetzen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetSeedConfirm = false }) { Text("Abbrechen") }
            }
        )
    }

    if (showResetAllConfirm) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirm = false },
            title = { Text("Wirklich alles löschen?") },
            text = {
                Text("Alle Tagebucheinträge, eigenen Lebensmittel, Messungen, Aktivitäten, Squad-Mitglieder, dein Profil, Ziele, Einstellungen sowie dein gespeicherter Gemini API-Key werden unwiderruflich gelöscht.")
            },
            confirmButton = {
                Tactile3DButton(
                    onClick = { onResetAllData(); showResetAllConfirm = false },
                    style = Tactile3DButtonStyle.DESTRUCTIVE_DARK
                ) { Text("Alles löschen", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }) { Text("Abbrechen") }
            }
        )
    }

    pendingImportJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Backup einspielen?") },
            text = { Text("Die aktuellen lokalen Daten werden vollständig durch den Inhalt der Backup-Datei ersetzt.") },
            confirmButton = {
                Tactile3DButton(onClick = {
                    onRestoreBackupJson(rawJson)
                    pendingImportJson = null
                }) { Text("Importieren", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun IosActionRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tint,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}
