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
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.SimpleDropdownField
import com.uniattend.nfc.ui.components.StatMetricCard
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.ReportExportMode
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import com.uniattend.nfc.util.DateTimeUtils

@Composable
fun ReportsExportScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    var selectedLecture by remember { mutableStateOf(state.lectures.firstOrNull()) }
    var selectedStudent by remember { mutableStateOf(state.students.firstOrNull()) }
    var selectedSubject by remember { mutableStateOf(state.subjects.firstOrNull()) }
    var selectedStage by remember { mutableIntStateOf(2) }
    var selectedGroup by remember { mutableStateOf("A") }

    val totalLecturesCount = state.lectures.size.coerceAtLeast(1)
    val presentCodes = state.statuses.filter { it.countsAsPresent }.map { it.code }.toSet()

    // Calculate per-student attendance rate & absence alerts
    val studentStats = state.students.map { stu ->
        val cohortLecs = state.lectures.filter {
            it.departmentId == stu.departmentId &&
                it.stageNumber == stu.stageNumber &&
                it.groupName == stu.groupName
        }
        val denom = cohortLecs.size.coerceAtLeast(1)
        val presentCount = cohortLecs.count { lec ->
            state.records.any { it.lectureId == lec.id && it.studentId == stu.id && it.statusCode in presentCodes }
        }
        val absencePercent = (((denom - presentCount).coerceAtLeast(0)) * 100) / denom
        Triple(stu, presentCount to denom, absencePercent)
    }

    val exceeded = studentStats.filter { it.third > state.settings.maxAbsencePercent }
    val avgAttendanceRate = if (studentStats.isEmpty()) 0 else {
        studentStats.map { 100 - it.third }.average().toInt()
    }

    val exportOptions: List<Pair<ReportExportMode, String>> = if (s.isAr) {
        listOf(
            ReportExportMode.LECTURE_PRESENT_ONLY to "1. استخراج أسماء الحاضرين لمحاضرة واحدة",
            ReportExportMode.LECTURE_ABSENT_ONLY to "2. استخراج أسماء الغائبين لمحاضرة واحدة",
            ReportExportMode.LECTURE_ALL to "3. استخراج الحضور والغياب معاً للمحاضرة",
            ReportExportMode.FULL_DAY to "4. استخراج حضور يوم كامل",
            ReportExportMode.WEEKLY to "5. استخراج الحضور الأسبوعي",
            ReportExportMode.MONTHLY to "6. استخراج الحضور الشهري",
            ReportExportMode.SINGLE_STUDENT to "7. استخراج سجل طالب محدد",
            ReportExportMode.STAGE_GROUP to "8. استخراج تقرير مرحلة وشعبة كاملة",
            ReportExportMode.SUBJECT_SEMESTER to "9. تقرير مادة دراسية خلال الفصل (أوراق متعددة)"
        )
    } else {
        listOf(
            ReportExportMode.LECTURE_PRESENT_ONLY to "1. Lecture Present Students Only",
            ReportExportMode.LECTURE_ABSENT_ONLY to "2. Lecture Absent Students Only",
            ReportExportMode.LECTURE_ALL to "3. Lecture Present & Absent Combined",
            ReportExportMode.FULL_DAY to "4. Full Day Attendance",
            ReportExportMode.WEEKLY to "5. Weekly Attendance Report",
            ReportExportMode.MONTHLY to "6. Monthly Attendance Report",
            ReportExportMode.SINGLE_STUDENT to "7. Single Student Record",
            ReportExportMode.STAGE_GROUP to "8. Stage & Group Report",
            ReportExportMode.SUBJECT_SEMESTER to "9. Subject Semester Report (Multi-sheet)"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricCard(
                    title = s.attendanceRate,
                    value = "$avgAttendanceRate%",
                    icon = Icons.Default.PieChart,
                    tint = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = s.absenceExceeded,
                    value = exceeded.size.toString(),
                    icon = Icons.Default.Warning,
                    tint = DangerRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Report Target Filters
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.exportOptions, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    SimpleDropdownField(
                        label = s.selectLecture,
                        items = state.lectures,
                        selectedItem = selectedLecture,
                        itemLabel = { lec ->
                            val subj = state.subjects.find { it.id == lec.subjectId }
                            "${if (s.isAr) subj?.nameAr ?: "" else subj?.nameEn ?: ""} (${lec.lectureDate})"
                        },
                        onSelect = { selectedLecture = it }
                    )
                    SimpleDropdownField(
                        label = s.student,
                        items = state.students,
                        selectedItem = selectedStudent,
                        itemLabel = { "${it.universityId} - ${it.fullName}" },
                        onSelect = { selectedStudent = it }
                    )
                    SimpleDropdownField(
                        label = s.subject,
                        items = state.subjects,
                        selectedItem = selectedSubject,
                        itemLabel = { if (s.isAr) it.nameAr else it.nameEn },
                        onSelect = { selectedSubject = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimpleDropdownField(
                            label = s.stage,
                            items = listOf(1, 2, 3, 4),
                            selectedItem = selectedStage,
                            itemLabel = { DateTimeUtils.stageLabel(it, s.isAr) },
                            onSelect = { selectedStage = it },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = selectedGroup,
                            onValueChange = { selectedGroup = it.uppercase() },
                            label = { Text(s.group) },
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }
        }

        // 9 Export Buttons (Excel + PDF)
        items(exportOptions, key = { it.first.name }) { (mode, label) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.exportReport(
                                    mode = mode,
                                    isPdf = false,
                                    targetLectureId = selectedLecture?.id,
                                    targetStudentId = selectedStudent?.id,
                                    targetSubjectId = selectedSubject?.id,
                                    targetStage = selectedStage,
                                    targetGroup = selectedGroup
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Excel (.xlsx)")
                        }
                        OutlinedButton(
                            onClick = {
                                vm.exportReport(
                                    mode = mode,
                                    isPdf = true,
                                    targetLectureId = selectedLecture?.id,
                                    targetStudentId = selectedStudent?.id,
                                    targetSubjectId = selectedSubject?.id,
                                    targetStage = selectedStage,
                                    targetGroup = selectedGroup
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = DangerRed)
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }

        // Students Exceeding Absence Limit
        item {
            Text(
                text = "${s.absenceExceeded} (> ${state.settings.maxAbsencePercent}%)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (exceeded.isEmpty()) {
            item { EmptyPlaceholder(s.noData) }
        } else {
            items(exceeded, key = { "ex_${it.first.id}" }) { (stu, counts, absPct) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stu.fullName, fontWeight = FontWeight.Bold)
                            Text(
                                "${stu.universityId} • ${s.present}: ${counts.first}/${counts.second}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        StatusPill("${s.absent}: $absPct%", DangerRed)
                    }
                }
            }
        }
    }
}
