package com.uniattend.nfc.data.repository

import com.uniattend.nfc.data.db.UniAttendDatabase
import com.uniattend.nfc.data.entity.*
import com.uniattend.nfc.util.DateTimeUtils
import kotlinx.coroutines.flow.Flow

sealed class NfcAttendanceResult {
    data class Success(
        val student: StudentEntity,
        val record: AttendanceRecordEntity,
        val lecture: LectureSessionEntity,
        val statusCode: String
    ) : NfcAttendanceResult()

    data class DuplicateBlocked(
        val student: StudentEntity,
        val existingRecord: AttendanceRecordEntity
    ) : NfcAttendanceResult()

    data class CardInactive(
        val student: StudentEntity
    ) : NfcAttendanceResult()

    data class UnknownCard(
        val uid: String
    ) : NfcAttendanceResult()

    data class NoActiveLecture(
        val uid: String
    ) : NfcAttendanceResult()
}

class UniAttendRepository(private val db: UniAttendDatabase) {

    val colleges: Flow<List<CollegeEntity>> = db.collegeDao().observeAll()
    val departments: Flow<List<DepartmentEntity>> = db.departmentDao().observeAll()
    val stageGroups: Flow<List<StageGroupEntity>> = db.stageGroupDao().observeAll()
    val instructors: Flow<List<InstructorEntity>> = db.instructorDao().observeAll()
    val students: Flow<List<StudentEntity>> = db.studentDao().observeAll()
    val subjects: Flow<List<SubjectEntity>> = db.subjectDao().observeAll()
    val schedules: Flow<List<WeeklyScheduleEntity>> = db.weeklyScheduleDao().observeAll()
    val lectures: Flow<List<LectureSessionEntity>> = db.lectureDao().observeAll()
    val statuses: Flow<List<AttendanceStatusEntity>> = db.attendanceStatusDao().observeAll()
    val attendanceRecords: Flow<List<AttendanceRecordEntity>> = db.attendanceRecordDao().observeAll()
    val cardLogs: Flow<List<CardLogEntity>> = db.cardLogDao().observeRecent()
    val announcements: Flow<List<AnnouncementEntity>> = db.announcementDao().observeAll()

    suspend fun ensureSeedDataAndTodaysLectures() {
        if (db.collegeDao().count() == 0) {
            seedInitialUniversityData()
        }
        generateLecturesForDate(DateTimeUtils.todayIso())
    }

    private suspend fun seedInitialUniversityData() {
        val collegeId = db.collegeDao().insert(
            CollegeEntity(
                nameAr = "الكلية التقنية الهندسية",
                nameEn = "Engineering Technical College"
            )
        )
        val mechDeptId = db.departmentDao().insert(
            DepartmentEntity(
                collegeId = collegeId,
                nameAr = "هندسة التقنيات الميكانيكية",
                nameEn = "Mechanical Engineering Technologies"
            )
        )
        val prodDeptId = db.departmentDao().insert(
            DepartmentEntity(
                collegeId = collegeId,
                nameAr = "قسم الإنتاج والمعادن",
                nameEn = "Production & Metallurgy"
            )
        )

        for (stage in 1..4) {
            for (group in listOf("A", "B")) {
                db.stageGroupDao().insert(
                    StageGroupEntity(
                        departmentId = mechDeptId,
                        stageNumber = stage,
                        groupName = group,
                        maxCapacity = 50
                    )
                )
            }
        }
        db.stageGroupDao().insert(
            StageGroupEntity(departmentId = prodDeptId, stageNumber = 2, groupName = "A", maxCapacity = 45)
        )

        val drMohammed = db.instructorDao().insert(
            InstructorEntity(
                fullName = "د. محمد علي",
                email = "mohammed@uni.edu.iq",
                pinCode = "1234",
                role = "ADMIN",
                departmentId = mechDeptId
            )
        )
        val drAhmed = db.instructorDao().insert(
            InstructorEntity(
                fullName = "د. أحمد حسن",
                email = "ahmed@uni.edu.iq",
                pinCode = "2222",
                role = "INSTRUCTOR",
                departmentId = mechDeptId
            )
        )
        val drAli = db.instructorDao().insert(
            InstructorEntity(
                fullName = "د. علي كريم",
                email = "ali@uni.edu.iq",
                pinCode = "3333",
                role = "INSTRUCTOR",
                departmentId = mechDeptId
            )
        )

        val subjMaterials = db.subjectDao().insert(
            SubjectEntity(
                code = "ME201",
                nameAr = "مقاومة المواد",
                nameEn = "Strength of Materials",
                departmentId = mechDeptId,
                stageNumber = 2,
                groupName = "A",
                instructorId = drMohammed
            )
        )
        val subjMfg = db.subjectDao().insert(
            SubjectEntity(
                code = "ME204",
                nameAr = "تكنولوجيا التصنيع",
                nameEn = "Manufacturing Technology",
                departmentId = mechDeptId,
                stageNumber = 2,
                groupName = "B",
                instructorId = drAhmed
            )
        )
        val subjStatics = db.subjectDao().insert(
            SubjectEntity(
                code = "ME101",
                nameAr = "ميكانيك هندسي",
                nameEn = "Engineering Mechanics",
                departmentId = mechDeptId,
                stageNumber = 1,
                groupName = "A",
                instructorId = drAli
            )
        )
        val subjMachineDesign = db.subjectDao().insert(
            SubjectEntity(
                code = "ME302",
                nameAr = "تصميم المكائن",
                nameEn = "Machine Design",
                departmentId = mechDeptId,
                stageNumber = 3,
                groupName = "A",
                instructorId = drMohammed
            )
        )

        val defaultStatuses = listOf(
            AttendanceStatusEntity(code = "PRESENT", labelAr = "حاضر", labelEn = "Present", colorHex = "#1B8A5A", countsAsPresent = true, sortOrder = 1),
            AttendanceStatusEntity(code = "LATE", labelAr = "متأخر", labelEn = "Late", colorHex = "#D97706", countsAsPresent = true, sortOrder = 2),
            AttendanceStatusEntity(code = "ABSENT", labelAr = "غائب", labelEn = "Absent", colorHex = "#DC2626", countsAsPresent = false, sortOrder = 3),
            AttendanceStatusEntity(code = "CHECK_OUT", labelAr = "انصراف", labelEn = "Check-Out", colorHex = "#0284C7", countsAsPresent = true, sortOrder = 4),
            AttendanceStatusEntity(code = "TEMP_OUT", labelAr = "خروج مؤقت", labelEn = "Temp Out", colorHex = "#7C3AED", countsAsPresent = true, sortOrder = 5),
            AttendanceStatusEntity(code = "RETURN", labelAr = "عودة", labelEn = "Return", colorHex = "#0D9488", countsAsPresent = true, sortOrder = 6),
            AttendanceStatusEntity(code = "EXCUSED", labelAr = "إجازة بعذر", labelEn = "Excused", colorHex = "#4B5563", countsAsPresent = true, sortOrder = 7)
        )
        defaultStatuses.forEach { db.attendanceStatusDao().insert(it) }

        val schedules = listOf(
            WeeklyScheduleEntity(departmentId = mechDeptId, subjectId = subjMaterials, instructorId = drMohammed, stageNumber = 2, groupName = "A", dayOfWeek = 1, startTime = "08:30", endTime = "10:30", roomName = "قاعة 101"),
            WeeklyScheduleEntity(departmentId = mechDeptId, subjectId = subjMfg, instructorId = drAhmed, stageNumber = 2, groupName = "B", dayOfWeek = 1, startTime = "10:30", endTime = "12:30", roomName = "قاعة 102"),
            WeeklyScheduleEntity(departmentId = mechDeptId, subjectId = subjStatics, instructorId = drAli, stageNumber = 1, groupName = "A", dayOfWeek = 2, startTime = "08:30", endTime = "10:30", roomName = "قاعة 201"),
            WeeklyScheduleEntity(departmentId = mechDeptId, subjectId = subjMachineDesign, instructorId = drMohammed, stageNumber = 3, groupName = "A", dayOfWeek = 3, startTime = "10:30", endTime = "12:30", roomName = "قاعة 301"),
            WeeklyScheduleEntity(departmentId = mechDeptId, subjectId = subjMaterials, instructorId = drMohammed, stageNumber = 2, groupName = "A", dayOfWeek = DateTimeUtils.todayDayOfWeek(), startTime = "08:30", endTime = "10:30", roomName = "قاعة 101")
        )
        schedules.forEach { db.weeklyScheduleDao().insert(it) }

        val sampleStudents = listOf(
            StudentEntity(universityId = "2026001", fullName = "أحمد محمد علي", collegeName = "الكلية التقنية الهندسية", departmentId = mechDeptId, stageNumber = 2, groupName = "A", nfcUid = "04A1B2C3", academicStatus = "ACTIVE", cardStatus = "ACTIVE"),
            StudentEntity(universityId = "2026002", fullName = "علي حسن كريم", collegeName = "الكلية التقنية الهندسية", departmentId = mechDeptId, stageNumber = 2, groupName = "A", nfcUid = "04D4E5F6", academicStatus = "ACTIVE", cardStatus = "ACTIVE"),
            StudentEntity(universityId = "2026003", fullName = "محمد حسين جاسم", collegeName = "الكلية التقنية الهندسية", departmentId = mechDeptId, stageNumber = 2, groupName = "A", nfcUid = "04789ABC", academicStatus = "ACTIVE", cardStatus = "ACTIVE"),
            StudentEntity(universityId = "2026004", fullName = "زينب عباس هادي", collegeName = "الكلية التقنية الهندسية", departmentId = mechDeptId, stageNumber = 2, groupName = "A", nfcUid = null, academicStatus = "ACTIVE", cardStatus = "ACTIVE"),
            StudentEntity(universityId = "2026005", fullName = "فاطمة كاظم ناصر", collegeName = "الكلية التقنية الهندسية", departmentId = mechDeptId, stageNumber = 2, groupName = "B", nfcUid = "04112233", academicStatus = "ACTIVE", cardStatus = "ACTIVE"),
            StudentEntity(universityId = "2026006", fullName = "مصطفى سعدون طالب", collegeName = "الكلية التقنية الهندسية", departmentId = mechDeptId, stageNumber = 1, groupName = "A", nfcUid = "04445566", academicStatus = "ACTIVE", cardStatus = "ACTIVE")
        )
        db.studentDao().insertAllIgnore(sampleStudents)

        db.announcementDao().insert(
            AnnouncementEntity(
                title = "بدء الفصل الدراسي الأول",
                body = "يرجى من جميع الطلبة إبراز البطاقة الجامعية NFC عند بوابة القاعة قبل بدء المحاضرة.",
                departmentId = mechDeptId,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun generateLecturesForDate(isoDate: String) {
        val dow = DateTimeUtils.dayOfWeekFromIso(isoDate)
        val daySchedules = db.weeklyScheduleDao().getActiveByDay(dow)
        for (sched in daySchedules) {
            val existing = db.lectureDao().findByScheduleAndDate(sched.id, isoDate)
            if (existing == null) {
                db.lectureDao().insert(
                    LectureSessionEntity(
                        scheduleId = sched.id,
                        subjectId = sched.subjectId,
                        instructorId = sched.instructorId,
                        departmentId = sched.departmentId,
                        stageNumber = sched.stageNumber,
                        groupName = sched.groupName,
                        lectureDate = isoDate,
                        startTime = sched.startTime,
                        endTime = sched.endTime,
                        status = "OPEN"
                    )
                )
            }
        }
    }

    /**
     * Save or update weekly schedule and automatically update future/today open lectures
     * without disturbing existing attendance records.
     */
    suspend fun saveWeeklyScheduleAndSyncLectures(schedule: WeeklyScheduleEntity): Long {
        val savedId = if (schedule.id == 0L) {
            db.weeklyScheduleDao().insert(schedule)
        } else {
            db.weeklyScheduleDao().update(schedule)
            schedule.id
        }
        val today = DateTimeUtils.todayIso()
        val upcoming = db.lectureDao().findUpcomingOpenBySchedule(savedId, today)
        for (lec in upcoming) {
            db.lectureDao().update(
                lec.copy(
                    subjectId = schedule.subjectId,
                    instructorId = schedule.instructorId,
                    departmentId = schedule.departmentId,
                    stageNumber = schedule.stageNumber,
                    groupName = schedule.groupName,
                    startTime = schedule.startTime,
                    endTime = schedule.endTime
                )
            )
        }
        if (schedule.isActive && schedule.dayOfWeek == DateTimeUtils.todayDayOfWeek()) {
            generateLecturesForDate(today)
        }
        return savedId
    }

    suspend fun recordNfcAttendance(
        lectureId: Long?,
        rawUid: String,
        selectedStatusCode: String,
        deviceId: String,
        preventDuplicate: Boolean,
        autoDetectLate: Boolean
    ): NfcAttendanceResult {
        val uid = rawUid.trim().uppercase()
        if (lectureId == null) {
            db.cardLogDao().insert(
                CardLogEntity(
                    nfcUid = uid,
                    actionType = "SCAN_ATTEND",
                    details = "No lecture selected",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return NfcAttendanceResult.NoActiveLecture(uid)
        }
        val lecture = db.lectureDao().findById(lectureId) ?: return NfcAttendanceResult.NoActiveLecture(uid)
        val student = db.studentDao().findByNfcUid(uid)
        if (student == null) {
            db.cardLogDao().insert(
                CardLogEntity(
                    nfcUid = uid,
                    actionType = "UNKNOWN_CARD",
                    details = "Unregistered card scanned for lecture #$lectureId",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return NfcAttendanceResult.UnknownCard(uid)
        }
        if (student.cardStatus != "ACTIVE") {
            db.cardLogDao().insert(
                CardLogEntity(
                    nfcUid = uid,
                    studentId = student.id,
                    actionType = "SCAN_ATTEND",
                    details = "Card status ${student.cardStatus}",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return NfcAttendanceResult.CardInactive(student)
        }

        val existing = db.attendanceRecordDao().findLatestForLectureStudent(lectureId, student.id)
        if (preventDuplicate && existing != null && selectedStatusCode in listOf("PRESENT", "LATE")) {
            db.cardLogDao().insert(
                CardLogEntity(
                    nfcUid = uid,
                    studentId = student.id,
                    actionType = "DUPLICATE_BLOCKED",
                    details = "Duplicate scan blocked in lecture #$lectureId",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return NfcAttendanceResult.DuplicateBlocked(student, existing)
        }

        val finalStatus = if (autoDetectLate && selectedStatusCode == "PRESENT" &&
            DateTimeUtils.isLate(lecture.startTime, lecture.lateGraceMinutes)
        ) {
            "LATE"
        } else {
            selectedStatusCode
        }

        val now = System.currentTimeMillis()
        val record = AttendanceRecordEntity(
            lectureId = lectureId,
            studentId = student.id,
            statusCode = finalStatus,
            recordedAtMillis = now,
            recordedDate = DateTimeUtils.todayIso(),
            recordedTime = DateTimeUtils.nowHm(),
            nfcUidUsed = uid,
            deviceId = deviceId,
            entryMethod = "NFC",
            syncStatus = "PENDING"
        )
        val newId = db.attendanceRecordDao().insert(record)
        db.cardLogDao().insert(
            CardLogEntity(
                nfcUid = uid,
                studentId = student.id,
                actionType = "SCAN_ATTEND",
                details = "Status=$finalStatus, Lecture=#$lectureId, Device=$deviceId",
                timestampMillis = now
            )
        )
        return NfcAttendanceResult.Success(
            student = student,
            record = record.copy(id = newId),
            lecture = lecture,
            statusCode = finalStatus
        )
    }

    suspend fun recordManualAttendance(
        lectureId: Long,
        studentId: Long,
        statusCode: String,
        deviceId: String,
        note: String = ""
    ) {
        val now = System.currentTimeMillis()
        val existing = db.attendanceRecordDao().findLatestForLectureStudent(lectureId, studentId)
        if (existing != null) {
            db.attendanceRecordDao().update(
                existing.copy(
                    statusCode = statusCode,
                    recordedAtMillis = now,
                    recordedTime = DateTimeUtils.nowHm(),
                    deviceId = deviceId,
                    entryMethod = "MANUAL",
                    note = note,
                    syncStatus = "PENDING"
                )
            )
        } else {
            db.attendanceRecordDao().insert(
                AttendanceRecordEntity(
                    lectureId = lectureId,
                    studentId = studentId,
                    statusCode = statusCode,
                    recordedAtMillis = now,
                    recordedDate = DateTimeUtils.todayIso(),
                    recordedTime = DateTimeUtils.nowHm(),
                    deviceId = deviceId,
                    entryMethod = "MANUAL",
                    note = note,
                    syncStatus = "PENDING"
                )
            )
        }
    }

    suspend fun verifyCard(rawUid: String): StudentEntity? {
        val uid = rawUid.trim().uppercase()
        val student = db.studentDao().findByNfcUid(uid)
        db.cardLogDao().insert(
            CardLogEntity(
                nfcUid = uid,
                studentId = student?.id,
                actionType = "SCAN_VERIFY",
                details = if (student != null) "Verified: ${student.fullName} (${student.cardStatus})" else "Unassigned card",
                timestampMillis = System.currentTimeMillis()
            )
        )
        return student
    }

    suspend fun assignOrReplaceStudentCard(studentId: Long, rawUid: String): Boolean {
        val uid = rawUid.trim().uppercase()
        val owner = db.studentDao().findByNfcUid(uid)
        if (owner != null && owner.id != studentId) {
            return false // already assigned to another student
        }
        val student = db.studentDao().findById(studentId) ?: return false
        val isReplace = !student.nfcUid.isNullOrBlank()
        db.studentDao().update(student.copy(nfcUid = uid, cardStatus = "ACTIVE"))
        db.cardLogDao().insert(
            CardLogEntity(
                nfcUid = uid,
                studentId = studentId,
                actionType = if (isReplace) "REPLACE" else "ASSIGN",
                details = if (isReplace) "Replaced old UID ${student.nfcUid} -> $uid" else "Assigned UID $uid",
                timestampMillis = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun markCardLost(studentId: Long) {
        val student = db.studentDao().findById(studentId) ?: return
        val oldUid = student.nfcUid ?: ""
        db.studentDao().update(student.copy(cardStatus = "LOST"))
        if (oldUid.isNotBlank()) {
            db.cardLogDao().insert(
                CardLogEntity(
                    nfcUid = oldUid,
                    studentId = studentId,
                    actionType = "REPLACE",
                    details = "Marked LOST",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun insertCollege(item: CollegeEntity) = db.collegeDao().insert(item)
    suspend fun deleteCollege(item: CollegeEntity) = db.collegeDao().delete(item)

    suspend fun insertDepartment(item: DepartmentEntity) = db.departmentDao().insert(item)
    suspend fun deleteDepartment(item: DepartmentEntity) = db.departmentDao().delete(item)

    suspend fun insertStageGroup(item: StageGroupEntity) = db.stageGroupDao().insert(item)
    suspend fun updateStageGroup(item: StageGroupEntity) = db.stageGroupDao().update(item)
    suspend fun deleteStageGroup(item: StageGroupEntity) = db.stageGroupDao().delete(item)

    suspend fun insertInstructor(item: InstructorEntity) = db.instructorDao().insert(item)
    suspend fun deleteInstructor(item: InstructorEntity) = db.instructorDao().delete(item)

    suspend fun saveStudent(item: StudentEntity): Long {
        return if (item.id == 0L) db.studentDao().insert(item) else {
            db.studentDao().update(item)
            item.id
        }
    }
    suspend fun importStudents(items: List<StudentEntity>): Int {
        val res = db.studentDao().insertAllIgnore(items)
        return res.count { it != -1L }
    }
    suspend fun deleteStudent(item: StudentEntity) = db.studentDao().delete(item)

    suspend fun saveSubject(item: SubjectEntity) = db.subjectDao().insert(item)
    suspend fun deleteSubject(item: SubjectEntity) = db.subjectDao().delete(item)

    suspend fun deleteSchedule(item: WeeklyScheduleEntity) = db.weeklyScheduleDao().delete(item)

    suspend fun createAdHocLecture(item: LectureSessionEntity) = db.lectureDao().insert(item)
    suspend fun updateLecture(item: LectureSessionEntity) = db.lectureDao().update(item)
    suspend fun deleteLecture(item: LectureSessionEntity) = db.lectureDao().delete(item)

    suspend fun saveStatus(item: AttendanceStatusEntity) = db.attendanceStatusDao().insert(item)
    suspend fun deleteStatus(item: AttendanceStatusEntity) = db.attendanceStatusDao().delete(item)

    suspend fun saveAnnouncement(item: AnnouncementEntity) = db.announcementDao().insert(item)
    suspend fun deleteAnnouncement(item: AnnouncementEntity) = db.announcementDao().delete(item)

    suspend fun clearCardLogs() = db.cardLogDao().clearAll()

    suspend fun syncPendingRecords(): Int {
        val pending = db.attendanceRecordDao().getPendingSync()
        if (pending.isNotEmpty()) {
            db.attendanceRecordDao().markSynced(pending.map { it.id })
        }
        return pending.size
    }
}
