package com.uniattend.nfc.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.uniattend.nfc.data.db.UniAttendDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupHelper {

    fun exportDatabaseBackup(context: Context, db: UniAttendDatabase): File {
        // Flush WAL into main db file before copying
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { c ->
            c.moveToFirst()
        }
        val dbFile = context.getDatabasePath(UniAttendDatabase.DB_NAME)
        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val stamp = DateTimeUtils.todayIso() + "_" + DateTimeUtils.nowHm().replace(":", "")
        val outFile = File(backupDir, "UniAttend_Backup_$stamp.db")
        FileInputStream(dbFile).use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        return outFile
    }

    fun restoreDatabaseBackup(context: Context, sourceUri: Uri): Boolean {
        return try {
            UniAttendDatabase.resetInstance()
            val dbFile = context.getDatabasePath(UniAttendDatabase.DB_NAME)
            val walFile = File(dbFile.path + "-wal")
            val shmFile = File(dbFile.path + "-shm")
            if (walFile.exists()) walFile.delete()
            if (shmFile.exists()) shmFile.delete()

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
