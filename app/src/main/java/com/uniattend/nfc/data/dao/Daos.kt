package com.uniattend.nfc.data.dao

import androidx.room.*
import com.uniattend.nfc.data.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CollegeDao {
    @Query("SELECT * FROM colleges ORDER BY id ASC")
    fun observeAll(): Flow<List<CollegeEntity>>

    @Query("SELECT * FROM colleges ORDER BY id ASC")
    suspend fun getAll(): List<CollegeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CollegeEntity): Long

    @Update
    suspend fun update(item: CollegeEntity)

    @Delete
    suspend fun delete(item: CollegeEntity)

    @Query("SELECT COUNT(*) FROM colleges")
    suspend fun count(): Int
}

@Dao
interface DepartmentDao {
    @Query("SELECT * FROM departments ORDER BY id ASC")
    fun observeAll(): Flow<List<DepartmentEntity>>

    @Query("SELECT * FROM departments ORDER BY id ASC")
    suspend fun getAll(): List<DepartmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DepartmentEntity): Long

    @Update
    suspend fun update(item: DepartmentEntity)

    @Delete
    suspend fun delete(item: DepartmentEntity)
}

@Dao
interface StageGroupDao {
    @Query("SELECT * FROM stage_groups ORDER BY departmentId ASC, stageNumber ASC, groupName ASC")
    fun observeAll(): Flow<List<StageGroupEntity>>

    @Query("SELECT * FROM stage_groups ORDER BY departmentId ASC, stageNumber ASC, groupName ASC")
    suspend fun getAll(): List<StageGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: StageGroupEntity): Long

    @Update
    suspend fun update(item: StageGroupEntity)

    @Delete
    suspend fun delete(item: StageGroupEntity)
}

@Dao
interface InstructorDao {
    @Query("SELECT * FROM instructors ORDER BY id ASC")
    fun observeAll(): Flow<List<InstructorEntity>>

    @Query("SELECT * FROM instructors ORDER BY id ASC")
    suspend fun getAll(): List<InstructorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: InstructorEntity): Long

    @Update
    suspend fun update(item: InstructorEntity)

    @Delete
    suspend fun delete(item: InstructorEntity)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY stageNumber ASC, groupName ASC, fullName ASC")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY stageNumber ASC, groupName ASC, fullName ASC")
    suspend fun getAll(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE departmentId = :deptId AND stageNumber = :stage AND groupName = :group ORDER BY fullName ASC")
    suspend fun getByCohort(deptId: Long, stage: Int, group: String): List<StudentEntity>

    @Query("SELECT * FROM students WHERE UPPER(nfcUid) = UPPER(:uid) LIMIT 1")
    suspend fun findByNfcUid(uid: String): StudentEntity?

    @Query("SELECT * FROM students WHERE universityId = :univId LIMIT 1")
    suspend fun findByUniversityId(univId: String): StudentEntity?

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<StudentEntity>): List<Long>

    @Update
    suspend fun update(item: StudentEntity)

    @Delete
    suspend fun delete(item: StudentEntity)
}

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY stageNumber ASC, nameAr ASC")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY stageNumber ASC, nameAr ASC")
    suspend fun getAll(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SubjectEntity): Long

    @Update
    suspend fun update(item: SubjectEntity)

    @Delete
    suspend fun delete(item: SubjectEntity)
}

@Dao
interface WeeklyScheduleDao {
    @Query("SELECT * FROM weekly_schedules ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeAll(): Flow<List<WeeklyScheduleEntity>>

    @Query("SELECT * FROM weekly_schedules WHERE dayOfWeek = :dayOfWeek AND isActive = 1 ORDER BY startTime ASC")
    suspend fun getActiveByDay(dayOfWeek: Int): List<WeeklyScheduleEntity>

    @Query("SELECT * FROM weekly_schedules ORDER BY dayOfWeek ASC, startTime ASC")
    suspend fun getAll(): List<WeeklyScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WeeklyScheduleEntity): Long

    @Update
    suspend fun update(item: WeeklyScheduleEntity)

    @Delete
    suspend fun delete(item: WeeklyScheduleEntity)
}

@Dao
interface LectureDao {
    @Query("SELECT * FROM lectures ORDER BY lectureDate DESC, startTime ASC")
    fun observeAll(): Flow<List<LectureSessionEntity>>

    @Query("SELECT * FROM lectures WHERE lectureDate = :date ORDER BY startTime ASC")
    fun observeByDate(date: String): Flow<List<LectureSessionEntity>>

    @Query("SELECT * FROM lectures ORDER BY lectureDate DESC, startTime ASC")
    suspend fun getAll(): List<LectureSessionEntity>

    @Query("SELECT * FROM lectures WHERE scheduleId = :scheduleId AND lectureDate = :date LIMIT 1")
    suspend fun findByScheduleAndDate(scheduleId: Long, date: String): LectureSessionEntity?

    @Query("SELECT * FROM lectures WHERE scheduleId = :scheduleId AND lectureDate >= :fromDate AND status = 'OPEN'")
    suspend fun findUpcomingOpenBySchedule(scheduleId: Long, fromDate: String): List<LectureSessionEntity>

    @Query("SELECT * FROM lectures WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): LectureSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LectureSessionEntity): Long

    @Update
    suspend fun update(item: LectureSessionEntity)

    @Delete
    suspend fun delete(item: LectureSessionEntity)
}

@Dao
interface AttendanceStatusDao {
    @Query("SELECT * FROM attendance_statuses ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<AttendanceStatusEntity>>

    @Query("SELECT * FROM attendance_statuses ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<AttendanceStatusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AttendanceStatusEntity): Long

    @Update
    suspend fun update(item: AttendanceStatusEntity)

    @Delete
    suspend fun delete(item: AttendanceStatusEntity)
}

@Dao
interface AttendanceRecordDao {
    @Query("SELECT * FROM attendance_records ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE lectureId = :lectureId ORDER BY recordedAtMillis DESC")
    fun observeByLecture(lectureId: Long): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY recordedAtMillis DESC")
    suspend fun getAll(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records WHERE lectureId = :lectureId ORDER BY recordedAtMillis ASC")
    suspend fun getByLecture(lectureId: Long): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records WHERE lectureId = :lectureId AND studentId = :studentId ORDER BY recordedAtMillis DESC LIMIT 1")
    suspend fun findLatestForLectureStudent(lectureId: Long, studentId: Long): AttendanceRecordEntity?

    @Query("SELECT * FROM attendance_records WHERE syncStatus = 'PENDING'")
    suspend fun getPendingSync(): List<AttendanceRecordEntity>

    @Query("UPDATE attendance_records SET syncStatus = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AttendanceRecordEntity): Long

    @Update
    suspend fun update(item: AttendanceRecordEntity)

    @Delete
    suspend fun delete(item: AttendanceRecordEntity)
}

@Dao
interface CardLogDao {
    @Query("SELECT * FROM card_logs ORDER BY timestampMillis DESC LIMIT 300")
    fun observeRecent(): Flow<List<CardLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CardLogEntity): Long

    @Query("DELETE FROM card_logs")
    suspend fun clearAll()
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AnnouncementEntity): Long

    @Update
    suspend fun update(item: AnnouncementEntity)

    @Delete
    suspend fun delete(item: AnnouncementEntity)
}
