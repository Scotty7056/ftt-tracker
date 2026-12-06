package com.example.freizeittickettracker.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Schreibt einmal pro Woche ein CSV-Backup (Besuche + Profile) in einen vom Nutzer gewählten Ordner
 * und behält dort die letzten [KEEP_FILES] automatischen Sicherungen.
 */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val treeUri = AutoBackupSettings.folderUri(applicationContext) ?: return Result.success()
        return try {
            writeBackup(applicationContext, treeUri)
            Result.success()
        } catch (e: SecurityException) {
            // Ordner-Berechtigung wurde entzogen: Automatik abschalten statt endlos zu scheitern
            Log.w(TAG, "Kein Zugriff mehr auf den Backup-Ordner", e)
            AutoBackupSettings.disable(applicationContext)
            Result.failure()
        } catch (e: Exception) {
            Log.e(TAG, "Automatisches Backup fehlgeschlagen", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "FTT_BACKUP"
        private const val WORK_NAME = "ftt_weekly_backup"
        private const val FILE_PREFIX = "FTT_AutoBackup_"
        private const val KEEP_FILES = 5

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<AutoBackupWorker>().build())
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        suspend fun writeBackup(context: Context, treeUri: Uri) {
            val db = AppDatabase.getDatabase(context)
            val visits = db.visitDao().getAllVisitsList()
            val persons = db.personDao().getAllPersonsSync()
            val names = persons.associate { it.id to it.name }
            val personsByVisit = db.personDao().getAllCrossRefsFlow().first()
                .groupBy { it.visitId }
                .mapValues { (_, refs) -> refs.mapNotNull { names[it.personId] } }
            val csv = AutoBackupManager.exportCsv(visits, personsByVisit, persons)

            val resolver = context.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
            val fileUri = DocumentsContract.createDocument(resolver, parent, "text/csv", "$FILE_PREFIX${LocalDate.now()}.csv")
                ?: error("Datei konnte nicht angelegt werden")
            resolver.openOutputStream(fileUri, "wt")?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                ?: error("Datei konnte nicht geschrieben werden")

            AutoBackupSettings.markDone(context)
            pruneOldBackups(context, treeUri)
        }

        private fun pruneOldBackups(context: Context, treeUri: Uri) {
            val resolver = context.contentResolver
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
            val files = mutableListOf<Pair<String, String>>() // documentId to name
            resolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1) ?: continue
                    if (name.startsWith(FILE_PREFIX)) files += c.getString(0) to name
                }
            }
            files.sortedByDescending { it.second }.drop(KEEP_FILES).forEach { (docId, _) ->
                try {
                    DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                } catch (e: Exception) {
                    Log.w(TAG, "Altes Backup konnte nicht gelöscht werden", e)
                }
            }
        }
    }
}

/** Einstellungen der automatischen Sicherung. */
object AutoBackupSettings {
    private const val PREFS = "ftt_backup"
    private const val KEY_URI = "folder_uri"
    private const val KEY_LAST = "last_backup_millis"

    fun folderUri(context: Context): Uri? =
        prefs(context).getString(KEY_URI, null)?.let(Uri::parse)

    fun lastBackupMillis(context: Context): Long = prefs(context).getLong(KEY_LAST, 0L)

    fun enable(context: Context, treeUri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        prefs(context).edit().putString(KEY_URI, treeUri.toString()).apply()
        AutoBackupWorker.schedule(context)
        AutoBackupWorker.runNow(context)
    }

    fun disable(context: Context) {
        folderUri(context)?.let { uri ->
            try {
                context.contentResolver.releasePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
        }
        prefs(context).edit().remove(KEY_URI).apply()
        AutoBackupWorker.cancel(context)
    }

    internal fun markDone(context: Context) {
        prefs(context).edit().putLong(KEY_LAST, System.currentTimeMillis()).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
