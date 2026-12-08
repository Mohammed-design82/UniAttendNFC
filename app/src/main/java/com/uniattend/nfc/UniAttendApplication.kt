package com.uniattend.nfc

import android.app.Application
import com.uniattend.nfc.data.db.UniAttendDatabase
import com.uniattend.nfc.data.preferences.SettingsManager
import com.uniattend.nfc.data.repository.UniAttendRepository

class UniAttendApplication : Application() {
    val database: UniAttendDatabase by lazy { UniAttendDatabase.getInstance(this) }
    val repository: UniAttendRepository by lazy { UniAttendRepository(database) }
    val settingsManager: SettingsManager by lazy { SettingsManager(this) }
}
