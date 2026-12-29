package es.davidadrianrg.atril.core.library

/**
 * Interpreta preferencias de la Biblioteca guardadas como texto (orden, filtro)
 * de vuelta a su enum.
 *
 * Cualquier valor ausente, vacío o desconocido devuelve null para que la
 * pantalla mantenga su valor por defecto sin fallar.
 */
object LibraryPrefsRestore {

    fun <E : Enum<E>> parse(values: Array<E>, saved: String?): E? {
        val name = saved?.trim()
        if (name.isNullOrEmpty()) return null
        return values.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}
