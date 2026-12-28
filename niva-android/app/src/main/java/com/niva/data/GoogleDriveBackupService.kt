package com.niva.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipException

sealed class DriveResult<out T> {
    data class Success<T>(val data: T) : DriveResult<T>()
    data class Error(val httpCode: Int?, val message: String) : DriveResult<Nothing>() {
        val isAuthError: Boolean get() = httpCode == 401 || httpCode == 403
    }
}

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

    private fun errorForHttp(code: Int): DriveResult.Error = when (code) {
        401, 403 -> DriveResult.Error(code, "Google Drive authorization expired — reconnect Drive")
        404 -> DriveResult.Error(code, "Backup file not found on Google Drive")
        429 -> DriveResult.Error(code, "Google Drive rate limit hit — try again shortly")
        in 500..599 -> DriveResult.Error(code, "Google Drive server error (HTTP $code)")
        else -> DriveResult.Error(code, "Google Drive sync failed (HTTP $code)")
    }

    private fun findBackupFileId(accessToken: String): DriveResult<String?> {
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D'$BACKUP_FILENAME'&orderBy=modifiedTime%20desc&fields=files(id,modifiedTime)&pageSize=1"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 14000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) return errorForHttp(code)
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val files = JSONObject(body).optJSONArray("files") ?: return DriveResult.Success(null)
            val id = if (files.length() > 0) files.optJSONObject(0)?.optString("id", "")?.ifEmpty { null } else null
            DriveResult.Success(id)
        } catch (e: IOException) {
            DriveResult.Error(null, "Couldn't reach Google Drive")
        } catch (e: JSONException) {
            DriveResult.Error(null, "Unexpected response from Google Drive")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun uploadBackup(accessToken: String, backupJson: String): DriveResult<Unit> = withContext(Dispatchers.IO) {
        val gzBytes = try {
            gzip(backupJson)
        } catch (_: IOException) {
            return@withContext DriveResult.Error(null, "Failed to compress backup")
        }
        val existingId = when (val find = findBackupFileId(accessToken)) {
            is DriveResult.Error -> return@withContext find
            is DriveResult.Success -> find.data
        }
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
                val code = conn.responseCode
                if (code in 200..299) DriveResult.Success(Unit) else errorForHttp(code)
            } catch (_: IOException) {
                DriveResult.Error(null, "Couldn't reach Google Drive")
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
                val code = conn.responseCode
                if (code in 200..299) DriveResult.Success(Unit) else errorForHttp(code)
            } catch (_: IOException) {
                DriveResult.Error(null, "Couldn't reach Google Drive")
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadBackup(accessToken: String): DriveResult<String?> = withContext(Dispatchers.IO) {
        val fileId = when (val find = findBackupFileId(accessToken)) {
            is DriveResult.Error -> return@withContext find
            is DriveResult.Success -> find.data ?: return@withContext DriveResult.Success(null)
        }
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 18000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val code = conn.responseCode
            if (code == 404) return@withContext DriveResult.Success(null)
            if (code !in 200..299) return@withContext errorForHttp(code)
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) DriveResult.Success(null) else DriveResult.Success(gunzip(bytes))
        } catch (_: ZipException) {
            DriveResult.Error(null, "Backup file on Drive is corrupted")
        } catch (_: IOException) {
            DriveResult.Error(null, "Couldn't reach Google Drive")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun deleteBackup(accessToken: String): DriveResult<Boolean> = withContext(Dispatchers.IO) {
        val fileId = when (val find = findBackupFileId(accessToken)) {
            is DriveResult.Error -> return@withContext find
            is DriveResult.Success -> find.data ?: return@withContext DriveResult.Success(false)
        }
        val url = "https://www.googleapis.com/drive/v3/files/$fileId"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "DELETE"
            connectTimeout = 10000
            readTimeout = 14000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val code = conn.responseCode
            if (code in 200..299 || code == 404) DriveResult.Success(true) else errorForHttp(code)
        } catch (_: IOException) {
            DriveResult.Error(null, "Couldn't reach Google Drive")
        } finally {
            conn.disconnect()
        }
    }
}
