package com.davidadrianrg.atril.core.sync

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File

/**
 * Historial cronológico de sincronización de saves (como el "View History"
 * de Grout): una entrada por ciclo de sync o resolución manual, con el
 * resultado agregado. Compartido Android/escritorio; JSON plano acotado.
 *
 * Layout: fichero JSON con lista de [SyncHistoryEntry] (más nueva primero,
 * tope [MAX_ENTRIES]).
 */
@JsonClass(generateAdapter = false)
data class SyncHistoryEntry(
    val timestamp: Long,
    /** Subidas ejecutadas. */
    val uploaded: Int,
    /** Descargas ejecutadas. */
    val downloaded: Int,
    /** Conflictos pendientes tras el ciclo. */
    val conflicts: Int,
    /** Operaciones fallidas. */
    val failed: Int,
    /** Resumen corto (traducido) del ciclo. */
    val message: String,
    /** Nombres de los saves subidos en el ciclo (para la UI). */
    val uploadedFiles: List<String> = emptyList(),
    /** Nombres de los saves descargados en el ciclo (para la UI). */
    val downloadedFiles: List<String> = emptyList(),
)

class SyncHistoryStore(private val file: File) {

    private val adapter = Moshi.Builder()
        .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
        .build()
        .adapter<List<SyncHistoryEntry>>(
            Types.newParameterizedType(List::class.java, SyncHistoryEntry::class.java),
        )

    private val lock = Any()

    /** Entradas, más nuevas primero (recortadas a [MAX_ENTRIES]). */
    fun entries(): List<SyncHistoryEntry> = synchronized(lock) {
        runCatching { adapter.fromJson(file.readText()) }
            .getOrNull()
            .orEmpty()
    }

    /** Añade una entrada y recorta el historial. Nunca lanza. */
    @Synchronized
    fun append(entry: SyncHistoryEntry) {
        runCatching {
            val all = buildList {
                add(entry)
                addAll(entries())
            }.take(MAX_ENTRIES)
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(adapter.toJson(all))
            if (!tmp.renameTo(file)) {
                file.delete()
                file.writeText(adapter.toJson(all))
            }
        }
    }

    fun clear() {
        runCatching { file.delete() }
    }

    companion object {
        const val MAX_ENTRIES = 100
    }
}
