package com.davidadrianrg.atril.core.sync.cloud


/**
 * Backend de guardado en la nube para los saves de JUEGOS LOCALES.
 * Implementaciones: [com.davidadrianrg.atril.core.sync.webdav.WebDavClient]
 * (WebDAV configurable) y Drive (cuenta de Google, Android).
 *
 * Las rutas son RELATIVAS a la raíz del backend:
 * `<plataforma>/<juego>/<save>`.
 */
interface SaveCloud {
    /** Comprueba credenciales/acceso; devuelve un texto de diagnóstico. */
    fun testConnection(): Result<String>

    /** Lista los ficheros de una carpeta; vacío si la carpeta aún no existe. */
    fun listFiles(dirPath: String): Result<List<CloudEntry>>

    /** Sube un fichero creando las carpetas intermedias si faltan. */
    fun uploadFile(path: String, bytes: ByteArray): Result<Unit>

    /** Descarga un fichero remoto. */
    fun downloadFile(path: String): Result<ByteArray>
}

data class CloudEntry(
    val name: String,
    val sizeBytes: Long,
    /** Época en ms de la última modificación; null si el servidor no la da. */
    val lastModifiedMs: Long?,
)
