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
import com.uniattend.nfc.ui.components.StatusPill
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.theme.*
import com.uniattend.nfc.ui.viewmodel.NfcScanMode
import com.uniattend.nfc.ui.viewmodel.ScanBannerState
import com.uniattend.nfc.ui.viewmodel.UniAttendUiState
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import com.uniattend.nfc.util.DateTimeUtils

@Composable
fun CardsVerifyScreen(
    state: UniAttendUiState,
    vm: UniAttendViewModel
) {
    val s = LocalAppStrings.current
    var uidTest by remember { mutableStateOf("04A1B2C3") }

    LaunchedEffect(Unit) {
        vm.setNfcMode(NfcScanMode.VERIFY)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = NavyPrimary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                    Text(s.verifyCardTitle, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                }
                Text(s.tapToVerify, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = uidTest,
                        onValueChange = { uidTest = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = androidx.compose.ui.graphics.Color.White,
                            unfocusedTextColor = androidx.compose.ui.graphics.Color.White,
                            focusedBorderColor = androidx.compose.ui.graphics.Color.White,
                            unfocusedBorderColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { if (uidTest.isNotBlank()) vm.onNfcTagScanned(uidTest) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealSecondary)
                    ) {
                        Text(s.simulateNfc)
                    }
                }
            }
        }

        if (state.scanBanner is ScanBannerState.Verified) {
            val v = state.scanBanner
            val stu = v.student
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (stu != null) SuccessGreen.copy(alpha = 0.12f) else DangerRed.copy(alpha = 0.12f)
                ),
                border = BorderStroke(1.dp, if (stu != null) SuccessGreen else DangerRed)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("UID: ${v.uid}", fontWeight = FontWeight.Bold)
                    if (stu != null) {
                        Text("${s.student}: ${stu.fullName}", fontWeight = FontWeight.Bold)
                        Text("${s.universityId}: ${stu.universityId} • ${DateTimeUtils.stageLabel(stu.stageNumber, s.isAr)} (${stu.groupName})")
                        Text("${s.status}: ${stu.cardStatus} / ${stu.academicStatus}")
                    } else {
                        Text(s.unknownCard, color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.cardLogs, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { vm.clearCardLogs() }) {
                Text(s.clearLogs, color = DangerRed)
            }
        }

        if (state.cardLogs.isEmpty()) {
            EmptyPlaceholder(s.noData)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.cardLogs, key = { it.id }) { log ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text("UID: ${log.nfcUid}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                Text(DateTimeUtils.formatMillis(log.timestampMillis), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            StatusPill(log.actionType, NavyPrimary)
                        }
                    }
                }
            }
        }
    }
}
