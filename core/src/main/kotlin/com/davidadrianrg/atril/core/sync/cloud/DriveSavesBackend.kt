package com.davidadrianrg.atril.core.sync.cloud

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Backend de saves en **Google Drive** (API v3 REST vía OkHttp, sin SDK).
 *
 * Estructura visible en el Drive del usuario: una carpeta raíz configurable
 * (por defecto "AtrilSaves") y dentro `<plataforma>/<juego>/<save>`.
 *
 * El token OAuth lo entrega el llamador (Android: cuenta de Google con scope
 * `drive.file`; el token se pide fresco en cada ciclo vía GoogleAuthUtil).
 */
class DriveSavesBackend(
    private val tokenProvider: () -> String?,
    private val rootFolderName: String = "AtrilSaves",
) : SaveCloud {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /** id de la carpeta raíz, resuelto/creado perezosamente. */
    @Volatile
    private var rootId: String? = null

    override fun testConnection(): Result<String> = runCatching {
        val token = tokenProvider() ?: error("Sin cuenta de Google conectada")
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/about?fields=user&alt=json")
            .header("Authorization", "Bearer $token")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.code == 200) { "HTTP ${response.code}" }
            val user = (MiniJson.parse(response.body!!.string())["user"] as? Map<*, *>)
                ?.get("emailAddress") as? String ?: "conectado"
            user
        }
    }

    override fun listFiles(dirPath: String): Result<List<CloudEntry>> = runCatching {
        val parentId = resolveDir(dirPath) ?: return@runCatching emptyList()
        val query = java.net.URLEncoder.encode(
            "'$parentId' in parents and trashed = false", "UTF-8",
        )
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,name,size,modifiedTime)&pageSize=200")
            .header("Authorization", "Bearer ${tokenProvider()}")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.code == 200) { "HTTP ${response.code}" }
            val files = MiniJson.arr(MiniJson.parse(response.body!!.string())["files"]).orEmpty()
            files.mapNotNull { raw ->
                val f = raw as? Map<*, *> ?: return@mapNotNull null
                if (isFolderEntry(f)) return@mapNotNull null
                CloudEntry(
                    name = f["name"] as? String ?: return@mapNotNull null,
                    sizeBytes = (f["size"] as? Number)?.toLong() ?: 0L,
                    lastModifiedMs = parseIso(f["modifiedTime"] as? String ?: ""),
                )
            }
        }
    }

    override fun uploadFile(path: String, bytes: ByteArray): Result<Unit> = runCatching {
        val parent = resolveDir(path.substringBeforeLast('/'), create = true)
            ?: error("No se pudo crear la carpeta destino en Drive")
        val fileName = path.substringAfterLast('/')
        val existing = findFile(parent, fileName)
        // multipart: metadata JSON + contenido
        val boundary = "atril-${System.currentTimeMillis()}"
        val meta = orgMapToString(buildMap<String, Any?> {
            put("name", fileName)
            if (existing == null) put("parents", listOf(parent))
        })
        val body = (buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(meta).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/octet-stream\r\n\r\n")
        }).toByteArray() + bytes + "\r\n--$boundary--".toByteArray()

        val url = if (existing != null) {
            "https://www.googleapis.com/upload/drive/v3/files/${existing.id}?uploadType=multipart"
        } else {
            "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
        }
        val request = Request.Builder()
            .url(url)
            .method(
                if (existing != null) "PATCH" else "POST",
                body.toRequestBody("multipart/related; boundary=$boundary".toMediaType()),
            )
            .header("Authorization", "Bearer ${tokenProvider()}")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.code in 200..299) { "HTTP ${response.code} al subir $path" }
            Unit
        }
    }

    override fun downloadFile(path: String): Result<ByteArray> = runCatching {
        val parent = resolveDir(path.substringBeforeLast('/'))
            ?: error("No existe la carpeta $path")
        val file = findFile(parent, path.substringAfterLast('/'))
            ?: error("No existe ${path.substringAfterLast('/')} en Drive")
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/${file.id}?alt=media")
            .header("Authorization", "Bearer ${tokenProvider()}")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.code == 200) { "HTTP ${response.code} al descargar $path" }
            response.body!!.bytes()
        }
    }

    // ── Internos Drive ──────────────────────────────────────────────────

    private data class DriveFile(val id: String, val name: String)

    private fun orgMapToString(map: Map<String, Any?>): String {
        // JSON mínimo por pares: nombres de ficheros escapados por Moshi writer.
        val buffer = okio.Buffer()
        val writer = com.squareup.moshi.JsonWriter.of(buffer)
        writer.beginObject()
        for ((k, v) in map) {
            writer.name(k)
            when (v) {
                is String -> writer.value(v)
                is Number -> writer.value(v)
                is List<*> -> {
                    writer.beginArray()
                    v.forEach { item -> if (item is String) writer.value(item) }
                    writer.endArray()
                }
                else -> writer.nullValue()
            }
        }
        writer.endObject()
        return buffer.readUtf8()
    }

    private fun isFolder(meta: Map<*, *>): Boolean =
        meta["mimeType"] == "application/vnd.google-apps.folder"

    private fun getJson(url: String): Map<String, Any?> {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${tokenProvider()}")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.code == 200) { "HTTP ${response.code}" }
            return MiniJson.parse(response.body!!.string())
        }
    }

    /** id de la carpeta raíz (la crea si falta). */
    private fun rootFolder(): String {
        rootId?.let { return it }
        val id = findOrCreateFolder(null, rootFolderName)
        rootId = id
        return id
    }

    /** Resuelve una ruta `<a>/<b>/...` a id de carpeta; null si no existe. */
    private fun resolveDir(dirPath: String, create: Boolean = false): String? {
        val segments = dirPath.split('/').filter { it.isNotBlank() }
        if (segments.isEmpty()) return rootFolder()
        var parentId = rootFolder()
        for (segment in segments) {
            val existing = listFolder(parentId).firstOrNull { it["name"] == segment && isFolderEntry(it) }
            if (existing != null) {
                parentId = existing["id"] as String
            } else {
                if (!create) return null
                parentId = findOrCreateFolder(parentId, segment)
            }
        }
        return parentId
    }

    private fun isFolderEntry(meta: Map<*, *>): Boolean = isFolder(meta)

    private fun listFolder(parentId: String): List<Map<*, *>> {
        val query = java.net.URLEncoder.encode("'$parentId' in parents and trashed = false", "UTF-8")
        val json = getJson(
            "https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,name,mimeType)&pageSize=200",
        )
        return MiniJson.arr(json["files"]).orEmpty().filterIsInstance<Map<*, *>>()
    }

    private fun findFile(parentId: String, name: String): DriveFile? =
        listFolder(parentId).firstOrNull { it["name"] == name && !isFolder(it) }
            ?.let { DriveFile(it["id"] as String, it["name"] as String) }

    private fun findOrCreateFolder(parentId: String?, name: String): String {
        val parentClause = parentId?.let { "'$it' in parents" } ?: "'root' in parents"
        val query = java.net.URLEncoder.encode("$parentClause and name = '$name' and trashed = false", "UTF-8")
        val json = getJson(
            "https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,mimeType)&pageSize=5",
        )
        val existing = MiniJson.arr(json["files"]).orEmpty().firstOrNull()
            ?.let { it as? Map<*, *> }
            ?.takeIf { isFolder(it) }
        existing?.let { return it["id"] as String }
        // crear
        val meta = orgMapToString(buildMap<String, Any?> {
            put("name", name)
            put("mimeType", "application/vnd.google-apps.folder")
            if (parentId != null) put("parents", listOf(parentId))
        })
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .post(meta.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .header("Authorization", "Bearer ${tokenProvider()}")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.code in 200..299) { "HTTP ${response.code} creando carpeta $name" }
            return (MiniJson.parse(response.body!!.string())["id"] as? String)
                ?: error("Drive no devolvió id de carpeta")
        }
    }

    private fun parseIso(raw: String): Long? = runCatching {
        java.time.Instant.parse(raw).toEpochMilli()
    }.getOrNull()
}
