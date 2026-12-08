package com.uniattend.nfc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.SimpleDropdownField
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.components.parseHexColor
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.NfcScanMode
import com.uniattend.nfc.ui.viewmodel.ScanBannerState
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import com.uniattend.nfc.util.DateTimeUtils
import kotlinx.coroutines.delay

@Composable
fun NfcAttendanceScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel,
    nfcSupported: Boolean,
    nfcEnabled: Boolean
) {
    val s = LocalAppStrings.current
    var liveTime by remember { mutableStateOf(DateTimeUtils.nowHms()) }
    var liveDate by remember { mutableStateOf(DateTimeUtils.todayIso()) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showSimulatorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.setNfcMode(NfcScanMode.ATTENDANCE)
        while (true) {
            liveTime = DateTimeUtils.nowHms()
            liveDate = DateTimeUtils.todayIso()
            delay(1000L)
        }
    }

    val selectedLecture = state.lectures.find { it.id == state.selectedLectureId }
    val lectureRecords = state.records.filter { it.lectureId == state.selectedLectureId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // TimeClock-inspired Live Clock & NFC Zone
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = liveTime,
                        color = Color.White,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${DateTimeUtils.dayName(DateTimeUtils.todayDayOfWeek(), s.isAr)} • $liveDate",
                        color = Color(0xFFBAE6FD),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Nfc,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Text(
                        text = when {
                            !nfcSupported -> s.nfcNotAvailable
                            !nfcEnabled -> s.nfcDisabled
                            else -> s.tapCardPrompt
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showManualDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.manualEntry)
                        }
                        OutlinedButton(
                            onClick = { showSimulatorDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.simulateNfc)
                        }
                    }
                }
            }
        }

        // Instant Scan Result Feedback Card
        item {
            when (val banner = state.scanBanner) {
                is ScanBannerState.Recorded -> {
                    val accent = if (banner.isLate) WarningAmber else SuccessGreen
                    Card(
                        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, accent),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(s.attendanceSuccess, fontWeight = FontWeight.Bold, color = accent)
                            Text("${s.student}: ${banner.student.fullName}", fontWeight = FontWeight.Bold)
                            Text("${s.department}: ${banner.departmentName}")
                            Text("${s.stage}: ${DateTimeUtils.stageLabel(banner.student.stageNumber, s.isAr)} (${banner.student.groupName})")
                            Text("${s.subject}: ${banner.subjectName}")
                            Text("${s.time}: ${banner.time} • ${s.status}: ${banner.statusLabel}", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                is ScanBannerState.Duplicate -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.14f)),
                        border = BorderStroke(1.5.dp, WarningAmber),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(s.duplicateBlocked, fontWeight = FontWeight.Bold, color = WarningAmber)
                            Text("${banner.student.fullName} (${banner.existingTime})")
                        }
                    }
                }
                is ScanBannerState.Unknown -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, DangerRed),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(s.unknownCard, fontWeight = FontWeight.Bold, color = DangerRed)
                            Text("UID: ${banner.uid}")
                        }
                    }
                }
                is ScanBannerState.InactiveCard -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, DangerRed)
                    ) {
                        Text(
                            "${s.cardInactive}: ${banner.student.fullName}",
                            modifier = Modifier.padding(14.dp),
                            color = DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                is ScanBannerState.NoLecture -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, DangerRed)
                    ) {
                        Text(s.noLectureSelected, modifier = Modifier.padding(14.dp), color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {}
            }
        }

        // Lecture & Status Selection
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SimpleDropdownField(
                        label = s.selectLecture,
                        items = state.lectures,
                        selectedItem = selectedLecture,
                        itemLabel = { lec ->
                            val subj = state.subjects.find { it.id == lec.subjectId }
                            val name = if (s.isAr) subj?.nameAr ?: "" else subj?.nameEn ?: ""
                            "$name (${lec.lectureDate} ${lec.startTime} - ${lec.groupName})"
                        },
                        onSelect = { vm.selectLecture(it.id) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(s.selectStatus, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.statuses, key = { it.id }) { st ->
                            val label = if (s.isAr) st.labelAr else st.labelEn
                            FilterChip(
                                selected = state.selectedStatusCode == st.code,
                                onClick = { vm.selectStatus(st.code) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.autoDetectLate, style = MaterialTheme.typography.bodySmall)
                        Switch(checked = state.autoDetectLate, onCheckedChange = { vm.setAutoDetectLate(it) })
                    }
                }
            }
        }

        // Live Scanned List for Selected Lecture
        item {
            Text(
                text = "${s.recentScans} (${lectureRecords.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (lectureRecords.isEmpty()) {
            item { EmptyPlaceholder(s.noData) }
        } else {
            items(lectureRecords, key = { it.id }) { rec ->
                val stu = state.students.find { it.id == rec.studentId }
                val st = state.statuses.find { it.code == rec.statusCode }
                val stColor = parseHexColor(st?.colorHex ?: "#1B8A5A", SuccessGreen)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stu?.fullName ?: "", fontWeight = FontWeight.Bold)
                            Text(
                                "${stu?.universityId ?: ""} • ${rec.recordedTime} • ${rec.entryMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        StatusPill(
                            label = if (s.isAr) st?.labelAr ?: rec.statusCode else st?.labelEn ?: rec.statusCode,
                            color = stColor
                        )
                    }
                }
            }
        }
    }

    if (showManualDialog && selectedLecture != null) {
        var student by remember { mutableStateOf(state.students.firstOrNull()) }
        var status by remember { mutableStateOf(state.statuses.firstOrNull { it.code == "EXCUSED" } ?: state.statuses.firstOrNull()) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text(s.manualEntry) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.student,
                        items = state.students,
                        selectedItem = student,
                        itemLabel = { "${it.universityId} - ${it.fullName}" },
                        onSelect = { student = it }
                    )
                    SimpleDropdownField(
                        label = s.status,
                        items = state.statuses,
                        selectedItem = status,
                        itemLabel = { if (s.isAr) it.labelAr else it.labelEn },
                        onSelect = { status = it }
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (s.isAr) "ملاحظة" else "Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (student != null && status != null) {
                        vm.recordManualAttendance(selectedLecture.id, student!!.id, status!!.code, note)
                        showManualDialog = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showSimulatorDialog) {
        val cardStudents = state.students.filter { !it.nfcUid.isNullOrBlank() }
        var uidInput by remember { mutableStateOf(cardStudents.firstOrNull()?.nfcUid ?: "04A1B2C3") }
        AlertDialog(
            onDismissRequest = { showSimulatorDialog = false },
            title = { Text(s.simulateNfc) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.student,
                        items = cardStudents,
                        selectedItem = cardStudents.find { it.nfcUid == uidInput },
                        itemLabel = { "${it.fullName} (${it.nfcUid})" },
                        onSelect = { uidInput = it.nfcUid ?: "" }
                    )
                    OutlinedTextField(value = uidInput, onValueChange = { uidInput = it }, label = { Text("NFC UID") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (uidInput.isNotBlank()) {
                        vm.onNfcTagScanned(uidInput)
                        showSimulatorDialog = false
                    }
                }) { Text(s.simulateNfc) }
            },
            dismissButton = { TextButton(onClick = { showSimulatorDialog = false }) { Text(s.cancel) } }
        )
    }
}
