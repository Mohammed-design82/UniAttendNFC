package com.uniattend.nfc.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "colleges")
data class CollegeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameAr: String,
    val nameEn: String
)

@Entity(tableName = "departments")
data class DepartmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collegeId: Long,
    val nameAr: String,
    val nameEn: String
)

@Entity(tableName = "stage_groups")
data class StageGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val departmentId: Long,
    val stageNumber: Int, // 1..4
    val groupName: String, // "A", "B", ...
    val maxCapacity: Int = 60
)

@Entity(tableName = "instructors")
data class InstructorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String = "",
    val pinCode: String = "1234",
    val role: String = "INSTRUCTOR", // "ADMIN" or "INSTRUCTOR"
    val departmentId: Long = 1,
    val isActive: Boolean = true
)

@Entity(
    tableName = "students",
    indices = [
        Index(value = ["universityId"], unique = true),
        Index(value = ["nfcUid"])
    ]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val universityId: String,
    val fullName: String,
    val collegeName: String,
    val departmentId: Long,
    val stageNumber: Int,
    val groupName: String,
    val nfcUid: String? = null,
    val academicStatus: String = "ACTIVE", // ACTIVE, DEFERRED, GRADUATED
    val cardStatus: String = "ACTIVE" // ACTIVE, LOST, DISABLED
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val departmentId: Long,
    val stageNumber: Int,
    val groupName: String = "A",
    val instructorId: Long,
    val maxAbsencePercent: Int = 15
)

@Entity(tableName = "weekly_schedules")
data class WeeklyScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val departmentId: Long,
    val subjectId: Long,
    val instructorId: Long,
    val stageNumber: Int,
    val groupName: String,
    val dayOfWeek: Int, // 1 = Sunday .. 7 = Saturday
    val startTime: String, // "08:30"
    val endTime: String, // "10:30"
    val roomName: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "lectures")
data class LectureSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long? = null,
    val subjectId: Long,
    val instructorId: Long,
    val departmentId: Long,
    val stageNumber: Int,
    val groupName: String,
    val lectureDate: String, // yyyy-MM-dd
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val lateGraceMinutes: Int = 15,
    val status: String = "OPEN" // OPEN, CLOSED
)

@Entity(
    tableName = "attendance_statuses",
    indices = [Index(value = ["code"], unique = true)]
)
data class AttendanceStatusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String, // PRESENT, LATE, ABSENT, CHECK_OUT, TEMP_OUT, RETURN, EXCUSED
    val labelAr: String,
    val labelEn: String,
    val colorHex: String,
    val countsAsPresent: Boolean = true,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "attendance_records",
    indices = [
        Index(value = ["lectureId", "studentId"]),
        Index(value = ["recordedDate"])
    ]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lectureId: Long,
    val studentId: Long,
    val statusCode: String,
    val recordedAtMillis: Long,
    val recordedDate: String, // yyyy-MM-dd
    val recordedTime: String, // HH:mm
    val nfcUidUsed: String? = null,
    val deviceId: String,
    val entryMethod: String = "NFC", // NFC, MANUAL
    val note: String = "",
    val syncStatus: String = "PENDING" // PENDING, SYNCED
)

@Entity(tableName = "card_logs")
data class CardLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nfcUid: String,
    val studentId: Long? = null,
    val actionType: String, // SCAN_ATTEND, SCAN_VERIFY, ASSIGN, REPLACE, DUPLICATE_BLOCKED, UNKNOWN_CARD
    val details: String,
    val timestampMillis: Long
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val departmentId: Long? = null,
    val createdAtMillis: Long,
    val isActive: Boolean = true
)
