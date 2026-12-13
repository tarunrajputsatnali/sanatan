package org.sanatan.app.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** The backup file as Drive knows it. */
@Serializable
data class RemoteFile(val id: String, val modifiedTime: String = "")

class HttpReply(val code: Int, val body: String)

fun interface Http {
    suspend fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): HttpReply
}

object UrlHttp : Http {
    override suspend fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): HttpReply =
        withContext(Dispatchers.IO) {
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 20_000
                c.readTimeout = 30_000
                c.requestMethod = method
                headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
                if (body != null) {
                    c.doOutput = true
                    c.outputStream.use { it.write(body) }
                }
                val code = c.responseCode
                val stream = if (code < 400) c.inputStream else c.errorStream
                HttpReply(code, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
            } finally {
                c.disconnect()
            }
        }
}

/**
 * The few Google Drive calls the backup needs, all inside the app's own hidden folder (appDataFolder):
 * with the drive.appdata permission the app cannot see any of the user's other files.
 */
class DriveClient(private val token: String, private val http: Http = UrlHttp) {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class FileList(val files: List<RemoteFile> = emptyList())

    /** The newest backup, or null when there is none. */
    suspend fun find(): RemoteFile? = all().firstOrNull()

    private suspend fun all(): List<RemoteFile> {
        val q = URLEncoder.encode("name = '$NAME'", "UTF-8")
        val reply = call("GET", "$API/files?spaces=appDataFolder&q=$q&orderBy=modifiedTime%20desc&fields=files(id,modifiedTime)")
        return json.decodeFromString<FileList>(reply).files
    }

    suspend fun download(id: String): String = call("GET", "$API/files/$id?alt=media")

    /** Writes the backup: over [id] when there is one, else as a new file. */
    suspend fun upload(id: String?, content: String): RemoteFile {
        val reply = if (id == null) {
            val boundary = "calendar-chrono-backup"
            val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
                "{\"name\":\"$NAME\",\"parents\":[\"appDataFolder\"]}\r\n" +
                "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
                "$content\r\n--$boundary--"
            call("POST", "$UPLOAD/files?uploadType=multipart&fields=id,modifiedTime",
                mapOf("Content-Type" to "multipart/related; boundary=$boundary"), body.toByteArray())
        } else {
            // HttpURLConnection has no PATCH; Google's APIs accept the override header instead.
            call("POST", "$UPLOAD/files/$id?uploadType=media&fields=id,modifiedTime",
                mapOf("X-HTTP-Method-Override" to "PATCH", "Content-Type" to "application/json; charset=UTF-8"), content.toByteArray())
        }
        return json.decodeFromString<RemoteFile>(reply)
    }

    /** Removes every backup this app made. */
    suspend fun deleteAll() {
        for (f in all()) call("DELETE", "$API/files/${f.id}")
    }

    private suspend fun call(method: String, url: String, headers: Map<String, String> = emptyMap(), body: ByteArray? = null): String {
        val reply = try {
            http.send(method, url, headers + ("Authorization" to "Bearer $token"), body)
        } catch (e: IOException) {
            throw BackupError(BackupError.Kind.OFFLINE, e)
        }
        if (reply.code == 401) throw BackupError(BackupError.Kind.SIGN_IN_AGAIN)
        if (reply.code !in 200..299) throw BackupError(BackupError.Kind.FAILED, IOException("Drive ${reply.code}: ${reply.body.take(300)}"))
        return reply.body
    }

    companion object {
        const val NAME = "calendar-chrono-backup.json"
        private const val API = "https://www.googleapis.com/drive/v3"
        private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
    }
}
