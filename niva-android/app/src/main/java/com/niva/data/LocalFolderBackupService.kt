package com.niva.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

/**
 * Zero-dependency Storage Access Framework (SAF) auto-backup service.
 * Writes and restores `niva_backup.json` directly inside any user-selected folder
 * using a temp file + previous-backup safety copy so write failures never leave a
 * 0-byte corrupted backup or duplicate documents.
 */
object LocalFolderBackupService {
    private const val BACKUP_FILENAME = "niva_backup.json"
    private const val TMP_FILENAME = "niva_backup.json.tmp"
    private const val BAK_FILENAME = "niva_backup.json.bak"

    fun extractFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
        val afterColon = docId.substringAfter(':', docId).trim('/')
        if (afterColon.isBlank()) return "Selected Folder"
        return afterColon.substringAfterLast('/').ifBlank { "Selected Folder" }
    }

    /**
     * Queries the SAF folder for `fileName`. Throws if querying the folder fails (e.g. revoked
     * permission) so callers never misinterpret an error as "file missing" and create duplicates.
     */
    private fun findDocUriOrThrow(context: Context, treeUri: Uri, fileName: String): Uri? {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        val cursor = context.contentResolver.query(childrenUri, projection, null, null, null)
            ?: throw IllegalStateException("Cannot read selected backup folder")
        return cursor.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                if (name.equals(fileName, ignoreCase = true)) {
                    return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                }
            }
            null
        }
    }

    private fun writeAllBytes(context: Context, uri: Uri, bytes: ByteArray) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Cannot open backup file for writing")
        stream.use { out ->
            out.write(bytes)
            out.flush()
            if (out is FileOutputStream) {
                runCatching { out.fd.sync() }
            }
        }
    }

    private fun readTextOrNull(context: Context, uri: Uri): String? =
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }

    suspend fun writeBackup(context: Context, treeUri: Uri, backupJson: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bytes = backupJson.toByteArray(Charsets.UTF_8)
            if (bytes.isEmpty()) return@runCatching false

            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val existingUri = findDocUriOrThrow(context, treeUri, BACKUP_FILENAME)

            // 1. Write & flush complete new payload to temp file first
            val staleTmp = findDocUriOrThrow(context, treeUri, TMP_FILENAME)
            if (staleTmp != null) {
                runCatching { DocumentsContract.deleteDocument(resolver, staleTmp) }
            }
            val tmpUri = DocumentsContract.createDocument(resolver, parentDocUri, "application/octet-stream", TMP_FILENAME)
                ?: return@runCatching false
            writeAllBytes(context, tmpUri, bytes)

            if (existingUri == null) {
                // First backup: rename fully-written temp file directly into place
                val renamed = runCatching {
                    DocumentsContract.renameDocument(resolver, tmpUri, BACKUP_FILENAME)
                }.getOrNull()
                if (renamed == null) {
                    val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, "application/json", BACKUP_FILENAME)
                        ?: return@runCatching false
                    writeAllBytes(context, createdUri, bytes)
                    runCatching { DocumentsContract.deleteDocument(resolver, tmpUri) }
                }
                return@runCatching true
            }

            // 2. Preserve previous valid backup in .bak before touching existingUri
            val prevBytes = runCatching {
                resolver.openInputStream(existingUri)?.use { it.readBytes() }
            }.getOrNull()
            var bakUri: Uri? = null
            if (prevBytes != null && prevBytes.isNotEmpty()) {
                val staleBak = findDocUriOrThrow(context, treeUri, BAK_FILENAME)
                if (staleBak != null) {
                    runCatching { DocumentsContract.deleteDocument(resolver, staleBak) }
                }
                bakUri = runCatching {
                    DocumentsContract.createDocument(resolver, parentDocUri, "application/octet-stream", BAK_FILENAME)
                }.getOrNull()
                if (bakUri != null) {
                    runCatching { writeAllBytes(context, bakUri, prevBytes) }
                }
            }

            // 3. Overwrite existing target while both .bak (old) and .tmp (new) are intact
            writeAllBytes(context, existingUri, bytes)

            // 4. Clean up temporary artifacts on success
            runCatching { DocumentsContract.deleteDocument(resolver, tmpUri) }
            if (bakUri != null) {
                runCatching { DocumentsContract.deleteDocument(resolver, bakUri) }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun readBackup(context: Context, treeUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mainUri = findDocUriOrThrow(context, treeUri, BACKUP_FILENAME)
            val mainText = mainUri?.let { runCatching { readTextOrNull(context, it) }.getOrNull() }
            if (!mainText.isNullOrBlank()) return@runCatching mainText

            // Recover from interrupted write if main file is missing or 0-byte
            val bakUri = findDocUriOrThrow(context, treeUri, BAK_FILENAME)
            val bakText = bakUri?.let { runCatching { readTextOrNull(context, it) }.getOrNull() }
            if (!bakText.isNullOrBlank()) return@runCatching bakText

            val tmpUri = findDocUriOrThrow(context, treeUri, TMP_FILENAME)
            tmpUri?.let { runCatching { readTextOrNull(context, it) }.getOrNull() }?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    suspend fun deleteBackup(context: Context, treeUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var deletedAny = false
            listOf(BACKUP_FILENAME, TMP_FILENAME, BAK_FILENAME).forEach { name ->
                val uri = findDocUriOrThrow(context, treeUri, name)
                if (uri != null && runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)) {
                    deletedAny = true
                }
            }
            deletedAny
        }.getOrDefault(false)
    }
}
