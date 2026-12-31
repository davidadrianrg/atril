package es.davidadrianrg.atril.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import es.davidadrianrg.atril.AtrilApplication
import es.davidadrianrg.atril.R
import es.davidadrianrg.atril.ui.components.rememberWindowInfo
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import es.davidadrianrg.atril.ui.focus.gamepadNavigation
import es.davidadrianrg.atril.ui.screens.ConfigScreen
import es.davidadrianrg.atril.ui.screens.DownloadQueueScreen
import es.davidadrianrg.atril.ui.screens.LibraryScreen
import es.davidadrianrg.atril.ui.screens.PlatformsScreen
import es.davidadrianrg.atril.ui.screens.ShelfScreen
import es.davidadrianrg.atril.ui.screens.SyncScreen
import es.davidadrianrg.atril.util.hasAllFilesAccess

@Composable
fun AtrilApp() {
    val context = LocalContext.current
    val container = (context.applicationContext as AtrilApplication).container

    val settings by container.settingsRepository.settings.collectAsState(
        initial = es.davidadrianrg.atril.data.local.ServerConfig("", "", "", 2)
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val needsOnboarding = !settings.isConfigured || !hasAllFilesAccess()
    val windowInfo = rememberWindowInfo()

    // La pestaña Sync solo existe si la función de sincronizar saves está
    // activada en Configuración (por defecto no).
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = false)
    val navItems = visibleNavItems(saveSyncEnabled)

    // Badge de la pestaña Descargas: nº de descargas activas (en curso o en cola).
    val downloads by container.downloadManager.observeDownloads()
        .collectAsState(initial = emptyList())
    val activeDownloads = activeDownloadCount(downloads)

    // Si el usuario desactiva el sync mientras está en esa pestaña, lo
    // devolvemos a la Estantería (pantalla inicial) para no dejar un
    // destino inalcanzable.
    LaunchedEffect(saveSyncEnabled) {
        if (!saveSyncEnabled && currentDestination?.route == Screen.Sync.route) {
            navigateTo(Screen.Shelf.route, navController)
        }
    }

    val navigateTabByOffset: (Int) -> Unit = { delta ->
        val currentIndex = navItems.indexOfFirst { it.route == currentDestination?.route }
            .let { if (it < 0) 0 else it }
        val target = navItems[(currentIndex + delta + navItems.size) % navItems.size]
        navigateTo(target.route, navController)
    }

    val appModifier = Modifier
        .fillMaxSize()
        .gamepadNavigation(
            // B/Esc/Back: vuelve atrás (cierra hoja/diálogo o navega a la pestaña anterior).
            onBack = null,
            // LB / RB: pestaña anterior / siguiente.
            onPreviousTab = { navigateTabByOffset(-1) },
            onNextTab = { navigateTabByOffset(1) },
            // Start: abre Ajustes o vuelve a la Estantería si ya estamos en Ajustes.
            onMenu = {
                val target = if (currentDestination?.route == Screen.Config.route) {
                    Screen.Shelf.route
                } else {
                    Screen.Config.route
                }
                navigateTo(target, navController)
            },
        )

    // En horizontal (portátiles 16:9 / 4:3) un rail lateral libera la altura
    // que consumía la bottom bar: todo el alto de pantalla para el contenido.
    if (windowInfo.isLandscape && !needsOnboarding) {
        Row(modifier = appModifier) {
            AppNavRail(
                currentDestination = currentDestination,
                navItems = navItems,
                activeDownloads = activeDownloads,
                compact = windowInfo.screenHeightDp < CompactRailHeightDp,
            ) { route ->
                navigateTo(route, navController)
            }
            AppNavHost(
                navController = navController,
                needsOnboarding = needsOnboarding,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    } else {
        Scaffold(
            modifier = appModifier,
            bottomBar = {
                if (!needsOnboarding) {
                    AppBottomBar(currentDestination, navItems, activeDownloads) { route ->
                        navigateTo(route, navController)
                    }
                }
            },
        ) { innerPadding ->
            // Este Scaffold ya aplica los insets del sistema en innerPadding:
            // las pantallas interiores no deben volver a aplicarlos (doble
            // inset de la barra de estado).
            CompositionLocalProvider(LocalShellAppliesSystemBarInsets provides true) {
                AppNavHost(
                    navController = navController,
                    needsOnboarding = needsOnboarding,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }
    }
}

/**
 * Altura (dp) por debajo de la cual el rail se compacta. En un móvil girado a
 * horizontal (~411 dp de alto) la cabecera con logo grande y nombre no deja
 * sitio para los 5 ítems y el último («Ajustes») queda cortado por el borde.
 */
private const val CompactRailHeightDp = 480

@Composable
private fun AppNavRail(
    currentDestination: NavDestination?,
    navItems: List<Screen>,
    activeDownloads: Int,
    compact: Boolean,
    onNavigate: (String) -> Unit,
) {
    if (compact) {
        CompactNavRail(currentDestination, navItems, activeDownloads, onNavigate)
        return
    }
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Atril",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        navItems.forEach { screen ->
            RailItem(screen, currentDestination, activeDownloads, onNavigate)
        }
    }
}

/**
 * Variante del rail para pantallas bajas: misma superficie, ancho, insets y
 * separación que [NavigationRail], pero con la cabecera reducida al logo (sin
 * el nombre) y la columna desplazable. Así los 5 ítems caben completos en
 * 411 dp de alto y, si la altura aún es menor, el rail hace scroll en lugar
 * de recortar el último ítem.
 */
@Composable
private fun CompactNavRail(
    currentDestination: NavDestination?,
    navItems: List<Screen>,
    activeDownloads: Int,
    onNavigate: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxHeight()
            .width(80.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(NavigationRailDefaults.windowInsets)
                .padding(vertical = 4.dp)
                .selectableGroup()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape),
            )
            Spacer(modifier = Modifier.height(8.dp))
            navItems.forEach { screen ->
                RailItem(screen, currentDestination, activeDownloads, onNavigate)
            }
        }
    }
}

@Composable
private fun RailItem(
    screen: Screen,
    currentDestination: NavDestination?,
    activeDownloads: Int,
    onNavigate: (String) -> Unit,
) {
    val selected = isSelected(screen.route, currentDestination)
    NavigationRailItem(
        selected = selected,
        onClick = { onNavigate(screen.route) },
        modifier = Modifier.atrilFocusVisual(
            shape = RoundedCornerShape(14.dp),
            scale = 1.03f,
            tintAlpha = 0.10f,
        ),
        icon = { NavTabIcon(screen, selected, activeDownloads) },
        label = { Text(screen.title) },
        alwaysShowLabel = true,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun AppBottomBar(
    currentDestination: NavDestination?,
    navItems: List<Screen>,
    activeDownloads: Int,
    onNavigate: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
        ) {
            navItems.forEach { screen ->
                val selected = isSelected(screen.route, currentDestination)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(screen.route) },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(14.dp),
                        scale = 1.04f,
                        tintAlpha = 0.10f,
                    ),
                    icon = { NavTabIcon(screen, selected, activeDownloads) },
                    label = {
                        Text(
                            text = screen.title,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/**
 * Icono de una pestaña. La pestaña Descargas muestra un badge con el nº de
 * descargas activas (sólo si hay alguna) y una descripción accesible ampliada.
 */
@Composable
private fun NavTabIcon(
    screen: Screen,
    selected: Boolean,
    activeDownloads: Int,
) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) screen.selectedIcon else screen.icon,
            contentDescription = if (screen == Screen.Downloads) {
                downloadsTabDescription(activeDownloads)
            } else {
                screen.title
            },
        )
    }
    val badgeText = if (screen == Screen.Downloads) downloadBadgeText(activeDownloads) else null
    if (badgeText != null) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.error) {
                    Text(badgeText)
                }
            },
        ) { icon() }
    } else {
        icon()
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    needsOnboarding: Boolean,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestinationFor(needsOnboarding),
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 8 } },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 8 } },
    ) {
        composable(Screen.Library.route) { LibraryScreen() }
        composable(Screen.Shelf.route) {
            ShelfScreen(onExploreLibrary = { navigateTo(Screen.Library.route, navController) })
        }
        composable(Screen.Platforms.route) { PlatformsScreen() }
        composable(Screen.Downloads.route) {
            DownloadQueueScreen(onExploreLibrary = { navigateTo(Screen.Library.route, navController) })
        }
        composable(Screen.Sync.route) { SyncScreen() }
        composable(Screen.Config.route) { ConfigScreen() }
    }
}

private fun isSelected(route: String, currentDestination: NavDestination?): Boolean =
    currentDestination?.hierarchy?.any { it.route == route } == true

private fun navigateTo(route: String, navController: NavHostController) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

// Order: Shelf (home) → Library → Platforms → Downloads → Sync → Config
internal val bottomNavItems = listOf(
    Screen.Shelf,
    Screen.Library,
    Screen.Platforms,
    Screen.Downloads,
    Screen.Sync,
    Screen.Config,
)

/** Pestañas visibles: Sync solo aparece si la sincronización está activada. */
internal fun visibleNavItems(saveSyncEnabled: Boolean): List<Screen> =
    if (saveSyncEnabled) bottomNavItems else bottomNavItems.filter { it != Screen.Sync }

/** Pantalla inicial: Config durante el onboarding; después, la Estantería. */
internal fun startDestinationFor(needsOnboarding: Boolean): String =
    if (needsOnboarding) Screen.Config.route else Screen.Shelf.route
