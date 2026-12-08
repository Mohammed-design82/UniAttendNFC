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
import com.uniattend.nfc.data.entity.StudentEntity
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.SimpleDropdownField
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.NfcScanMode
import com.uniattend.nfc.ui.viewmodel.ScanBannerState
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import com.uniattend.nfc.util.DateTimeUtils

@Composable
fun StudentsScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var stageFilter by remember { mutableStateOf<Int?>(null) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showAddEdit by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.importStudentsFromUri(uri)
    }

    val filtered = state.students.filter { stu ->
        val matchesQuery = search.isBlank() ||
            stu.fullName.contains(search, ignoreCase = true) ||
            stu.universityId.contains(search, ignoreCase = true) ||
            (stu.nfcUid?.contains(search, ignoreCase = true) == true)
        val matchesStage = stageFilter == null || stu.stageNumber == stageFilter
        matchesQuery && matchesStage
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active NFC assignment banner
        if (state.nfcMode == NfcScanMode.ASSIGN_STUDENT) {
            val target = state.students.find { it.id == state.assigningStudentId }
            Card(
                colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, WarningAmber)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.tapToAssign, fontWeight = FontWeight.Bold, color = WarningAmber)
                        Text(target?.fullName ?: "", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { vm.setNfcMode(NfcScanMode.ATTENDANCE) }) {
                        Text(s.cancel)
                    }
                }
            }
        }

        if (state.scanBanner is ScanBannerState.Assigned) {
            val b = state.scanBanner
            Card(
                colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, SuccessGreen)
            ) {
                Text(
                    text = "${b.student.fullName} -> ${b.uid}",
                    modifier = Modifier.padding(12.dp),
                    color = SuccessGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (state.scanBanner is ScanBannerState.AssignConflict) {
            val b = state.scanBanner
            Card(
                colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, DangerRed)
            ) {
                Text(
                    text = if (s.isAr) "البطاقة ${b.uid} مرتبطة بطالب آخر مسبقاً" else "Card ${b.uid} already linked to another student",
                    modifier = Modifier.padding(12.dp),
                    color = DangerRed
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    editingStudent = null
                    showAddEdit = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("${s.add} ${s.student}")
            }
            OutlinedButton(
                onClick = {
                    importLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "text/csv",
                            "text/comma-separated-values",
                            "*/*"
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.importExcel)
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text(s.search) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Stage filter chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = stageFilter == null,
                onClick = { stageFilter = null },
                label = { Text(s.all) }
            )
            listOf(1, 2, 3, 4).forEach { st ->
                FilterChip(
                    selected = stageFilter == st,
                    onClick = { stageFilter = if (stageFilter == st) null else st },
                    label = { Text(DateTimeUtils.stageLabel(st, s.isAr)) }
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
                items(filtered, key = { it.id }) { stu ->
                    val dept = state.departments.find { it.id == stu.departmentId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stu.fullName, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${s.universityId}: ${stu.universityId} • ${if (s.isAr) dept?.nameAr ?: "" else dept?.nameEn ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    Text(
                                        "${DateTimeUtils.stageLabel(stu.stageNumber, s.isAr)} • ${s.group} ${stu.groupName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                StatusPill(
                                    label = if (!stu.nfcUid.isNullOrBlank()) "NFC: ${stu.nfcUid}" else (if (s.isAr) "بدون بطاقة" else "No Card"),
                                    color = if (stu.cardStatus == "LOST") DangerRed else if (!stu.nfcUid.isNullOrBlank()) SuccessGreen else WarningAmber
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { vm.setNfcMode(NfcScanMode.ASSIGN_STUDENT, stu.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Nfc, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (stu.nfcUid.isNullOrBlank()) s.assignCard else s.replaceCard,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (!stu.nfcUid.isNullOrBlank() && stu.cardStatus == "ACTIVE") {
                                    OutlinedButton(
                                        onClick = { vm.markCardLost(stu.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(s.markLost, style = MaterialTheme.typography.labelSmall, color = DangerRed)
                                    }
                                }
                                IconButton(onClick = {
                                    editingStudent = stu
                                    showAddEdit = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = s.edit, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { vm.deleteStudent(stu) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEdit) {
        StudentDialog(
            initial = editingStudent,
            state = state,
            onDismiss = { showAddEdit = false },
            onSave = {
                vm.saveStudent(it)
                showAddEdit = false
            }
        )
    }
}

@Composable
private fun StudentDialog(
    initial: StudentEntity?,
    state: UniAttendUiState,
    onDismiss: () -> Unit,
    onSave: (StudentEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var univId by remember { mutableStateOf(initial?.universityId ?: "") }
    var name by remember { mutableStateOf(initial?.fullName ?: "") }
    var college by remember { mutableStateOf(initial?.collegeName ?: (state.colleges.firstOrNull()?.nameAr ?: "")) }
    var dept by remember { mutableStateOf(state.departments.find { it.id == initial?.departmentId } ?: state.departments.firstOrNull()) }
    var stage by remember { mutableIntStateOf(initial?.stageNumber ?: 2) }
    var group by remember { mutableStateOf(initial?.groupName ?: "A") }
    var nfcUid by remember { mutableStateOf(initial?.nfcUid ?: "") }
    var academicStatus by remember { mutableStateOf(initial?.academicStatus ?: "ACTIVE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "${s.add} ${s.student}" else "${s.edit} ${s.student}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = univId, onValueChange = { univId = it }, label = { Text(s.universityId) })
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.fullName) })
                OutlinedTextField(value = college, onValueChange = { college = it }, label = { Text(s.college) })
                SimpleDropdownField(
                    label = s.department,
                    items = state.departments,
                    selectedItem = dept,
                    itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                    onSelect = { dept = it }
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
                    OutlinedTextField(
                        value = group,
                        onValueChange = { group = it },
                        label = { Text(s.group) },
                        modifier = Modifier.weight(0.7f)
                    )
                }
                OutlinedTextField(
                    value = nfcUid,
                    onValueChange = { nfcUid = it },
                    label = { Text("${s.nfcCard} UID") }
                )
                SimpleDropdownField(
                    label = s.academicStatus,
                    items = listOf("ACTIVE", "DEFERRED"),
                    selectedItem = academicStatus,
                    itemLabel = { if (it == "ACTIVE") s.active else s.deferred },
                    onSelect = { academicStatus = it }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (univId.isNotBlank() && name.isNotBlank()) {
                    onSave(
                        StudentEntity(
                            id = initial?.id ?: 0L,
                            universityId = univId.trim(),
                            fullName = name.trim(),
                            collegeName = college.trim(),
                            departmentId = dept?.id ?: 1L,
                            stageNumber = stage,
                            groupName = group.trim().uppercase().ifBlank { "A" },
                            nfcUid = nfcUid.trim().uppercase().ifBlank { null },
                            academicStatus = academicStatus,
                            cardStatus = initial?.cardStatus ?: "ACTIVE"
                        )
                    )
                }
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
