package es.davidadrianrg.atril.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Quién aplica los insets de las barras del sistema en la pantalla actual.
 *
 * En vertical, el Scaffold exterior de [AtrilApp] ya mete la barra de estado
 * (y la de navegación, junto con la bottom bar) en el `innerPadding` que pasa
 * al NavHost. Si las pantallas vuelven a usar `systemBars` en su Scaffold o
 * TopAppBar el inset superior se duplica (~49 dp de hueco por encima del
 * título) y comprime las TopAppBar de altura fija.
 *
 * En horizontal (rail lateral) no hay Scaffold exterior: cada pantalla debe
 * seguir aplicando sus propios insets.
 */
enum class SystemBarInsetsOwner { SHELL, SCREEN }

/**
 * Decide quién aplica los insets del sistema según exista o no un Scaffold
 * exterior que ya los aplique en el padding del contenedor de pantallas.
 */
internal fun systemBarInsetsOwner(hasOuterShellWithInsets: Boolean): SystemBarInsetsOwner =
    if (hasOuterShellWithInsets) SystemBarInsetsOwner.SHELL else SystemBarInsetsOwner.SCREEN

/**
 * Lo provee [AtrilApp] cuando el Scaffold exterior ya aplica los insets del
 * sistema (disposición vertical con bottom bar).
 */
val LocalShellAppliesSystemBarInsets = staticCompositionLocalOf { false }

/** `contentWindowInsets` que debe usar el Scaffold de cada pantalla. */
@Composable
internal fun screenContentWindowInsets(): WindowInsets =
    when (systemBarInsetsOwner(LocalShellAppliesSystemBarInsets.current)) {
        SystemBarInsetsOwner.SHELL -> WindowInsets(0, 0, 0, 0)
        SystemBarInsetsOwner.SCREEN -> ScaffoldDefaults.contentWindowInsets
    }

/** `windowInsets` que debe usar el TopAppBar de cada pantalla. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun screenTopAppBarWindowInsets(): WindowInsets =
    when (systemBarInsetsOwner(LocalShellAppliesSystemBarInsets.current)) {
        SystemBarInsetsOwner.SHELL -> WindowInsets(0, 0, 0, 0)
        SystemBarInsetsOwner.SCREEN -> TopAppBarDefaults.windowInsets
    }
