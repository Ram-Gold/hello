package com.example.hello.platform.portability

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Abstraction over Android Storage Access Framework (SAF) stream I/O so UI Composables
 * stay free of direct filesystem or ContentResolver calls.
 */
interface BackupUriIo {
    suspend fun writeText(uriString: String, content: String)
    suspend fun readText(uriString: String): String
}

class AndroidSafBackupUriIo(
    private val context: Context
) : BackupUriIo {
    override suspend fun writeText(uriString: String, content: String) {
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(uriString)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open backup destination")
        }
    }

    override suspend fun readText(uriString: String): String =
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Could not read selected backup file")
        }
}
