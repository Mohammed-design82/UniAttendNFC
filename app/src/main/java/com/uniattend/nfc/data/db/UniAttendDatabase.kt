package com.uniattend.nfc.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.uniattend.nfc.data.dao.*
import com.uniattend.nfc.data.entity.*

@Database(
    entities = [
        CollegeEntity::class,
        DepartmentEntity::class,
        StageGroupEntity::class,
        InstructorEntity::class,
        StudentEntity::class,
        SubjectEntity::class,
        WeeklyScheduleEntity::class,
        LectureSessionEntity::class,
        AttendanceStatusEntity::class,
        AttendanceRecordEntity::class,
        CardLogEntity::class,
        AnnouncementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UniAttendDatabase : RoomDatabase() {
    abstract fun collegeDao(): CollegeDao
    abstract fun departmentDao(): DepartmentDao
    abstract fun stageGroupDao(): StageGroupDao
    abstract fun instructorDao(): InstructorDao
    abstract fun studentDao(): StudentDao
    abstract fun subjectDao(): SubjectDao
    abstract fun weeklyScheduleDao(): WeeklyScheduleDao
    abstract fun lectureDao(): LectureDao
    abstract fun attendanceStatusDao(): AttendanceStatusDao
    abstract fun attendanceRecordDao(): AttendanceRecordDao
    abstract fun cardLogDao(): CardLogDao
    abstract fun announcementDao(): AnnouncementDao

    companion object {
        const val DB_NAME = "uni_attend_nfc.db"

        @Volatile
        private var INSTANCE: UniAttendDatabase? = null

        fun getInstance(context: Context): UniAttendDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    UniAttendDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun resetInstance() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}
