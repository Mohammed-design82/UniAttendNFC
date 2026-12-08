package com.uniattend.nfc.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "uni_attend_settings")

data class AppSettings(
    val language: String = "ar",
    val institutionNameAr: String = "الجامعة التقنية / الكلية التقنية الهندسية",
    val institutionNameEn: String = "Technical University / Engineering Technical College",
    val deviceId: String = "TERM-01",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val preventDuplicateAttendance: Boolean = true,
    val nfcReaderActive: Boolean = true,
    val lateGraceMinutes: Int = 15,
    val maxAbsencePercent: Int = 15,
    val activeInstructorId: Long = 1L,
    val syncServerUrl: String = ""
)

class SettingsManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val INST_AR = stringPreferencesKey("institution_name_ar")
        val INST_EN = stringPreferencesKey("institution_name_en")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val PREVENT_DUP = booleanPreferencesKey("prevent_duplicate")
        val NFC_ACTIVE = booleanPreferencesKey("nfc_reader_active")
        val LATE_GRACE = intPreferencesKey("late_grace_minutes")
        val MAX_ABSENCE = intPreferencesKey("max_absence_percent")
        val ACTIVE_INSTRUCTOR_ID = longPreferencesKey("active_instructor_id")
        val SYNC_URL = stringPreferencesKey("sync_server_url")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = prefs[Keys.LANGUAGE] ?: "ar",
            institutionNameAr = prefs[Keys.INST_AR] ?: "الجامعة التقنية / الكلية التقنية الهندسية",
            institutionNameEn = prefs[Keys.INST_EN] ?: "Technical University / Engineering Technical College",
            deviceId = prefs[Keys.DEVICE_ID] ?: "TERM-${UUID.randomUUID().toString().take(6).uppercase()}",
            soundEnabled = prefs[Keys.SOUND] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            preventDuplicateAttendance = prefs[Keys.PREVENT_DUP] ?: true,
            nfcReaderActive = prefs[Keys.NFC_ACTIVE] ?: true,
            lateGraceMinutes = prefs[Keys.LATE_GRACE] ?: 15,
            maxAbsencePercent = prefs[Keys.MAX_ABSENCE] ?: 15,
            activeInstructorId = prefs[Keys.ACTIVE_INSTRUCTOR_ID] ?: 1L,
            syncServerUrl = prefs[Keys.SYNC_URL] ?: ""
        )
    }

    suspend fun ensureDeviceIdInitialized() {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.DEVICE_ID].isNullOrBlank()) {
                prefs[Keys.DEVICE_ID] = "DEV-${UUID.randomUUID().toString().take(6).uppercase()}"
            }
        }
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun updateInstitution(nameAr: String, nameEn: String) {
        context.dataStore.edit {
            it[Keys.INST_AR] = nameAr
            it[Keys.INST_EN] = nameEn
        }
    }

    suspend fun updateTerminalSettings(
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        preventDuplicate: Boolean,
        nfcReaderActive: Boolean,
        lateGraceMinutes: Int,
        maxAbsencePercent: Int,
        syncServerUrl: String
    ) {
        context.dataStore.edit {
            it[Keys.SOUND] = soundEnabled
            it[Keys.VIBRATION] = vibrationEnabled
            it[Keys.PREVENT_DUP] = preventDuplicate
            it[Keys.NFC_ACTIVE] = nfcReaderActive
            it[Keys.LATE_GRACE] = lateGraceMinutes
            it[Keys.MAX_ABSENCE] = maxAbsencePercent
            it[Keys.SYNC_URL] = syncServerUrl
        }
    }

    suspend fun setActiveInstructor(instructorId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_INSTRUCTOR_ID] = instructorId }
    }
}
