package com.uniattend.nfc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniattend.nfc.data.entity.*
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.SimpleDropdownField
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import com.uniattend.nfc.util.DateTimeUtils

@Composable
fun AcademicStructureScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(s.collegesDepts, s.stagesGroups, s.instructorsMgmt, s.subjectsMgmt)

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = { Text(title) }
                )
            }
        }
        when (tabIndex) {
            0 -> CollegesDepartmentsTab(state, vm)
            1 -> StagesGroupsTab(state, vm)
            2 -> InstructorsTab(state, vm)
            3 -> SubjectsTab(state, vm)
        }
    }
}

@Composable
private fun CollegesDepartmentsTab(state: UniAttendUiState, vm: UniAttendViewModel) {
    val s = LocalAppStrings.current
    var showAddCollege by remember { mutableStateOf(false) }
    var showAddDept by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddCollege = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(s.college)
                }
                OutlinedButton(onClick = { showAddDept = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(s.department)
                }
            }
        }
        items(state.colleges, key = { "c_${it.id}" }) { col ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SkyContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(col.nameAr, fontWeight = FontWeight.Bold)
                        Text(col.nameEn, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    IconButton(onClick = { vm.deleteCollege(col) }) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = DangerRed)
                    }
                }
            }
        }
        items(state.departments, key = { "d_${it.id}" }) { dept ->
            val col = state.colleges.find { it.id == dept.collegeId }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dept.nameAr, fontWeight = FontWeight.SemiBold)
                        Text("${dept.nameEn} • ${col?.nameAr ?: ""}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    IconButton(onClick = { vm.deleteDepartment(dept) }) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted)
                    }
                }
            }
        }
    }

    if (showAddCollege) {
        var ar by remember { mutableStateOf("") }
        var en by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCollege = false },
            title = { Text(s.college) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("${s.college} (AR)") })
                    OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("${s.college} (EN)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (ar.isNotBlank()) {
                        vm.saveCollege(ar.trim(), en.trim().ifBlank { ar.trim() })
                        showAddCollege = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddCollege = false }) { Text(s.cancel) } }
        )
    }

    if (showAddDept) {
        var selectedCol by remember { mutableStateOf(state.colleges.firstOrNull()) }
        var ar by remember { mutableStateOf("") }
        var en by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDept = false },
            title = { Text(s.department) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.college,
                        items = state.colleges,
                        selectedItem = selectedCol,
                        itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                        onSelect = { selectedCol = it }
                    )
                    OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("${s.department} (AR)") })
                    OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("${s.department} (EN)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val colId = selectedCol?.id ?: 1L
                    if (ar.isNotBlank()) {
                        vm.saveDepartment(colId, ar.trim(), en.trim().ifBlank { ar.trim() })
                        showAddDept = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDept = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun StagesGroupsTab(state: UniAttendUiState, vm: UniAttendViewModel) {
    val s = LocalAppStrings.current
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("${s.add} ${s.stagesGroups}")
            }
        }
        if (state.stageGroups.isEmpty()) {
            item { EmptyPlaceholder(s.noData) }
        } else {
            items(state.stageGroups, key = { it.id }) { grp ->
                val dept = state.departments.find { it.id == grp.departmentId }
                val count = state.students.count {
                    it.departmentId == grp.departmentId &&
                        it.stageNumber == grp.stageNumber &&
                        it.groupName == grp.groupName
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${DateTimeUtils.stageLabel(grp.stageNumber, s.isAr)} - ${s.group} ${grp.groupName}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${if (s.isAr) dept?.nameAr ?: "" else dept?.nameEn ?: ""} • ${s.totalStudents}: $count / ${grp.maxCapacity}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        IconButton(onClick = { vm.deleteStageGroup(grp) }) {
                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var dept by remember { mutableStateOf(state.departments.firstOrNull()) }
        var stage by remember { mutableIntStateOf(1) }
        var groupName by remember { mutableStateOf("A") }
        var cap by remember { mutableStateOf("50") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.stagesGroups) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = s.department,
                        items = state.departments,
                        selectedItem = dept,
                        itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                        onSelect = { dept = it }
                    )
                    SimpleDropdownField(
                        label = s.stage,
                        items = listOf(1, 2, 3, 4),
                        selectedItem = stage,
                        itemLabel = { DateTimeUtils.stageLabel(it, s.isAr) },
                        onSelect = { stage = it }
                    )
                    OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text(s.group) })
                    OutlinedTextField(value = cap, onValueChange = { cap = it }, label = { Text(s.capacity) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val dId = dept?.id ?: 1L
                    if (groupName.isNotBlank()) {
                        vm.saveStageGroup(dId, stage, groupName.trim().uppercase(), cap.toIntOrNull() ?: 50)
                        showAdd = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun InstructorsTab(state: UniAttendUiState, vm: UniAttendViewModel) {
    val s = LocalAppStrings.current
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("${s.add} ${s.instructor}")
            }
        }
        items(state.instructors, key = { it.id }) { instr ->
            val dept = state.departments.find { it.id == instr.departmentId }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(instr.fullName, fontWeight = FontWeight.Bold)
                            StatusPill(
                                if (instr.role == "ADMIN") s.roleAdmin else s.roleInstructor,
                                if (instr.role == "ADMIN") NavyPrimary else TealSecondary
                            )
                        }
                        Text("${instr.email} • ${if (s.isAr) dept?.nameAr ?: "" else dept?.nameEn ?: ""}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    IconButton(onClick = { vm.deleteInstructor(instr) }) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("1234") }
        var role by remember { mutableStateOf("INSTRUCTOR") }
        var dept by remember { mutableStateOf(state.departments.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.instructor) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.fullName) })
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
                    OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("PIN") })
                    SimpleDropdownField(
                        label = s.department,
                        items = state.departments,
                        selectedItem = dept,
                        itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                        onSelect = { dept = it }
                    )
                    SimpleDropdownField(
                        label = "Role",
                        items = listOf("ADMIN", "INSTRUCTOR"),
                        selectedItem = role,
                        itemLabel = { if (it == "ADMIN") s.roleAdmin else s.roleInstructor },
                        onSelect = { role = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        vm.saveInstructor(name.trim(), email.trim(), pin.trim(), role, dept?.id ?: 1L)
                        showAdd = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun SubjectsTab(state: UniAttendUiState, vm: UniAttendViewModel) {
    val s = LocalAppStrings.current
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("${s.add} ${s.subject}")
            }
        }
        items(state.subjects, key = { it.id }) { subj ->
            val instr = state.instructors.find { it.id == subj.instructorId }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${subj.code} - ${if (s.isAr) subj.nameAr else subj.nameEn}", fontWeight = FontWeight.Bold)
                        Text(
                            "${DateTimeUtils.stageLabel(subj.stageNumber, s.isAr)} (${subj.groupName}) • ${instr?.fullName ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(onClick = { vm.deleteSubject(subj) }) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var code by remember { mutableStateOf("ME210") }
        var nameAr by remember { mutableStateOf("") }
        var nameEn by remember { mutableStateOf("") }
        var stage by remember { mutableIntStateOf(2) }
        var group by remember { mutableStateOf("A") }
        var dept by remember { mutableStateOf(state.departments.firstOrNull()) }
        var instr by remember { mutableStateOf(state.instructors.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.subject) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") })
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("${s.subject} (AR)") })
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("${s.subject} (EN)") })
                    SimpleDropdownField(
                        label = s.department,
                        items = state.departments,
                        selectedItem = dept,
                        itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                        onSelect = { dept = it }
                    )
                    SimpleDropdownField(
                        label = s.stage,
                        items = listOf(1, 2, 3, 4),
                        selectedItem = stage,
                        itemLabel = { DateTimeUtils.stageLabel(it, s.isAr) },
                        onSelect = { stage = it }
                    )
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text(s.group) })
                    SimpleDropdownField(
                        label = s.instructor,
                        items = state.instructors,
                        selectedItem = instr,
                        itemLabel = { it.fullName },
                        onSelect = { instr = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (nameAr.isNotBlank()) {
                        vm.saveSubject(
                            code.trim(),
                            nameAr.trim(),
                            nameEn.trim().ifBlank { nameAr.trim() },
                            dept?.id ?: 1L,
                            stage,
                            group.trim().uppercase().ifBlank { "A" },
                            instr?.id ?: 1L,
                            state.settings.maxAbsencePercent
                        )
                        showAdd = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } }
        )
    }
}
