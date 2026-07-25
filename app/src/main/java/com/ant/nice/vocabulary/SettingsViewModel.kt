package com.ant.nice.vocabulary

import android.app.Application
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context
        get() = getApplication<Application>().applicationContext

    fun exportDatabase(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val dbFile = context.getDatabasePath("app_db")

            try {
                AppDatabase.closeDatabase()
                deleteDatabaseSidecars(dbFile)

                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    dbFile.inputStream().use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: throw IllegalStateException("Could not open export destination")

                showToast("Export successful", Toast.LENGTH_LONG)
            } catch (e: Exception) {
                e.printStackTrace()
                showToast("Export failed", Toast.LENGTH_SHORT)
            }
        }
    }

    fun importDatabase(uri: Uri, onSuccess: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val dbFile = context.getDatabasePath("app_db")
            val tempFile = context.getDatabasePath("app_db_import")

            try {
                AppDatabase.closeDatabase()
                dbFile.parentFile?.mkdirs()
                deleteDatabaseSidecars(dbFile)

                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    FileOutputStream(tempFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: throw IllegalStateException("Could not open import source")

                if (dbFile.exists() && !dbFile.delete()) {
                    throw IllegalStateException("Could not replace existing database")
                }
                if (!tempFile.renameTo(dbFile)) {
                    throw IllegalStateException("Could not move imported database into place")
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Import successful", Toast.LENGTH_LONG).show()
                    onSuccess()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                tempFile.delete()
                showToast("Import failed", Toast.LENGTH_SHORT)
            }
        }
    }

    private fun deleteDatabaseSidecars(dbFile: java.io.File) {
        java.io.File("${dbFile.path}-wal").delete()
        java.io.File("${dbFile.path}-shm").delete()
    }

    private suspend fun showToast(message: String, duration: Int) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, message, duration).show()
        }
    }
}
