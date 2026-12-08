package com.uniattend.nfc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uniattend.nfc.ui.components.EmptyPlaceholder
import com.uniattend.nfc.ui.components.StatMetricCard
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.util.DateTimeUtils

data class QuickNavTile(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun DashboardScreen(
    state: UniAttendUiState,
    onStartAttendanceForLecture: (Long) -> Unit,
    onNavigate: (String) -> Unit,
    onAddAnnouncement: (String, String) -> Unit,
    onDeleteAnnouncement: (com.uniattend.nfc.data.entity.AnnouncementEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val today = DateTimeUtils.todayIso()
    val todayLectures = state.lectures.filter { it.lectureDate == today }
    val todayPresentCount = state.records.count { r ->
        r.recordedDate == today && (state.statuses.find { it.code == r.statusCode }?.countsAsPresent == true)
    }
    val pendingSync = state.records.count { it.syncStatus == "PENDING" }

    var showAnnouncementDialog by remember { mutableStateOf(false) }

    val quickTiles = listOf(
        QuickNavTile("nfc", s.nfcAttendance, Icons.Default.Nfc, NavyPrimary),
        QuickNavTile("students", s.studentsMgmt, Icons.Default.People, TealSecondary),
        QuickNavTile("academics", s.academicMgmt, Icons.Default.AccountBalance, Color(0xFF4F46E5)),
        QuickNavTile("schedule", s.weeklySchedule, Icons.Default.CalendarMonth, Color(0xFF0284C7)),
        QuickNavTile("lectures", s.lecturesMgmt, Icons.Default.Class, Color(0xFFD97706)),
        QuickNavTile("logs", s.attendanceLog, Icons.Default.FactCheck, SuccessGreen),
        QuickNavTile("reports", s.reportsExports, Icons.Default.Assessment, Color(0xFF7C3AED)),
        QuickNavTile("cards", s.cardsVerify, Icons.Default.CreditCard, Color(0xFF0D9488)),
        QuickNavTile("backup", s.backupSync, Icons.Default.CloudSync, Color(0xFF334155)),
        QuickNavTile("settings", s.settingsLang, Icons.Default.Settings, Color(0xFF475569))
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Identity Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (s.isAr) s.settings.institutionNameAr else s.settings.institutionNameEn,
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${s.appTitleAr} | ${s.appTitleEn}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${DateTimeUtils.dayName(DateTimeUtils.todayDayOfWeek(), s.isAr)} • $today",
                        color = Color(0xFFBAE6FD),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMetricCard(
                    title = s.totalStudents,
                    value = state.students.size.toString(),
                    icon = Icons.Default.Groups,
                    tint = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = s.presentToday,
                    value = todayPresentCount.toString(),
                    icon = Icons.Default.HowToReg,
                    tint = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMetricCard(
                    title = s.todayLectures,
                    value = todayLectures.size.toString(),
                    icon = Icons.Default.MenuBook,
                    tint = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = s.pendingSync,
                    value = pendingSync.toString(),
                    icon = Icons.Default.Sync,
                    tint = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Today's Lectures Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.todayLectures,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onNavigate("lectures") }) {
                    Text(s.all)
                }
            }
        }

        if (todayLectures.isEmpty()) {
            item { EmptyPlaceholder(s.noData) }
        } else {
            items(todayLectures, key = { it.id }) { lec ->
                val subj = state.subjects.find { it.id == lec.subjectId }
                val instr = state.instructors.find { it.id == lec.instructorId }
                val lecPresent = state.records.count { it.lectureId == lec.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (s.isAr) subj?.nameAr ?: "" else subj?.nameEn ?: "",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${lec.startTime}–${lec.endTime} • ${DateTimeUtils.stageLabel(lec.stageNumber, s.isAr)} (${lec.groupName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                text = "${instr?.fullName ?: ""} • ${s.present}: $lecPresent",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onStartAttendanceForLecture(lec.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Nfc, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.startAttendance, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Quick Module Grid (2 columns)
        item {
            Text(
                text = if (s.isAr) "الوحدات والأقسام" else "Modules",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        val chunked = quickTiles.chunked(2)
        items(chunked) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { tile ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(tile.route) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tile.color.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(tile.icon, contentDescription = null, tint = tile.color, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // Announcements
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.announcements,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { showAnnouncementDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addAnnouncement)
                }
            }
        }

        items(state.announcements, key = { it.id }) { ann ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SkyContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(DateTimeUtils.formatMillis(ann.createdAtMillis), NavyPrimary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(ann.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(ann.body, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteAnnouncement(ann) }) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text(s.addAnnouncement) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (s.isAr) "العنوان" else "Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(if (s.isAr) "التفاصيل" else "Details") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddAnnouncement(title.trim(), body.trim())
                        showAnnouncementDialog = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) { Text(s.cancel) }
            }
        )
    }
}
