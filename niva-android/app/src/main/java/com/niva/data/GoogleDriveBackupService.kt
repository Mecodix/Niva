package com.niva.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Zero-dependency Google Drive REST API v3 client for Niva's hidden `appDataFolder` backup.
 * Uploads and restores a single gzipped `niva_backup.json.gz` file inside the user's own Drive quota.
 */
object GoogleDriveBackupService {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val BACKUP_FILENAME = "niva_backup.json.gz"

    private fun gzip(text: String): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return bos.toByteArray()
    }

    private fun gunzip(bytes: ByteArray): String {
        return if (bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) {
            GZIPInputStream(bytes.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } else {
            bytes.toString(Charsets.UTF_8)
        }
    }

    private fun findBackupFileId(accessToken: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D'$BACKUP_FILENAME'&orderBy=modifiedTime%20desc&fields=files(id,modifiedTime)&pageSize=1"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 14000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() > 0) files.optJSONObject(0)?.optString("id", "")?.ifEmpty { null } else null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun uploadBackup(accessToken: String, backupJson: String): Boolean = withContext(Dispatchers.IO) {
        val gzBytes = gzip(backupJson)
        val existingId = findBackupFileId(accessToken)
        if (existingId != null) {
            val patchUrl = "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media"
            val conn = (URL(patchUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                doOutput = true
                connectTimeout = 10000
                readTimeout = 18000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/gzip")
            }
            try {
                conn.outputStream.use { it.write(gzBytes) }
                conn.responseCode in 200..299
            } finally {
                conn.disconnect()
            }
        } else {
            val boundary = "niva_drive_boundary_${System.currentTimeMillis()}"
            val metadata = """{"name":"$BACKUP_FILENAME","parents":["appDataFolder"]}"""
            val bodyStream = ByteArrayOutputStream()
            bodyStream.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n".toByteArray(Charsets.UTF_8))
            bodyStream.write("--$boundary\r\nContent-Type: application/gzip\r\n\r\n".toByteArray(Charsets.UTF_8))
            bodyStream.write(gzBytes)
            bodyStream.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            val payload = bodyStream.toByteArray()

            val postUrl = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
            val conn = (URL(postUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10000
                readTimeout = 18000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }
            try {
                conn.outputStream.use { it.write(payload) }
                conn.responseCode in 200..299
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadBackup(accessToken: String): String? = withContext(Dispatchers.IO) {
        val fileId = findBackupFileId(accessToken) ?: return@withContext null
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 18000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) null else gunzip(bytes)
        } finally {
            conn.disconnect()
        }
    }
}
