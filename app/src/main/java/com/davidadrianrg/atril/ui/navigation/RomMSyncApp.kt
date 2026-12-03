package com.davidadrianrg.atril.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.davidadrianrg.atril.RomMSyncApplication
import com.davidadrianrg.atril.ui.components.rememberWindowInfo
import com.davidadrianrg.atril.ui.screens.ConfigScreen
import com.davidadrianrg.atril.ui.screens.DownloadQueueScreen
import com.davidadrianrg.atril.ui.screens.LibraryScreen
import com.davidadrianrg.atril.ui.screens.OnboardingScreen
import com.davidadrianrg.atril.ui.screens.AppsScreen
import com.davidadrianrg.atril.ui.screens.EmulatorsScreen
import com.davidadrianrg.atril.ui.screens.PlatformsScreen
import com.davidadrianrg.atril.ui.screens.PlayScreen
import com.davidadrianrg.atril.ui.screens.SyncScreen
import com.davidadrianrg.atril.util.hasAllFilesAccess

@Composable
fun RomMSyncApp(
    startInUpdates: Boolean = false,
    startInEmulators: Boolean = false,
    /** Petición llegada por `onNewIntent` (Home, notificación); null = ninguna. */
    navRequest: NavRequestEvent? = null,
    onNavRequestHandled: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val container = (context.applicationContext as RomMSyncApplication).container

    // null hasta la primera emisión de DataStore (M5): sin ajustes no se elige
    // destino, así Ajustes no se compone y destruye en cada arranque en frío.
    val settings by container.settingsRepository.settings
        .collectAsState(initial = null as com.davidadrianrg.atril.data.local.ServerConfig?)

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val hasStorageAccess = com.davidadrianrg.atril.util.rememberAllFilesAccess()
    val loadedSettings = settings
    val settingsLoaded = loadedSettings != null
    val needsOnboarding = loadedSettings == null ||
        StartupGate.needsOnboarding(loadedSettings, hasStorageAccess)
    val startRoute = StartupGate.startRoute(
        loadedSettings,
        hasStorageAccess,
        startInUpdates,
        startInEmulators,
        companionMode = container.settingsRepository.getCompanionModeBlocking(),
    )
    val windowInfo = rememberWindowInfo()

    // La pestaña Sync solo existe si la función de sincronizar saves está
    // activada en Configuración (por defecto sí).
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = true)
    // Modo compañero: la app se convierte en herramienta de gestión (Descargas,
    // Saves, Emuladores) y desaparecen las secciones de launcher (Jugar, Apps).
    val companionMode by container.settingsRepository.companionMode.collectAsState(initial = false)
    val navItems = (if (saveSyncEnabled) bottomNavItems else bottomNavItems.filter { it != Screen.Sync })
        .let { if (companionMode) it.filter { s -> s != Screen.Play } else it }
    val menuEntriesNow by androidx.compose.runtime.rememberUpdatedState(
        buildMenuEntries(companionMode, saveSyncEnabled),
    )

    // Si el usuario desactiva el sync mientras está en esa pestaña, lo
    // devolvemos a Biblioteca para no dejar un destino inalcanzable.
    // Igual con el modo compañero: fuera de Jugar y Aplicaciones.
    LaunchedEffect(saveSyncEnabled, companionMode) {
        val route = currentDestination?.route
        when {
            !saveSyncEnabled && route == Screen.Sync.route ->
                navigateTo(Screen.Library.route, navController)
            companionMode && (route == Screen.Play.route || route == Screen.Apps.route) ->
                navigateTo(Screen.Library.route, navController)
        }
    }

    // El launcher (Jugar) es inmersivo: sin rail ni barra inferior; su menú es
    // un overlay propio. El resto de secciones conserva la navegación fija:
    // rail en horizontal (libera altura) y barra inferior en vertical.
    // Un único árbol para que NavHost no cambie de posición al alternar.
    // Android: todas las secciones son inmersivas (sin rail ni barra inferior): hamburguesa +
    // menú superpuesto. Solo Play ocupa la pantalla completa (sin insets propios).
    val immersive = !needsOnboarding && currentDestination?.route == Screen.Play.route
    val contentInsets = if (immersive) WindowInsets(0) else WindowInsets.safeDrawing

    // Menú unificado: el mismo overlay del launcher en todas las pestañas (Start/Select del
    // mando o el botón de menú); en Play lo gestiona la propia pantalla.
    var appMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(immersive) { if (immersive) appMenuOpen = false }
    // El colector vive todo el tiempo: lee el estado actual (en el primer frame needsOnboarding
    // es true porque los ajustes aún no han cargado, y capturarlo dejaba el menú siempre cerrado).
    val menuAllowed by androidx.compose.runtime.rememberUpdatedState(!immersive && !needsOnboarding)
    LaunchedEffect(Unit) {
        com.davidadrianrg.atril.ui.input.PadEvents.menu.collect { if (menuAllowed) appMenuOpen = !appMenuOpen }
    }
    androidx.activity.compose.BackHandler(enabled = appMenuOpen) { appMenuOpen = false }

    // Intents con la actividad ya abierta (singleTask): Home vuelve a Play y
    // cierra menús y diálogos; las notificaciones llevan a su pantalla.
    // Durante el primer arranque guiado no se sale de Ajustes.
    var configCategoryRequest by remember { mutableStateOf<ConfigCategoryRequest?>(null) }
    val onboardingNow by androidx.compose.runtime.rememberUpdatedState(needsOnboarding)
    LaunchedEffect(navRequest, settingsLoaded) {
        val event = navRequest ?: return@LaunchedEffect
        // Sin grafo todavía: se atiende cuando carguen los ajustes.
        if (!settingsLoaded) return@LaunchedEffect
        onNavRequestHandled(event.id)
        if (onboardingNow) return@LaunchedEffect
        appMenuOpen = false
        when (event.request) {
            NavRequest.HOME -> {
                navigateTo(Screen.Play.route, navController)
                com.davidadrianrg.atril.ui.input.PadEvents.home.tryEmit(Unit)
            }
            NavRequest.UPDATES -> {
                configCategoryRequest = ConfigCategoryRequest(
                    com.davidadrianrg.atril.core.settings.SettingsCategory.ABOUT,
                    event.id,
                )
                navigateTo(Screen.Config.route, navController)
            }
            NavRequest.EMULATORS -> navigateTo(Screen.Emulators.route, navController)
        }
    }
    androidx.compose.runtime.SideEffect {
        if (!immersive) com.davidadrianrg.atril.ui.input.PadEvents.menuOpen = appMenuOpen
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.davidadrianrg.atril.ui.components.LocalOpenAppMenu provides { appMenuOpen = true },
    ) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {

        // Boot screen estilo consola (mockup fase 8): logo con pulso y fade,
        // solo al arrancar en frío; no bloquea la navegación.
        var bootDone by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        androidx.compose.animation.AnimatedVisibility(
            visible = !bootDone,
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(com.davidadrianrg.atril.core.ui.Motion.NORMAL_MS)),
        ) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(900)
                bootDone = true
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(com.davidadrianrg.atril.ui.screens.LauncherBgTop),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "boot")
                    .animateFloat(
                        initialValue = 0.85f,
                        targetValue = 1.08f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(700),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
                        ),
                        label = "bootPulse",
                    )
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .scale(pulse)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                            .background(com.davidadrianrg.atril.ui.screens.LauncherAmber),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "ATRIL",
                        style = MaterialTheme.typography.titleMedium,
                        letterSpacing = 4.sp,
                        color = com.davidadrianrg.atril.ui.screens.LauncherCream,
                    )
                }
            }
        }
            if (startRoute != null) AppNavHost(
                navController = navController,
                startRoute = startRoute,
                needsOnboarding = needsOnboarding,
                startInUpdates = startInUpdates,
                configCategoryRequest = configCategoryRequest,
                menuItems = navItems,
                menuEntries = menuEntriesNow,
                onNavigate = { route -> navigateTo(route, navController) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // Los insets se aplican aquí UNA vez y se marcan como consumidos: si no,
                    // los Scaffold internos (safeDrawing) los suman otra vez y dejan una banda
                    // vacía de ~100 px sobre la barra de gestos en Ajustes/Biblioteca/Sync.
                    // Se consume TODO safeDrawing (no solo contentInsets): el lado que cubre la
                    // barra inferior (Bottom, vertical) o el rail (Start, horizontal) ya lo
                    // gestionan ellos, y sin consumirlo los Scaffold internos lo vuelven a sumar.
                    .padding(contentInsets.asPaddingValues())
                    .consumeWindowInsets(if (immersive) WindowInsets(0) else WindowInsets.safeDrawing),
            )
        }
    }
        com.davidadrianrg.atril.ui.screens.LauncherMenuOverlay(
            visible = appMenuOpen && !immersive,
            items = navItems,
            entries = menuEntriesNow,
            landscape = windowInfo.isLandscape,
            onNavigate = { screen ->
                appMenuOpen = false
                navigateTo(screen.route, navController)
            },
            onDismiss = { appMenuOpen = false },
            currentRoute = currentDestination?.route,
        )
    }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    startRoute: String,
    needsOnboarding: Boolean,
    startInUpdates: Boolean,
    configCategoryRequest: ConfigCategoryRequest?,
    menuItems: List<Screen>,
    menuEntries: List<com.davidadrianrg.atril.ui.screens.MenuEntry>,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 8 } },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 8 } },
    ) {
        composable(Screen.Play.route) {
            PlayScreen(
                onOpenDownloads = { navController.navigate(Screen.Downloads.route) },
                onOpenLibrary = { navController.navigate(Screen.Library.route) },
                menuItems = menuItems,
                menuEntries = menuEntries,
                onNavigate = { screen -> onNavigate(screen.route) },
            )
        }
        composable(Screen.Library.route) {
            LibraryScreen(
                onOpenDownloads = { navController.navigate(Screen.Downloads.route) },
            )
        }
        composable(Screen.Platforms.route) { PlatformsScreen(onBack = { navController.popBackStack() }) }
        composable(Screen.Apps.route) { AppsScreen() }
        composable(Screen.Emulators.route) { EmulatorsScreen() }
        composable(Screen.Downloads.route) { DownloadQueueScreen(onBack = { navController.popBackStack() }) }
        composable(Screen.Sync.route) { SyncScreen() }
        composable(ONBOARDING_ROUTE) {
            val appContainer = (androidx.compose.ui.platform.LocalContext.current.applicationContext
                as com.davidadrianrg.atril.RomMSyncApplication).container
            OnboardingScreen(onFinished = {
                // Tras terminar, la app arranca en su destino normal; el
                // asistente no reaparece (ajustes guardados + permiso dado).
                if (appContainer.settingsRepository.getCompanionModeBlocking()) {
                    navigateTo(Screen.Library.route, navController)
                } else {
                    navigateTo(Screen.Play.route, navController)
                }
            })
        }
        composable(Screen.Config.route) {
            ConfigScreen(
                onOpenPlatforms = { navController.navigate(Screen.Platforms.route) },
                // null = home con la rejilla de categorías; solo los enlaces
                // directos (avisos de actualización) abren una subpágina.
                initialCategory = if (startInUpdates && !needsOnboarding) {
                    com.davidadrianrg.atril.core.settings.SettingsCategory.ABOUT
                } else null,
                categoryRequest = configCategoryRequest,
            )
        }
    }
}

private fun isSelected(route: String, currentDestination: NavDestination?): Boolean {
    // Las pantallas anidadas mantienen resaltada su sección de origen.
    if (route == Screen.Config.route && currentDestination?.route == Screen.Platforms.route) return true
    return currentDestination?.hierarchy?.any { it.route == route } == true
}

private fun navigateTo(route: String, navController: NavHostController) {
    // Jugar es el destino de inicio y siempre está en la base de la pila: basta
    // con volver a él. Con popUpTo(inicio){saveState} + restoreState la pestaña
    // no navegaba (se quedaba en Biblioteca o restauraba el estado anterior).
    if (route == Screen.Play.route && navController.popBackStack(route, inclusive = false)) return
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Menú overlay agrupado: JUGAR / BIBLIOTECA / SISTEMA con descripciones.
 * El orden y los grupos son los del mockup aprobado.
 */
private fun buildMenuEntries(companionMode: Boolean, saveSyncEnabled: Boolean): List<com.davidadrianrg.atril.ui.screens.MenuEntry> {
    val play = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Play, "MENU.JUGAR",
        com.davidadrianrg.atril.core.i18n.tr("menu.play.desc"),
    )
    val apps = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Apps, "MENU.JUGAR",
        com.davidadrianrg.atril.core.i18n.tr("menu.apps.desc"),
    )
    val library = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Library, "MENU.BIBLIOTECA",
        com.davidadrianrg.atril.core.i18n.tr("menu.library.desc"),
    )
    val downloads = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Downloads, "MENU.BIBLIOTECA",
        com.davidadrianrg.atril.core.i18n.tr("menu.downloads.desc"),
    )
    val emulators = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Emulators, "MENU.BIBLIOTECA",
        com.davidadrianrg.atril.core.i18n.tr("menu.emulators.desc"),
    )
    val platforms = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Platforms, "MENU.BIBLIOTECA",
        com.davidadrianrg.atril.core.i18n.tr("menu.platforms.desc"),
    )
    val sync = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Sync, "MENU.BIBLIOTECA",
        com.davidadrianrg.atril.core.i18n.tr("menu.sync.desc"),
    )
    val config = com.davidadrianrg.atril.ui.screens.MenuEntry(
        Screen.Config, "MENU.SISTEMA",
        com.davidadrianrg.atril.core.i18n.tr("menu.config.desc"),
    )
    return buildList {
        if (!companionMode) { add(play); add(apps) }
        add(library)
        add(downloads)
        if (saveSyncEnabled) add(sync)
        add(emulators)
        add(platforms)
        add(config)
    }
}

// Orden estilo Lemuroid/Beacon: 4 pestañas. Apps, Emuladores, Plataformas
// y Sync viven en el menú overlay (Lemuroid las esconde igual).
private val bottomNavItems = listOf(
    Screen.Play,
    Screen.Library,
    Screen.Downloads,
    Screen.Config,
)
