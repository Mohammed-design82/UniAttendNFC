package com.uniattend.nfc.ui.screens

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
import com.uniattend.nfc.data.entity.WeeklyScheduleEntity
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.SimpleDropdownField
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import com.uniattend.nfc.util.DateTimeUtils

@Composable
fun WeeklyScheduleScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    var viewMode by remember { mutableIntStateOf(0) } // 0=Weekly, 1=Daily, 2=Cohort
    var stageFilter by remember { mutableIntStateOf(2) }
    var groupFilter by remember { mutableStateOf("A") }
    var editing by remember { mutableStateOf<WeeklyScheduleEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = when (viewMode) {
        1 -> state.schedules.filter { it.dayOfWeek == DateTimeUtils.todayDayOfWeek() }
        2 -> state.schedules.filter { it.stageNumber == stageFilter && it.groupName.equals(groupFilter, ignoreCase = true) }
        else -> state.schedules
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    editing = null
                    showDialog = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("${s.add} ${s.weeklySchedule}")
            }
        }

        // 3 Visual Modes: Weekly, Daily, Cohort
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = viewMode == 0, onClick = { viewMode = 0 }, label = { Text(s.weeklyView) })
            FilterChip(selected = viewMode == 1, onClick = { viewMode = 1 }, label = { Text(s.dailyView) })
            FilterChip(selected = viewMode == 2, onClick = { viewMode = 2 }, label = { Text(s.cohortView) })
        }

        if (viewMode == 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdownField(
                    label = s.stage,
                    items = listOf(1, 2, 3, 4),
                    selectedItem = stageFilter,
                    itemLabel = { DateTimeUtils.stageLabel(it, s.isAr) },
                    onSelect = { stageFilter = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = groupFilter,
                    onValueChange = { groupFilter = it.uppercase() },
                    label = { Text(s.group) },
                    modifier = Modifier.weight(0.7f)
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyPlaceholder(s.noData)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { sched ->
                    val subj = state.subjects.find { it.id == sched.subjectId }
                    val instr = state.instructors.find { it.id == sched.instructorId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(DateTimeUtils.dayName(sched.dayOfWeek, s.isAr), NavyPrimary)
                                    Text("${sched.startTime}–${sched.endTime}", fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    if (s.isAr) subj?.nameAr ?: "" else subj?.nameEn ?: "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${DateTimeUtils.stageLabel(sched.stageNumber, s.isAr)} (${sched.groupName}) • ${instr?.fullName ?: ""} • ${sched.roomName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editing = sched
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = s.edit, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { vm.deleteSchedule(sched) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ScheduleEditorDialog(
            initial = editing,
            state = state,
            onDismiss = { showDialog = false },
            onSave = {
                vm.saveWeeklySchedule(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ScheduleEditorDialog(
    initial: WeeklyScheduleEntity?,
    state: UniAttendUiState,
    onDismiss: () -> Unit,
    onSave: (WeeklyScheduleEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var dept by remember { mutableStateOf(state.departments.find { it.id == initial?.departmentId } ?: state.departments.firstOrNull()) }
    var subject by remember { mutableStateOf(state.subjects.find { it.id == initial?.subjectId } ?: state.subjects.firstOrNull()) }
    var instr by remember { mutableStateOf(state.instructors.find { it.id == initial?.instructorId } ?: state.instructors.firstOrNull()) }
    var day by remember { mutableIntStateOf(initial?.dayOfWeek ?: 1) }
    var stage by remember { mutableIntStateOf(initial?.stageNumber ?: 2) }
    var group by remember { mutableStateOf(initial?.groupName ?: "A") }
    var start by remember { mutableStateOf(initial?.startTime ?: "08:30") }
    var end by remember { mutableStateOf(initial?.endTime ?: "10:30") }
    var room by remember { mutableStateOf(initial?.roomName ?: "قاعة 101") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.weeklySchedule) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdownField(
                    label = s.dayOfWeek,
                    items = listOf(1, 2, 3, 4, 5, 6, 7),
                    selectedItem = day,
                    itemLabel = { DateTimeUtils.dayName(it, s.isAr) },
                    onSelect = { day = it }
                )
                SimpleDropdownField(
                    label = s.subject,
                    items = state.subjects,
                    selectedItem = subject,
                    itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                    onSelect = { subject = it }
                )
                SimpleDropdownField(
                    label = s.instructor,
                    items = state.instructors,
                    selectedItem = instr,
                    itemLabel = { it.fullName },
                    onSelect = { instr = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.stage,
                        items = listOf(1, 2, 3, 4),
                        selectedItem = stage,
                        itemLabel = { DateTimeUtils.stageLabel(it, s.isAr) },
                        onSelect = { stage = it },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text(s.group) }, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text(s.startTime) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text(s.endTime) }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text(s.room) })
            }
        },
        confirmButton = {
            Button(onClick = {
                if (subject != null) {
                    onSave(
                        WeeklyScheduleEntity(
                            id = initial?.id ?: 0L,
                            departmentId = dept?.id ?: 1L,
                            subjectId = subject!!.id,
                            instructorId = instr?.id ?: 1L,
                            stageNumber = stage,
                            groupName = group.trim().uppercase().ifBlank { "A" },
                            dayOfWeek = day,
                            startTime = start.trim(),
                            endTime = end.trim(),
                            roomName = room.trim(),
                            isActive = true
                        )
                    )
                }
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun LecturesScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel,
    onStartAttendanceForLecture: (Long) -> Unit
) {
    val s = LocalAppStrings.current
    var showCreate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(s.createLecture)
        }

        if (state.lectures.isEmpty()) {
            EmptyPlaceholder(s.noData)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.lectures, key = { it.id }) { lec ->
                    val subj = state.subjects.find { it.id == lec.subjectId }
                    val instr = state.instructors.find { it.id == lec.instructorId }
                    val count = state.records.count { it.lectureId == lec.id }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (s.isAr) subj?.nameAr ?: "" else subj?.nameEn ?: "", fontWeight = FontWeight.Bold)
                                    Text(
                                        "${lec.lectureDate} • ${lec.startTime}–${lec.endTime} • ${DateTimeUtils.stageLabel(lec.stageNumber, s.isAr)} (${lec.groupName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    Text("${instr?.fullName ?: ""} • ${s.present}: $count", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                                StatusPill(
                                    label = if (lec.status == "OPEN") s.openLecture else s.closeLecture,
                                    color = if (lec.status == "OPEN") SuccessGreen else TextMuted
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onStartAttendanceForLecture(lec.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Nfc, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.startAttendance)
                                }
                                OutlinedButton(onClick = { vm.toggleLectureClosed(lec) }) {
                                    Text(if (lec.status == "OPEN") s.closeLecture else s.openLecture)
                                }
                                IconButton(onClick = { vm.deleteLecture(lec) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var subject by remember { mutableStateOf(state.subjects.firstOrNull()) }
        var date by remember { mutableStateOf(DateTimeUtils.todayIso()) }
        var start by remember { mutableStateOf(DateTimeUtils.nowHm()) }
        var end by remember { mutableStateOf("12:30") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(s.createLecture) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.subject,
                        items = state.subjects,
                        selectedItem = subject,
                        itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                        onSelect = { subject = it }
                    )
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(s.date) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text(s.startTime) }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text(s.endTime) }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject != null) {
                        vm.createLecture(subject!!, date.trim(), start.trim(), end.trim())
                        showCreate = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(s.cancel) } }
        )
    }
}
