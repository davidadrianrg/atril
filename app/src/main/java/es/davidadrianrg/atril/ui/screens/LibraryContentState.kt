package es.davidadrianrg.atril.ui.screens

/** Filtro activo en la Biblioteca, a efectos de elegir el estado vacío. */
enum class LibraryFilterKind { ALL, MISSING, DOWNLOADED }

/** Tipo de estado vacío a pintar cuando no hay nada que enseñar y no hubo error. */
enum class LibraryEmptyKind { NO_RESULTS, ALL_DOWNLOADED, NO_DOWNLOADS, NO_GAMES }

/**
 * Qué debe pintar la Biblioteca en la zona de contenido.
 *
 * - [Loading]: primera carga en curso y aún no hay nada que enseñar.
 * - [Error]: fallo de carga sin contenido previo que conservar; la pantalla
 *   muestra el mensaje y el botón Reintentar (nunca un estado vacío).
 * - [Empty]: carga correcta pero sin resultados para la búsqueda/filtro.
 * - [Content]: hay elementos (o contenido previo que se conserva aunque falle
 *   un pull-to-refresh).
 */
sealed interface LibraryContentState {
    data object Loading : LibraryContentState
    data class Error(val message: String) : LibraryContentState
    data class Empty(val kind: LibraryEmptyKind) : LibraryContentState
    data object Content : LibraryContentState
}

/**
 * Decide el estado de la zona de contenido de la Biblioteca. Función pura para
 * poder testearla en JVM sin Compose.
 *
 * Con elementos que mostrar siempre se pinta [LibraryContentState.Content],
 * aunque `isLoading` (pull-to-refresh) o `error` (fallo al refrescar) estén
 * activos: el spinner/la lista se conservan y el error sale como snackbar.
 */
fun libraryContentState(
    isLoading: Boolean,
    error: String?,
    itemCount: Int,
    isSearchActive: Boolean,
    filter: LibraryFilterKind,
): LibraryContentState = when {
    itemCount > 0 -> LibraryContentState.Content
    isLoading -> LibraryContentState.Loading
    error != null -> LibraryContentState.Error(error)
    else -> LibraryContentState.Empty(
        when {
            isSearchActive -> LibraryEmptyKind.NO_RESULTS
            filter == LibraryFilterKind.MISSING -> LibraryEmptyKind.ALL_DOWNLOADED
            filter == LibraryFilterKind.DOWNLOADED -> LibraryEmptyKind.NO_DOWNLOADS
            else -> LibraryEmptyKind.NO_GAMES
        },
    )
}
