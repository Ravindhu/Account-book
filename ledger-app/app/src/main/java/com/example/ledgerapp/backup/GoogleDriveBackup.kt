package com.example.ledgerapp.backup

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores the encrypted backup file in the hidden app-data folder of the user's Google Drive.
 * The app asks only for the `drive.appdata` scope, so it cannot see the user's other Drive files.
 * The file is already encrypted with the backup password before it is sent, so Google never sees the data.
 */
object GoogleDriveBackup {
    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val FILE_NAME = "ledger-backup.abkp"

    private const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    /** Saves [bytes] as the single backup file, replacing the previous one. */
    fun upload(token: String, bytes: ByteArray) {
        val existing = findBackupId(token)
        if (existing != null) {
            request(
                method = "PATCH",
                url = "$UPLOAD_URL/$existing?uploadType=media",
                token = token,
                contentType = "application/octet-stream",
                body = bytes,
            )
        } else {
            val boundary = "ledger-backup-boundary"
            val metadata = JSONObject()
                .put("name", FILE_NAME)
                .put("parents", JSONArray().put("appDataFolder"))
                .toString()
            val body = ByteArrayOutputStream().apply {
                write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray())
                write(metadata.toByteArray(Charsets.UTF_8))
                write("\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
                write(bytes)
                write("\r\n--$boundary--".toByteArray())
            }.toByteArray()
            request(
                method = "POST",
                url = "$UPLOAD_URL?uploadType=multipart",
                token = token,
                contentType = "multipart/related; boundary=$boundary",
                body = body,
            )
        }
    }

    /** The backup file's bytes, or null when no backup has been stored yet. */
    fun download(token: String): ByteArray? {
        val id = findBackupId(token) ?: return null
        return request(method = "GET", url = "$FILES_URL/$id?alt=media", token = token)
    }

    private fun findBackupId(token: String): String? {
        val query = URLEncoder.encode("name = '$FILE_NAME'", "UTF-8")
        val url = "$FILES_URL?spaces=appDataFolder&q=$query&fields=files(id,name,modifiedTime)&orderBy=modifiedTime%20desc"
        val json = JSONObject(String(request(method = "GET", url = url, token = token), Charsets.UTF_8))
        val files = json.optJSONArray("files") ?: return null
        return if (files.length() == 0) null else files.getJSONObject(0).getString("id")
    }

    private fun request(
        method: String,
        url: String,
        token: String,
        contentType: String? = null,
        body: ByteArray? = null,
    ): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 15_000
            readTimeout = 60_000
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            if (body != null) {
                doOutput = true
                outputStream.use { it.write(body) }
            }
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val detail = connection.errorStream?.use { String(it.readBytes(), Charsets.UTF_8) }.orEmpty()
                throw IOException("Google Drive answered $code. $detail".trim())
            }
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}
