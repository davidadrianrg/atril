package es.davidadrianrg.atril.core.ui

import java.util.Locale

/**
 * Canonical, locale-independent formatting shared by Android and desktop.
 */
object Format {

    /**
     * Human-readable size in binary units (base 1024):
     * - below 1 KB: "$bytes B" (e.g. "0 B", "999 B")
     * - KB: 0 decimals (e.g. "1 KB")
     * - MB and GB: 1 decimal (e.g. "2.0 MB", "1.5 GB")
     *
     * Always uses a dot decimal separator (`Locale.US`) regardless of the
     * system locale. Non-positive values are formatted as "$bytes B" (e.g.
     * "0 B"); callers that need a dash for unknown sizes (such as
     * [DetailFormat.formatBytes]) check `bytes <= 0` themselves.
     */
    fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
