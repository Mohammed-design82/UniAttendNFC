package com.uniattend.nfc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.components.parseHexColor
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.SlateBorder
import com.uniattend.nfc.ui.theme.SuccessGreen
import com.uniattend.nfc.ui.theme.TextMuted
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState

@Composable
fun AttendanceLogScreen(state: UniAttendUiState) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<String?>(null) }

    val filtered = state.records.filter { rec ->
        val stu = state.students.find { it.id == rec.studentId }
        val lec = state.lectures.find { it.id == rec.lectureId }
        val subj = state.subjects.find { it.id == lec?.subjectId }
        val matchesQuery = query.isBlank() ||
            (stu?.fullName?.contains(query, ignoreCase = true) == true) ||
            (stu?.universityId?.contains(query, ignoreCase = true) == true) ||
            (subj?.nameAr?.contains(query, ignoreCase = true) == true) ||
            (subj?.nameEn?.contains(query, ignoreCase = true) == true) ||
            rec.recordedDate.contains(query)
        val matchesStatus = statusFilter == null || rec.statusCode == statusFilter
        matchesQuery && matchesStatus
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text(s.search) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text(s.all) }
                )
            }
            items(state.statuses, key = { it.id }) { st ->
                FilterChip(
                    selected = statusFilter == st.code,
                    onClick = { statusFilter = if (statusFilter == st.code) null else st.code },
                    label = { Text(if (s.isAr) st.labelAr else st.labelEn) }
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
                items(filtered, key = { it.id }) { rec ->
                    val stu = state.students.find { it.id == rec.studentId }
                    val lec = state.lectures.find { it.id == rec.lectureId }
                    val subj = state.subjects.find { it.id == lec?.subjectId }
                    val st = state.statuses.find { it.code == rec.statusCode }
                    val color = parseHexColor(st?.colorHex ?: "#1B8A5A", SuccessGreen)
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
                                    "${if (s.isAr) subj?.nameAr ?: "" else subj?.nameEn ?: ""} • ${rec.recordedDate} ${rec.recordedTime}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                                Text(
                                    "${rec.entryMethod} • ${rec.deviceId} • ${rec.syncStatus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            StatusPill(
                                label = if (s.isAr) st?.labelAr ?: rec.statusCode else st?.labelEn ?: rec.statusCode,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}
