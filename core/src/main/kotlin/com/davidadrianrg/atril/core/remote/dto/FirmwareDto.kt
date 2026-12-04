package com.davidadrianrg.atril.core.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Firmware (BIOS) de RomM. `GET /api/firmware?platform_id=`.
 * `full_path` es la ruta relativa dentro del árbol de RomM
 * (p. ej. `bios/psx/scph5501.bin`).
 */
@JsonClass(generateAdapter = true)
data class FirmwareDto(
    @Json(name = "id") val id: Int,
    @Json(name = "platform_id") val platformId: Int,
    @Json(name = "file_name") val fileName: String,
    @Json(name = "file_path") val filePath: String = "",
    @Json(name = "full_path") val fullPath: String = "",
    @Json(name = "file_size_bytes") val fileSizeBytes: Long = 0,
    @Json(name = "is_verified") val isVerified: Boolean = false,
    @Json(name = "missing_from_fs") val missingFromFs: Boolean = false,
)
