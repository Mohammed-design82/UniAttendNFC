package com.uniattend.nfc.ui.viewmodel

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.uniattend.nfc.UniAttendApplication
import com.uniattend.nfc.data.entity.*
import com.uniattend.nfc.data.preferences.AppSettings
import com.uniattend.nfc.data.repository.NfcAttendanceResult
import com.uniattend.nfc.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class NfcScanMode {
    ATTENDANCE,
    VERIFY,
    ASSIGN_STUDENT
}

sealed class ScanBannerState {
    data object Idle : ScanBannerState()
    data class Recorded(
        val student: StudentEntity,
        val subjectName: String,
        val departmentName: String,
        val time: String,
        val statusLabel: String,
        val isLate: Boolean
    ) : ScanBannerState()
    data class Duplicate(val student: StudentEntity, val existingTime: String) : ScanBannerState()
    data class InactiveCard(val student: StudentEntity) : ScanBannerState()
    data class Unknown(val uid: String) : ScanBannerState()
    data class Assigned(val student: StudentEntity, val uid: String) : ScanBannerState()
    data class AssignConflict(val uid: String) : ScanBannerState()
    data class Verified(val uid: String, val student: StudentEntity?) : ScanBannerState()
    data object NoLecture : ScanBannerState()
}

data class UniAttendUiState(
    val settings: AppSettings = AppSettings(),
    val colleges: List<CollegeEntity> = emptyList(),
    val departments: List<DepartmentEntity> = emptyList(),
    val stageGroups: List<StageGroupEntity> = emptyList(),
    val instructors: List<InstructorEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val schedules: List<WeeklyScheduleEntity> = emptyList(),
    val lectures: List<LectureSessionEntity> = emptyList(),
    val statuses: List<AttendanceStatusEntity> = emptyList(),
    val records: List<AttendanceRecordEntity> = emptyList(),
    val cardLogs: List<CardLogEntity> = emptyList(),
    val announcements: List<AnnouncementEntity> = emptyList(),
    val selectedLectureId: Long? = null,
    val selectedStatusCode: String = "PRESENT",
    val autoDetectLate: Boolean = true,
    val nfcMode: NfcScanMode = NfcScanMode.ATTENDANCE,
    val assigningStudentId: Long? = null,
    val scanBanner: ScanBannerState = ScanBannerState.Idle,
    val toastMessage: String? = null
)

class UniAttendViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as UniAttendApplication
    private val repo = app.repository
    private val settingsMgr = app.settingsManager

    private val selectedLectureId = MutableStateFlow<Long?>(null)
    private val selectedStatusCode = MutableStateFlow("PRESENT")
    private val autoDetectLate = MutableStateFlow(true)
    private val nfcMode = MutableStateFlow(NfcScanMode.ATTENDANCE)
    private val assigningStudentId = MutableStateFlow<Long?>(null)
    private val scanBanner = MutableStateFlow<ScanBannerState>(ScanBannerState.Idle)
    private val toastMessage = MutableStateFlow<String?>(null)

    private val academicState = combine(
        repo.colleges,
        repo.departments,
        repo.stageGroups,
        repo.instructors,
        repo.subjects
    ) { colleges, depts, groups, instructors, subjects ->
        AcademicBundle(colleges, depts, groups, instructors, subjects)
    }

    private val opsState = combine(
        repo.students,
        repo.schedules,
        repo.lectures,
        repo.statuses,
        repo.attendanceRecords
    ) { students, schedules, lectures, statuses, records ->
        OpsBundle(students, schedules, lectures, statuses, records)
    }

    private val auxState = combine(
        repo.cardLogs,
        repo.announcements,
        settingsMgr.settingsFlow,
        selectedLectureId,
        selectedStatusCode
    ) { logs, announcements, settings, lectureId, statusCode ->
        AuxBundle(logs, announcements, settings, lectureId, statusCode)
    }

    private val interactionState = combine(
        autoDetectLate,
        nfcMode,
        assigningStudentId,
        scanBanner,
        toastMessage
    ) { autoLate, mode, assignId, banner, toast ->
        InteractionBundle(autoLate, mode, assignId, banner, toast)
    }

    val uiState: StateFlow<UniAttendUiState> = combine(
        academicState,
        opsState,
        auxState,
        interactionState
    ) { ac, ops, aux, inter ->
        val today = DateTimeUtils.todayIso()
        val defaultLec = aux.lectureId
            ?: ops.lectures.firstOrNull { it.lectureDate == today && it.status == "OPEN" }?.id
            ?: ops.lectures.firstOrNull()?.id

        UniAttendUiState(
            settings = aux.settings,
            colleges = ac.colleges,
            departments = ac.depts,
            stageGroups = ac.groups,
            instructors = ac.instructors,
            students = ops.students,
            subjects = ac.subjects,
            schedules = ops.schedules,
            lectures = ops.lectures,
            statuses = ops.statuses,
            records = ops.records,
            cardLogs = aux.logs,
            announcements = aux.announcements,
            selectedLectureId = defaultLec,
            selectedStatusCode = aux.statusCode,
            autoDetectLate = inter.autoLate,
            nfcMode = inter.mode,
            assigningStudentId = inter.assignId,
            scanBanner = inter.banner,
            toastMessage = inter.toast
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UniAttendUiState())

    init {
        viewModelScope.launch {
            settingsMgr.ensureDeviceIdInitialized()
            repo.ensureSeedDataAndTodaysLectures()
        }
    }

    fun clearToast() {
        toastMessage.value = null
    }

    fun selectLecture(lectureId: Long) {
        selectedLectureId.value = lectureId
        nfcMode.value = NfcScanMode.ATTENDANCE
        scanBanner.value = ScanBannerState.Idle
    }

    fun selectStatus(code: String) {
        selectedStatusCode.value = code
    }

    fun setAutoDetectLate(enabled: Boolean) {
        autoDetectLate.value = enabled
    }

    fun setNfcMode(mode: NfcScanMode, studentId: Long? = null) {
        nfcMode.value = mode
        assigningStudentId.value = studentId
        scanBanner.value = ScanBannerState.Idle
    }

    fun onNfcTagScanned(rawUid: String) {
        val state = uiState.value
        if (!state.settings.nfcReaderActive) return

        viewModelScope.launch {
            when (state.nfcMode) {
                NfcScanMode.ASSIGN_STUDENT -> {
                    val targetId = state.assigningStudentId ?: return@launch
                    val ok = repo.assignOrReplaceStudentCard(targetId, rawUid)
                    val stu = state.students.find { it.id == targetId }
                    if (ok && stu != null) {
                        triggerFeedback(state.settings, success = true)
                        scanBanner.value = ScanBannerState.Assigned(stu, rawUid.uppercase())
                        nfcMode.value = NfcScanMode.ATTENDANCE
                        assigningStudentId.value = null
                    } else {
                        triggerFeedback(state.settings, success = false)
                        scanBanner.value = ScanBannerState.AssignConflict(rawUid.uppercase())
                    }
                }
                NfcScanMode.VERIFY -> {
                    val stu = repo.verifyCard(rawUid)
                    triggerFeedback(state.settings, success = stu != null)
                    scanBanner.value = ScanBannerState.Verified(rawUid.uppercase(), stu)
                }
                NfcScanMode.ATTENDANCE -> {
                    val result = repo.recordNfcAttendance(
                        lectureId = state.selectedLectureId,
                        rawUid = rawUid,
                        selectedStatusCode = state.selectedStatusCode,
                        deviceId = state.settings.deviceId,
                        preventDuplicate = state.settings.preventDuplicateAttendance,
                        autoDetectLate = state.autoDetectLate
                    )
                    handleAttendanceResult(result, state)
                }
            }
        }
    }

    private fun handleAttendanceResult(result: NfcAttendanceResult, state: UniAttendUiState) {
        val isAr = state.settings.language == "ar"
        when (result) {
            is NfcAttendanceResult.Success -> {
                triggerFeedback(state.settings, success = true)
                val subj = state.subjects.find { it.id == result.lecture.subjectId }
                val dept = state.departments.find { it.id == result.student.departmentId }
                val stObj = state.statuses.find { it.code == result.statusCode }
                val subjName = if (isAr) subj?.nameAr ?: "" else subj?.nameEn ?: ""
                val deptName = if (isAr) dept?.nameAr ?: "" else dept?.nameEn ?: ""
                val stLabel = if (isAr) stObj?.labelAr ?: result.statusCode else stObj?.labelEn ?: result.statusCode
                scanBanner.value = ScanBannerState.Recorded(
                    student = result.student,
                    subjectName = subjName,
                    departmentName = deptName,
                    time = result.record.recordedTime,
                    statusLabel = stLabel,
                    isLate = result.statusCode == "LATE"
                )
            }
            is NfcAttendanceResult.DuplicateBlocked -> {
                triggerFeedback(state.settings, success = false)
                scanBanner.value = ScanBannerState.Duplicate(result.student, result.existingRecord.recordedTime)
            }
            is NfcAttendanceResult.CardInactive -> {
                triggerFeedback(state.settings, success = false)
                scanBanner.value = ScanBannerState.InactiveCard(result.student)
            }
            is NfcAttendanceResult.UnknownCard -> {
                triggerFeedback(state.settings, success = false)
                scanBanner.value = ScanBannerState.Unknown(result.uid)
            }
            is NfcAttendanceResult.NoActiveLecture -> {
                triggerFeedback(state.settings, success = false)
                scanBanner.value = ScanBannerState.NoLecture
            }
        }
    }

    private fun triggerFeedback(settings: AppSettings, success: Boolean) {
        if (settings.soundEnabled) {
            try {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                val tone = if (success) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK
                tg.startTone(tone, 180)
            } catch (_: Exception) { }
        }
        if (settings.vibrationEnabled) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = app.getSystemService(VibratorManager::class.java)
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    app.getSystemService(Vibrator::class.java)
                }
                val dur = if (success) 90L else 240L
                vibrator?.vibrate(VibrationEffect.createOneShot(dur, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (_: Exception) { }
        }
    }

    fun recordManualAttendance(lectureId: Long, studentId: Long, statusCode: String, note: String = "") {
        viewModelScope.launch {
            repo.recordManualAttendance(lectureId, studentId, statusCode, uiState.value.settings.deviceId, note)
            toastMessage.value = if (uiState.value.settings.language == "ar") "تم حفظ الحضور يدوياً" else "Manual record saved"
        }
    }

    // CRUD Operations
    fun saveCollege(nameAr: String, nameEn: String) = viewModelScope.launch {
        repo.insertCollege(CollegeEntity(nameAr = nameAr, nameEn = nameEn))
    }
    fun deleteCollege(item: CollegeEntity) = viewModelScope.launch { repo.deleteCollege(item) }

    fun saveDepartment(collegeId: Long, nameAr: String, nameEn: String) = viewModelScope.launch {
        repo.insertDepartment(DepartmentEntity(collegeId = collegeId, nameAr = nameAr, nameEn = nameEn))
    }
    fun deleteDepartment(item: DepartmentEntity) = viewModelScope.launch { repo.deleteDepartment(item) }

    fun saveStageGroup(departmentId: Long, stageNumber: Int, groupName: String, capacity: Int) = viewModelScope.launch {
        repo.insertStageGroup(StageGroupEntity(departmentId = departmentId, stageNumber = stageNumber, groupName = groupName, maxCapacity = capacity))
    }
    fun updateStageGroup(item: StageGroupEntity) = viewModelScope.launch { repo.updateStageGroup(item) }
    fun deleteStageGroup(item: StageGroupEntity) = viewModelScope.launch { repo.deleteStageGroup(item) }

    fun saveInstructor(name: String, email: String, pin: String, role: String, deptId: Long) = viewModelScope.launch {
        repo.insertInstructor(InstructorEntity(fullName = name, email = email, pinCode = pin, role = role, departmentId = deptId))
    }
    fun deleteInstructor(item: InstructorEntity) = viewModelScope.launch { repo.deleteInstructor(item) }

    fun saveStudent(student: StudentEntity) = viewModelScope.launch {
        repo.saveStudent(student)
    }
    fun deleteStudent(student: StudentEntity) = viewModelScope.launch { repo.deleteStudent(student) }
    fun markCardLost(studentId: Long) = viewModelScope.launch { repo.markCardLost(studentId) }

    fun saveSubject(code: String, nameAr: String, nameEn: String, deptId: Long, stage: Int, group: String, instrId: Long, maxAbs: Int) =
        viewModelScope.launch {
            repo.saveSubject(
                SubjectEntity(
                    code = code,
                    nameAr = nameAr,
                    nameEn = nameEn,
                    departmentId = deptId,
                    stageNumber = stage,
                    groupName = group,
                    instructorId = instrId,
                    maxAbsencePercent = maxAbs
                )
            )
        }
    fun deleteSubject(item: SubjectEntity) = viewModelScope.launch { repo.deleteSubject(item) }

    fun saveWeeklySchedule(schedule: WeeklyScheduleEntity) = viewModelScope.launch {
        repo.saveWeeklyScheduleAndSyncLectures(schedule)
    }
    fun deleteSchedule(item: WeeklyScheduleEntity) = viewModelScope.launch { repo.deleteSchedule(item) }

    fun createLecture(subject: SubjectEntity, date: String, start: String, end: String) = viewModelScope.launch {
        val id = repo.createAdHocLecture(
            LectureSessionEntity(
                subjectId = subject.id,
                instructorId = subject.instructorId,
                departmentId = subject.departmentId,
                stageNumber = subject.stageNumber,
                groupName = subject.groupName,
                lectureDate = date,
                startTime = start,
                endTime = end,
                lateGraceMinutes = uiState.value.settings.lateGraceMinutes,
                status = "OPEN"
            )
        )
        selectedLectureId.value = id
    }
    fun toggleLectureClosed(lecture: LectureSessionEntity) = viewModelScope.launch {
        val next = if (lecture.status == "OPEN") "CLOSED" else "OPEN"
        repo.updateLecture(lecture.copy(status = next))
    }
    fun deleteLecture(lecture: LectureSessionEntity) = viewModelScope.launch { repo.deleteLecture(lecture) }

    fun saveStatus(code: String, labelAr: String, labelEn: String, colorHex: String, countsAsPresent: Boolean) =
        viewModelScope.launch {
            repo.saveStatus(
                AttendanceStatusEntity(
                    code = code.uppercase().replace(" ", "_"),
                    labelAr = labelAr,
                    labelEn = labelEn,
                    colorHex = colorHex,
                    countsAsPresent = countsAsPresent,
                    isCustom = true,
                    sortOrder = 20
                )
            )
        }
    fun deleteStatus(item: AttendanceStatusEntity) = viewModelScope.launch { repo.deleteStatus(item) }

    fun addAnnouncement(title: String, body: String) = viewModelScope.launch {
        repo.saveAnnouncement(AnnouncementEntity(title = title, body = body, createdAtMillis = System.currentTimeMillis()))
    }
    fun deleteAnnouncement(item: AnnouncementEntity) = viewModelScope.launch { repo.deleteAnnouncement(item) }

    fun clearCardLogs() = viewModelScope.launch { repo.clearCardLogs() }

    // Settings
    fun setLanguage(lang: String) = viewModelScope.launch { settingsMgr.setLanguage(lang) }
    fun updateInstitution(ar: String, en: String) = viewModelScope.launch { settingsMgr.updateInstitution(ar, en) }
    fun setActiveInstructor(id: Long) = viewModelScope.launch { settingsMgr.setActiveInstructor(id) }
    fun updateTerminalSettings(
        sound: Boolean,
        vibrate: Boolean,
        preventDup: Boolean,
        nfcActive: Boolean,
        graceMin: Int,
        maxAbs: Int,
        syncUrl: String
    ) = viewModelScope.launch {
        settingsMgr.updateTerminalSettings(sound, vibrate, preventDup, nfcActive, graceMin, maxAbs, syncUrl)
        toastMessage.value = if (uiState.value.settings.language == "ar") "تم حفظ الإعدادات" else "Settings saved"
    }

    // Excel Import
    fun importStudentsFromUri(uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            val isAr = state.settings.language == "ar"
            val defaultCollege = state.colleges.firstOrNull()?.nameAr ?: state.settings.institutionNameAr
            val defaultDept = state.departments.firstOrNull()?.id ?: 1L
            val imported = withContext(Dispatchers.IO) {
                XlsxHelper.importStudentsFromUri(app, uri, defaultCollege, defaultDept)
            }
            val count = repo.importStudents(imported)
            toastMessage.value = if (isAr) "تم استيراد $count طالب بنجاح" else "Imported $count students"
        }
    }

    // Backup & Restore & Sync
    fun exportAndShareBackup() {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                BackupHelper.exportDatabaseBackup(app, app.database)
            }
            BackupHelper.shareFile(app, file, "application/octet-stream", "UniAttend Backup")
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val isAr = uiState.value.settings.language == "ar"
            val ok = withContext(Dispatchers.IO) {
                BackupHelper.restoreDatabaseBackup(app, uri)
            }
            toastMessage.value = if (ok) {
                if (isAr) "تمت الاستعادة بنجاح — أعد فتح التطبيق لتحديث البيانات" else "Restored successfully — please reopen app"
            } else {
                if (isAr) "تعذر استعادة ملف النسخة الاحتياطية" else "Failed to restore backup file"
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val count = repo.syncPendingRecords()
            val isAr = uiState.value.settings.language == "ar"
            toastMessage.value = if (isAr) "تمت مزامنة $count سجل" else "Synced $count records"
        }
    }

    // Report Export (9 modes supported)
    fun exportReport(mode: ReportExportMode, isPdf: Boolean, targetLectureId: Long? = null, targetStudentId: Long? = null, targetSubjectId: Long? = null, targetStage: Int? = null, targetGroup: String? = null) {
        viewModelScope.launch {
            val state = uiState.value
            val isAr = state.settings.language == "ar"
            val file: File = withContext(Dispatchers.IO) {
                buildReportFile(state, mode, isPdf, targetLectureId, targetStudentId, targetSubjectId, targetStage, targetGroup)
            }
            val mime = if (isPdf) "application/pdf" else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            BackupHelper.shareFile(app, file, mime, if (isAr) "تصدير التقرير" else "Export Report")
        }
    }

    private fun buildReportFile(
        state: UniAttendUiState,
        mode: ReportExportMode,
        isPdf: Boolean,
        lectureId: Long?,
        studentId: Long?,
        subjectId: Long?,
        stage: Int?,
        group: String?
    ): File {
        val isAr = state.settings.language == "ar"
        val instName = if (isAr) state.settings.institutionNameAr else state.settings.institutionNameEn
        val headers = if (isAr) {
            listOf("ت", "الرقم الجامعي", "اسم الطالب", "القسم", "المرحلة", "الشعبة", "وقت الحضور", "حالة الحضور")
        } else {
            listOf("#", "University ID", "Student Name", "Department", "Stage", "Group", "Time", "Status")
        }

        fun statusLabel(code: String): String {
            val st = state.statuses.find { it.code == code }
            return if (isAr) st?.labelAr ?: code else st?.labelEn ?: code
        }

        fun deptLabel(deptId: Long): String {
            val d = state.departments.find { it.id == deptId }
            return if (isAr) d?.nameAr ?: "" else d?.nameEn ?: ""
        }

        fun buildSheetForLecture(lec: LectureSessionEntity, filterType: ReportExportMode): ExcelSheetSpec {
            val subj = state.subjects.find { it.id == lec.subjectId }
            val instr = state.instructors.find { it.id == lec.instructorId }
            val cohortStudents = state.students.filter {
                it.departmentId == lec.departmentId &&
                    it.stageNumber == lec.stageNumber &&
                    it.groupName == lec.groupName
            }
            val lecRecords = state.records.filter { it.lectureId == lec.id }
                .associateBy { it.studentId }

            val rows = mutableListOf<List<String>>()
            var presentCount = 0
            var absentCount = 0

            cohortStudents.forEach { stu ->
                val rec = lecRecords[stu.id]
                val stCode = rec?.statusCode ?: "ABSENT"
                val countsPresent = state.statuses.find { it.code == stCode }?.countsAsPresent ?: false
                if (countsPresent) presentCount++ else absentCount++

                val include = when (filterType) {
                    ReportExportMode.LECTURE_PRESENT_ONLY -> countsPresent
                    ReportExportMode.LECTURE_ABSENT_ONLY -> !countsPresent
                    else -> true
                }
                if (include) {
                    rows.add(
                        listOf(
                            (rows.size + 1).toString(),
                            stu.universityId,
                            stu.fullName,
                            deptLabel(stu.departmentId),
                            DateTimeUtils.stageLabel(stu.stageNumber, isAr),
                            stu.groupName,
                            rec?.recordedTime ?: "-",
                            statusLabel(stCode)
                        )
                    )
                }
            }
            val total = cohortStudents.size.coerceAtLeast(1)
            val rate = ((presentCount * 100.0) / total).toInt()
            val subjTitle = if (isAr) subj?.nameAr ?: "" else subj?.nameEn ?: ""
            val meta = if (isAr) {
                listOf(
                    "المؤسسة" to instName,
                    "القسم العلمي" to deptLabel(lec.departmentId),
                    "المادة الدراسية" to subjTitle,
                    "التدريسي" to (instr?.fullName ?: ""),
                    "المرحلة والشعبة" to "${DateTimeUtils.stageLabel(lec.stageNumber, true)} - ${lec.groupName}",
                    "تاريخ ووقت المحاضرة" to "${lec.lectureDate} (${lec.startTime} - ${lec.endTime})",
                    "الإحصائيات" to "العدد الكلي: ${cohortStudents.size} | الحضور: $presentCount | الغياب: $absentCount | النسبة: $rate%"
                )
            } else {
                listOf(
                    "Institution" to instName,
                    "Department" to deptLabel(lec.departmentId),
                    "Subject" to subjTitle,
                    "Instructor" to (instr?.fullName ?: ""),
                    "Stage & Group" to "Stage ${lec.stageNumber} - ${lec.groupName}",
                    "Lecture Date/Time" to "${lec.lectureDate} (${lec.startTime} - ${lec.endTime})",
                    "Summary" to "Total: ${cohortStudents.size} | Present: $presentCount | Absent: $absentCount | Rate: $rate%"
                )
            }
            return ExcelSheetSpec(
                sheetName = "${subjTitle}_${lec.lectureDate}",
                metaLines = meta,
                headers = headers,
                rows = rows,
                isRtl = isAr
            )
        }

        val sheets: List<ExcelSheetSpec> = when (mode) {
            ReportExportMode.LECTURE_PRESENT_ONLY,
            ReportExportMode.LECTURE_ABSENT_ONLY,
            ReportExportMode.LECTURE_ALL -> {
                val lec = state.lectures.find { it.id == (lectureId ?: state.selectedLectureId) }
                    ?: state.lectures.firstOrNull()
                if (lec != null) listOf(buildSheetForLecture(lec, mode))
                else listOf(ExcelSheetSpec("Report", listOf("Info" to "No lectures"), headers, emptyList(), isAr))
            }
            ReportExportMode.FULL_DAY -> {
                val today = DateTimeUtils.todayIso()
                val dayLecs = state.lectures.filter { it.lectureDate == today }
                if (dayLecs.isNotEmpty()) dayLecs.map { buildSheetForLecture(it, ReportExportMode.LECTURE_ALL) }
                else listOf(ExcelSheetSpec("Today", listOf("Date" to today), headers, emptyList(), isAr))
            }
            ReportExportMode.WEEKLY -> {
                val weekStart = DateTimeUtils.weekStartIso()
                val weekLecs = state.lectures.filter { it.lectureDate >= weekStart }
                if (weekLecs.isNotEmpty()) weekLecs.map { buildSheetForLecture(it, ReportExportMode.LECTURE_ALL) }
                else listOf(ExcelSheetSpec("Weekly", listOf("From" to weekStart), headers, emptyList(), isAr))
            }
            ReportExportMode.MONTHLY -> {
                val monthStart = DateTimeUtils.monthStartIso()
                val monthLecs = state.lectures.filter { it.lectureDate >= monthStart }
                if (monthLecs.isNotEmpty()) monthLecs.map { buildSheetForLecture(it, ReportExportMode.LECTURE_ALL) }
                else listOf(ExcelSheetSpec("Monthly", listOf("From" to monthStart), headers, emptyList(), isAr))
            }
            ReportExportMode.SINGLE_STUDENT -> {
                val stu = state.students.find { it.id == studentId } ?: state.students.firstOrNull()
                val stuRecs = if (stu != null) state.records.filter { it.studentId == stu.id } else emptyList()
                val rows = stuRecs.mapIndexed { idx, r ->
                    val lec = state.lectures.find { it.id == r.lectureId }
                    val subj = state.subjects.find { it.id == lec?.subjectId }
                    listOf(
                        (idx + 1).toString(),
                        stu?.universityId ?: "",
                        stu?.fullName ?: "",
                        if (isAr) subj?.nameAr ?: "" else subj?.nameEn ?: "",
                        DateTimeUtils.stageLabel(stu?.stageNumber ?: 1, isAr),
                        stu?.groupName ?: "",
                        "${r.recordedDate} ${r.recordedTime}",
                        statusLabel(r.statusCode)
                    )
                }
                listOf(
                    ExcelSheetSpec(
                        sheetName = stu?.universityId ?: "Student",
                        metaLines = listOf(
                            (if (isAr) "المؤسسة" else "Institution") to instName,
                            (if (isAr) "الطالب" else "Student") to (stu?.fullName ?: ""),
                            (if (isAr) "الرقم الجامعي" else "ID") to (stu?.universityId ?: "")
                        ),
                        headers = headers,
                        rows = rows,
                        isRtl = isAr
                    )
                )
            }
            ReportExportMode.STAGE_GROUP -> {
                val targetSt = stage ?: 2
                val targetGrp = group ?: "A"
                val cohort = state.students.filter { it.stageNumber == targetSt && it.groupName == targetGrp }
                val rows = cohort.mapIndexed { idx, stu ->
                    val countPresent = state.records.count { it.studentId == stu.id && (state.statuses.find { s -> s.code == it.statusCode }?.countsAsPresent == true) }
                    listOf(
                        (idx + 1).toString(),
                        stu.universityId,
                        stu.fullName,
                        deptLabel(stu.departmentId),
                        DateTimeUtils.stageLabel(stu.stageNumber, isAr),
                        stu.groupName,
                        countPresent.toString(),
                        stu.academicStatus
                    )
                }
                listOf(
                    ExcelSheetSpec(
                        sheetName = "Stage${targetSt}_$targetGrp",
                        metaLines = listOf(
                            (if (isAr) "المؤسسة" else "Institution") to instName,
                            (if (isAr) "المرحلة والشعبة" else "Cohort") to "${DateTimeUtils.stageLabel(targetSt, isAr)} - $targetGrp"
                        ),
                        headers = headers,
                        rows = rows,
                        isRtl = isAr
                    )
                )
            }
            ReportExportMode.SUBJECT_SEMESTER -> {
                val subjLecs = state.lectures.filter { it.subjectId == subjectId }
                if (subjLecs.isNotEmpty()) subjLecs.map { buildSheetForLecture(it, ReportExportMode.LECTURE_ALL) }
                else listOf(ExcelSheetSpec("Semester", listOf("Institution" to instName), headers, emptyList(), isAr))
            }
        }

        val stamp = DateTimeUtils.todayIso() + "_" + DateTimeUtils.nowHm().replace(":", "")
        return if (isPdf) {
            val first = sheets.first()
            PdfReportHelper.generateAttendancePdf(
                context = app,
                fileName = "UniAttend_${mode.name}_$stamp.pdf",
                title = if (isAr) "تقرير الحضور الجامعي الذكي" else "Smart University Attendance Report",
                metaLines = first.metaLines,
                headers = first.headers,
                rows = first.rows,
                isRtl = isAr
            )
        } else {
            XlsxHelper.writeWorkbook(
                context = app,
                fileName = "UniAttend_${mode.name}_$stamp.xlsx",
                sheets = sheets
            )
        }
    }
}

enum class ReportExportMode {
    LECTURE_PRESENT_ONLY,
    LECTURE_ABSENT_ONLY,
    LECTURE_ALL,
    FULL_DAY,
    WEEKLY,
    MONTHLY,
    SINGLE_STUDENT,
    STAGE_GROUP,
    SUBJECT_SEMESTER
}

private data class AcademicBundle(
    val colleges: List<CollegeEntity>,
    val depts: List<DepartmentEntity>,
    val groups: List<StageGroupEntity>,
    val instructors: List<InstructorEntity>,
    val subjects: List<SubjectEntity>
)

private data class OpsBundle(
    val students: List<StudentEntity>,
    val schedules: List<WeeklyScheduleEntity>,
    val lectures: List<LectureSessionEntity>,
    val statuses: List<AttendanceStatusEntity>,
    val records: List<AttendanceRecordEntity>
)

private data class AuxBundle(
    val logs: List<CardLogEntity>,
    val announcements: List<AnnouncementEntity>,
    val settings: AppSettings,
    val lectureId: Long?,
    val statusCode: String
)

private data class InteractionBundle(
    val autoLate: Boolean,
    val mode: NfcScanMode,
    val assignId: Long?,
    val banner: ScanBannerState,
    val toast: String?
)
