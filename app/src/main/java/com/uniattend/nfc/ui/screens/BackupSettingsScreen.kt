package com.uniattend.nfc.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniattend.nfc.ui.components.SimpleDropdownField
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.components.parseHexColor
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel

@Composable
fun BackupSyncScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    val pending = state.records.count { it.syncStatus == "PENDING" }
    val synced = state.records.count { it.syncStatus == "SYNCED" }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.restoreBackupFromUri(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.backupSync, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${s.pendingSync}: $pending • Synced: $synced",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Button(onClick = { vm.syncNow() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.syncNow)
                    }
                    OutlinedButton(onClick = { vm.exportAndShareBackup() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.backupDb)
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.restoreDb)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    var instAr by remember(state.settings.institutionNameAr) { mutableStateOf(state.settings.institutionNameAr) }
    var instEn by remember(state.settings.institutionNameEn) { mutableStateOf(state.settings.institutionNameEn) }
    var sound by remember(state.settings.soundEnabled) { mutableStateOf(state.settings.soundEnabled) }
    var vibrate by remember(state.settings.vibrationEnabled) { mutableStateOf(state.settings.vibrationEnabled) }
    var preventDup by remember(state.settings.preventDuplicateAttendance) { mutableStateOf(state.settings.preventDuplicateAttendance) }
    var nfcActive by remember(state.settings.nfcReaderActive) { mutableStateOf(state.settings.nfcReaderActive) }
    var graceMin by remember(state.settings.lateGraceMinutes) { mutableStateOf(state.settings.lateGraceMinutes.toString()) }
    var maxAbs by remember(state.settings.maxAbsencePercent) { mutableStateOf(state.settings.maxAbsencePercent.toString()) }
    var syncUrl by remember(state.settings.syncServerUrl) { mutableStateOf(state.settings.syncServerUrl) }
    var showAddStatus by remember { mutableStateOf(false) }

    val activeInstr = state.instructors.find { it.id == state.settings.activeInstructorId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Language Switcher
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.languageLabel, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.settings.language == "ar",
                            onClick = { vm.setLanguage("ar") },
                            label = { Text("🇮🇶 ${s.arabic}") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.settings.language == "en",
                            onClick = { vm.setLanguage("en") },
                            label = { Text("🇬🇧 ${s.english}") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Active Instructor & Device ID
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.currentOperator,
                        items = state.instructors,
                        selectedItem = activeInstr,
                        itemLabel = { "${it.fullName} (${it.role})" },
                        onSelect = { vm.setActiveInstructor(it.id) }
                    )
                    Text("${s.deviceIdLabel}: ${state.settings.deviceId}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        // Institution & Terminal Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.institutionSettings, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = instAr, onValueChange = { instAr = it }, label = { Text(s.institutionAr) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instEn, onValueChange = { instEn = it }, label = { Text(s.institutionEn) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = graceMin, onValueChange = { graceMin = it }, label = { Text(s.lateGraceMinutes) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = maxAbs, onValueChange = { maxAbs = it }, label = { Text(s.maxAbsenceThreshold) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = syncUrl, onValueChange = { syncUrl = it }, label = { Text("Sync Server URL (Optional)") }, modifier = Modifier.fillMaxWidth())

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.nfcReaderEnabled)
                        Switch(checked = nfcActive, onCheckedChange = { nfcActive = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.preventDuplicate)
                        Switch(checked = preventDup, onCheckedChange = { preventDup = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.soundFeedback)
                        Switch(checked = sound, onCheckedChange = { sound = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.vibrationFeedback)
                        Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                    }

                    Button(
                        onClick = {
                            vm.updateInstitution(instAr.trim(), instEn.trim())
                            vm.updateTerminalSettings(
                                sound = sound,
                                vibrate = vibrate,
                                preventDup = preventDup,
                                nfcActive = nfcActive,
                                graceMin = graceMin.toIntOrNull() ?: 15,
                                maxAbs = maxAbs.toIntOrNull() ?: 15,
                                syncUrl = syncUrl.trim()
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.save)
                    }
                }
            }
        }

        // Custom Attendance Statuses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.customStatuses, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showAddStatus = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addStatus)
                }
            }
        }

        items(state.statuses, key = { it.id }) { st ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(if (s.isAr) st.labelAr else st.labelEn, parseHexColor(st.colorHex))
                        Text(st.code, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    if (st.isCustom) {
                        IconButton(onClick = { vm.deleteStatus(st) }) {
                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted)
                        }
                    }
                }
            }
        }
    }

    if (showAddStatus) {
        var code by remember { mutableStateOf("") }
        var labelAr by remember { mutableStateOf("") }
        var labelEn by remember { mutableStateOf("") }
        var countsPresent by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddStatus = false },
            title = { Text(s.addStatus) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. EXCUSED_LAB)") })
                    OutlinedTextField(value = labelAr, onValueChange = { labelAr = it }, label = { Text("Label (AR)") })
                    OutlinedTextField(value = labelEn, onValueChange = { labelEn = it }, label = { Text("Label (EN)") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (s.isAr) "يُحتسب كحضور" else "Counts as Present")
                        Switch(checked = countsPresent, onCheckedChange = { countsPresent = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (code.isNotBlank() && labelAr.isNotBlank()) {
                        vm.saveStatus(code.trim(), labelAr.trim(), labelEn.trim().ifBlank { labelAr.trim() }, "#0284C7", countsPresent)
                        showAddStatus = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddStatus = false }) { Text(s.cancel) } }
        )
    }
}
