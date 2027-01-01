package es.davidadrianrg.atril.core.bios

import es.davidadrianrg.atril.core.remote.RomMApiService
import es.davidadrianrg.atril.core.remote.dto.FirmwareDto
import kotlinx.coroutines.CancellationException
import java.io.OutputStream

/**
 * BIOS/firmware descargable desde RomM.
 *
 * RomM organiza el firmware como `bios/<platform>/<fichero>`; RetroArch lo
 * espera plano dentro de su carpeta `system/` (el nombre del fichero es el que
 * buscan los cores). [BiosPlanner] traduce de una disposición a la otra.
 */
data class BiosFile(
    val id: Int,
    val platformId: Int,
    val fileName: String,
    val sizeBytes: Long = 0,
    val verified: Boolean = false,
)

enum class BiosLayout {
    /** `bios/<platform>/<fichero>` — misma estructura que RomM. */
    ROMM,

    /** Ficheros planos en la carpeta elegida (la `system/` de RetroArch). */
    RETROARCH,
}

/** Fichero concreto a escribir y su ruta relativa dentro de la carpeta destino. */
data class BiosItem(val file: BiosFile, val targetPath: String)

data class BiosProgress(
    val done: Int,
    val total: Int,
    val currentFile: String,
    val bytesDone: Long,
    val totalBytes: Long,
)

data class BiosFailure(val fileName: String, val reason: String)

data class BiosResult(
    val downloaded: Int,
    val failed: List<BiosFailure>,
    val skipped: List<String> = emptyList(),
)

/** Destino de escritura: SAF en Android, `File` en escritorio. */
interface BiosSink {
    /** Abre (creando carpetas si hace falta) la ruta relativa indicada. */
    suspend fun open(relativePath: String): OutputStream
}

/**
 * Convierte el DTO de RomM en un [BiosFile]. Devuelve `null` si el fichero
 * falta en el disco del servidor (`missing_from_fs`): su content daría 404.
 */
fun FirmwareDto.toBiosFileOrNull(): BiosFile? {
    if (missingFromFs) return null
    return BiosFile(
        id = id,
        platformId = platformId,
        fileName = fileName,
        sizeBytes = fileSizeBytes,
        verified = isVerified,
    )
}

/** Lista descargable a partir de `GET /api/firmware`, sin los `missing_from_fs`. */
fun firmwareToBiosFiles(firmwares: List<FirmwareDto>): List<BiosFile> =
    firmwares.mapNotNull { it.toBiosFileOrNull() }

/** Agrupa los BIOS por `platform_id` para mostrar la acción solo donde hay. */
fun groupBiosByPlatform(files: List<BiosFile>): Map<Int, List<BiosFile>> =
    files.groupBy { it.platformId }

/** ¿La plataforma tiene algún BIOS descargable en RomM? */
fun hasBiosForPlatform(biosByPlatform: Map<Int, List<BiosFile>>, platformId: Int): Boolean =
    !biosByPlatform[platformId].isNullOrEmpty()

/** ¿Hay algún BIOS descargable en el servidor? (acción «Descargar todas»). */
fun hasAnyBios(biosByPlatform: Map<Int, List<BiosFile>>): Boolean =
    biosByPlatform.values.any { it.isNotEmpty() }

object BiosPlanner {

    private val slugSafe = Regex("[^a-z0-9._-]+")

    /** Slug saneado para usar como nombre de carpeta. */
    fun folderSlug(platformSlug: String): String =
        platformSlug.trim().lowercase().replace(' ', '-').replace(slugSafe, "_").trim('_', '.')

    fun targetPath(layout: BiosLayout, platformSlug: String, file: BiosFile): String = when (layout) {
        BiosLayout.ROMM -> "bios/${folderSlug(platformSlug)}/${safeName(file.fileName)}"
        // RetroArch busca los BIOS por nombre de fichero en system/ (plano).
        BiosLayout.RETROARCH -> safeName(file.fileName)
    }

    /**
     * Construye la lista de descargas. En RETROARCH aplana y descarta duplicados
     * por nombre (dos plataformas con el mismo `bios.bin` no pueden convivir en
     * `system/`; se queda el primero y se informa en [BiosResult.skipped]).
     */
    fun buildItems(
        files: List<BiosFile>,
        platformSlugs: Map<Int, String>,
        layout: BiosLayout,
    ): Pair<List<BiosItem>, List<String>> {
        val items = mutableListOf<BiosItem>()
        val skipped = mutableListOf<String>()
        val seen = HashSet<String>()
        for (file in files) {
            val slug = platformSlugs[file.platformId] ?: "unknown"
            val target = targetPath(layout, slug, file)
            if (layout == BiosLayout.RETROARCH && !seen.add(target.lowercase())) {
                skipped += file.fileName
                continue
            }
            items += BiosItem(file, target)
        }
        return items to skipped
    }

    private fun safeName(name: String): String =
        name.substringAfterLast('/').substringAfterLast('\\').ifBlank { "firmware.bin" }
}

/**
 * Descarga secuencial de los ficheros indicados. Un fallo individual no aborta
 * el resto: se acumula en [BiosResult.failed].
 *
 * [fetch] devuelve el cuerpo del fichero o null si el servidor respondió error;
 * permite testear sin levantar Retrofit. Usa el overload con [RomMApiService]
 * desde la app.
 */
suspend fun downloadBios(
    items: List<BiosItem>,
    sink: BiosSink,
    onProgress: (BiosProgress) -> Unit = {},
    fetch: suspend (BiosFile) -> FetchedBios?,
): BiosResult {
    val totalBytes = items.sumOf { it.file.sizeBytes }
    var bytes = 0L
    var done = 0
    val failed = mutableListOf<BiosFailure>()

    for (item in items) {
        onProgress(BiosProgress(done, items.size, item.file.fileName, bytes, totalBytes))
        try {
            val fetched = fetch(item.file)
            if (fetched == null) {
                failed += BiosFailure(item.file.fileName, "HTTP error")
                continue
            }
            fetched.body.use { b ->
                b.byteStream().use { input ->
                    sink.open(item.targetPath).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            bytes += read
                        }
                    }
                }
            }
            done++
            onProgress(BiosProgress(done, items.size, item.file.fileName, bytes, totalBytes))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed += BiosFailure(item.file.fileName, e.message ?: e::class.simpleName ?: "error")
        }
    }
    return BiosResult(downloaded = done, failed = failed)
}

/** Cuerpo descargado + código HTTP (para el detalle de errores). */
class FetchedBios(val body: okhttp3.ResponseBody, val code: Int = 200)

/**
 * Planifica (rutas + dedupe) y descarga en una sola llamada, para que Android y
 * escritorio compartan también el cálculo de [BiosResult.skipped].
 */
suspend fun planAndDownloadBios(
    files: List<BiosFile>,
    platformSlugs: Map<Int, String>,
    layout: BiosLayout,
    sink: BiosSink,
    onProgress: (BiosProgress) -> Unit = {},
    fetch: suspend (BiosFile) -> FetchedBios?,
): BiosResult {
    val (items, skipped) = BiosPlanner.buildItems(files, platformSlugs, layout)
    return downloadBios(items, sink, onProgress, fetch).copy(skipped = skipped)
}

/** Overload de producción: descarga vía [RomMApiService]. */
suspend fun downloadBiosFromRomm(
    api: RomMApiService,
    files: List<BiosFile>,
    platformSlugs: Map<Int, String>,
    layout: BiosLayout,
    sink: BiosSink,
    onProgress: (BiosProgress) -> Unit = {},
): BiosResult = planAndDownloadBios(files, platformSlugs, layout, sink, onProgress) { file ->
    val response = api.downloadFirmware(file.id, file.fileName)
    val body = response.body()
    if (response.isSuccessful && body != null) FetchedBios(body, response.code()) else null
}
