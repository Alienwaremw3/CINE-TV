package com.cinetv.app.data

import android.net.Uri
import com.cinetv.app.core.ArchiveFile
import com.cinetv.app.core.VideoSelector
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Acceso HTTPS a Internet Archive. Las llamadas son bloqueantes: usar fuera del hilo principal. */
object ArchiveClient {

    private const val TIMEOUT_MS = 15_000

    fun isAllowed(url: URL): Boolean =
        url.protocol == "https" &&
            (url.host == "archive.org" || url.host.endsWith(".archive.org"))

    /** Abre una conexión validando el dominio en cada redirección. */
    fun open(address: String): HttpURLConnection {
        var url = URL(address)
        repeat(5) {
            if (!isAllowed(url)) throw IOException("Dominio no permitido: ${url.host}")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "CineTV/1.0 (Android)")
            val code = connection.responseCode
            if (code in 200..299) return connection
            val location = connection.getHeaderField("Location")
            connection.disconnect()
            if (code !in 300..399 || location == null) throw IOException("HTTP $code")
            url = URL(url, location)
        }
        throw IOException("Demasiadas redirecciones")
    }

    /** Direcciones de video de un ítem, ordenadas por preferencia. */
    fun videoUrls(id: String): List<String> {
        val connection = open("https://archive.org/metadata/${Uri.encode(id)}")
        val body = try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }

        val array = JSONObject(body).optJSONArray("files")
            ?: throw IOException("El ítem no tiene archivos")
        val files = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ArchiveFile(
                name = item.optString("name"),
                format = item.optString("format"),
                sizeBytes = item.optString("size").toLongOrNull() ?: 0L,
                seconds = VideoSelector.parseSeconds(item.optString("length")),
                height = item.optString("height").toIntOrNull() ?: 0,
                isPrivate = item.optString("private") == "true"
            )
        }
        return VideoSelector.rank(files).map { file ->
            // Se conserva "/" porque algunos archivos están en subcarpetas.
            "https://archive.org/download/${Uri.encode(id)}/${Uri.encode(file.name, "/")}"
        }
    }
}
